package com.kestrelcommerce.platform.order;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Simulated payment adapter that records deterministic payment authorizations/captures
 * without integrating an external card processor.
 */
@Component
public class SimulatedPaymentProcessor implements PaymentProcessor {

    @Override
    public PaymentResult process(Order order, PaymentMethod method, BigDecimal amount, String cardLast4) {
        String reference = "PAY-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        PaymentStatus status = method == PaymentMethod.BANK_TRANSFER
                ? PaymentStatus.AUTHORIZED
                : PaymentStatus.CAPTURED;
        return new PaymentResult(reference, status, Instant.now());
    }
}
