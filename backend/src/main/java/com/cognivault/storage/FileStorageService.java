package com.cognivault.storage;

import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {

    String upload(MultipartFile file, Long tenantId);

    void delete(String storagePath);

}