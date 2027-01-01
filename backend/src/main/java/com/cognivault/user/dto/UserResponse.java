package com.cognivault.user.dto;

import java.time.LocalDateTime;
import java.util.Set;

public record UserResponse(
    Long id,
    Long tenantId,
    String name,
    String email,
    Set<String> roles,
    LocalDateTime createdAt
) {}