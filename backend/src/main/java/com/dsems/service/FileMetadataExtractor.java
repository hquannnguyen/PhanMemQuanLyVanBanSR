package com.dsems.service;

import com.dsems.dto.DocumentSuggestionResponse;
import org.springframework.web.multipart.MultipartFile;

public interface FileMetadataExtractor {
    DocumentSuggestionResponse extract(MultipartFile file, String storedName);
}
