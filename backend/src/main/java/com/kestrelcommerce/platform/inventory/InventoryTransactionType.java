package com.kestrelcommerce.platform.inventory;

public enum InventoryTransactionType {
    INITIAL_STOCK(true),
    RESTOCK(true),
    SALE(false),
    ORDER_CANCELLED(true),
    ADJUSTMENT_IN(true),
    ADJUSTMENT_OUT(false),
    DAMAGE(false);

    private final boolean inbound;

    InventoryTransactionType(boolean inbound) {
        this.inbound = inbound;
    }

    public boolean isInbound() {
        return inbound;
    }
}
