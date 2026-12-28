package com.kestrelcommerce.platform.inventory.dto;

import com.kestrelcommerce.platform.inventory.InventoryTransactionType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StockAdjustmentRequest(
        @NotNull(message = "Adjustment type is required")
        InventoryTransactionType type,

        @Min(value = 1, message = "Quantity must be at least 1")
        int quantity,

        @NotBlank(message = "Reason is required for auditability")
        @Size(max = 255, message = "Reason must be at most 255 characters")
        String reason
) {
}
