package com.ecommerce.cart.security;

public record AuthenticatedUser(Long userId, String email, String role) {
    public boolean isAdmin() {
        return "ROLE_ADMIN".equals(role);
    }
}
