package com.kestrelcommerce.platform.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ShippingAddressDto(
        @NotBlank(message = "Recipient name is required")
        @Size(max = 120, message = "Recipient name must be at most 120 characters")
        String recipient,

        @NotBlank(message = "Address line 1 is required")
        @Size(max = 200, message = "Address line 1 must be at most 200 characters")
        String line1,

        @Size(max = 200, message = "Address line 2 must be at most 200 characters")
        String line2,

        @NotBlank(message = "City is required")
        @Size(max = 100, message = "City must be at most 100 characters")
        String city,

        @Size(max = 100, message = "State/region must be at most 100 characters")
        String state,

        @NotBlank(message = "Postal code is required")
        @Size(max = 24, message = "Postal code must be at most 24 characters")
        String postalCode,

        @NotBlank(message = "Country code is required")
        @Pattern(regexp = "^[A-Za-z]{2}$", message = "Country must be a 2-letter ISO code")
        String country
) {
}
