package com.kestrelcommerce.platform.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public interface PaymentProcessor {

    PaymentResult process(Order order, PaymentMethod method, BigDecimal amount, String cardLast4);

    record PaymentResult(String reference, PaymentStatus status, Instant processedAt) {
    }
}
