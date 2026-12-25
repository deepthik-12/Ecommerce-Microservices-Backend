package com.ecommerce.product.service;

import com.ecommerce.product.dto.CategoryRequest;
import com.ecommerce.product.dto.CategoryResponse;
import com.ecommerce.product.entity.Category;
import com.ecommerce.product.exception.BadRequestException;
import com.ecommerce.product.exception.DuplicateResourceException;
import com.ecommerce.product.exception.ResourceNotFoundException;
import com.ecommerce.product.repository.CategoryRepository;
import com.ecommerce.product.repository.ProductRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.data.domain.Pageable;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final Optional<ProductSearchService> searchService;

    public CategoryService(
        CategoryRepository categoryRepository,
        ProductRepository productRepository,
        Optional<ProductSearchService> searchService
    ) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.searchService = searchService;
    }

    @Transactional
    public CategoryResponse create(CategoryRequest req) {
        String name = req.getName().trim();
        String slug = resolveSlug(req.getSlug(), name);
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Category name already exists: " + name);
        }
        if (categoryRepository.existsBySlugIgnoreCase(slug)) {
            throw new DuplicateResourceException("Category slug already exists: " + slug);
        }
        return CategoryResponse.fromEntity(categoryRepository.save(new Category(name, slug, trimToNull(req.getDescription()))));
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> findAll() {
        return categoryRepository.findAll(Sort.by(Sort.Direction.ASC, "name"))
            .stream().map(CategoryResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse findById(Long id) {
        return CategoryResponse.fromEntity(requireCategory(id));
    }

    @Transactional(readOnly = true)
    public CategoryResponse findBySlug(String slug) {
        Category c = categoryRepository.findBySlugIgnoreCase(slug.trim())
            .orElseThrow(() -> new ResourceNotFoundException("Category not found for slug: " + slug));
        return CategoryResponse.fromEntity(c);
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest req) {
        Category c = requireCategory(id);
        String name = req.getName().trim();
        String slug = resolveSlug(req.getSlug(), name);
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateResourceException("Another category already uses name: " + name);
        }
        if (categoryRepository.existsBySlugIgnoreCaseAndIdNot(slug, id)) {
            throw new DuplicateResourceException("Another category already uses slug: " + slug);
        }
        c.setName(name);
        c.setSlug(slug);
        c.setDescription(trimToNull(req.getDescription()));
        Category saved = categoryRepository.save(c);
        searchService.ifPresent(s -> productRepository.findByCategoryId(id, Pageable.unpaged())
            .forEach(s::indexProduct));
        return CategoryResponse.fromEntity(saved);
    }

    @Transactional
    public void delete(Long id) {
        Category c = requireCategory(id);
        if (productRepository.existsByCategoryId(id)) {
            throw new BadRequestException("Cannot delete category '" + c.getName() + "' while products belong to it.");
        }
        categoryRepository.delete(c);
    }

    public Category requireCategory(Long id) {
        return categoryRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));
    }

    private String resolveSlug(String supplied, String fallback) {
        String source = (supplied == null || supplied.isBlank()) ? fallback : supplied;
        String slug = source.toLowerCase(Locale.ROOT).trim().replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        if (slug.isEmpty()) throw new BadRequestException("Category slug could not be generated.");
        return slug;
    }

    private String trimToNull(String val) {
        if (val == null) return null;
        String t = val.trim();
        return t.isEmpty() ? null : t;
    }
}
