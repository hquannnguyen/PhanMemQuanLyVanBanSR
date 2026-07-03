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
@Order(40)
@Slf4j
public class IssuingOrgParser implements DocumentMetadataParser {

    private static final Pattern ORG_FALLBACK_PATTERN = Pattern.compile(
            "(?i)(?:Cơ quan ban hành|Đơn vị ban hành|Đơn vị|ỦY BAN NHÂN DÂN|SỞ|PHÒNG)[:\\s]+([a-zA-Z0-9_\\-\\s\\p{L}]+)"
    );

    @Override
    public void parse(String text, DocumentSuggestionResponseBuilder builder, String fileName) {
        String org = null;
        double confidence = Confidence.NONE;
        String source = "NOT_FOUND";

        if (text != null && !text.trim().isEmpty()) {
            String[] lines = text.split("\\r?\\n");
            
            // 1. Layout-based: check first 15 lines
            int maxLines = Math.min(lines.length, 15);
            for (int i = 0; i < maxLines; i++) {
                String cleanLine = lines[i].trim();
                String lowerLine = cleanLine.toLowerCase();

                // Skip national motto or page noise
                if (lowerLine.contains("cộng hòa") || 
                    lowerLine.contains("độc lập") || 
                    lowerLine.contains("tự do") || 
                    lowerLine.contains("hạnh phúc") || 
                    lowerLine.contains("---") ||
                    cleanLine.contains("...") ||
                    cleanLine.length() <= 5 || 
                    cleanLine.length() >= 120) {
                    continue;
                }

                // Check for organization keywords
                if (lowerLine.contains("công ty cổ phần") || 
                    lowerLine.contains("công ty tnhh") ||
                    lowerLine.contains("tập đoàn") || 
                    lowerLine.contains("ủy ban nhân dân") ||
                    lowerLine.contains("bộ giáo dục") || 
                    lowerLine.contains("trường đại học") ||
                    lowerLine.startsWith("bộ ") || 
                    lowerLine.startsWith("sở ") || 
                    lowerLine.startsWith("phòng ") ||
                    lowerLine.contains("ngân hàng") || 
                    lowerLine.contains("công ty cp")) {
                    
                    org = cleanLine;
                    confidence = Confidence.HIGH;
                    source = "TEXT";
                    break;
                }
            }

            // 2. Fallback: regex search
            if (org == null) {
                Matcher matcher = ORG_FALLBACK_PATTERN.matcher(text);
                if (matcher.find()) {
                    String captured = matcher.group(1).trim();
                    if (captured.length() > 5 && captured.length() < 120) {
                        org = captured;
                        confidence = Confidence.MEDIUM;
                        source = "TEXT";
                    }
                }
            }
        }

        if (org == null || org.trim().isEmpty()) {
            builder.issuingOrg(new SuggestionField<>(null, Confidence.NONE, "NOT_FOUND"));
        } else {
            builder.issuingOrg(new SuggestionField<>(org, confidence, source));
        }
    }
}
