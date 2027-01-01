
package com.cognivault.document.service;

import com.cognivault.document.dto.DocumentResponse;
import com.cognivault.document.dto.DocumentUploadResponse;
import com.cognivault.document.entity.Document;
import com.cognivault.document.entity.DocumentStatus;
import com.cognivault.document.repository.DocumentRepository;
import com.cognivault.ingestion.model.DocumentChunk;
import com.cognivault.ingestion.repository.DocumentChunkRepository;
import com.cognivault.ingestion.service.ChunkingService;
import com.cognivault.ingestion.service.DocumentExtractionService;
import com.cognivault.security.CustomUserPrincipal;
import com.cognivault.storage.FileStorageService;

import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@Slf4j
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository documentChunkRepository;
    private final FileStorageService fileStorageService;
    private final DocumentExtractionService extractionService;
    private final ChunkingService chunkingService;

    public DocumentService(
            DocumentRepository documentRepository,
            DocumentChunkRepository documentChunkRepository,
            FileStorageService fileStorageService,
            DocumentExtractionService extractionService,
            ChunkingService chunkingService) {

        this.documentRepository = documentRepository;
        this.documentChunkRepository = documentChunkRepository;
        this.fileStorageService = fileStorageService;
        this.extractionService = extractionService;
        this.chunkingService = chunkingService;
    }

    @Transactional
    public DocumentUploadResponse uploadDocument(
            MultipartFile file,
            CustomUserPrincipal principal) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File cannot be empty");
        }

        String fileName = file.getOriginalFilename();

        if (fileName == null || !fileName.contains(".")) {
            throw new IllegalArgumentException("Invalid file name");
        }

        String extension = fileName.substring(
                fileName.lastIndexOf('.') + 1
        ).toLowerCase(Locale.ROOT);

        if (!List.of("pdf", "docx", "txt").contains(extension)) {
            throw new IllegalArgumentException("Unsupported file format");
        }

        List<String> chunks;

        try {
            String extractedText = extractionService.extractText(file);
            chunks = chunkingService.createChunks(extractedText);
        } catch (IOException e) {
            throw new IllegalArgumentException(
                    "Unable to extract document text", e
            );
        }

        String storagePath = null;

        try {
            storagePath = fileStorageService.upload(
                    file,
                    principal.getTenantId()
            );

            Document document = new Document();

            document.setTenantId(principal.getTenantId());
            document.setUploadedBy(principal.getUserId());
            document.setFileName(fileName);
            document.setFileType(extension.toUpperCase(Locale.ROOT));
            document.setFileSize(file.getSize());
            document.setStoragePath(storagePath);
            document.setStatus(DocumentStatus.UPLOADED);

            Document savedDocument = documentRepository.save(document);

            List<DocumentChunk> documentChunks = new ArrayList<>();

            for (int i = 0; i < chunks.size(); i++) {
                DocumentChunk chunk = new DocumentChunk();
                chunk.setDocumentId(savedDocument.getId());
                chunk.setChunkIndex(i);
                chunk.setContent(chunks.get(i));
                documentChunks.add(chunk);
            }

            documentChunkRepository.saveAll(documentChunks);

            log.info(
                    "Document uploaded. ID: {}, chunks generated: {}",
                    savedDocument.getId(),
                    chunks.size()
            );

            return new DocumentUploadResponse(
                    savedDocument.getId(),
                    savedDocument.getFileName(),
                    savedDocument.getFileType(),
                    savedDocument.getFileSize(),
                    savedDocument.getStatus(),
                    savedDocument.getCreatedAt()
            );

        } catch (RuntimeException e) {

            if (storagePath != null) {
                try {
                    fileStorageService.delete(storagePath);
                } catch (RuntimeException cleanupException) {
                    e.addSuppressed(cleanupException);
                }
            }

            throw new IllegalStateException("Document upload failed", e);
        }
    }

    public List<DocumentResponse> getAllDocuments(Long tenantId) {

        return documentRepository.findAllByTenantId(tenantId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public Optional<DocumentResponse> getDocument(
            Long documentId,
            Long tenantId) {

        return documentRepository
                .findByIdAndTenantId(documentId, tenantId)
                .map(this::mapToResponse);
    }

    public boolean documentExists(Long documentId, Long tenantId) {
        return documentRepository.existsByIdAndTenantId(documentId, tenantId);
    }

    private DocumentResponse mapToResponse(Document document) {
        return new DocumentResponse(
                document.getId(),
                document.getFileName(),
                document.getFileType(),
                document.getFileSize(),
                document.getStatus(),
                document.getCreatedAt(),
                document.getUpdatedAt()
        );
    }

    public void deleteDocument(Long documentId, Long tenantId) {

        Document document = documentRepository
                .findByIdAndTenantId(documentId, tenantId)
                .orElseThrow(() -> new RuntimeException("Document not found"));

        fileStorageService.delete(document.getStoragePath());
        documentRepository.delete(document);
    }
}
