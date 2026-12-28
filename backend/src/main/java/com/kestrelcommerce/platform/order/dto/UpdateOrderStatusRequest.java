package com.kestrelcommerce.platform.order.dto;

import com.kestrelcommerce.platform.order.OrderStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateOrderStatusRequest(
        @NotNull(message = "Status is required")
        OrderStatus status,

        @Size(max = 255, message = "Reason must be at most 255 characters")
        String reason
) {
}
