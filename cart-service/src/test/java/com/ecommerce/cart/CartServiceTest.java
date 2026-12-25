package com.ecommerce.cart;

import com.ecommerce.cart.dto.AddCartItemRequest;
import com.ecommerce.cart.dto.CartResponse;
import com.ecommerce.cart.dto.UpdateCartItemRequest;
import com.ecommerce.cart.entity.Cart;
import com.ecommerce.cart.exception.ResourceNotFoundException;
import com.ecommerce.cart.repository.CartRepository;
import com.ecommerce.cart.service.CartCacheService;
import com.ecommerce.cart.service.CartService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CartServiceTest {

    private CartRepository cartRepository;
    private RedisTemplate<String, CartResponse> redisTemplate;
    private ValueOperations<String, CartResponse> valueOps;
    private CartService cartService;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        cartRepository = mock(CartRepository.class);
        redisTemplate = mock(RedisTemplate.class);
        valueOps = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        CartCacheService cacheService = new CartCacheService(redisTemplate, true, 30, "cart:user:");
        cartService = new CartService(cartRepository, cacheService);
    }

    @Test
    void addUpdateRemoveClearAndCacheSync() {
        Cart stored = new Cart(42L);
        stored.setId("mongo-cart-1");

        when(cartRepository.findByUserId(42L)).thenReturn(Optional.of(stored));
        when(cartRepository.save(any(Cart.class))).thenAnswer(inv -> inv.getArgument(0));

        // Add first item
        AddCartItemRequest item1 = new AddCartItemRequest();
        item1.setProductId(10L);
        item1.setProductName("Wireless Headphones");
        item1.setProductPrice(new BigDecimal("199.99"));
        item1.setQuantity(2);

        CartResponse afterAdd = cartService.addItem(42L, item1);
        assertEquals("mongo-cart-1", afterAdd.cartId());
        assertEquals(2, afterAdd.totalItems());
        assertEquals(new BigDecimal("399.98"), afterAdd.totalAmount());
        verify(valueOps).set(eq("cart:user:42"), any(CartResponse.class), eq(Duration.ofMinutes(30)));

        // Add same product again merges quantity
        CartResponse afterMerge = cartService.addItem(42L, item1);
        assertEquals(4, afterMerge.totalItems());
        assertEquals(new BigDecimal("799.96"), afterMerge.totalAmount());

        // Update quantity
        UpdateCartItemRequest qtyReq = new UpdateCartItemRequest();
        qtyReq.setQuantity(1);
        CartResponse afterUpdate = cartService.updateItemQuantity(42L, 10L, qtyReq);
        assertEquals(1, afterUpdate.totalItems());
        assertEquals(new BigDecimal("199.99"), afterUpdate.totalAmount());

        // Remove missing item throws 404
        assertThrows(ResourceNotFoundException.class, () -> cartService.removeItem(42L, 999L));

        // Remove existing item
        CartResponse afterRemove = cartService.removeItem(42L, 10L);
        assertTrue(afterRemove.items().isEmpty());
        assertEquals(new BigDecimal("0.00"), afterRemove.totalAmount());

        // Clear cart evicts Redis cache
        cartService.clearCart(42L);
        verify(redisTemplate).delete("cart:user:42");
    }

    @Test
    void getCartReturnsCachedEntryWithoutQueryingMongo() {
        CartResponse cached = new CartResponse("cached-id", 7L, java.util.List.of(), 0, new BigDecimal("0.00"), java.time.Instant.now());
        when(valueOps.get("cart:user:7")).thenReturn(cached);

        CartResponse result = cartService.getCart(7L);
        assertEquals("cached-id", result.cartId());
        verifyNoInteractions(cartRepository);
    }
}
