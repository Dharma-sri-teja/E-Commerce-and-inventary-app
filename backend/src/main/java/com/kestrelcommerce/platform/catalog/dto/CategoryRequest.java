package com.kestrelcommerce.platform.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "Category name is required")
        @Size(min = 2, max = 100, message = "Category name must be between 2 and 100 characters")
        String name,

        @Size(max = 120, message = "Slug must be at most 120 characters")
        String slug,

        @Size(max = 1000, message = "Description must be at most 1000 characters")
        String description,

        Boolean active
) {
}
