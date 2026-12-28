package com.kestrelcommerce.platform.analytics;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kestrelcommerce.platform.catalog.Category;
import com.kestrelcommerce.platform.catalog.CategoryRepository;
import com.kestrelcommerce.platform.catalog.ProductService;
import com.kestrelcommerce.platform.catalog.ProductStatus;
import com.kestrelcommerce.platform.catalog.dto.ProductCreateRequest;
import com.kestrelcommerce.platform.order.OrderPlacementFacade;
import com.kestrelcommerce.platform.order.OrderService;
import com.kestrelcommerce.platform.order.PaymentMethod;
import com.kestrelcommerce.platform.order.dto.CreateOrderRequest;
import com.kestrelcommerce.platform.order.dto.DirectOrderItemRequest;
import com.kestrelcommerce.platform.order.dto.ShippingAddressDto;
import com.kestrelcommerce.platform.security.JwtTokenProvider;
import com.kestrelcommerce.platform.security.UserPrincipal;
import com.kestrelcommerce.platform.user.User;
import com.kestrelcommerce.platform.user.UserRepository;
import com.kestrelcommerce.platform.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminAnalyticsIntegrationTest {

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
    private ProductService productService;
    @Autowired
    private OrderPlacementFacade orderPlacementFacade;
    @Autowired
    private OrderService orderService;

    @Test
    void dashboardAnalytics_reflectsActiveAndCancelledOrders() throws Exception {
        String tag = UUID.randomUUID().toString().substring(0, 8);
        String sku = "ANA-" + tag.toUpperCase();
        User admin = userRepository.save(new User(
                "ana-admin-" + tag + "@kestrel.test", passwordEncoder.encode("AdminPass1"), "Admin", UserRole.ADMIN
        ));
        User customer = userRepository.save(new User(
                "ana-cust-" + tag + "@kestrel.test", passwordEncoder.encode("CustPass1"), "Buyer", UserRole.CUSTOMER
        ));
        String adminToken = jwtTokenProvider.generateToken(new UserPrincipal(admin));

        MvcResult baselineResult = mockMvc.perform(get("/api/v1/admin/analytics/dashboard")
                        .param("days", "7")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode baseline = objectMapper.readTree(baselineResult.getResponse().getContentAsString());
        BigDecimal baselineRevenue = baseline.get("totalRevenue").decimalValue();
        long baselineActive = baseline.get("totalActiveOrders").asLong();
        long baselineCancelled = baseline.get("totalCancelledOrders").asLong();

        Category cat = categoryRepository.findAll().get(0);
        UUID productId = productService.createProduct(
                new ProductCreateRequest(
                        sku,
                        "Analytics Item " + tag,
                        null,
                        "Analytics test SKU",
                        new BigDecimal("50.00"),
                        cat.getId(),
                        null,
                        ProductStatus.ACTIVE,
                        4,
                        5,
                        "F1-01"
                ),
                admin.getId()
        ).id();

        var address = new ShippingAddressDto("Buyer", "1 Main St", null, "Boston", "MA", "02108", "US");
        // Active order: subtotal 100.00 + tax 8.00 + shipping 12.00 = 120.00
        orderPlacementFacade.placeOrder(
                customer.getId(),
                "ana-ok-" + tag,
                new CreateOrderRequest(address, PaymentMethod.SIMULATED_CARD, "4242", null,
                        List.of(new DirectOrderItemRequest(productId, 2)))
        );
        // Cancelled order: excluded from gross revenue, counted in totalCancelledOrders, stock restored
        UUID cancelledId = orderPlacementFacade.placeOrder(
                customer.getId(),
                "ana-cn-" + tag,
                new CreateOrderRequest(address, PaymentMethod.SIMULATED_CARD, "4242", null,
                        List.of(new DirectOrderItemRequest(productId, 1)))
        ).order().id();
        orderService.cancelOrder(cancelledId, customer.getId(), false, "Testing analytics");

        MvcResult afterResult = mockMvc.perform(get("/api/v1/admin/analytics/dashboard")
                        .param("days", "7")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.revenueTrend.length()").value(7))
                .andExpect(jsonPath("$.ordersByStatus.length()").value(6))
                .andReturn();

        JsonNode after = objectMapper.readTree(afterResult.getResponse().getContentAsString());
        assertThat(after.get("totalRevenue").decimalValue())
                .isEqualByComparingTo(baselineRevenue.add(new BigDecimal("120.00")));
        assertThat(after.get("totalActiveOrders").asLong()).isEqualTo(baselineActive + 1);
        assertThat(after.get("totalCancelledOrders").asLong()).isEqualTo(baselineCancelled + 1);

        boolean foundLowStock = false;
        for (JsonNode item : after.get("lowStockAlerts")) {
            if (sku.equals(item.get("sku").asText())) {
                assertThat(item.get("availableQuantity").asInt()).isEqualTo(2);
                foundLowStock = true;
            }
        }
        assertThat(foundLowStock).isTrue();
    }
}
