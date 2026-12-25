package com.ecommerce.user.dto;

import com.ecommerce.user.entity.Role;
import com.ecommerce.user.entity.User;
import java.time.Instant;

public record UserResponse(
    Long id,
    String name,
    String email,
    String phone,
    String address,
    Role role,
    Instant createdAt,
    Instant updatedAt
) {
    public static UserResponse fromEntity(User user) {
        return new UserResponse(
            user.getId(),
            user.getName(),
            user.getEmail(),
            user.getPhone(),
            user.getAddress(),
            user.getRole(),
            user.getCreatedAt(),
            user.getUpdatedAt()
        );
    }
}
