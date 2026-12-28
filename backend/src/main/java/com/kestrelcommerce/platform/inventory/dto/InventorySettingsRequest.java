package com.kestrelcommerce.platform.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record InventorySettingsRequest(
        @Min(value = 0, message = "Reorder threshold cannot be negative")
        int reorderThreshold,

        @Size(max = 64, message = "Warehouse location must be at most 64 characters")
        String warehouseLocation
) {
}
