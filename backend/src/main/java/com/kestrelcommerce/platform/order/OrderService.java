package com.kestrelcommerce.platform.order;

import com.kestrelcommerce.platform.cart.Cart;
import com.kestrelcommerce.platform.cart.CartItem;
import com.kestrelcommerce.platform.cart.CartItemRepository;
import com.kestrelcommerce.platform.cart.CartRepository;
import com.kestrelcommerce.platform.catalog.Product;
import com.kestrelcommerce.platform.catalog.ProductStatus;
import com.kestrelcommerce.platform.common.*;
import com.kestrelcommerce.platform.config.AppProperties;
import com.kestrelcommerce.platform.inventory.Inventory;
import com.kestrelcommerce.platform.inventory.InventoryRepository;
import com.kestrelcommerce.platform.inventory.InventoryService;
import com.kestrelcommerce.platform.order.dto.*;
import com.kestrelcommerce.platform.user.User;
import com.kestrelcommerce.platform.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private static final DateTimeFormatter ORDER_DATE_FMT =
            DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PaymentRepository paymentRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final InventoryRepository inventoryRepository;
    private final InventoryService inventoryService;
    private final UserRepository userRepository;
    private final PaymentProcessor paymentProcessor;
    private final AppProperties appProperties;

    public OrderService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            PaymentRepository paymentRepository,
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            InventoryRepository inventoryRepository,
            InventoryService inventoryService,
            UserRepository userRepository,
            PaymentProcessor paymentProcessor,
            AppProperties appProperties
    ) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.paymentRepository = paymentRepository;
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.inventoryRepository = inventoryRepository;
        this.inventoryService = inventoryService;
        this.userRepository = userRepository;
        this.paymentProcessor = paymentProcessor;
        this.appProperties = appProperties;
    }

    public record ExistingOrderSnapshot(String requestFingerprint, OrderResponse response) {
    }

    @Transactional(readOnly = true)
    public Optional<ExistingOrderSnapshot> findExistingByIdempotencyKey(UUID userId, String idempotencyKey) {
        return orderRepository.findByUserIdAndIdempotencyKey(userId, idempotencyKey)
                .map(order -> {
                    List<OrderItem> items = orderItemRepository.findByOrderId(order.getId());
                    return new ExistingOrderSnapshot(order.getRequestFingerprint(), OrderResponse.from(order, items));
                });
    }

    /**
     * Executes order placement inside a single READ_COMMITTED transaction.
     * Deadlock avoidance: inventory rows are locked strictly in ascending UUID order.
     * Overselling prevention: SELECT ... FOR UPDATE row locks + non-negative DB check constraint.
     * Idempotency race safety: Order is flushed first so uk_orders_user_idempotency fails fast.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderResponse executeOrderPlacement(
            UUID userId,
            String idempotencyKey,
            String requestFingerprint,
            CreateOrderRequest request
    ) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer account not found."));

        boolean usingCart = (request.items() == null || request.items().isEmpty());
        Cart cart = null;
        // Sorted TreeMap ensures deterministic lock acquisition order across concurrent transactions.
        NavigableMap<UUID, Integer> requestedQuantities = new TreeMap<>();

        if (usingCart) {
            cart = cartRepository.findByUserId(userId)
                    .orElseThrow(() -> new BadRequestException("EMPTY_CART", "Your shopping cart is empty."));
            List<CartItem> cartItems = cartItemRepository.findByCartIdWithProduct(cart.getId());
            if (cartItems.isEmpty()) {
                throw new BadRequestException("EMPTY_CART", "Your shopping cart is empty.");
            }
            for (CartItem ci : cartItems) {
                requestedQuantities.merge(ci.getProduct().getId(), ci.getQuantity(), Integer::sum);
            }
        } else {
            for (DirectOrderItemRequest item : request.items()) {
                requestedQuantities.merge(item.productId(), item.quantity(), Integer::sum);
            }
        }

        // Acquire row-level pessimistic write locks strictly in sorted productId order.
        Map<UUID, Inventory> lockedInventories = new LinkedHashMap<>();
        Map<UUID, Product> products = new LinkedHashMap<>();
        BigDecimal subtotal = BigDecimal.ZERO;

        for (Map.Entry<UUID, Integer> entry : requestedQuantities.entrySet()) {
            UUID productId = entry.getKey();
            int qty = entry.getValue();

            Inventory inventory = inventoryRepository.findByProductIdForUpdate(productId)
                    .orElseThrow(() -> new ResourceNotFoundException("Product inventory not found: " + productId));
            Product product = inventory.getProduct();

            if (product.getStatus() != ProductStatus.ACTIVE) {
                throw new ConflictException(
                        "PRODUCT_UNAVAILABLE",
                        "Product '" + product.getName() + "' is not currently available."
                );
            }
            if (inventory.getAvailableQuantity() < qty) {
                throw new InsufficientStockException(
                        productId,
                        product.getName(),
                        qty,
                        inventory.getAvailableQuantity()
                );
            }

            BigDecimal lineTotal = product.getPrice()
                    .multiply(BigDecimal.valueOf(qty))
                    .setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(lineTotal);
            lockedInventories.put(productId, inventory);
            products.put(productId, product);
        }

        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal tax = subtotal.multiply(appProperties.commerce().taxRate()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal shipping = subtotal.compareTo(appProperties.commerce().freeShippingThreshold()) >= 0
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : appProperties.commerce().flatShippingFee().setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(tax).add(shipping).setScale(2, RoundingMode.HALF_UP);

        ShippingAddressDto addr = request.shippingAddress();
        OrderStatus initialStatus = request.paymentMethod() == PaymentMethod.BANK_TRANSFER
                ? OrderStatus.PENDING_PAYMENT
                : OrderStatus.CONFIRMED;

        Order order = new Order(
                generateOrderNumber(),
                user,
                initialStatus,
                idempotencyKey,
                requestFingerprint,
                subtotal,
                tax,
                shipping,
                total,
                appProperties.commerce().currency(),
                addr.recipient().trim(),
                addr.line1().trim(),
                trimOrNull(addr.line2()),
                addr.city().trim(),
                trimOrNull(addr.state()),
                addr.postalCode().trim(),
                addr.country().trim().toUpperCase(Locale.ROOT),
                trimOrNull(request.notes())
        );

        // Flush early so duplicate (user_id, idempotency_key) fails before modifying inventory rows.
        Order savedOrder = orderRepository.saveAndFlush(order);

        List<OrderItem> savedItems = new ArrayList<>();
        for (Map.Entry<UUID, Integer> entry : requestedQuantities.entrySet()) {
            UUID productId = entry.getKey();
            int qty = entry.getValue();
            Product product = products.get(productId);
            Inventory inventory = lockedInventories.get(productId);

            BigDecimal lineTotal = product.getPrice()
                    .multiply(BigDecimal.valueOf(qty))
                    .setScale(2, RoundingMode.HALF_UP);

            OrderItem item = orderItemRepository.save(new OrderItem(
                    savedOrder,
                    product,
                    product.getSku(),
                    product.getName(),
                    product.getPrice(),
                    qty,
                    lineTotal
            ));
            savedItems.add(item);

            inventoryService.deductForOrder(
                    inventory,
                    product,
                    qty,
                    savedOrder.getId(),
                    savedOrder.getOrderNumber(),
                    userId
            );
        }

        PaymentProcessor.PaymentResult paymentResult = paymentProcessor.process(
                savedOrder,
                request.paymentMethod(),
                total,
                trimOrNull(request.cardLast4())
        );
        Payment payment = paymentRepository.save(new Payment(
                savedOrder,
                paymentResult.reference(),
                request.paymentMethod(),
                paymentResult.status(),
                total,
                appProperties.commerce().currency(),
                trimOrNull(request.cardLast4()),
                paymentResult.processedAt()
        ));
        savedOrder.setPayment(payment);

        if (usingCart && cart != null) {
            cartItemRepository.deleteByCartId(cart.getId());
        }

        log.info("order_placed orderId={} orderNumber={} userId={} itemCount={} total={} status={} paymentStatus={}",
                savedOrder.getId(), savedOrder.getOrderNumber(), userId,
                savedItems.size(), total, initialStatus, payment.getStatus());

        return OrderResponse.from(savedOrder, savedItems);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> listCustomerOrders(UUID userId, int page, int size) {
        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                Math.min(Math.max(1, size), 100),
                Sort.by(Sort.Order.desc("createdAt"))
        );
        Page<Order> ordersPage = orderRepository.findByUserIdWithDetails(userId, pageable);
        return toOrderPageResponse(ordersPage);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderForCustomer(UUID orderId, UUID userId, boolean isAdmin) {
        Order order = orderRepository.findDetailById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        if (!isAdmin && !order.getUser().getId().equals(userId)) {
            throw new ForbiddenException("You do not have access to this order.");
        }
        List<OrderItem> items = orderItemRepository.findByOrderId(order.getId());
        return OrderResponse.from(order, items);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> listAdminOrders(OrderStatus status, String query, int page, int size) {
        String normalizedQuery = (query == null || query.isBlank()) ? null : query.trim();
        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                Math.min(Math.max(1, size), 100),
                Sort.by(Sort.Order.desc("createdAt"))
        );
        Page<Order> ordersPage = orderRepository.searchAdminOrders(status, normalizedQuery, pageable);
        return toOrderPageResponse(ordersPage);
    }

    /**
     * Cancels an order atomically, restoring stock and updating payment status.
     * Order row is locked first to prevent concurrent double-restocking on duplicate cancels.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderResponse cancelOrder(UUID orderId, UUID actorUserId, boolean isAdmin, String reason) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        if (!isAdmin && !order.getUser().getId().equals(actorUserId)) {
            throw new ForbiddenException("You do not have permission to cancel this order.");
        }

        if (!order.getStatus().isCancellable()) {
            throw new ConflictException(
                    "ORDER_NOT_CANCELLABLE",
                    "Order in status '" + order.getStatus() + "' cannot be cancelled."
            );
        }

        List<OrderItem> items = orderItemRepository.findByOrderId(order.getId());
        // Sort by productId to maintain consistent lock order with order placement.
        items.sort(Comparator.comparing(item -> item.getProduct().getId()));

        String cleanReason = (reason == null || reason.isBlank())
                ? (isAdmin ? "Cancelled by administrator" : "Cancelled by customer")
                : reason.trim();

        for (OrderItem item : items) {
            UUID productId = item.getProduct().getId();
            Inventory lockedInventory = inventoryRepository.findByProductIdForUpdate(productId)
                    .orElseThrow(() -> new ResourceNotFoundException("Inventory record missing for product: " + productId));
            inventoryService.restoreForCancelledOrder(
                    lockedInventory,
                    lockedInventory.getProduct(),
                    item.getQuantity(),
                    order.getId(),
                    order.getOrderNumber(),
                    actorUserId,
                    cleanReason
            );
        }

        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledReason(cleanReason);
        order.setCancelledAt(Instant.now());
        order.setCancelledBy(userRepository.getReferenceById(actorUserId));
        orderRepository.save(order);

        paymentRepository.findByOrderId(order.getId()).ifPresent(payment -> {
            if (payment.getStatus() == PaymentStatus.CAPTURED) {
                payment.setStatus(PaymentStatus.REFUNDED);
                payment.setRefundedAt(Instant.now());
            } else if (payment.getStatus() == PaymentStatus.AUTHORIZED || payment.getStatus() == PaymentStatus.PENDING) {
                payment.setStatus(PaymentStatus.VOIDED);
            }
            paymentRepository.save(payment);
            order.setPayment(payment);
        });

        log.info("order_cancelled orderId={} orderNumber={} actorId={} isAdmin={} reason={}",
                order.getId(), order.getOrderNumber(), actorUserId, isAdmin, cleanReason);

        return OrderResponse.from(order, items);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderResponse updateOrderStatus(
            UUID orderId,
            OrderStatus targetStatus,
            UUID adminUserId,
            String reason
    ) {
        if (targetStatus == OrderStatus.CANCELLED) {
            return cancelOrder(orderId, adminUserId, true, reason);
        }

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        if (!order.getStatus().canTransitionTo(targetStatus)) {
            throw new ConflictException(
                    "INVALID_STATUS_TRANSITION",
                    "Cannot transition order from '" + order.getStatus() + "' to '" + targetStatus + "'."
            );
        }

        order.setStatus(targetStatus);
        if (targetStatus == OrderStatus.CONFIRMED) {
            paymentRepository.findByOrderId(order.getId()).ifPresent(payment -> {
                if (payment.getStatus() == PaymentStatus.AUTHORIZED || payment.getStatus() == PaymentStatus.PENDING) {
                    payment.setStatus(PaymentStatus.CAPTURED);
                    paymentRepository.save(payment);
                    order.setPayment(payment);
                }
            });
        }
        orderRepository.save(order);
        List<OrderItem> items = orderItemRepository.findByOrderId(order.getId());

        log.info("order_status_updated orderId={} orderNumber={} newStatus={} adminId={}",
                order.getId(), order.getOrderNumber(), targetStatus, adminUserId);

        return OrderResponse.from(order, items);
    }

    private PageResponse<OrderResponse> toOrderPageResponse(Page<Order> ordersPage) {
        List<UUID> orderIds = ordersPage.getContent().stream().map(Order::getId).toList();
        Map<UUID, List<OrderItem>> itemsByOrder = orderIds.isEmpty()
                ? Map.of()
                : orderItemRepository.findByOrderIdIn(orderIds).stream()
                .collect(Collectors.groupingBy(oi -> oi.getOrder().getId()));
        return PageResponse.from(ordersPage, order ->
                OrderResponse.from(order, itemsByOrder.getOrDefault(order.getId(), List.of()))
        );
    }

    private String generateOrderNumber() {
        String datePart = ORDER_DATE_FMT.format(Instant.now());
        String randomPart = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ROOT);
        return "KST-" + datePart + "-" + randomPart;
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
