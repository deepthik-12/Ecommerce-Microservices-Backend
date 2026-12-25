package com.ecommerce.cart.entity;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class CartItem {

    private Long productId;
    private String productName;
    private BigDecimal productPrice;
    private Integer quantity;
    private BigDecimal subtotal;

    public CartItem() {}

    public CartItem(Long productId, String productName, BigDecimal productPrice, Integer quantity) {
        this.productId = productId;
        this.productName = productName;
        this.productPrice = productPrice;
        this.quantity = quantity;
        recalculateSubtotal();
    }

    public void recalculateSubtotal() {
        if (this.productPrice == null || this.quantity == null) {
            this.subtotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            return;
        }
        this.subtotal = this.productPrice
            .multiply(BigDecimal.valueOf(this.quantity))
            .setScale(2, RoundingMode.HALF_UP);
    }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public BigDecimal getProductPrice() { return productPrice; }
    public void setProductPrice(BigDecimal productPrice) { this.productPrice = productPrice; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
}
