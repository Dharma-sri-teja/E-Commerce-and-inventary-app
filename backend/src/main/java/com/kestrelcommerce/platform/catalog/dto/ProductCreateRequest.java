package com.kestrelcommerce.platform.catalog.dto;

import com.kestrelcommerce.platform.catalog.ProductStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductCreateRequest(
        @NotBlank(message = "SKU is required")
        @Size(min = 2, max = 64, message = "SKU must be between 2 and 64 characters")
        @Pattern(regexp = "^[A-Za-z0-9\\-_]+$", message = "SKU may contain only letters, numbers, hyphens, and underscores")
        String sku,

        @NotBlank(message = "Product name is required")
        @Size(min = 2, max = 180, message = "Product name must be between 2 and 180 characters")
        String name,

        @Size(max = 200, message = "Slug must be at most 200 characters")
        String slug,

        @NotBlank(message = "Description is required")
        @Size(max = 4000, message = "Description must be at most 4000 characters")
        String description,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.00", message = "Price cannot be negative")
        @Digits(integer = 10, fraction = 2, message = "Price must have at most 2 decimal places")
        BigDecimal price,

        @NotNull(message = "Category ID is required")
        UUID categoryId,

        @Size(max = 512, message = "Image URL must be at most 512 characters")
        String imageUrl,

        ProductStatus status,

        @Min(value = 0, message = "Initial stock cannot be negative")
        int initialStock,

        @Min(value = 0, message = "Reorder threshold cannot be negative")
        Integer reorderThreshold,

        @Size(max = 64, message = "Warehouse location must be at most 64 characters")
        String warehouseLocation
) {
}
