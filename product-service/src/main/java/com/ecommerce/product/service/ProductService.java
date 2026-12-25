package com.ecommerce.product.service;

import com.ecommerce.product.dto.PageResponse;
import com.ecommerce.product.dto.ProductRequest;
import com.ecommerce.product.dto.ProductResponse;
import com.ecommerce.product.entity.Category;
import com.ecommerce.product.entity.Product;
import com.ecommerce.product.exception.BadRequestException;
import com.ecommerce.product.exception.ResourceNotFoundException;
import com.ecommerce.product.repository.ProductRepository;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Set;

@Service
public class ProductService {

    private static final int MAX_SIZE = 100;
    private static final Set<String> SORT_FIELDS = Set.of("id", "name", "price", "brand", "stockQuantity", "createdDate");

    private final ProductRepository productRepository;
    private final CategoryService categoryService;

    public ProductService(ProductRepository productRepository, CategoryService categoryService) {
        this.productRepository = productRepository;
        this.categoryService = categoryService;
    }

    @Transactional
    public ProductResponse addProduct(ProductRequest req) {
        Category cat = categoryService.requireCategory(req.getCategoryId());
        Product p = new Product(req.getName().trim(), req.getDescription().trim(), req.getPrice(),
            cat, req.getBrand().trim(), req.getStockQuantity(), trimToNull(req.getImageUrl()));
        return ProductResponse.fromEntity(productRepository.save(p));
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> listProducts(int page, int size, String sortBy, String direction) {
        return PageResponse.from(productRepository.findAll(pageable(page, size, sortBy, direction)).map(ProductResponse::fromEntity));
    }

    @Transactional(readOnly = true)
    public ProductResponse getById(Long id) {
        return ProductResponse.fromEntity(requireProduct(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> browseByCategory(Long categoryId, int page, int size, String sortBy, String direction) {
        categoryService.requireCategory(categoryId);
        return PageResponse.from(productRepository.findByCategoryId(categoryId, pageable(page, size, sortBy, direction)).map(ProductResponse::fromEntity));
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> search(String keyword, Long categoryId, BigDecimal minPrice, BigDecimal maxPrice,
                                                int page, int size, String sortBy, String direction) {
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BadRequestException("minPrice cannot be greater than maxPrice.");
        }
        Page<ProductResponse> results = productRepository
            .searchProducts(trimToNull(keyword), categoryId, minPrice, maxPrice, pageable(page, size, sortBy, direction))
            .map(ProductResponse::fromEntity);
        return PageResponse.from(results);
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest req) {
        Product existing = requireProduct(id);
        Category cat = categoryService.requireCategory(req.getCategoryId());
        existing.setName(req.getName().trim());
        existing.setDescription(req.getDescription().trim());
        existing.setPrice(req.getPrice());
        existing.setCategory(cat);
        existing.setBrand(req.getBrand().trim());
        existing.setStockQuantity(req.getStockQuantity());
        existing.setImageUrl(trimToNull(req.getImageUrl()));
        return ProductResponse.fromEntity(productRepository.save(existing));
    }

    @Transactional
    public void deleteProduct(Long id) {
        productRepository.delete(requireProduct(id));
    }

    private Product requireProduct(Long id) {
        return productRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    private Pageable pageable(int page, int size, String sortBy, String direction) {
        int p = Math.max(page, 0);
        int s = Math.min(Math.max(size, 1), MAX_SIZE);
        String field = (sortBy != null && SORT_FIELDS.contains(sortBy)) ? sortBy : "createdDate";
        Sort.Direction dir = "asc".equalsIgnoreCase(direction) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageRequest.of(p, s, Sort.by(dir, field));
    }

    private String trimToNull(String val) {
        if (val == null) return null;
        String t = val.trim();
        return t.isEmpty() ? null : t;
    }
}
