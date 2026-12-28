package com.kestrelcommerce.platform.order.dto;

import com.kestrelcommerce.platform.order.Order;
import com.kestrelcommerce.platform.order.OrderItem;
import com.kestrelcommerce.platform.order.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        String orderNumber,
        UUID customerId,
        String customerName,
        String customerEmail,
        OrderStatus status,
        BigDecimal subtotalAmount,
        BigDecimal taxAmount,
        BigDecimal shippingAmount,
        BigDecimal totalAmount,
        String currency,
        ShippingAddressDto shippingAddress,
        String notes,
        String cancelledReason,
        Instant cancelledAt,
        List<OrderItemResponse> items,
        PaymentResponse payment,
        boolean cancellable,
        Instant createdAt,
        Instant updatedAt
) {
    public static OrderResponse from(Order order, List<OrderItem> orderItems) {
        return new OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getUser().getId(),
                order.getUser().getFullName(),
                order.getUser().getEmail(),
                order.getStatus(),
                order.getSubtotalAmount(),
                order.getTaxAmount(),
                order.getShippingAmount(),
                order.getTotalAmount(),
                order.getCurrency(),
                new ShippingAddressDto(
                        order.getShippingRecipient(),
                        order.getShippingLine1(),
                        order.getShippingLine2(),
                        order.getShippingCity(),
                        order.getShippingState(),
                        order.getShippingPostalCode(),
                        order.getShippingCountry()
                ),
                order.getNotes(),
                order.getCancelledReason(),
                order.getCancelledAt(),
                orderItems.stream().map(OrderItemResponse::from).toList(),
                PaymentResponse.from(order.getPayment()),
                order.getStatus().isCancellable(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}
