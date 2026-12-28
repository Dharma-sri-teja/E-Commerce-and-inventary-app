package com.kestrelcommerce.platform.catalog;

import com.kestrelcommerce.platform.catalog.dto.ProductCreateRequest;
import com.kestrelcommerce.platform.catalog.dto.ProductResponse;
import com.kestrelcommerce.platform.catalog.dto.ProductUpdateRequest;
import com.kestrelcommerce.platform.common.ConflictException;
import com.kestrelcommerce.platform.common.PageResponse;
import com.kestrelcommerce.platform.common.ResourceNotFoundException;
import com.kestrelcommerce.platform.config.AppProperties;
import com.kestrelcommerce.platform.inventory.Inventory;
import com.kestrelcommerce.platform.inventory.InventoryRepository;
import com.kestrelcommerce.platform.inventory.InventoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final InventoryRepository inventoryRepository;
    private final InventoryService inventoryService;
    private final AppProperties appProperties;

    public ProductService(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            InventoryRepository inventoryRepository,
            InventoryService inventoryService,
            AppProperties appProperties
    ) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.inventoryRepository = inventoryRepository;
        this.inventoryService = inventoryService;
        this.appProperties = appProperties;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> searchProducts(
            String query,
            UUID categoryId,
            String categorySlug,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Boolean inStockOnly,
            ProductStatus statusFilter,
            boolean includeNonActive,
            String sortKey,
            int page,
            int size
    ) {
        ProductStatus effectiveStatus = includeNonActive ? statusFilter : ProductStatus.ACTIVE;
        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                Math.min(Math.max(1, size), 100),
                resolveSort(sortKey)
        );

        Page<Product> productPage = productRepository.findAll(
                ProductSpecifications.filter(query, categoryId, categorySlug, minPrice, maxPrice, inStockOnly, effectiveStatus),
                pageable
        );

        List<UUID> productIds = productPage.getContent().stream().map(Product::getId).toList();
        Map<UUID, Inventory> inventoryMap = productIds.isEmpty()
                ? Map.of()
                : inventoryRepository.findByProductIdIn(productIds).stream()
                .collect(Collectors.toMap(inv -> inv.getProduct().getId(), Function.identity()));

        return PageResponse.from(productPage, p -> ProductResponse.from(p, inventoryMap.get(p.getId())));
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(UUID id, boolean allowNonActive) {
        Product product = productRepository.findByIdWithCategory(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
        if (!allowNonActive && product.getStatus() != ProductStatus.ACTIVE) {
            throw new ResourceNotFoundException("Product not found: " + id);
        }
        Inventory inventory = inventoryRepository.findByProductId(product.getId()).orElse(null);
        return ProductResponse.from(product, inventory);
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductBySlug(String slug, boolean allowNonActive) {
        Product product = productRepository.findBySlugWithCategory(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found for slug: " + slug));
        if (!allowNonActive && product.getStatus() != ProductStatus.ACTIVE) {
            throw new ResourceNotFoundException("Product not found for slug: " + slug);
        }
        Inventory inventory = inventoryRepository.findByProductId(product.getId()).orElse(null);
        return ProductResponse.from(product, inventory);
    }

    @Transactional
    public ProductResponse createProduct(ProductCreateRequest request, UUID actorUserId) {
        String sku = request.sku().trim().toUpperCase(Locale.ROOT);
        String name = request.name().trim();
        String slug = SlugUtils.toSlug(request.slug(), name);

        if (productRepository.existsBySkuIgnoreCase(sku)) {
            throw new ConflictException("SKU_ALREADY_EXISTS", "A product with SKU '" + sku + "' already exists.");
        }
        if (productRepository.existsBySlug(slug)) {
            throw new ConflictException("SLUG_ALREADY_EXISTS", "A product with slug '" + slug + "' already exists.");
        }

        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + request.categoryId()));

        Product product = new Product(
                sku,
                name,
                slug,
                request.description().trim(),
                request.price().setScale(2, RoundingMode.HALF_UP),
                appProperties.commerce().currency(),
                category,
                trimOrNull(request.imageUrl()),
                request.status() != null ? request.status() : ProductStatus.ACTIVE
        );

        Product saved = productRepository.save(product);
        Inventory inventory = inventoryService.initializeInventory(
                saved,
                request.initialStock(),
                request.reorderThreshold() != null ? request.reorderThreshold() : 10,
                trimOrNull(request.warehouseLocation()),
                actorUserId
        );

        log.info("product_created productId={} sku={} initialStock={} actorId={}",
                saved.getId(), saved.getSku(), request.initialStock(), actorUserId);

        return ProductResponse.from(saved, inventory);
    }

    @Transactional
    public ProductResponse updateProduct(UUID id, ProductUpdateRequest request) {
        Product product = productRepository.findByIdWithCategory(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));

        String sku = request.sku().trim().toUpperCase(Locale.ROOT);
        String name = request.name().trim();
        String slug = SlugUtils.toSlug(request.slug(), name);

        if (productRepository.existsBySkuIgnoreCaseAndIdNot(sku, id)) {
            throw new ConflictException("SKU_ALREADY_EXISTS", "Another product already uses SKU '" + sku + "'.");
        }
        if (productRepository.existsBySlugAndIdNot(slug, id)) {
            throw new ConflictException("SLUG_ALREADY_EXISTS", "Another product already uses slug '" + slug + "'.");
        }

        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + request.categoryId()));

        product.setSku(sku);
        product.setName(name);
        product.setSlug(slug);
        product.setDescription(request.description().trim());
        product.setPrice(request.price().setScale(2, RoundingMode.HALF_UP));
        product.setCategory(category);
        product.setImageUrl(trimOrNull(request.imageUrl()));
        product.setStatus(request.status());

        Product saved = productRepository.save(product);
        Inventory inventory = inventoryRepository.findByProductId(saved.getId()).orElse(null);

        log.info("product_updated productId={} sku={} status={}", saved.getId(), saved.getSku(), saved.getStatus());

        return ProductResponse.from(saved, inventory);
    }

    @Transactional
    public void archiveProduct(UUID id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
        product.setStatus(ProductStatus.ARCHIVED);
        productRepository.save(product);
        log.info("product_archived productId={} sku={}", product.getId(), product.getSku());
    }

    private Sort resolveSort(String sortKey) {
        if (sortKey == null) {
            return Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("name"));
        }
        return switch (sortKey.toLowerCase(Locale.ROOT)) {
            case "price_asc" -> Sort.by(Sort.Order.asc("price"), Sort.Order.asc("name"));
            case "price_desc" -> Sort.by(Sort.Order.desc("price"), Sort.Order.asc("name"));
            case "name_asc" -> Sort.by(Sort.Order.asc("name"));
            case "name_desc" -> Sort.by(Sort.Order.desc("name"));
            default -> Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("name"));
        };
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
