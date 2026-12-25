package com.ecommerce.cart.controller;

import com.ecommerce.cart.dto.AddCartItemRequest;
import com.ecommerce.cart.dto.ApiResponse;
import com.ecommerce.cart.dto.CartResponse;
import com.ecommerce.cart.dto.UpdateCartItemRequest;
import com.ecommerce.cart.security.AuthenticatedUser;
import com.ecommerce.cart.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cart")
@Tag(name = "Shopping Cart", description = "Per-user shopping cart stored in MongoDB with Redis caching")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    @Operation(summary = "View the authenticated user's shopping cart")
    public ResponseEntity<ApiResponse<CartResponse>> getMyCart(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.ok("Cart retrieved", cartService.getCart(user.userId())));
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "View a specific user's cart (owner or ADMIN only)")
    public ResponseEntity<ApiResponse<CartResponse>> getCartByUserId(
        @PathVariable Long userId,
        @AuthenticationPrincipal AuthenticatedUser user
    ) {
        if (!user.isAdmin() && !user.userId().equals(userId)) {
            throw new AccessDeniedException("You can only access your own shopping cart.");
        }
        return ResponseEntity.ok(ApiResponse.ok("Cart retrieved", cartService.getCart(userId)));
    }

    @PostMapping("/items")
    @Operation(summary = "Add a product to the authenticated user's cart")
    public ResponseEntity<ApiResponse<CartResponse>> addItem(
        @AuthenticationPrincipal AuthenticatedUser user,
        @Valid @RequestBody AddCartItemRequest req
    ) {
        CartResponse updated = cartService.addItem(user.userId(), req);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Item added to cart", updated));
    }

    @PutMapping("/items/{productId}")
    @Operation(summary = "Update the quantity of a product in the authenticated user's cart")
    public ResponseEntity<ApiResponse<CartResponse>> updateQuantity(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long productId,
        @Valid @RequestBody UpdateCartItemRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Cart item updated", cartService.updateItemQuantity(user.userId(), productId, req)));
    }

    @DeleteMapping("/items/{productId}")
    @Operation(summary = "Remove a product from the authenticated user's cart")
    public ResponseEntity<ApiResponse<CartResponse>> removeItem(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long productId
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Item removed from cart", cartService.removeItem(user.userId(), productId)));
    }

    @DeleteMapping
    @Operation(summary = "Clear all items from the authenticated user's cart")
    public ResponseEntity<ApiResponse<CartResponse>> clearCart(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.ok("Cart cleared", cartService.clearCart(user.userId())));
    }
}
