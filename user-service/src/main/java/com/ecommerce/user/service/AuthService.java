package com.ecommerce.user.service;

import com.ecommerce.user.dto.*;
import com.ecommerce.user.entity.PasswordResetToken;
import com.ecommerce.user.entity.Role;
import com.ecommerce.user.entity.User;
import com.ecommerce.user.exception.DuplicateResourceException;
import com.ecommerce.user.exception.InvalidTokenException;
import com.ecommerce.user.repository.PasswordResetTokenRepository;
import com.ecommerce.user.repository.UserRepository;
import com.ecommerce.user.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String RESET_MSG = "If an account exists for that email, a password reset token has been generated.";

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final long resetExpiryMinutes;
    private final boolean exposeToken;

    public AuthService(
        UserRepository userRepository,
        PasswordResetTokenRepository tokenRepository,
        PasswordEncoder passwordEncoder,
        AuthenticationManager authenticationManager,
        JwtService jwtService,
        @Value("${app.password-reset.expiration-minutes:15}") long resetExpiryMinutes,
        @Value("${app.password-reset.expose-token:false}") boolean exposeToken
    ) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.resetExpiryMinutes = resetExpiryMinutes;
        this.exposeToken = exposeToken;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("An account with email '" + email + "' already exists.");
        }
        User user = new User();
        user.setName(req.getName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setPhone(trimToNull(req.getPhone()));
        user.setAddress(trimToNull(req.getAddress()));
        user.setRole(Role.ROLE_USER);
        User saved = userRepository.save(user);
        String jwt = jwtService.generateToken(saved);
        log.info("Registered user id={} email={}", saved.getId(), saved.getEmail());
        return AuthResponse.bearer(jwt, jwtService.getExpirationMs(), UserResponse.fromEntity(saved));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        String email = req.getEmail().trim().toLowerCase();
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, req.getPassword()));
        User user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new InvalidTokenException("Invalid credentials"));
        return AuthResponse.bearer(jwtService.generateToken(user), jwtService.getExpirationMs(), UserResponse.fromEntity(user));
    }

    @Transactional
    public ForgotPasswordResponse forgotPassword(ForgotPasswordRequest req) {
        Optional<User> userOpt = userRepository.findByEmailIgnoreCase(req.getEmail().trim().toLowerCase());
        if (userOpt.isEmpty()) {
            return new ForgotPasswordResponse(RESET_MSG, null, null);
        }
        User user = userOpt.get();
        tokenRepository.invalidateActiveTokensForUser(user);

        String rawToken = generateToken();
        Instant expiresAt = Instant.now().plus(resetExpiryMinutes, ChronoUnit.MINUTES);
        tokenRepository.save(new PasswordResetToken(sha256Hex(rawToken), user, expiresAt));
        log.info("Generated password reset token for user id={} expiring {}", user.getId(), expiresAt);

        return new ForgotPasswordResponse(RESET_MSG, exposeToken ? rawToken : null, expiresAt);
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest req) {
        PasswordResetToken resetToken = tokenRepository.findByTokenHash(sha256Hex(req.getToken().trim()))
            .orElseThrow(() -> new InvalidTokenException("Invalid or unknown password reset token."));
        if (resetToken.isUsed()) {
            throw new InvalidTokenException("This password reset token has already been used.");
        }
        if (resetToken.isExpired()) {
            throw new InvalidTokenException("This password reset token has expired.");
        }
        User user = resetToken.getUser();
        user.setPassword(passwordEncoder.encode(req.getNewPassword()));
        userRepository.save(user);
        resetToken.setUsed(true);
        tokenRepository.save(resetToken);
        log.info("Password reset completed for user id={}", user.getId());
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
