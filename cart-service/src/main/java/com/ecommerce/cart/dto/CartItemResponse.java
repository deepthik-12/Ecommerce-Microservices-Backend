package com.ecommerce.cart.dto;

import com.ecommerce.cart.entity.CartItem;
import java.math.BigDecimal;

public record CartItemResponse(
    Long productId,
    String productName,
    BigDecimal productPrice,
    Integer quantity,
    BigDecimal subtotal
) {
    public static CartItemResponse fromEntity(CartItem item) {
        return new CartItemResponse(
            item.getProductId(),
            item.getProductName(),
            item.getProductPrice(),
            item.getQuantity(),
            item.getSubtotal()
        );
    }
}
