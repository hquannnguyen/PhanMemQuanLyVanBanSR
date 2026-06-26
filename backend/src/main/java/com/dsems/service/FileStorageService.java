package com.dsems.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {
    void validateFile(MultipartFile file);
    String storeFile(MultipartFile file);
    Resource getFile(String storedName);
    void deleteFile(String storedName);
}
