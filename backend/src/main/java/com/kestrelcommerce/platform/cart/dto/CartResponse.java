package com.kestrelcommerce.platform.cart.dto;

import java.math.BigDecimal;
import java.util.List;

public record CartResponse(
        List<CartItemResponse> items,
        int totalItems,
        BigDecimal estimatedSubtotal,
        BigDecimal estimatedTax,
        BigDecimal estimatedShipping,
        BigDecimal estimatedTotal,
        BigDecimal freeShippingThreshold,
        String currency,
        boolean hasStockIssues
) {
}
