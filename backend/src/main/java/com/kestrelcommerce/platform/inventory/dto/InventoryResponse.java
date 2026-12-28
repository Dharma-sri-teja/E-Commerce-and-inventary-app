package com.kestrelcommerce.platform.inventory.dto;

import com.kestrelcommerce.platform.inventory.Inventory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record InventoryResponse(
        UUID id,
        UUID productId,
        String sku,
        String productName,
        String categoryName,
        BigDecimal unitPrice,
        String productStatus,
        int availableQuantity,
        int reservedQuantity,
        int reorderThreshold,
        String warehouseLocation,
        boolean lowStock,
        boolean outOfStock,
        Instant updatedAt
) {
    public static InventoryResponse from(Inventory inv) {
        var product = inv.getProduct();
        return new InventoryResponse(
                inv.getId(),
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getCategory().getName(),
                product.getPrice(),
                product.getStatus().name(),
                inv.getAvailableQuantity(),
                inv.getReservedQuantity(),
                inv.getReorderThreshold(),
                inv.getWarehouseLocation(),
                inv.isLowStock(),
                inv.isOutOfStock(),
                inv.getUpdatedAt()
        );
    }
}
