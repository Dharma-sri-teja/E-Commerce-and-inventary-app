package com.kestrelcommerce.platform.catalog;

import com.kestrelcommerce.platform.catalog.dto.ProductCreateRequest;
import com.kestrelcommerce.platform.catalog.dto.ProductResponse;
import com.kestrelcommerce.platform.catalog.dto.ProductUpdateRequest;
import com.kestrelcommerce.platform.common.PageResponse;
import com.kestrelcommerce.platform.common.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@Tag(name = "Products", description = "Product discovery, search, filtering, and catalog administration")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/api/v1/products")
    @Operation(summary = "Search, filter, and paginate active storefront products")
    public ResponseEntity<PageResponse<ProductResponse>> listPublicProducts(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Boolean inStockOnly,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return ResponseEntity.ok(productService.searchProducts(
                q, categoryId, category, minPrice, maxPrice, inStockOnly,
                ProductStatus.ACTIVE, false, sort, page, size
        ));
    }

    @GetMapping("/api/v1/products/{id}")
    @Operation(summary = "Get active product details by ID")
    public ResponseEntity<ProductResponse> getProduct(@PathVariable UUID id) {
        return ResponseEntity.ok(productService.getProduct(id, false));
    }

    @GetMapping("/api/v1/products/slug/{slug}")
    @Operation(summary = "Get active product details by slug")
    public ResponseEntity<ProductResponse> getProductBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(productService.getProductBySlug(slug, false));
    }

    @GetMapping("/api/v1/admin/products")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List and filter all products regardless of status")
    public ResponseEntity<PageResponse<ProductResponse>> listAdminProducts(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) ProductStatus status,
            @RequestParam(required = false) Boolean inStockOnly,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(productService.searchProducts(
                q, categoryId, null, null, null, inStockOnly,
                status, true, sort, page, size
        ));
    }

    @GetMapping("/api/v1/admin/products/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get any product by ID for administration")
    public ResponseEntity<ProductResponse> getAdminProduct(@PathVariable UUID id) {
        return ResponseEntity.ok(productService.getProduct(id, true));
    }

    @PostMapping("/api/v1/admin/products")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a product with an initial inventory record")
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody ProductCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productService.createProduct(request, SecurityUtils.getCurrentUserId()));
    }

    @PutMapping("/api/v1/admin/products/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update product metadata, pricing, category, or status")
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable UUID id,
            @Valid @RequestBody ProductUpdateRequest request
    ) {
        return ResponseEntity.ok(productService.updateProduct(id, request));
    }

    @DeleteMapping("/api/v1/admin/products/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Archive a product while preserving order and ledger history")
    public ResponseEntity<Void> archiveProduct(@PathVariable UUID id) {
        productService.archiveProduct(id);
        return ResponseEntity.noContent().build();
    }
}
