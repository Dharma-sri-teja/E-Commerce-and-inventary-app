package com.kestrelcommerce.platform.inventory;

import com.kestrelcommerce.platform.catalog.Product;
import com.kestrelcommerce.platform.common.BadRequestException;
import com.kestrelcommerce.platform.common.InsufficientStockException;
import com.kestrelcommerce.platform.common.PageResponse;
import com.kestrelcommerce.platform.common.ResourceNotFoundException;
import com.kestrelcommerce.platform.inventory.dto.InventoryResponse;
import com.kestrelcommerce.platform.inventory.dto.InventorySettingsRequest;
import com.kestrelcommerce.platform.inventory.dto.InventoryTransactionResponse;
import com.kestrelcommerce.platform.inventory.dto.StockAdjustmentRequest;
import com.kestrelcommerce.platform.user.User;
import com.kestrelcommerce.platform.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);
    private static final Set<InventoryTransactionType> MANUAL_ALLOWED_TYPES = EnumSet.of(
            InventoryTransactionType.RESTOCK,
            InventoryTransactionType.ADJUSTMENT_IN,
            InventoryTransactionType.ADJUSTMENT_OUT,
            InventoryTransactionType.DAMAGE
    );

    private final InventoryRepository inventoryRepository;
    private final InventoryTransactionRepository transactionRepository;
    private final UserRepository userRepository;

    public InventoryService(
            InventoryRepository inventoryRepository,
            InventoryTransactionRepository transactionRepository,
            UserRepository userRepository
    ) {
        this.inventoryRepository = inventoryRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Inventory initializeInventory(
            Product product,
            int initialQuantity,
            int reorderThreshold,
            String warehouseLocation,
            UUID actorUserId
    ) {
        Inventory inventory = new Inventory(product, initialQuantity, reorderThreshold, warehouseLocation);
        Inventory saved = inventoryRepository.save(inventory);
        if (initialQuantity > 0) {
            User actor = actorUserId != null ? userRepository.getReferenceById(actorUserId) : null;
            transactionRepository.save(new InventoryTransaction(
                    saved,
                    product,
                    InventoryTransactionType.INITIAL_STOCK,
                    initialQuantity,
                    0,
                    initialQuantity,
                    "SYSTEM",
                    product.getId(),
                    "Initial stock on product creation",
                    actor
            ));
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public PageResponse<InventoryResponse> listInventory(
            String query,
            boolean lowStockOnly,
            boolean outOfStockOnly,
            int page,
            int size
    ) {
        String normalizedQuery = normalize(query);
        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                Math.min(Math.max(1, size), 100),
                Sort.by(Sort.Order.asc("availableQuantity"), Sort.Order.asc("product.name"))
        );
        var result = inventoryRepository.searchInventory(normalizedQuery, lowStockOnly, outOfStockOnly, pageable);
        return PageResponse.from(result, InventoryResponse::from);
    }

    @Transactional(readOnly = true)
    public InventoryResponse getByProductId(UUID productId) {
        Inventory inventory = inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory record not found for product: " + productId));
        return InventoryResponse.from(inventory);
    }

    @Transactional
    public InventoryResponse adjustStock(UUID productId, StockAdjustmentRequest request, UUID actorUserId) {
        if (!MANUAL_ALLOWED_TYPES.contains(request.type())) {
            throw new BadRequestException(
                    "INVALID_ADJUSTMENT_TYPE",
                    "Manual stock adjustments only support RESTOCK, ADJUSTMENT_IN, ADJUSTMENT_OUT, or DAMAGE."
            );
        }

        Inventory inventory = inventoryRepository.findByProductIdForUpdate(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory record not found for product: " + productId));

        int delta = request.type().isInbound() ? request.quantity() : -request.quantity();
        int before = inventory.getAvailableQuantity();
        int after = before + delta;

        if (after < 0) {
            throw new InsufficientStockException(
                    productId,
                    inventory.getProduct().getName(),
                    request.quantity(),
                    before
            );
        }

        inventory.setAvailableQuantity(after);
        Inventory saved = inventoryRepository.save(inventory);
        User actor = actorUserId != null ? userRepository.getReferenceById(actorUserId) : null;

        transactionRepository.save(new InventoryTransaction(
                saved,
                saved.getProduct(),
                request.type(),
                delta,
                before,
                after,
                "MANUAL",
                null,
                request.reason().trim(),
                actor
        ));

        log.info("inventory_adjusted productId={} type={} delta={} before={} after={} actorId={}",
                productId, request.type(), delta, before, after, actorUserId);

        return InventoryResponse.from(saved);
    }

    @Transactional
    public InventoryResponse updateSettings(UUID productId, InventorySettingsRequest request) {
        Inventory inventory = inventoryRepository.findByProductIdForUpdate(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory record not found for product: " + productId));
        inventory.setReorderThreshold(request.reorderThreshold());
        inventory.setWarehouseLocation(request.warehouseLocation() == null ? null : request.warehouseLocation().trim());
        Inventory saved = inventoryRepository.save(inventory);
        return InventoryResponse.from(saved);
    }

    /**
     * Deducts stock for a locked inventory row during order placement.
     * Caller must acquire pessimistic write locks in deterministic productId order.
     */
    @Transactional
    public void deductForOrder(
            Inventory lockedInventory,
            Product product,
            int quantity,
            UUID orderId,
            String orderNumber,
            UUID actorUserId
    ) {
        int before = lockedInventory.getAvailableQuantity();
        if (before < quantity) {
            throw new InsufficientStockException(product.getId(), product.getName(), quantity, before);
        }
        int after = before - quantity;
        lockedInventory.setAvailableQuantity(after);
        inventoryRepository.save(lockedInventory);

        User actor = actorUserId != null ? userRepository.getReferenceById(actorUserId) : null;
        transactionRepository.save(new InventoryTransaction(
                lockedInventory,
                product,
                InventoryTransactionType.SALE,
                -quantity,
                before,
                after,
                "ORDER",
                orderId,
                "Order placed: " + orderNumber,
                actor
        ));
    }

    /**
     * Restores stock for a locked inventory row when a cancellable order is cancelled.
     * Caller must acquire pessimistic write locks in deterministic productId order.
     */
    @Transactional
    public void restoreForCancelledOrder(
            Inventory lockedInventory,
            Product product,
            int quantity,
            UUID orderId,
            String orderNumber,
            UUID actorUserId,
            String reason
    ) {
        int before = lockedInventory.getAvailableQuantity();
        int after = before + quantity;
        lockedInventory.setAvailableQuantity(after);
        inventoryRepository.save(lockedInventory);

        User actor = actorUserId != null ? userRepository.getReferenceById(actorUserId) : null;
        String ledgerReason = "Order cancelled: " + orderNumber + (reason != null && !reason.isBlank() ? " (" + reason + ")" : "");
        transactionRepository.save(new InventoryTransaction(
                lockedInventory,
                product,
                InventoryTransactionType.ORDER_CANCELLED,
                quantity,
                before,
                after,
                "ORDER",
                orderId,
                ledgerReason.length() > 255 ? ledgerReason.substring(0, 255) : ledgerReason,
                actor
        ));
    }

    @Transactional(readOnly = true)
    public PageResponse<InventoryTransactionResponse> listTransactions(
            UUID productId,
            InventoryTransactionType type,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                Math.min(Math.max(1, size), 100),
                Sort.by(Sort.Order.desc("createdAt"))
        );
        var result = transactionRepository.searchTransactions(productId, type, pageable);
        return PageResponse.from(result, InventoryTransactionResponse::from);
    }

    private String normalize(String query) {
        return (query == null || query.isBlank()) ? null : query.trim();
    }
}
