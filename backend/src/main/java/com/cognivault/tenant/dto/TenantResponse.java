package com.cognivault.tenant.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class TenantResponse {

    private Long id;
    private String name;
    private String slug;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}