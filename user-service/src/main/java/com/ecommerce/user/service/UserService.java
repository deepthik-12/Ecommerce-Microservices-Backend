package com.ecommerce.user.service;

import com.ecommerce.user.dto.UpdateProfileRequest;
import com.ecommerce.user.dto.UserResponse;
import com.ecommerce.user.entity.Role;
import com.ecommerce.user.entity.User;
import com.ecommerce.user.exception.ResourceNotFoundException;
import com.ecommerce.user.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String email) {
        return UserResponse.fromEntity(findByEmail(email));
    }

    @Transactional
    public UserResponse updateCurrentUser(String email, UpdateProfileRequest req) {
        User user = findByEmail(email);
        applyUpdates(user, req);
        return UserResponse.fromEntity(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id, Authentication auth) {
        User target = findById(id);
        enforceSelfOrAdmin(target, auth);
        return UserResponse.fromEntity(target);
    }

    @Transactional
    public UserResponse updateUserById(Long id, UpdateProfileRequest req, Authentication auth) {
        User target = findById(id);
        enforceSelfOrAdmin(target, auth);
        applyUpdates(target, req);
        return UserResponse.fromEntity(userRepository.save(target));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream().map(UserResponse::fromEntity).toList();
    }

    @Transactional
    public UserResponse updateUserRole(Long id, Role role) {
        User target = findById(id);
        target.setRole(role);
        return UserResponse.fromEntity(userRepository.save(target));
    }

    private User findByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
    }

    private User findById(Long id) {
        return userRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private void applyUpdates(User user, UpdateProfileRequest req) {
        user.setName(req.getName().trim());
        user.setPhone(trimToNull(req.getPhone()));
        user.setAddress(trimToNull(req.getAddress()));
    }

    private void enforceSelfOrAdmin(User target, Authentication auth) {
        boolean isAdmin = auth.getAuthorities().stream()
            .anyMatch(a -> Role.ROLE_ADMIN.name().equals(a.getAuthority()));
        boolean isSelf = target.getEmail().equalsIgnoreCase(auth.getName());
        if (!isAdmin && !isSelf) {
            throw new AccessDeniedException("You can only access or modify your own profile.");
        }
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
