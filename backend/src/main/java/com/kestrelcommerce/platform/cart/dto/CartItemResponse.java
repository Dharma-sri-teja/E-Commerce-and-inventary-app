package com.kestrelcommerce.platform.cart.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record CartItemResponse(
        UUID id,
        UUID productId,
        String sku,
        String productName,
        String productSlug,
        String categorySlug,
        String imageUrl,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal unitPriceSnapshot,
        boolean priceChanged,
        int availableQuantity,
        boolean stockInsufficient,
        BigDecimal lineTotal
) {
}
