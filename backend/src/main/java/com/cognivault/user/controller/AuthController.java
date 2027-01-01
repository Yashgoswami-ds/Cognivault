package com.cognivault.user.controller;

import com.cognivault.security.JwtService;
import com.cognivault.user.dto.*;
import com.cognivault.user.entity.*;
import com.cognivault.user.repository.*;
import com.cognivault.tenant.repository.TenantRepository;
import com.cognivault.user.service.CustomUserDetailsService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final TenantRepository tenantRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public UserResponse register(
        @Valid @RequestBody RegisterRequest request,
        Authentication authentication
    ) {

        var tenant = tenantRepository.findById(request.tenantId())
            .orElseThrow(() ->
                new IllegalArgumentException("Tenant not found")
            );

        if (!"ACTIVE".equals(tenant.getStatus())) {
            throw new IllegalStateException("Tenant is not active");
        }

        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalStateException("Email already registered");
        }

        boolean firstUser =
            !userRepository.existsByTenantId(request.tenantId());

        String assignedRole;

        if (firstUser) {
            assignedRole = "TENANT_ADMIN";
        } else {
            if (authentication == null ||
                !(authentication.getPrincipal() instanceof UserDetails currentUser)) {
                throw new IllegalStateException(
                    "Only tenant admin can register additional users"
                );
            }

            User admin = userRepository.findByEmail(currentUser.getUsername())
                .orElseThrow(() ->
                    new IllegalArgumentException("Authenticated user not found")
                );

            boolean isTenantAdmin = admin.getRoles().stream()
                .anyMatch(role -> role.getName().equals("TENANT_ADMIN"));

            if (!isTenantAdmin ||
                !admin.getTenantId().equals(request.tenantId())) {
                throw new IllegalStateException(
                    "You cannot register users for this tenant"
                );
            }

            assignedRole = "USER";
        }

        Role role = roleRepository.findByName(assignedRole)
            .orElseThrow(() ->
                new IllegalStateException("Role not configured: " + assignedRole)
            );

        User user = new User();
        user.setTenantId(request.tenantId());
        user.setName(request.name());
        user.setEmail(request.email().toLowerCase().trim());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setEnabled(true);
        user.getRoles().add(role);

        User saved = userRepository.save(user);

        return toResponse(saved);
    }

    @PostMapping("/login")
    public AuthResponse login(
        @Valid @RequestBody LoginRequest request
    ) {

        Authentication authentication =
            authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                    request.email().toLowerCase().trim(),
                    request.password()
                )
            );

        UserDetails user = (UserDetails) authentication.getPrincipal();

        return createTokens(user);
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(
        @RequestHeader("Authorization") String header
    ) {

        if (!header.startsWith("Bearer ")) {
            throw new IllegalArgumentException("Invalid refresh token");
        }

        String refreshToken = header.substring(7);
        String email = jwtService.extractEmail(refreshToken);
        UserDetails user = userDetailsService.loadUserByUsername(email);

        if (!jwtService.isRefreshTokenValid(refreshToken, user)) {
            throw new IllegalArgumentException("Invalid refresh token");
        }

        return createTokens(user);
    }

    private AuthResponse createTokens(UserDetails user) {
        return new AuthResponse(
            jwtService.generateAccessToken(user),
            jwtService.generateRefreshToken(user),
            "Bearer",
            jwtService.getAccessExpiration() / 1000
        );
    }

    private UserResponse toResponse(User user) {
        Set<String> roles = user.getRoles().stream()
            .map(Role::getName)
            .collect(Collectors.toSet());

        return new UserResponse(
            user.getId(),
            user.getTenantId(),
            user.getName(),
            user.getEmail(),
            roles,
            user.getCreatedAt()
        );
    }
}