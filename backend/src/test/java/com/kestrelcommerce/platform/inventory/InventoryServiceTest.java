package com.kestrelcommerce.platform.inventory;

import com.kestrelcommerce.platform.catalog.Category;
import com.kestrelcommerce.platform.catalog.Product;
import com.kestrelcommerce.platform.catalog.ProductStatus;
import com.kestrelcommerce.platform.common.BadRequestException;
import com.kestrelcommerce.platform.common.InsufficientStockException;
import com.kestrelcommerce.platform.inventory.dto.InventoryResponse;
import com.kestrelcommerce.platform.inventory.dto.StockAdjustmentRequest;
import com.kestrelcommerce.platform.user.User;
import com.kestrelcommerce.platform.user.UserRepository;
import com.kestrelcommerce.platform.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private InventoryRepository inventoryRepository;
    @Mock
    private InventoryTransactionRepository transactionRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private InventoryService inventoryService;

    private UUID productId;
    private UUID adminId;
    private Inventory inventory;
    private User admin;

    @BeforeEach
    void setUp() {
        productId = UUID.randomUUID();
        adminId = UUID.randomUUID();
        Category category = new Category("Desk", "desk", "Desc");
        Product product = new Product(
                "SKU-TEST-1", "Test Stand", "test-stand", "Description",
                new BigDecimal("49.99"), "USD", category, null, ProductStatus.ACTIVE
        );
        ReflectionTestUtils.setField(product, "id", productId);
        inventory = new Inventory(product, 10, 5, "A1-01");
        ReflectionTestUtils.setField(inventory, "id", UUID.randomUUID());
        admin = new User("admin@test.local", "hash", "Admin", UserRole.ADMIN);
        ReflectionTestUtils.setField(admin, "id", adminId);
    }

    @Test
    void adjustStock_restock_incrementsQuantityAndWritesLedger() {
        when(inventoryRepository.findByProductIdForUpdate(productId)).thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.getReferenceById(adminId)).thenReturn(admin);

        InventoryResponse response = inventoryService.adjustStock(
                productId,
                new StockAdjustmentRequest(InventoryTransactionType.RESTOCK, 15, "Supplier batch #42"),
                adminId
        );

        assertThat(response.availableQuantity()).isEqualTo(25);
        ArgumentCaptor<InventoryTransaction> txCaptor = ArgumentCaptor.forClass(InventoryTransaction.class);
        verify(transactionRepository).save(txCaptor.capture());
        InventoryTransaction tx = txCaptor.getValue();
        assertThat(tx.getTransactionType()).isEqualTo(InventoryTransactionType.RESTOCK);
        assertThat(tx.getQuantityBefore()).isEqualTo(10);
        assertThat(tx.getQuantityDelta()).isEqualTo(15);
        assertThat(tx.getQuantityAfter()).isEqualTo(25);
        assertThat(tx.getReferenceType()).isEqualTo("MANUAL");
    }

    @Test
    void adjustStock_damageExceedingStock_throwsInsufficientStock() {
        when(inventoryRepository.findByProductIdForUpdate(productId)).thenReturn(Optional.of(inventory));

        assertThatThrownBy(() -> inventoryService.adjustStock(
                productId,
                new StockAdjustmentRequest(InventoryTransactionType.DAMAGE, 12, "Water damage"),
                adminId
        )).isInstanceOf(InsufficientStockException.class);

        verify(inventoryRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void adjustStock_disallowedSystemType_throwsBadRequest() {
        assertThatThrownBy(() -> inventoryService.adjustStock(
                productId,
                new StockAdjustmentRequest(InventoryTransactionType.SALE, 2, "Manual sale"),
                adminId
        )).isInstanceOf(BadRequestException.class);
    }
}
