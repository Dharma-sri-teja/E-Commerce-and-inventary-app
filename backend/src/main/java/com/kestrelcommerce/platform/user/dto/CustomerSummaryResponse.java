package com.kestrelcommerce.platform.user.dto;

import com.kestrelcommerce.platform.user.UserRole;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CustomerSummaryResponse(
        UUID id,
        String email,
        String fullName,
        UserRole role,
        boolean active,
        long orderCount,
        BigDecimal totalSpent,
        Instant createdAt
) {
}
