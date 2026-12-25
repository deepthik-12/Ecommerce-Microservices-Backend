package com.ecommerce.cart;

import com.ecommerce.cart.controller.CartController;
import com.ecommerce.cart.dto.CartResponse;
import com.ecommerce.cart.exception.GlobalExceptionHandler;
import com.ecommerce.cart.security.AuthenticatedUser;
import com.ecommerce.cart.security.JwtAuthenticationFilter;
import com.ecommerce.cart.security.JwtService;
import com.ecommerce.cart.security.RestAccessDeniedHandler;
import com.ecommerce.cart.security.RestAuthenticationEntryPoint;
import com.ecommerce.cart.security.SecurityConfig;
import com.ecommerce.cart.service.CartService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CartController.class)
@Import({
    SecurityConfig.class,
    JwtAuthenticationFilter.class,
    JwtService.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class,
    GlobalExceptionHandler.class,
    com.ecommerce.cart.security.JwtProperties.class
})
class CartControllerSecurityTest {

    private static final byte[] SECRET_BYTES = randomKey();
    private static final String TEST_SECRET = Base64.getEncoder().encodeToString(SECRET_BYTES);
    private static final SecretKey KEY = Keys.hmacShaKeyFor(SECRET_BYTES);

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> TEST_SECRET);
    }

    private static byte[] randomKey() {
        byte[] b = new byte[48];
        new SecureRandom().nextBytes(b);
        return b;
    }

    private String token(long userId, String email, String role) {
        Date now = new Date();
        return Jwts.builder()
            .subject(email).claim("userId", userId).claim("role", role)
            .issuedAt(now).expiration(new Date(now.getTime() + 3_600_000L))
            .signWith(KEY, Jwts.SIG.HS256).compact();
    }

    @Autowired private MockMvc mockMvc;
    @MockitoBean private CartService cartService;

    @Test
    void usersCanOnlyAccessOwnCartWhileAdminCanAccessAny() throws Exception {
        CartResponse cart10 = new CartResponse("c-10", 10L, List.of(), 0, new BigDecimal("0.00"), Instant.now());
        CartResponse cart20 = new CartResponse("c-20", 20L, List.of(), 0, new BigDecimal("0.00"), Instant.now());
        when(cartService.getCart(10L)).thenReturn(cart10);
        when(cartService.getCart(20L)).thenReturn(cart20);

        String user10 = token(10L, "u10@example.com", "ROLE_USER");
        String admin = token(1L, "admin@example.com", "ROLE_ADMIN");

        // Unauthenticated blocked
        mockMvc.perform(get("/api/v1/cart")).andExpect(status().isUnauthorized());

        // Own cart allowed
        mockMvc.perform(get("/api/v1/cart").header("Authorization", "Bearer " + user10))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.cartId").value("c-10"));

        // Another user's cart blocked with 403
        mockMvc.perform(get("/api/v1/cart/user/20").header("Authorization", "Bearer " + user10))
            .andExpect(status().isForbidden());

        // Admin allowed
        mockMvc.perform(get("/api/v1/cart/user/20").header("Authorization", "Bearer " + admin))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.cartId").value("c-20"));
    }
}
