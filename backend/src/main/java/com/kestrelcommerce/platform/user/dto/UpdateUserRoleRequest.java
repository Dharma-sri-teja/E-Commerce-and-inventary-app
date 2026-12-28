package com.kestrelcommerce.platform.user.dto;

import com.kestrelcommerce.platform.user.UserRole;
import jakarta.validation.constraints.NotNull;

public record UpdateUserRoleRequest(
        @NotNull(message = "Role is required")
        UserRole role
) {
}
