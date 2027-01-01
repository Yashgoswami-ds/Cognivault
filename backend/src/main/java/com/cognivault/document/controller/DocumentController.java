package com.cognivault.document.controller;

import com.cognivault.document.dto.DocumentResponse;
import com.cognivault.document.dto.DocumentUploadResponse;
import com.cognivault.document.service.DocumentService;
import com.cognivault.security.CustomUserPrincipal;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentUploadResponse uploadDocument(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal CustomUserPrincipal principal) {

        return documentService.uploadDocument(file, principal);
    }

    @GetMapping
    public List<DocumentResponse> getAllDocuments(
            @AuthenticationPrincipal CustomUserPrincipal principal) {

        return documentService.getAllDocuments(principal.getTenantId());
    }

    @GetMapping("/{id}")
    public DocumentResponse getDocument(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserPrincipal principal) {

        return documentService.getDocument(id, principal.getTenantId())
                .orElseThrow(() -> new RuntimeException("Document not found"));
    }
    @DeleteMapping("/{id}")
@ResponseStatus(HttpStatus.NO_CONTENT)
public void deleteDocument(
        @PathVariable Long id,
        @AuthenticationPrincipal CustomUserPrincipal principal) {

    documentService.deleteDocument(id, principal.getTenantId());
}
}