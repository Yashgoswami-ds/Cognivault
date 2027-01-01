package com.cognivault.user.dto;

import jakarta.validation.constraints.*;

public record RegisterRequest(

    @NotNull
    Long tenantId,

    @NotBlank
    @Size(max = 150)
    String name,

    @NotBlank
    @Email
    String email,

    @NotBlank
    @Size(min = 8, max = 72)
    String password

) {}