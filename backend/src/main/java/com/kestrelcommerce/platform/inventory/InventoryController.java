package com.kestrelcommerce.platform.inventory;

import com.kestrelcommerce.platform.common.PageResponse;
import com.kestrelcommerce.platform.common.SecurityUtils;
import com.kestrelcommerce.platform.inventory.dto.InventoryResponse;
import com.kestrelcommerce.platform.inventory.dto.InventorySettingsRequest;
import com.kestrelcommerce.platform.inventory.dto.InventoryTransactionResponse;
import com.kestrelcommerce.platform.inventory.dto.StockAdjustmentRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/inventory")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Inventory", description = "Stock management and immutable transaction ledger")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    @Operation(summary = "List inventory across products with stock alert filters")
    public ResponseEntity<PageResponse<InventoryResponse>> listInventory(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "false") boolean lowStockOnly,
            @RequestParam(defaultValue = "false") boolean outOfStockOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(inventoryService.listInventory(q, lowStockOnly, outOfStockOnly, page, size));
    }

    @GetMapping("/transactions")
    @Operation(summary = "List inventory transaction history across products")
    public ResponseEntity<PageResponse<InventoryTransactionResponse>> listAllTransactions(
            @RequestParam(required = false) UUID productId,
            @RequestParam(required = false) InventoryTransactionType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        return ResponseEntity.ok(inventoryService.listTransactions(productId, type, page, size));
    }

    @GetMapping("/{productId}")
    @Operation(summary = "Get inventory details for a single product")
    public ResponseEntity<InventoryResponse> getByProduct(@PathVariable UUID productId) {
        return ResponseEntity.ok(inventoryService.getByProductId(productId));
    }

    @PostMapping("/{productId}/adjust")
    @Operation(summary = "Adjust stock safely with row-level locking and ledger recording")
    public ResponseEntity<InventoryResponse> adjustStock(
            @PathVariable UUID productId,
            @Valid @RequestBody StockAdjustmentRequest request
    ) {
        return ResponseEntity.ok(inventoryService.adjustStock(productId, request, SecurityUtils.getCurrentUserId()));
    }

    @PatchMapping("/{productId}/settings")
    @Operation(summary = "Update reorder threshold and warehouse location")
    public ResponseEntity<InventoryResponse> updateSettings(
            @PathVariable UUID productId,
            @Valid @RequestBody InventorySettingsRequest request
    ) {
        return ResponseEntity.ok(inventoryService.updateSettings(productId, request));
    }

    @GetMapping("/{productId}/transactions")
    @Operation(summary = "Get transaction history for a specific product")
    public ResponseEntity<PageResponse<InventoryTransactionResponse>> getProductTransactions(
            @PathVariable UUID productId,
            @RequestParam(required = false) InventoryTransactionType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        return ResponseEntity.ok(inventoryService.listTransactions(productId, type, page, size));
    }
}
