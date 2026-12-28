package com.kestrelcommerce.platform.catalog.dto;

import com.kestrelcommerce.platform.catalog.Category;

import java.time.Instant;
import java.util.UUID;

public record CategoryResponse(
        UUID id,
        String name,
        String slug,
        String description,
        boolean active,
        long productCount,
        Instant createdAt
) {
    public static CategoryResponse from(Category category, long productCount) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getSlug(),
                category.getDescription(),
                category.isActive(),
                productCount,
                category.getCreatedAt()
        );
    }
}
