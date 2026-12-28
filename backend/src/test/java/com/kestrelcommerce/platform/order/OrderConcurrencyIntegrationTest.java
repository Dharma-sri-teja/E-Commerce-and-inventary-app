package com.kestrelcommerce.platform.order;

import com.kestrelcommerce.platform.catalog.Category;
import com.kestrelcommerce.platform.catalog.CategoryRepository;
import com.kestrelcommerce.platform.catalog.ProductService;
import com.kestrelcommerce.platform.catalog.ProductStatus;
import com.kestrelcommerce.platform.catalog.dto.ProductCreateRequest;
import com.kestrelcommerce.platform.common.ConflictException;
import com.kestrelcommerce.platform.common.InsufficientStockException;
import com.kestrelcommerce.platform.inventory.InventoryRepository;
import com.kestrelcommerce.platform.inventory.InventoryTransactionRepository;
import com.kestrelcommerce.platform.inventory.InventoryTransactionType;
import com.kestrelcommerce.platform.order.dto.CreateOrderRequest;
import com.kestrelcommerce.platform.order.dto.DirectOrderItemRequest;
import com.kestrelcommerce.platform.order.dto.ShippingAddressDto;
import com.kestrelcommerce.platform.user.User;
import com.kestrelcommerce.platform.user.UserRepository;
import com.kestrelcommerce.platform.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class OrderConcurrencyIntegrationTest {

    @Autowired
    private OrderPlacementFacade orderPlacementFacade;
    @Autowired
    private OrderService orderService;
    @Autowired
    private ProductService productService;
    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private InventoryRepository inventoryRepository;
    @Autowired
    private InventoryTransactionRepository transactionRepository;
    @Autowired
    private OrderRepository orderRepository;

    private ShippingAddressDto sampleAddress() {
        return new ShippingAddressDto("Buyer", "123 Market St", null, "Austin", "TX", "78701", "US");
    }

    private UUID createTestProduct(String tag, int initialStock) {
        Category category = categoryRepository.findAll().get(0);
        return productService.createProduct(
                new ProductCreateRequest(
                        "CON-" + tag.toUpperCase(),
                        "Concurrent Item " + tag,
                        null,
                        "Concurrency verification SKU",
                        new BigDecimal("49.00"),
                        category.getId(),
                        null,
                        ProductStatus.ACTIVE,
                        initialStock,
                        2,
                        "BIN-" + tag.substring(0, Math.min(4, tag.length()))
                ),
                null
        ).id();
    }

    private User createCustomer(String tag) {
        return userRepository.save(new User(
                "conc-" + tag + "@kestrel.test",
                "$2a$10$abcdefghijklmnopqrstuv",
                "Buyer " + tag,
                UserRole.CUSTOMER
        ));
    }

    @Test
    void concurrentPurchases_neverOversellInventory() throws Exception {
        int initialStock = 5;
        int totalRequests = 20;
        UUID productId = createTestProduct(UUID.randomUUID().toString().substring(0, 8), initialStock);

        List<User> users = new ArrayList<>();
        for (int i = 0; i < totalRequests; i++) {
            users.add(createCustomer(UUID.randomUUID().toString().substring(0, 8)));
        }

        ExecutorService pool = Executors.newFixedThreadPool(totalRequests);
        CountDownLatch ready = new CountDownLatch(totalRequests);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger succeeded = new AtomicInteger();
        AtomicInteger outOfStock = new AtomicInteger();
        List<Throwable> unexpectedErrors = Collections.synchronizedList(new ArrayList<>());

        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < totalRequests; i++) {
            final User buyer = users.get(i);
            futures.add(pool.submit(() -> {
                ready.countDown();
                try {
                    go.await();
                    orderPlacementFacade.placeOrder(
                            buyer.getId(),
                            "race-" + UUID.randomUUID(),
                            new CreateOrderRequest(
                                    sampleAddress(),
                                    PaymentMethod.SIMULATED_CARD,
                                    "4242",
                                    null,
                                    List.of(new DirectOrderItemRequest(productId, 1))
                            )
                    );
                    succeeded.incrementAndGet();
                } catch (InsufficientStockException ex) {
                    outOfStock.incrementAndGet();
                } catch (Throwable ex) {
                    unexpectedErrors.add(ex);
                }
            }));
        }

        ready.await(10, TimeUnit.SECONDS);
        go.countDown();
        for (Future<?> f : futures) {
            f.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertThat(unexpectedErrors).isEmpty();
        assertThat(succeeded.get()).isEqualTo(initialStock);
        assertThat(outOfStock.get()).isEqualTo(totalRequests - initialStock);
        assertThat(inventoryRepository.findByProductId(productId).orElseThrow().getAvailableQuantity()).isZero();

        long saleEntries = transactionRepository
                .searchTransactions(productId, InventoryTransactionType.SALE, PageRequest.of(0, 50))
                .getTotalElements();
        assertThat(saleEntries).isEqualTo(initialStock);
    }

    @Test
    void concurrentDuplicateIdempotencyKey_createsSingleOrderAndSingleDeduction() throws Exception {
        int threads = 8;
        UUID productId = createTestProduct(UUID.randomUUID().toString().substring(0, 8), 20);
        User buyer = createCustomer(UUID.randomUUID().toString().substring(0, 8));
        String sharedKey = "idemp-race-" + UUID.randomUUID();
        CreateOrderRequest request = new CreateOrderRequest(
                sampleAddress(),
                PaymentMethod.SIMULATED_CARD,
                "4242",
                "Retry test",
                List.of(new DirectOrderItemRequest(productId, 2))
        );

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        Set<UUID> orderIds = ConcurrentHashMap.newKeySet();
        AtomicInteger createdCount = new AtomicInteger();
        AtomicInteger replayedCount = new AtomicInteger();
        List<Throwable> errors = Collections.synchronizedList(new ArrayList<>());

        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                try {
                    go.await();
                    var result = orderPlacementFacade.placeOrder(buyer.getId(), sharedKey, request);
                    orderIds.add(result.order().id());
                    if (result.replayed()) {
                        replayedCount.incrementAndGet();
                    } else {
                        createdCount.incrementAndGet();
                    }
                } catch (Throwable ex) {
                    errors.add(ex);
                }
            }));
        }

        ready.await(10, TimeUnit.SECONDS);
        go.countDown();
        for (Future<?> f : futures) {
            f.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertThat(errors).isEmpty();
        assertThat(orderIds).hasSize(1);
        assertThat(createdCount.get()).isEqualTo(1);
        assertThat(replayedCount.get()).isEqualTo(threads - 1);
        assertThat(inventoryRepository.findByProductId(productId).orElseThrow().getAvailableQuantity()).isEqualTo(18);
    }

    @Test
    void concurrentReversedMultiItemOrders_doNotDeadlock() throws Exception {
        int initialStock = 15;
        UUID productA = createTestProduct(UUID.randomUUID().toString().substring(0, 8), initialStock);
        UUID productB = createTestProduct(UUID.randomUUID().toString().substring(0, 8), initialStock);

        int threads = 12;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger succeeded = new AtomicInteger();
        List<Throwable> errors = Collections.synchronizedList(new ArrayList<>());

        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            final User buyer = createCustomer(UUID.randomUUID().toString().substring(0, 8));
            final boolean reverse = (i % 2 == 1);
            List<DirectOrderItemRequest> items = reverse
                    ? List.of(new DirectOrderItemRequest(productB, 1), new DirectOrderItemRequest(productA, 1))
                    : List.of(new DirectOrderItemRequest(productA, 1), new DirectOrderItemRequest(productB, 1));

            futures.add(pool.submit(() -> {
                ready.countDown();
                try {
                    go.await();
                    orderPlacementFacade.placeOrder(
                            buyer.getId(),
                            "dl-" + UUID.randomUUID(),
                            new CreateOrderRequest(sampleAddress(), PaymentMethod.SIMULATED_CARD, "4242", null, items)
                    );
                    succeeded.incrementAndGet();
                } catch (InsufficientStockException ignored) {
                } catch (Throwable ex) {
                    errors.add(ex);
                }
            }));
        }

        ready.await(10, TimeUnit.SECONDS);
        go.countDown();
        for (Future<?> f : futures) {
            f.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertThat(errors).isEmpty();
        assertThat(succeeded.get()).isEqualTo(threads);
        assertThat(inventoryRepository.findByProductId(productA).orElseThrow().getAvailableQuantity())
                .isEqualTo(initialStock - threads);
        assertThat(inventoryRepository.findByProductId(productB).orElseThrow().getAvailableQuantity())
                .isEqualTo(initialStock - threads);
    }

    @Test
    void concurrentOrderCancellation_restoresStockOnlyOnce() throws Exception {
        UUID productId = createTestProduct(UUID.randomUUID().toString().substring(0, 8), 10);
        User buyer = createCustomer(UUID.randomUUID().toString().substring(0, 8));

        UUID orderId = orderPlacementFacade.placeOrder(
                buyer.getId(),
                "cancel-race-" + UUID.randomUUID(),
                new CreateOrderRequest(
                        sampleAddress(),
                        PaymentMethod.SIMULATED_CARD,
                        "4242",
                        null,
                        List.of(new DirectOrderItemRequest(productId, 4))
                )
        ).order().id();

        assertThat(inventoryRepository.findByProductId(productId).orElseThrow().getAvailableQuantity()).isEqualTo(6);

        int threads = 6;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger cancelled = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        List<Throwable> errors = Collections.synchronizedList(new ArrayList<>());

        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                try {
                    go.await();
                    orderService.cancelOrder(orderId, buyer.getId(), false, "Concurrent cancel");
                    cancelled.incrementAndGet();
                } catch (ConflictException ex) {
                    rejected.incrementAndGet();
                } catch (Throwable ex) {
                    errors.add(ex);
                }
            }));
        }

        ready.await(10, TimeUnit.SECONDS);
        go.countDown();
        for (Future<?> f : futures) {
            f.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertThat(errors).isEmpty();
        assertThat(cancelled.get()).isEqualTo(1);
        assertThat(rejected.get()).isEqualTo(threads - 1);
        assertThat(inventoryRepository.findByProductId(productId).orElseThrow().getAvailableQuantity()).isEqualTo(10);
    }
}
