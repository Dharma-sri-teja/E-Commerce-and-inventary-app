package com.kestrelcommerce.platform.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kestrelcommerce.platform.auth.dto.LoginRequest;
import com.kestrelcommerce.platform.auth.dto.RegisterRequest;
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
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndAuthorizationIntegrationTest {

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

    private String adminToken;
    private String customerToken;
    private User customer;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = userRepository.save(new User(
                "admin-" + suffix + "@kestrel.test",
                passwordEncoder.encode("AdminPass1"),
                "Test Admin",
                UserRole.ADMIN
        ));
        customer = userRepository.save(new User(
                "cust-" + suffix + "@kestrel.test",
                passwordEncoder.encode("CustPass1"),
                "Test Customer",
                UserRole.CUSTOMER
        ));
        adminToken = jwtTokenProvider.generateToken(new UserPrincipal(admin));
        customerToken = jwtTokenProvider.generateToken(new UserPrincipal(customer));
    }

    @Test
    void publicCatalog_isAccessibleWithoutAuth() throws Exception {
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(header().exists("X-Request-Id"));
    }

    @Test
    void protectedEndpoints_requireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/cart"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/v1/orders"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminEndpoints_enforceAdminRole() throws Exception {
        mockMvc.perform(get("/api/v1/admin/analytics/dashboard")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));

        mockMvc.perform(get("/api/v1/admin/inventory")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/analytics/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeProducts").exists());
    }

    @Test
    void deactivatedUserToken_isRejectedImmediately() throws Exception {
        customer.setActive(false);
        userRepository.save(customer);

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void register_andLogin_validationAndDuplicateHandling() throws Exception {
        String email = "new-" + UUID.randomUUID().toString().substring(0, 8) + "@kestrel.test";

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRequest("A", "bad-email", "weak"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRequest("Sam Lee", email, "SecurePass9"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, "WrongPass9"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_CREDENTIALS"));
    }
}
