package com.ecommerce.product.service;

import com.ecommerce.product.dto.PageResponse;
import com.ecommerce.product.dto.ProductSearchHitResponse;
import com.ecommerce.product.entity.Product;

import java.math.BigDecimal;
import java.util.List;

public interface ProductSearchService {
    void indexProduct(Product product);
    void indexAll(List<Product> products);
    void deleteProduct(Long productId);
    PageResponse<ProductSearchHitResponse> search(
        String keyword,
        Long categoryId,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        int page,
        int size
    );
}
