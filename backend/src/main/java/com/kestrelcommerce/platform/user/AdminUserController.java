package com.kestrelcommerce.platform.user;

import com.kestrelcommerce.platform.common.PageResponse;
import com.kestrelcommerce.platform.common.SecurityUtils;
import com.kestrelcommerce.platform.user.dto.CustomerSummaryResponse;
import com.kestrelcommerce.platform.user.dto.UpdateUserRoleRequest;
import com.kestrelcommerce.platform.user.dto.UpdateUserStatusRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Customers", description = "Customer and account management endpoints")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    @Operation(summary = "Search and paginate users with order counts and total spend")
    public ResponseEntity<PageResponse<CustomerSummaryResponse>> listUsers(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) UserRole role,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(adminUserService.listUsers(q, role, active, page, size));
    }

    @PatchMapping("/{userId}/status")
    @Operation(summary = "Activate or deactivate a user account")
    public ResponseEntity<CustomerSummaryResponse> updateStatus(
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateUserStatusRequest request
    ) {
        return ResponseEntity.ok(adminUserService.updateStatus(
                userId, request.active(), SecurityUtils.getCurrentUserId()
        ));
    }

    @PatchMapping("/{userId}/role")
    @Operation(summary = "Update a user's authorization role")
    public ResponseEntity<CustomerSummaryResponse> updateRole(
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateUserRoleRequest request
    ) {
        return ResponseEntity.ok(adminUserService.updateRole(
                userId, request.role(), SecurityUtils.getCurrentUserId()
        ));
    }
}
