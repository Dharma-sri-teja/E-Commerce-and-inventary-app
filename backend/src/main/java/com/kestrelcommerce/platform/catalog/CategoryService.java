package com.kestrelcommerce.platform.catalog;

import com.kestrelcommerce.platform.catalog.dto.CategoryRequest;
import com.kestrelcommerce.platform.catalog.dto.CategoryResponse;
import com.kestrelcommerce.platform.common.ConflictException;
import com.kestrelcommerce.platform.common.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public CategoryService(CategoryRepository categoryRepository, ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategories(boolean includeInactive) {
        List<Category> categories = includeInactive
                ? categoryRepository.findAllByOrderByNameAsc()
                : categoryRepository.findByActiveTrueOrderByNameAsc();

        Map<UUID, Long> counts = new HashMap<>();
        for (Object[] row : productRepository.countByCategoryAndStatus(ProductStatus.ACTIVE)) {
            counts.put((UUID) row[0], (Long) row[1]);
        }

        return categories.stream()
                .map(c -> CategoryResponse.from(c, counts.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse getCategory(UUID id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + id));
        long count = productRepository.countByCategoryAndStatus(ProductStatus.ACTIVE).stream()
                .filter(row -> category.getId().equals(row[0]))
                .map(row -> (Long) row[1])
                .findFirst()
                .orElse(0L);
        return CategoryResponse.from(category, count);
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        String name = request.name().trim();
        String slug = SlugUtils.toSlug(request.slug(), name);
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("CATEGORY_EXISTS", "A category with this name already exists.");
        }
        if (categoryRepository.existsBySlug(slug)) {
            throw new ConflictException("CATEGORY_SLUG_EXISTS", "A category with this slug already exists.");
        }
        Category category = new Category(name, slug, trimOrNull(request.description()));
        category.setActive(request.active() == null || request.active());
        return CategoryResponse.from(categoryRepository.save(category), 0L);
    }

    @Transactional
    public CategoryResponse updateCategory(UUID id, CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + id));
        String name = request.name().trim();
        String slug = SlugUtils.toSlug(request.slug(), name);
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("CATEGORY_EXISTS", "Another category already uses this name.");
        }
        if (categoryRepository.existsBySlugAndIdNot(slug, id)) {
            throw new ConflictException("CATEGORY_SLUG_EXISTS", "Another category already uses this slug.");
        }
        category.setName(name);
        category.setSlug(slug);
        category.setDescription(trimOrNull(request.description()));
        if (request.active() != null) {
            category.setActive(request.active());
        }
        return CategoryResponse.from(categoryRepository.save(category), 0L);
    }

    @Transactional
    public void deleteCategory(UUID id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + id));
        if (productRepository.existsByCategoryId(id)) {
            throw new ConflictException(
                    "CATEGORY_IN_USE",
                    "Cannot delete a category that still has products. Archive it instead."
            );
        }
        categoryRepository.delete(category);
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
