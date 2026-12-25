package com.ecommerce.cart.dto;

import com.ecommerce.cart.entity.Cart;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CartResponse(
    String cartId,
    Long userId,
    List<CartItemResponse> items,
    Integer totalItems,
    BigDecimal totalAmount,
    Instant updatedAt
) {
    public static CartResponse fromEntity(Cart cart) {
        List<CartItemResponse> mapped = cart.getItems() == null
            ? List.of()
            : cart.getItems().stream().map(CartItemResponse::fromEntity).toList();
        return new CartResponse(
            cart.getId(),
            cart.getUserId(),
            mapped,
            cart.getTotalItems(),
            cart.getTotalAmount(),
            cart.getUpdatedAt()
        );
    }
}
