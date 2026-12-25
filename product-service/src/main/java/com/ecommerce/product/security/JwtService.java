package com.ecommerce.product.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);
    private static final int MIN_KEY_BYTES = 32;

    private final JwtProperties props;
    private SecretKey signingKey;

    public JwtService(JwtProperties props) {
        this.props = props;
    }

    @PostConstruct
    void init() {
        String secret = props.getSecret();
        if (secret == null || secret.isBlank()) {
            if (props.isAllowEphemeralKey()) {
                byte[] random = new byte[48];
                new SecureRandom().nextBytes(random);
                this.signingKey = Keys.hmacShaKeyFor(random);
                log.warn("JWT_SECRET not set; using an ephemeral local-only key (cross-service tokens will not verify).");
                return;
            }
            throw new IllegalStateException("JWT_SECRET environment variable must match user-service (minimum 32 characters).");
        }
        byte[] keyBytes = decodeSecret(secret.trim());
        if (keyBytes.length < MIN_KEY_BYTES) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 bytes (256 bits) long.");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    private byte[] decodeSecret(String secret) {
        try {
            byte[] decoded = Base64.getDecoder().decode(secret);
            if (decoded.length >= MIN_KEY_BYTES) return decoded;
        } catch (IllegalArgumentException ignored) {
            // Treat as plain UTF-8 passphrase
        }
        return secret.getBytes(StandardCharsets.UTF_8);
    }

    public Claims parseClaims(String token) {
        return Jwts.parser().verifyWith(signingKey).build().parseSignedClaims(token).getPayload();
    }
}
