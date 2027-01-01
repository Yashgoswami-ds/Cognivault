package com.cognivault.ingestion.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Service
public class TextExtractionService {

    public String extractText(MultipartFile file) throws IOException {

        byte[] fileBytes = file.getBytes();

        return new String(fileBytes, StandardCharsets.UTF_8);
    }
}