package com.ecommerce.cart.service;

import com.ecommerce.cart.dto.CartResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

@Service
public class CartCacheService {

    private static final Logger log = LoggerFactory.getLogger(CartCacheService.class);

    private final RedisTemplate<String, CartResponse> redisTemplate;
    private final boolean cacheEnabled;
    private final Duration cacheTtl;
    private final String keyPrefix;

    public CartCacheService(
        RedisTemplate<String, CartResponse> redisTemplate,
        @Value("${app.cart.cache-enabled:true}") boolean cacheEnabled,
        @Value("${app.cart.cache-ttl-minutes:30}") long cacheTtlMinutes,
        @Value("${app.cart.cache-key-prefix:cart:user:}") String keyPrefix
    ) {
        this.redisTemplate = redisTemplate;
        this.cacheEnabled = cacheEnabled;
        this.cacheTtl = Duration.ofMinutes(Math.max(cacheTtlMinutes, 1));
        this.keyPrefix = keyPrefix;
    }

    public Optional<CartResponse> get(Long userId) {
        if (!cacheEnabled) return Optional.empty();
        try {
            CartResponse cached = redisTemplate.opsForValue().get(key(userId));
            return Optional.ofNullable(cached);
        } catch (RedisConnectionFailureException ex) {
            log.warn("Redis unavailable during cart GET for userId={}; falling back to MongoDB.", userId);
            return Optional.empty();
        }
    }

    public void put(Long userId, CartResponse cart) {
        if (!cacheEnabled) return;
        try {
            redisTemplate.opsForValue().set(key(userId), cart, cacheTtl);
        } catch (RedisConnectionFailureException ex) {
            log.warn("Redis unavailable during cart PUT for userId={}; continuing with MongoDB only.", userId);
        }
    }

    public void evict(Long userId) {
        if (!cacheEnabled) return;
        try {
            redisTemplate.delete(key(userId));
        } catch (RedisConnectionFailureException ex) {
            log.warn("Redis unavailable during cart EVICT for userId={}.", userId);
        }
    }

    public Duration getCacheTtl() {
        return cacheTtl;
    }

    private String key(Long userId) {
        return keyPrefix + userId;
    }
}
