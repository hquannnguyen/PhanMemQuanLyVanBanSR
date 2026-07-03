package com.dsems.service.extractor.impl;

import com.dsems.service.extractor.FileTextExtractor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

@Component
@Slf4j
public class DocxTextExtractor implements FileTextExtractor {

    @Override
    public boolean supports(String ext, String contentType) {
        if ("docx".equals(ext)) {
            return true;
        }
        if (contentType != null) {
            String lowerType = contentType.toLowerCase();
            return lowerType.contains("word") || lowerType.contains("officedocument.wordprocessingml");
        }
        return false;
    }

    @Override
    public String extractText(MultipartFile file) {
        try (InputStream is = file.getInputStream();
             XWPFDocument doc = new XWPFDocument(is)) {
            
            try (XWPFWordExtractor extractor = new XWPFWordExtractor(doc)) {
                return extractor.getText();
            }
        } catch (Exception e) {
            log.error("DOCX Extractor: Lỗi trích xuất văn bản từ DOCX", e);
            return "";
        }
    }
}
