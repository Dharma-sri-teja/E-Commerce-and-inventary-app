package com.kestrelcommerce.platform.cart;

import com.kestrelcommerce.platform.cart.dto.AddCartItemRequest;
import com.kestrelcommerce.platform.cart.dto.CartItemResponse;
import com.kestrelcommerce.platform.cart.dto.CartResponse;
import com.kestrelcommerce.platform.cart.dto.UpdateCartItemRequest;
import com.kestrelcommerce.platform.catalog.Product;
import com.kestrelcommerce.platform.catalog.ProductRepository;
import com.kestrelcommerce.platform.catalog.ProductStatus;
import com.kestrelcommerce.platform.common.ConflictException;
import com.kestrelcommerce.platform.common.InsufficientStockException;
import com.kestrelcommerce.platform.common.ResourceNotFoundException;
import com.kestrelcommerce.platform.config.AppProperties;
import com.kestrelcommerce.platform.inventory.Inventory;
import com.kestrelcommerce.platform.inventory.InventoryRepository;
import com.kestrelcommerce.platform.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final UserRepository userRepository;
    private final AppProperties appProperties;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            ProductRepository productRepository,
            InventoryRepository inventoryRepository,
            UserRepository userRepository,
            AppProperties appProperties
    ) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.userRepository = userRepository;
        this.appProperties = appProperties;
    }

    @Transactional(readOnly = true)
    public CartResponse getCart(UUID userId) {
        return cartRepository.findByUserId(userId)
                .map(this::buildResponse)
                .orElseGet(this::emptyCart);
    }

    @Transactional
    public CartResponse addItem(UUID userId, AddCartItemRequest request) {
        Cart cart = getOrCreateCart(userId);
        Product product = productRepository.findByIdWithCategory(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + request.productId()));

        if (product.getStatus() != ProductStatus.ACTIVE) {
            throw new ConflictException("PRODUCT_UNAVAILABLE", "This product is no longer available for purchase.");
        }

        Inventory inventory = inventoryRepository.findByProductId(product.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Inventory not found for product: " + product.getId()));

        CartItem existing = cartItemRepository.findByCartIdAndProductId(cart.getId(), product.getId()).orElse(null);
        int targetQuantity = (existing != null ? existing.getQuantity() : 0) + request.quantity();

        if (inventory.getAvailableQuantity() < targetQuantity) {
            throw new InsufficientStockException(
                    product.getId(),
                    product.getName(),
                    targetQuantity,
                    inventory.getAvailableQuantity()
            );
        }

        if (existing != null) {
            existing.setQuantity(targetQuantity);
            existing.setUnitPriceSnapshot(product.getPrice());
            cartItemRepository.save(existing);
        } else {
            cartItemRepository.save(new CartItem(cart, product, request.quantity(), product.getPrice()));
        }

        return buildResponse(cart);
    }

    @Transactional
    public CartResponse updateItemQuantity(UUID userId, UUID productId, UpdateCartItemRequest request) {
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart is empty."));
        CartItem item = cartItemRepository.findByCartIdAndProductId(cart.getId(), productId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found in cart."));

        Product product = item.getProduct();
        if (product.getStatus() != ProductStatus.ACTIVE) {
            throw new ConflictException("PRODUCT_UNAVAILABLE", "This product is no longer available for purchase.");
        }

        Inventory inventory = inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory not found for product: " + productId));

        if (inventory.getAvailableQuantity() < request.quantity()) {
            throw new InsufficientStockException(
                    productId,
                    product.getName(),
                    request.quantity(),
                    inventory.getAvailableQuantity()
            );
        }

        item.setQuantity(request.quantity());
        item.setUnitPriceSnapshot(product.getPrice());
        cartItemRepository.save(item);
        return buildResponse(cart);
    }

    @Transactional
    public CartResponse removeItem(UUID userId, UUID productId) {
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart is empty."));
        CartItem item = cartItemRepository.findByCartIdAndProductId(cart.getId(), productId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found in cart."));
        cartItemRepository.delete(item);
        return buildResponse(cart);
    }

    @Transactional
    public void clearCart(UUID userId) {
        cartRepository.findByUserId(userId).ifPresent(cart -> cartItemRepository.deleteByCartId(cart.getId()));
    }

    private Cart getOrCreateCart(UUID userId) {
        return cartRepository.findByUserId(userId)
                .orElseGet(() -> cartRepository.save(new Cart(userRepository.getReferenceById(userId))));
    }

    private CartResponse buildResponse(Cart cart) {
        List<CartItem> items = cartItemRepository.findByCartIdWithProduct(cart.getId());
        if (items.isEmpty()) {
            return emptyCart();
        }

        List<UUID> productIds = items.stream().map(i -> i.getProduct().getId()).toList();
        Map<UUID, Inventory> inventoryMap = inventoryRepository.findByProductIdIn(productIds).stream()
                .collect(Collectors.toMap(inv -> inv.getProduct().getId(), Function.identity()));

        List<CartItemResponse> responses = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        int totalItems = 0;
        boolean hasStockIssues = false;

        for (CartItem item : items) {
            Product product = item.getProduct();
            Inventory inv = inventoryMap.get(product.getId());
            int available = inv != null ? inv.getAvailableQuantity() : 0;
            boolean insufficient = product.getStatus() != ProductStatus.ACTIVE || available < item.getQuantity();
            if (insufficient) {
                hasStockIssues = true;
            }
            BigDecimal lineTotal = product.getPrice()
                    .multiply(BigDecimal.valueOf(item.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(lineTotal);
            totalItems += item.getQuantity();

            responses.add(new CartItemResponse(
                    item.getId(),
                    product.getId(),
                    product.getSku(),
                    product.getName(),
                    product.getSlug(),
                    product.getCategory().getSlug(),
                    product.getImageUrl(),
                    item.getQuantity(),
                    product.getPrice(),
                    item.getUnitPriceSnapshot(),
                    item.getUnitPriceSnapshot().compareTo(product.getPrice()) != 0,
                    available,
                    insufficient,
                    lineTotal
            ));
        }

        BigDecimal tax = subtotal.multiply(appProperties.commerce().taxRate()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal threshold = appProperties.commerce().freeShippingThreshold();
        BigDecimal shipping = subtotal.compareTo(threshold) >= 0
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : appProperties.commerce().flatShippingFee().setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(tax).add(shipping).setScale(2, RoundingMode.HALF_UP);

        return new CartResponse(
                responses,
                totalItems,
                subtotal.setScale(2, RoundingMode.HALF_UP),
                tax,
                shipping,
                total,
                threshold,
                appProperties.commerce().currency(),
                hasStockIssues
        );
    }

    private CartResponse emptyCart() {
        BigDecimal zero = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        return new CartResponse(
                List.of(),
                0,
                zero,
                zero,
                zero,
                zero,
                appProperties.commerce().freeShippingThreshold(),
                appProperties.commerce().currency(),
                false
        );
    }
}
