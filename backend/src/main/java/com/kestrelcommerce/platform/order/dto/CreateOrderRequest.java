package com.kestrelcommerce.platform.order.dto;

import com.kestrelcommerce.platform.order.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateOrderRequest(
        @NotNull(message = "Shipping address is required")
        @Valid
        ShippingAddressDto shippingAddress,

        @NotNull(message = "Payment method is required")
        PaymentMethod paymentMethod,

        @Pattern(regexp = "^$|^[0-9]{4}$", message = "cardLast4 must be exactly 4 digits")
        String cardLast4,

        @Size(max = 500, message = "Notes must be at most 500 characters")
        String notes,

        /**
         * Optional explicit line items. When omitted or empty, checkout uses the customer's cart.
         */
        @Valid
        List<DirectOrderItemRequest> items
) {
}
