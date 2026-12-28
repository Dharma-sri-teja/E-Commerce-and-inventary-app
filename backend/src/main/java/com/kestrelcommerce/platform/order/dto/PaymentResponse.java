package com.kestrelcommerce.platform.order.dto;

import com.kestrelcommerce.platform.order.Payment;
import com.kestrelcommerce.platform.order.PaymentMethod;
import com.kestrelcommerce.platform.order.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
        UUID id,
        String paymentReference,
        PaymentMethod method,
        PaymentStatus status,
        BigDecimal amount,
        String currency,
        String cardLast4,
        Instant processedAt,
        Instant refundedAt
) {
    public static PaymentResponse from(Payment payment) {
        if (payment == null) {
            return null;
        }
        return new PaymentResponse(
                payment.getId(),
                payment.getPaymentReference(),
                payment.getMethod(),
                payment.getStatus(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getCardLast4(),
                payment.getProcessedAt(),
                payment.getRefundedAt()
        );
    }
}
