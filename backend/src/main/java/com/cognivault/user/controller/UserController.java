package com.cognivault.user.controller;

import com.cognivault.user.dto.UserResponse;
import com.cognivault.user.entity.User;
import com.cognivault.user.repository.UserRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserRepository userRepository;

    public UserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/me")
    public UserResponse getCurrentUser(Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
            .orElseThrow(() ->
                new IllegalArgumentException("User not found")
            );

        return new UserResponse(
            user.getId(),
            user.getTenantId(),
            user.getName(),
            user.getEmail(),
            user.getRoles().stream()
                .map(role -> role.getName())
                .collect(Collectors.toSet()),
            user.getCreatedAt()
        );
    }

    @GetMapping("/tenant/{tenantId}")
    @PreAuthorize("hasAnyRole('TENANT_ADMIN', 'SUPER_ADMIN')")
    public List<UserResponse> getTenantUsers(
        @PathVariable Long tenantId,
        Authentication authentication
    ) {
        User currentUser = userRepository.findByEmail(authentication.getName())
            .orElseThrow(() ->
                new IllegalArgumentException("User not found")
            );

        boolean isSuperAdmin = currentUser.getRoles().stream()
            .anyMatch(role -> role.getName().equals("SUPER_ADMIN"));

        if (!isSuperAdmin && !currentUser.getTenantId().equals(tenantId)) {
            throw new AccessDeniedException(
                "You cannot access another tenant's users"
            );
        }

        return userRepository.findAllByTenantId(tenantId)
            .stream()
            .map(user -> new UserResponse(
                user.getId(),
                user.getTenantId(),
                user.getName(),
                user.getEmail(),
                user.getRoles().stream()
                    .map(role -> role.getName())
                    .collect(Collectors.toSet()),
                user.getCreatedAt()
            ))
            .toList();
    }
}