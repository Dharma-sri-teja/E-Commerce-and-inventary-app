package com.kestrelcommerce.platform.order;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kestrelcommerce.platform.cart.dto.AddCartItemRequest;
import com.kestrelcommerce.platform.catalog.Category;
import com.kestrelcommerce.platform.catalog.CategoryRepository;
import com.kestrelcommerce.platform.catalog.ProductStatus;
import com.kestrelcommerce.platform.catalog.dto.ProductCreateRequest;
import com.kestrelcommerce.platform.inventory.InventoryRepository;
import com.kestrelcommerce.platform.inventory.InventoryTransactionRepository;
import com.kestrelcommerce.platform.inventory.InventoryTransactionType;
import com.kestrelcommerce.platform.order.dto.CancelOrderRequest;
import com.kestrelcommerce.platform.order.dto.CreateOrderRequest;
import com.kestrelcommerce.platform.order.dto.ShippingAddressDto;
import com.kestrelcommerce.platform.order.dto.UpdateOrderStatusRequest;
import com.kestrelcommerce.platform.security.JwtTokenProvider;
import com.kestrelcommerce.platform.security.UserPrincipal;
import com.kestrelcommerce.platform.user.User;
import com.kestrelcommerce.platform.user.UserRepository;
import com.kestrelcommerce.platform.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtTokenProvider jwtTokenProvider;
    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private InventoryRepository inventoryRepository;
    @Autowired
    private InventoryTransactionRepository transactionRepository;

    private String adminToken;
    private String customerAToken;
    private String customerBToken;
    private UUID productId;

    @BeforeEach
    void setUp() throws Exception {
        String tag = UUID.randomUUID().toString().substring(0, 8);
        User admin = userRepository.save(new User(
                "ord-admin-" + tag + "@kestrel.test", passwordEncoder.encode("AdminPass1"), "Admin", UserRole.ADMIN
        ));
        User custA = userRepository.save(new User(
                "ord-a-" + tag + "@kestrel.test", passwordEncoder.encode("CustPass1"), "Cust A", UserRole.CUSTOMER
        ));
        User custB = userRepository.save(new User(
                "ord-b-" + tag + "@kestrel.test", passwordEncoder.encode("CustPass1"), "Cust B", UserRole.CUSTOMER
        ));
        adminToken = jwtTokenProvider.generateToken(new UserPrincipal(admin));
        customerAToken = jwtTokenProvider.generateToken(new UserPrincipal(custA));
        customerBToken = jwtTokenProvider.generateToken(new UserPrincipal(custB));

        Category category = categoryRepository.findAll().get(0);
        ProductCreateRequest createReq = new ProductCreateRequest(
                "ORD-" + tag.toUpperCase(),
                "Integration Lamp " + tag,
                null,
                "Test product for order lifecycle",
                new BigDecimal("100.00"),
                category.getId(),
                null,
                ProductStatus.ACTIVE,
                10,
                3,
                "Z1-01"
        );
        MvcResult result = mockMvc.perform(post("/api/v1/admin/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andReturn();
        productId = UUID.fromString(objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText());
    }

    @Test
    void fullCartCheckout_idempotencyReplay_payloadConflict_andCancellation() throws Exception {
        // 1. Add 3 items to cart
        mockMvc.perform(post("/api/v1/cart/items")
                        .header("Authorization", "Bearer " + customerAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AddCartItemRequest(productId, 3))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(3));

        // 2. Place order with Idempotency-Key
        String idempKey = "key-" + UUID.randomUUID();
        CreateOrderRequest orderReq = new CreateOrderRequest(
                new ShippingAddressDto("Cust A", "100 Harbor Way", null, "Seattle", "WA", "98101", "US"),
                PaymentMethod.SIMULATED_CARD,
                "4242",
                "Leave at front desk",
                null
        );

        MvcResult createRes = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + customerAToken)
                        .header("Idempotency-Key", idempKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderReq)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Idempotency-Replayed", "false"))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.payment.status").value("CAPTURED"))
                .andExpect(jsonPath("$.totalAmount").value(324.00))
                .andReturn();

        JsonNode createdOrder = objectMapper.readTree(createRes.getResponse().getContentAsString());
        UUID orderId = UUID.fromString(createdOrder.get("id").asText());

        // Cart is cleared and stock decremented 10 -> 7
        mockMvc.perform(get("/api/v1/cart")
                        .header("Authorization", "Bearer " + customerAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0));

        assertThat(inventoryRepository.findByProductId(productId).orElseThrow().getAvailableQuantity()).isEqualTo(7);

        // 3. Replay identical request -> 200 OK, same order ID, stock remains 7
        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + customerAToken)
                        .header("Idempotency-Key", idempKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderReq)))
                .andExpect(status().isOk())
                .andExpect(header().string("Idempotency-Replayed", "true"))
                .andExpect(jsonPath("$.id").value(orderId.toString()));

        assertThat(inventoryRepository.findByProductId(productId).orElseThrow().getAvailableQuantity()).isEqualTo(7);

        // 4. Reuse same Idempotency-Key with modified payload -> 409 Conflict
        CreateOrderRequest alteredReq = new CreateOrderRequest(
                new ShippingAddressDto("Cust A", "999 Other St", null, "Seattle", "WA", "98101", "US"),
                PaymentMethod.SIMULATED_CARD,
                "4242",
                null,
                null
        );
        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + customerAToken)
                        .header("Idempotency-Key", idempKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(alteredReq)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("IDEMPOTENCY_CONFLICT"));

        // 5. Customer B cannot read or cancel Customer A's order
        mockMvc.perform(get("/api/v1/orders/" + orderId)
                        .header("Authorization", "Bearer " + customerBToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/orders/" + orderId + "/cancel")
                        .header("Authorization", "Bearer " + customerBToken))
                .andExpect(status().isForbidden());

        // 6. Cancel order -> stock restored 7 -> 10, payment REFUNDED
        mockMvc.perform(post("/api/v1/orders/" + orderId + "/cancel")
                        .header("Authorization", "Bearer " + customerAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CancelOrderRequest("Ordered wrong color"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.payment.status").value("REFUNDED"));

        assertThat(inventoryRepository.findByProductId(productId).orElseThrow().getAvailableQuantity()).isEqualTo(10);

        // 7. Double cancel rejected
        mockMvc.perform(post("/api/v1/orders/" + orderId + "/cancel")
                        .header("Authorization", "Bearer " + customerAToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ORDER_NOT_CANCELLABLE"));

        assertThat(inventoryRepository.findByProductId(productId).orElseThrow().getAvailableQuantity()).isEqualTo(10);

        // Verify immutable ledger contains INITIAL_STOCK, SALE, ORDER_CANCELLED
        var txs = transactionRepository.searchTransactions(productId, null, PageRequest.of(0, 20)).getContent();
        assertThat(txs).extracting(t -> t.getTransactionType())
                .containsExactlyInAnyOrder(
                        InventoryTransactionType.INITIAL_STOCK,
                        InventoryTransactionType.SALE,
                        InventoryTransactionType.ORDER_CANCELLED
                );
    }

    @Test
    void insufficientStock_rejectedWithoutOrderOrDeduction() throws Exception {
        CreateOrderRequest req = new CreateOrderRequest(
                new ShippingAddressDto("Cust B", "50 Oak Ave", null, "Portland", "OR", "97201", "US"),
                PaymentMethod.SIMULATED_CARD,
                "1111",
                null,
                java.util.List.of(new com.kestrelcommerce.platform.order.dto.DirectOrderItemRequest(productId, 25))
        );

        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + customerBToken)
                        .header("Idempotency-Key", "over-" + UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("INSUFFICIENT_STOCK"));

        assertThat(inventoryRepository.findByProductId(productId).orElseThrow().getAvailableQuantity()).isEqualTo(10);
    }

    @Test
    void shippedOrder_cannotBeCancelled() throws Exception {
        CreateOrderRequest req = new CreateOrderRequest(
                new ShippingAddressDto("Cust A", "100 Harbor Way", null, "Seattle", "WA", "98101", "US"),
                PaymentMethod.SIMULATED_CARD,
                "4242",
                null,
                java.util.List.of(new com.kestrelcommerce.platform.order.dto.DirectOrderItemRequest(productId, 1))
        );
        MvcResult created = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + customerAToken)
                        .header("Idempotency-Key", "ship-" + UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        UUID orderId = UUID.fromString(objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asText());

        mockMvc.perform(patch("/api/v1/admin/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateOrderStatusRequest(OrderStatus.PROCESSING, null))))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/admin/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateOrderStatusRequest(OrderStatus.SHIPPED, null))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/orders/" + orderId + "/cancel")
                        .header("Authorization", "Bearer " + customerAToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ORDER_NOT_CANCELLABLE"));
    }

    @Test
    void productSearchAndFiltering_returnsExpectedResults() throws Exception {
        mockMvc.perform(get("/api/v1/products")
                        .param("q", "walnut")
                        .param("minPrice", "100")
                        .param("inStockOnly", "true")
                        .param("sort", "price_asc")
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].sku").value("KST-DSK-001"));
    }
}
