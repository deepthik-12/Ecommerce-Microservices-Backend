package com.ecommerce.product.dto;

import com.ecommerce.product.entity.Category;
import java.time.Instant;

public record CategoryResponse(
    Long id,
    String name,
    String slug,
    String description,
    Instant createdAt,
    Instant updatedAt
) {
    public static CategoryResponse fromEntity(Category c) {
        return new CategoryResponse(c.getId(), c.getName(), c.getSlug(), c.getDescription(), c.getCreatedAt(), c.getUpdatedAt());
    }
}
