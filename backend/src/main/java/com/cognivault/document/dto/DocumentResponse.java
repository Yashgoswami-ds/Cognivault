package com.cognivault.document.dto;

import com.cognivault.document.entity.DocumentStatus;

import java.time.LocalDateTime;

public record DocumentResponse(

        Long id,
        String fileName,
        String fileType,
        Long fileSize,
        DocumentStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {
}