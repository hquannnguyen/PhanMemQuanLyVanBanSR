package com.dsems.service.parser.impl;

import com.dsems.dto.Confidence;
import com.dsems.dto.DocumentSuggestionResponse.DocumentSuggestionResponseBuilder;
import com.dsems.dto.SuggestionField;
import com.dsems.service.parser.DocumentMetadataParser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@Order(10)
@Slf4j
public class CodeParser implements DocumentMetadataParser {

    private static final Pattern CODE_PATTERN = Pattern.compile(
            "(?i)(?:Số|Mã số|Số hiệu|Quyết định số)[:\\s]*([a-zA-Z0-9_\\-/\\.\\p{L}]+)"
    );

    @Override
    public void parse(String text, DocumentSuggestionResponseBuilder builder, String fileName) {
        String code = null;
        double confidence = Confidence.NONE;
        String source = "NOT_FOUND";

        if (text != null && !text.trim().isEmpty()) {
            Matcher matcher = CODE_PATTERN.matcher(text);
            while (matcher.find()) {
                String potentialCode = matcher.group(1).trim();
                potentialCode = potentialCode.replaceAll("[-_\\.]$", "");
                
                // Filter out simple phone numbers, bank accounts (pure digits, long >= 8)
                if (potentialCode.matches("^\\d{8,}$")) {
                    continue;
                }
                // Filter out standard phone pattern
                if (potentialCode.matches("^\\d{3,4}[\\.\\-\\s]\\d{3,4}[\\.\\-\\s]\\d{3,4}$")) {
                    continue;
                }

                // We prefer codes with some non-digits (e.g. slashes/hyphens) or short numbers
                if (potentialCode.contains("/") || potentialCode.contains("-") || potentialCode.length() < 12) {
                    code = potentialCode;
                    confidence = Confidence.HIGH;
                    source = "TEXT";
                    break;
                }
            }
        }

        if (code == null && fileName != null) {
            String baseName = fileName;
            int dotIndex = baseName.lastIndexOf('.');
            if (dotIndex > 0) {
                baseName = baseName.substring(0, dotIndex);
            }
            String suggestedCode = baseName
                    .replaceAll("[^\\p{L}\\p{N}_/\\-]", "-")
                    .replaceAll("-{2,}", "-")
                    .replaceAll("^-|-$", "");
            if (!suggestedCode.isEmpty()) {
                code = suggestedCode;
                confidence = Confidence.MEDIUM;
                source = "FILENAME";
            }
        }

        if (code == null || code.trim().isEmpty()) {
            builder.code(new SuggestionField<>(null, Confidence.NONE, "NOT_FOUND"));
        } else {
            builder.code(new SuggestionField<>(code, confidence, source));
        }
    }
}
