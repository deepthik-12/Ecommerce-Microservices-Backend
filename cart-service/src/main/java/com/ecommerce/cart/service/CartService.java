package com.ecommerce.cart.service;

import com.ecommerce.cart.dto.AddCartItemRequest;
import com.ecommerce.cart.dto.CartResponse;
import com.ecommerce.cart.dto.UpdateCartItemRequest;
import com.ecommerce.cart.entity.Cart;
import com.ecommerce.cart.entity.CartItem;
import com.ecommerce.cart.exception.ResourceNotFoundException;
import com.ecommerce.cart.repository.CartRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class CartService {

    private static final Logger log = LoggerFactory.getLogger(CartService.class);

    private final CartRepository cartRepository;
    private final CartCacheService cacheService;

    public CartService(CartRepository cartRepository, CartCacheService cacheService) {
        this.cartRepository = cartRepository;
        this.cacheService = cacheService;
    }

    public CartResponse getCart(Long userId) {
        Optional<CartResponse> cached = cacheService.get(userId);
        if (cached.isPresent()) {
            log.debug("Cart cache HIT for userId={}", userId);
            return cached.get();
        }
        Cart cart = cartRepository.findByUserId(userId)
            .orElseGet(() -> cartRepository.save(new Cart(userId)));
        cart.recalculateTotals();
        CartResponse response = CartResponse.fromEntity(cart);
        cacheService.put(userId, response);
        log.debug("Cart cache MISS for userId={}; loaded from MongoDB and cached.", userId);
        return response;
    }

    public CartResponse addItem(Long userId, AddCartItemRequest req) {
        Cart cart = getOrCreateCart(userId);
        Optional<CartItem> existing = cart.getItems().stream()
            .filter(i -> req.getProductId().equals(i.getProductId()))
            .findFirst();

        if (existing.isPresent()) {
            CartItem item = existing.get();
            item.setProductName(req.getProductName().trim());
            item.setProductPrice(req.getProductPrice());
            item.setQuantity(item.getQuantity() + req.getQuantity());
            item.recalculateSubtotal();
        } else {
            cart.getItems().add(new CartItem(
                req.getProductId(),
                req.getProductName().trim(),
                req.getProductPrice(),
                req.getQuantity()
            ));
        }

        return saveAndCache(cart);
    }

    public CartResponse updateItemQuantity(Long userId, Long productId, UpdateCartItemRequest req) {
        Cart cart = getOrCreateCart(userId);
        CartItem item = cart.getItems().stream()
            .filter(i -> productId.equals(i.getProductId()))
            .findFirst()
            .orElseThrow(() -> new ResourceNotFoundException("Product " + productId + " is not in your cart."));

        item.setQuantity(req.getQuantity());
        item.recalculateSubtotal();
        return saveAndCache(cart);
    }

    public CartResponse removeItem(Long userId, Long productId) {
        Cart cart = getOrCreateCart(userId);
        boolean removed = cart.getItems().removeIf(i -> productId.equals(i.getProductId()));
        if (!removed) {
            throw new ResourceNotFoundException("Product " + productId + " is not in your cart.");
        }
        return saveAndCache(cart);
    }

    public CartResponse clearCart(Long userId) {
        Cart cart = getOrCreateCart(userId);
        cart.getItems().clear();
        cart.recalculateTotals();
        Cart saved = cartRepository.save(cart);
        cacheService.evict(userId);
        return CartResponse.fromEntity(saved);
    }

    private Cart getOrCreateCart(Long userId) {
        return cartRepository.findByUserId(userId).orElseGet(() -> new Cart(userId));
    }

    private CartResponse saveAndCache(Cart cart) {
        cart.recalculateTotals();
        Cart saved = cartRepository.save(cart);
        CartResponse response = CartResponse.fromEntity(saved);
        cacheService.put(saved.getUserId(), response);
        return response;
    }
}
