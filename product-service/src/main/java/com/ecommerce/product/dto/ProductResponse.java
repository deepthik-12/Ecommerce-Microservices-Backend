package com.ecommerce.product.dto;

import com.ecommerce.product.entity.Product;
import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
    Long id,
    String name,
    String description,
    BigDecimal price,
    Long categoryId,
    String categoryName,
    String categorySlug,
    String brand,
    Integer stockQuantity,
    String imageUrl,
    Instant createdDate,
    Instant updatedDate
) {
    public static ProductResponse fromEntity(Product p) {
        return new ProductResponse(
            p.getId(),
            p.getName(),
            p.getDescription(),
            p.getPrice(),
            p.getCategory().getId(),
            p.getCategory().getName(),
            p.getCategory().getSlug(),
            p.getBrand(),
            p.getStockQuantity(),
            p.getImageUrl(),
            p.getCreatedDate(),
            p.getUpdatedDate()
        );
    }
}
