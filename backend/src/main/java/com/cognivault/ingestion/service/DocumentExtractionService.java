package com.cognivault.ingestion.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Locale;

@Service
public class DocumentExtractionService {

    private final PdfExtractionService pdfExtractionService;
    private final DocxExtractionService docxExtractionService;
    private final TextExtractionService textExtractionService;

    public DocumentExtractionService(
            PdfExtractionService pdfExtractionService,
            DocxExtractionService docxExtractionService,
            TextExtractionService textExtractionService) {

        this.pdfExtractionService = pdfExtractionService;
        this.docxExtractionService = docxExtractionService;
        this.textExtractionService = textExtractionService;
    }

    public String extractText(MultipartFile file) throws IOException {

        String fileName = file.getOriginalFilename();

        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("File name is required");
        }

        String extension = fileName.substring(
                fileName.lastIndexOf('.') + 1
        ).toLowerCase(Locale.ROOT);

        return switch (extension) {
            case "pdf" -> pdfExtractionService.extractText(file);
            case "docx" -> docxExtractionService.extractText(file);
            case "txt" -> textExtractionService.extractText(file);
            default -> throw new IllegalArgumentException(
                    "Unsupported file format: " + extension
            );
        };
    }
}