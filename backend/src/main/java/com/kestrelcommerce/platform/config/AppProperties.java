package com.kestrelcommerce.platform.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        Jwt jwt,
        Cors cors,
        Commerce commerce,
        Seed seed
) {
    public record Jwt(String secret, String issuer, long expirationSeconds) {
    }

    public record Cors(List<String> allowedOrigins) {
    }

    public record Commerce(
            String currency,
            BigDecimal taxRate,
            BigDecimal flatShippingFee,
            BigDecimal freeShippingThreshold
    ) {
    }

    public record Seed(
            boolean demoUsers,
            String adminEmail,
            String adminPassword,
            String customerEmail,
            String customerPassword
    ) {
    }
}
