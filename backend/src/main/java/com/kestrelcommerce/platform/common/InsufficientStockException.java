package com.kestrelcommerce.platform.common;

import java.util.UUID;

public class InsufficientStockException extends ConflictException {
    private final UUID productId;
    private final int requested;
    private final int available;

    public InsufficientStockException(UUID productId, String productName, int requested, int available) {
        super(
                "INSUFFICIENT_STOCK",
                "Insufficient stock for '" + productName + "': requested " + requested + ", available " + available
        );
        this.productId = productId;
        this.requested = requested;
        this.available = available;
    }

    public UUID getProductId() {
        return productId;
    }

    public int getRequested() {
        return requested;
    }

    public int getAvailable() {
        return available;
    }
}
