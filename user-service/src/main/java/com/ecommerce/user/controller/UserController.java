package com.ecommerce.user.controller;

import com.ecommerce.user.dto.ApiResponse;
import com.ecommerce.user.dto.UpdateProfileRequest;
import com.ecommerce.user.dto.UpdateRoleRequest;
import com.ecommerce.user.dto.UserResponse;
import com.ecommerce.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "Profile management and role-protected admin endpoints")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    @Operation(summary = "Retrieve authenticated user profile")
    public ResponseEntity<ApiResponse<UserResponse>> getCurrentUser(Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok("Profile retrieved", userService.getCurrentUser(auth.getName())));
    }

    @PutMapping("/me")
    @Operation(summary = "Update authenticated user profile")
    public ResponseEntity<ApiResponse<UserResponse>> updateCurrentUser(
        Authentication auth,
        @Valid @RequestBody UpdateProfileRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Profile updated", userService.updateCurrentUser(auth.getName(), req)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Retrieve user profile (owner or ADMIN)")
    public ResponseEntity<ApiResponse<UserResponse>> getUserById(@PathVariable Long id, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok("User retrieved", userService.getUserById(id, auth)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update user profile (owner or ADMIN)")
    public ResponseEntity<ApiResponse<UserResponse>> updateUserById(
        @PathVariable Long id,
        @Valid @RequestBody UpdateProfileRequest req,
        Authentication auth
    ) {
        return ResponseEntity.ok(ApiResponse.ok("User updated", userService.updateUserById(id, req, auth)));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List all registered users (ADMIN only)")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAllUsers() {
        return ResponseEntity.ok(ApiResponse.ok("Users retrieved", userService.getAllUsers()));
    }

    @PatchMapping("/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update a user's role (ADMIN only)")
    public ResponseEntity<ApiResponse<UserResponse>> updateRole(@PathVariable Long id, @Valid @RequestBody UpdateRoleRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Role updated", userService.updateUserRole(id, req.getRole())));
    }
}
