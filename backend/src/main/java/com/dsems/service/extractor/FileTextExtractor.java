package com.dsems.service.extractor;

import org.springframework.web.multipart.MultipartFile;

public interface FileTextExtractor {
    String extractText(MultipartFile file);
    boolean supports(String ext, String contentType);
}
