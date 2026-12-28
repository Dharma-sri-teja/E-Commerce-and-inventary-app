package com.kestrelcommerce.platform.catalog;

import com.kestrelcommerce.platform.catalog.dto.ProductCreateRequest;
import com.kestrelcommerce.platform.catalog.dto.ProductResponse;
import com.kestrelcommerce.platform.common.ConflictException;
import com.kestrelcommerce.platform.config.AppProperties;
import com.kestrelcommerce.platform.inventory.Inventory;
import com.kestrelcommerce.platform.inventory.InventoryRepository;
import com.kestrelcommerce.platform.inventory.InventoryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private InventoryRepository inventoryRepository;
    @Mock
    private InventoryService inventoryService;
    @Mock
    private AppProperties appProperties;

    @InjectMocks
    private ProductService productService;

    @Test
    void createProduct_initializesInventoryAndNormalizesSku() {
        UUID categoryId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        Category category = new Category("Audio", "audio", "Sound gear");
        ReflectionTestUtils.setField(category, "id", categoryId);

        when(productRepository.existsBySkuIgnoreCase("KST-NEW-01")).thenReturn(false);
        when(productRepository.existsBySlug("studio-monitor")).thenReturn(false);
        when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
        when(appProperties.commerce()).thenReturn(new AppProperties.Commerce(
                "USD", new BigDecimal("0.08"), new BigDecimal("12.00"), new BigDecimal("150.00")
        ));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            ReflectionTestUtils.setField(p, "id", UUID.randomUUID());
            return p;
        });
        when(inventoryService.initializeInventory(any(Product.class), eq(30), eq(8), eq("C2-04"), eq(adminId)))
                .thenAnswer(inv -> new Inventory(inv.getArgument(0), 30, 8, "C2-04"));

        ProductResponse response = productService.createProduct(
                new ProductCreateRequest(
                        "kst-new-01",
                        "Studio Monitor",
                        null,
                        "Reference speaker pair",
                        new BigDecimal("199.50"),
                        categoryId,
                        null,
                        ProductStatus.ACTIVE,
                        30,
                        8,
                        "C2-04"
                ),
                adminId
        );

        assertThat(response.sku()).isEqualTo("KST-NEW-01");
        assertThat(response.slug()).isEqualTo("studio-monitor");
        assertThat(response.availableQuantity()).isEqualTo(30);
        assertThat(response.inStock()).isTrue();
    }

    @Test
    void createProduct_duplicateSku_throwsConflict() {
        when(productRepository.existsBySkuIgnoreCase("DUP-SKU")).thenReturn(true);

        assertThatThrownBy(() -> productService.createProduct(
                new ProductCreateRequest(
                        "dup-sku", "Item", null, "Desc",
                        BigDecimal.TEN, UUID.randomUUID(), null,
                        ProductStatus.ACTIVE, 5, 2, null
                ),
                UUID.randomUUID()
        )).isInstanceOf(ConflictException.class);

        verify(productRepository, never()).save(any());
        verify(inventoryService, never()).initializeInventory(any(), anyInt(), anyInt(), any(), any());
    }
}
