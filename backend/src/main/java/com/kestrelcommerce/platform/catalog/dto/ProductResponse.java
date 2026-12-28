package com.kestrelcommerce.platform.catalog.dto;

import com.kestrelcommerce.platform.catalog.Product;
import com.kestrelcommerce.platform.catalog.ProductStatus;
import com.kestrelcommerce.platform.inventory.Inventory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductResponse(
        UUID id,
        String sku,
        String name,
        String slug,
        String description,
        BigDecimal price,
        String currency,
        UUID categoryId,
        String categoryName,
        String categorySlug,
        String imageUrl,
        ProductStatus status,
        int availableQuantity,
        int reorderThreshold,
        boolean inStock,
        boolean lowStock,
        Instant createdAt,
        Instant updatedAt
) {
    public static ProductResponse from(Product product, Inventory inventory) {
        int available = inventory != null ? inventory.getAvailableQuantity() : 0;
        int threshold = inventory != null ? inventory.getReorderThreshold() : 0;
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getSlug(),
                product.getDescription(),
                product.getPrice(),
                product.getCurrency(),
                product.getCategory().getId(),
                product.getCategory().getName(),
                product.getCategory().getSlug(),
                product.getImageUrl(),
                product.getStatus(),
                available,
                threshold,
                available > 0,
                available > 0 && available <= threshold,
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}
