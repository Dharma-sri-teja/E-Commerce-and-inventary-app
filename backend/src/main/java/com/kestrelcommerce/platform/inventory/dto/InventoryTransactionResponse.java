package com.kestrelcommerce.platform.inventory.dto;

import com.kestrelcommerce.platform.inventory.InventoryTransaction;
import com.kestrelcommerce.platform.inventory.InventoryTransactionType;

import java.time.Instant;
import java.util.UUID;

public record InventoryTransactionResponse(
        UUID id,
        UUID inventoryId,
        UUID productId,
        String productSku,
        String productName,
        InventoryTransactionType transactionType,
        int quantityDelta,
        int quantityBefore,
        int quantityAfter,
        String referenceType,
        UUID referenceId,
        String reason,
        String performedByEmail,
        Instant createdAt
) {
    public static InventoryTransactionResponse from(InventoryTransaction tx) {
        return new InventoryTransactionResponse(
                tx.getId(),
                tx.getInventory().getId(),
                tx.getProduct().getId(),
                tx.getProduct().getSku(),
                tx.getProduct().getName(),
                tx.getTransactionType(),
                tx.getQuantityDelta(),
                tx.getQuantityBefore(),
                tx.getQuantityAfter(),
                tx.getReferenceType(),
                tx.getReferenceId(),
                tx.getReason(),
                tx.getPerformedBy() != null ? tx.getPerformedBy().getEmail() : "system",
                tx.getCreatedAt()
        );
    }
}
