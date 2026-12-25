package com.ecommerce.product.dto;

import com.ecommerce.product.entity.ProductDocument;
import java.math.BigDecimal;
import java.time.Instant;

public record ProductSearchHitResponse(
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
    float score
) {
    public static ProductSearchHitResponse from(ProductDocument doc, float score) {
        return new ProductSearchHitResponse(
            Long.valueOf(doc.getId()),
            doc.getName(),
            doc.getDescription(),
            doc.getPriceAsBigDecimal(),
            doc.getCategoryId(),
            doc.getCategoryName(),
            doc.getCategorySlug(),
            doc.getBrand(),
            doc.getStockQuantity(),
            doc.getImageUrl(),
            doc.getCreatedDate(),
            score
        );
    }
}
