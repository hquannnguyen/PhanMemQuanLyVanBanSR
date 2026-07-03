package com.dsems.service.impl;

import com.dsems.dto.DocumentSuggestionResponse;
import com.dsems.service.FileMetadataExtractor;
import com.dsems.service.extractor.FileTextExtractor;
import com.dsems.service.extractor.impl.OcrTextExtractor;
import com.dsems.service.parser.DocumentMetadataParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class FileMetadataExtractorImpl implements FileMetadataExtractor {

    private final List<FileTextExtractor> textExtractors;
    private final List<DocumentMetadataParser> metadataParsers;

    @Override
    public DocumentSuggestionResponse extract(MultipartFile file, String storedName) {
        String originalFilename = file.getOriginalFilename();
        String contentType = file.getContentType();
        long size = file.getSize();

        String baseName = originalFilename != null ? originalFilename : "";
        String ext = "";
        int dotIndex = baseName.lastIndexOf('.');
        if (dotIndex > 0) {
            ext = baseName.substring(dotIndex + 1).toLowerCase();
        }

        boolean isImage = false;
        if (contentType != null && contentType.toLowerCase().startsWith("image/")) {
            isImage = true;
        } else if ("png".equals(ext) || "jpg".equals(ext) || "jpeg".equals(ext)) {
            isImage = true;
        }

        OcrTextExtractor.OCR_THREAD_LOCAL.set(false);

        String extractedText = "";
        FileTextExtractor selectedExtractor = null;

        for (FileTextExtractor extractor : textExtractors) {
            if (extractor.supports(ext, contentType)) {
                selectedExtractor = extractor;
                break;
            }
        }

        if (selectedExtractor != null) {
            log.info(
                    "Metadata Extraction: Sử dụng text extractor: {}",
                    selectedExtractor.getClass().getSimpleName()
            );

            try {
                extractedText = selectedExtractor.extractText(file);
            } catch (Exception e) {
                log.error("Metadata Extraction: Lỗi khi trích xuất text", e);
            }
        } else {
            log.warn(
                    "Metadata Extraction: Không tìm thấy extractor phù hợp cho file: {}",
                    originalFilename
            );
        }

        boolean ocrUsed = OcrTextExtractor.OCR_THREAD_LOCAL.get();
        OcrTextExtractor.OCR_THREAD_LOCAL.remove();

        int textLength = extractedText != null ? extractedText.trim().length() : 0;

        log.info(
                "Metadata Extraction: Trích xuất thành công {} ký tự. OCR được dùng: {}",
                textLength,
                ocrUsed
        );

        DocumentSuggestionResponse.DocumentSuggestionResponseBuilder builder =
                DocumentSuggestionResponse.builder()
                        .fileName(originalFilename)
                        .storedName(storedName)
                        .fileSize(size)
                        .mimeType(contentType)
                        .isImage(isImage)
                        .ocrUsed(ocrUsed)
                        .extractedTextLength(textLength)
                        .extractorName(
                                selectedExtractor != null
                                        ? selectedExtractor.getClass().getSimpleName()
                                        : null
                        );

        for (DocumentMetadataParser parser : metadataParsers) {
            log.info(
                    "Metadata Extraction: Thực thi parser: {}",
                    parser.getClass().getSimpleName()
            );

            try {
                parser.parse(extractedText, builder, originalFilename);
            } catch (Exception e) {
                log.error(
                        "Metadata Extraction: Lỗi khi chạy parser {}",
                        parser.getClass().getSimpleName(),
                        e
                );
            }
        }

        return builder.build();
    }
}