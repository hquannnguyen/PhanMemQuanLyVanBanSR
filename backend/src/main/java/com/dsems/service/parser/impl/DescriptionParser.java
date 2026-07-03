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
@Order(25)
@Slf4j
public class DescriptionParser implements DocumentMetadataParser {

    private static final Pattern DESCRIPTION_LABEL_PATTERN = Pattern.compile(
            "(?im)^\\s*(?:V/v|Về việc|Trích yếu|Nội dung|Mô tả)\\s*[:：\\-]?\\s*([^\\r\\n]{10,250})\\s*$"
    );

    @Override
    public void parse(String text, DocumentSuggestionResponseBuilder builder, String fileName) {
        String description = null;
        double confidence = Confidence.NONE;
        String source = "NOT_FOUND";

        if (text != null && !text.trim().isEmpty()) {
            Matcher matcher = DESCRIPTION_LABEL_PATTERN.matcher(text);

            if (matcher.find()) {
                description = normalizeDescription(matcher.group(1));
                confidence = Confidence.HIGH;
                source = "TEXT";
            }

            if (description == null || description.isBlank()) {
                description = findMeaningfulDescription(text);

                if (description != null && !description.isBlank()) {
                    confidence = Confidence.MEDIUM;
                    source = "TEXT";
                }
            }
        }

        if (description == null || description.isBlank()) {
            builder.description(new SuggestionField<>(null, Confidence.NONE, "NOT_FOUND"));
        } else {
            builder.description(new SuggestionField<>(description, confidence, source));
        }
    }

    private String findMeaningfulDescription(String text) {
        String[] lines = text.split("\\r?\\n");

        for (String rawLine : lines) {
            String line = normalizeDescription(rawLine);

            if (isValidDescriptionLine(line)) {
                return line;
            }
        }

        return null;
    }

    private boolean isValidDescriptionLine(String line) {
        if (line == null || line.isBlank()) return false;

        String lower = line.toLowerCase();

        if (line.length() < 15 || line.length() > 250) return false;

        return !lower.contains("cộng hòa")
                && !lower.contains("độc lập")
                && !lower.contains("tự do")
                && !lower.contains("hạnh phúc")
                && !lower.contains("ủy ban nhân dân")
                && !lower.startsWith("ubnd")
                && !lower.startsWith("số:")
                && !lower.startsWith("số ")
                && !lower.startsWith("ngày ")
                && !lower.contains("cơ quan ban hành")
                && !lower.contains("đơn vị ban hành")
                && !lower.contains("người ký")
                && !lower.contains("có hiệu lực")
                && !lower.contains("hết hạn");
    }

    private String normalizeDescription(String value) {
        if (value == null) return "";

        String normalized = value
                .replaceAll("\\s+", " ")
                .replaceAll("^[\\-–—:：\\s]+", "")
                .replaceAll("[\\.;,\\s]+$", "")
                .trim();

        if (normalized.length() > 250) {
            normalized = normalized.substring(0, 250).trim();
        }

        return normalized;
    }
}