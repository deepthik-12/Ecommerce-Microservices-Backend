package com.ecommerce.cart.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "carts")
public class Cart {

    @Id
    private String id;

    @Indexed(unique = true)
    private Long userId;

    private List<CartItem> items = new ArrayList<>();

    private BigDecimal totalAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private Integer totalItems = 0;

    private Instant updatedAt;

    public Cart() {}

    public Cart(Long userId) {
        this.userId = userId;
        this.items = new ArrayList<>();
        this.updatedAt = Instant.now();
        recalculateTotals();
    }

    public void recalculateTotals() {
        BigDecimal total = BigDecimal.ZERO;
        int count = 0;
        for (CartItem item : this.items) {
            item.recalculateSubtotal();
            total = total.add(item.getSubtotal());
            count += (item.getQuantity() == null ? 0 : item.getQuantity());
        }
        this.totalAmount = total.setScale(2, RoundingMode.HALF_UP);
        this.totalItems = count;
        this.updatedAt = Instant.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public List<CartItem> getItems() { return items; }
    public void setItems(List<CartItem> items) { this.items = items; }

    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }

    public Integer getTotalItems() { return totalItems; }
    public void setTotalItems(Integer totalItems) { this.totalItems = totalItems; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
