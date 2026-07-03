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
@Order(20)
@Slf4j
public class TitleParser implements DocumentMetadataParser {

    private static final Pattern VV_PATTERN = Pattern.compile(
            "(?i)(?:v/v:|về việc:|nội dung:|chủ đề:|tên văn bản:|tên hợp đồng:)\\s*(.*)"
    );

    @Override
    public void parse(String text, DocumentSuggestionResponseBuilder builder, String fileName) {
        String title = null;
        double confidence = Confidence.NONE;
        String source = "NOT_FOUND";

        if (text != null && !text.trim().isEmpty()) {
            String[] lines = text.split("\\r?\\n");
            
            // 1. Look for V/v, Về việc pattern
            for (String line : lines) {
                String cleanLine = line.trim();
                Matcher m = VV_PATTERN.matcher(cleanLine);
                if (m.find()) {
                    String matched = m.group(1).trim();
                    if (matched.length() > 5 && matched.length() < 250) {
                        title = matched;
                        confidence = Confidence.HIGH;
                        source = "TEXT";
                        break;
                    }
                }
            }

            // 2. Look for uppercase lines (likely title of document, e.g. "QUYẾT ĐỊNH", "HỢP ĐỒNG LAO ĐỘNG")
            if (title == null) {
                for (int i = 0; i < Math.min(lines.length, 25); i++) {
                    String cleanLine = lines[i].trim();
                    if (cleanLine.length() > 10 && cleanLine.length() < 150) {
                        // Check if it is all uppercase
                        if (cleanLine.equals(cleanLine.toUpperCase()) 
                                && !cleanLine.startsWith("CỘNG HÒA") 
                                && !cleanLine.startsWith("ĐỘC LẬP")
                                && !cleanLine.contains("QUỐC GIA")
                                && !cleanLine.contains("TỰ DO")
                                && !cleanLine.contains("HẠNH PHÚC")) {
                            title = cleanLine;
                            confidence = Confidence.MEDIUM;
                            source = "TEXT";
                            break;
                        }
                    }
                }
            }
        }

        // 3. Fallback to filename
        if (title == null && fileName != null) {
            String baseName = fileName;
            int dotIndex = baseName.lastIndexOf('.');
            if (dotIndex > 0) {
                baseName = baseName.substring(0, dotIndex);
            }
            if (!baseName.trim().isEmpty()) {
                title = baseName.trim();
                confidence = Confidence.MEDIUM;
                source = "FILENAME";
            }
        }

        if (title == null || title.trim().isEmpty()) {
            builder.title(new SuggestionField<>(null, Confidence.NONE, "NOT_FOUND"));
        } else {
            builder.title(new SuggestionField<>(title, confidence, source));
        }
    }
}
