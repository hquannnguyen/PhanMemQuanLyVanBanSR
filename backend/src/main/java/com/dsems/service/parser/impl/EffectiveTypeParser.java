package com.dsems.service.parser.impl;

import com.dsems.dto.Confidence;
import com.dsems.dto.DocumentSuggestionResponse.DocumentSuggestionResponseBuilder;
import com.dsems.dto.SuggestionField;
import com.dsems.service.parser.DocumentMetadataParser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(60)
@Slf4j
public class EffectiveTypeParser implements DocumentMetadataParser {

    @Override
    public void parse(String text, DocumentSuggestionResponseBuilder builder, String fileName) {
        String effType = "File số hóa";
        double confidence = Confidence.MEDIUM;
        String source = "DEFAULT";

        if (text != null && !text.trim().isEmpty()) {
            String lowerText = text.toLowerCase();
            if (lowerText.contains("bản quét") || lowerText.contains("scan") || lowerText.contains("số hóa")) {
                effType = "File số hóa";
                confidence = Confidence.HIGH;
                source = "TEXT";
            } else if (lowerText.contains("bản gốc") || lowerText.contains("văn bản giấy")) {
                effType = "Văn bản giấy";
                confidence = Confidence.HIGH;
                source = "TEXT";
            } else if (lowerText.contains("điện tử") || lowerText.contains("chữ ký số")) {
                effType = "Văn bản điện tử";
                confidence = Confidence.HIGH;
                source = "TEXT";
            }
        }

        builder.effectiveType(new SuggestionField<>(effType, confidence, source));
    }
}
