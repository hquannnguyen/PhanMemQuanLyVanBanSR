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

    /**
     * Ưu tiên bắt các dòng có nhãn rõ ràng:
     * Cơ quan ban hành: ...
     * Đơn vị ban hành: ...
     * Đơn vị: ...
     *
     * [^\r\n]+ để tránh regex ăn sang dòng tiếp theo.
     */
    private static final Pattern ORG_LABEL_PATTERN = Pattern.compile(
            "(?im)^\\s*(?:Cơ quan ban hành|Đơn vị ban hành|Đơn vị)\\s*[:：]\\s*([^\\r\\n]+)\\s*$"
    );

    /**
     * Fallback bắt các dòng tổ chức độc lập trong toàn văn.
     */
    private static final Pattern ORG_KEYWORD_PATTERN = Pattern.compile(
            "(?im)^\\s*((?:ỦY BAN NHÂN DÂN|UBND|SỞ|PHÒNG|BỘ|CÔNG TY|TẬP ĐOÀN|TRƯỜNG|NGÂN HÀNG)[^\\r\\n]{3,120})\\s*$"
    );

    @Override
    public void parse(String text, DocumentSuggestionResponseBuilder builder, String fileName) {
        String org = null;
        double confidence = Confidence.NONE;
        String source = "NOT_FOUND";

        if (text != null && !text.trim().isEmpty()) {
            // 1. Ưu tiên dòng có nhãn rõ ràng: Cơ quan ban hành / Đơn vị ban hành
            Matcher labelMatcher = ORG_LABEL_PATTERN.matcher(text);
            if (labelMatcher.find()) {
                String captured = normalizeOrg(labelMatcher.group(1));

                if (isValidOrg(captured)) {
                    org = captured;
                    confidence = Confidence.HIGH;
                    source = "TEXT";
                }
            }

            // 2. Nếu chưa có, quét layout 15 dòng đầu
            if (org == null) {
                String[] lines = text.split("\\r?\\n");
                int maxLines = Math.min(lines.length, 15);

                for (int i = 0; i < maxLines; i++) {
                    String cleanLine = normalizeOrg(lines[i]);
                    String lowerLine = cleanLine.toLowerCase();

                    if (shouldSkipOrgLine(cleanLine)) {
                        continue;
                    }

                    if (isOrganizationLine(lowerLine)) {
                        org = cleanLine;
                        confidence = Confidence.HIGH;
                        source = "TEXT";
                        break;
                    }
                }
            }

            // 3. Fallback: tìm dòng tổ chức trong toàn văn
            if (org == null) {
                Matcher keywordMatcher = ORG_KEYWORD_PATTERN.matcher(text);
                while (keywordMatcher.find()) {
                    String captured = normalizeOrg(keywordMatcher.group(1));

                    if (isValidOrg(captured) && !shouldSkipOrgLine(captured)) {
                        org = captured;
                        confidence = Confidence.MEDIUM;
                        source = "TEXT";
                        break;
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

    private boolean isOrganizationLine(String lowerLine) {
        return lowerLine.contains("công ty cổ phần")
                || lowerLine.contains("công ty tnhh")
                || lowerLine.contains("công ty cp")
                || lowerLine.contains("tập đoàn")
                || lowerLine.contains("ủy ban nhân dân")
                || lowerLine.startsWith("ubnd")
                || lowerLine.startsWith("bộ ")
                || lowerLine.contains("bộ giáo dục")
                || lowerLine.startsWith("sở ")
                || lowerLine.startsWith("phòng ")
                || lowerLine.contains("ngân hàng")
                || lowerLine.contains("trường đại học")
                || lowerLine.startsWith("trường ");
    }

    private boolean shouldSkipOrgLine(String line) {
        if (line == null || line.isBlank()) {
            return true;
        }

        String lower = line.toLowerCase();

        return lower.contains("cộng hòa")
                || lower.contains("độc lập")
                || lower.contains("tự do")
                || lower.contains("hạnh phúc")
                || lower.contains("quốc hiệu")
                || lower.contains("tiêu ngữ")
                || line.contains("---")
                || line.contains("...")
                || line.length() <= 5
                || line.length() >= 120;
    }

    private boolean isValidOrg(String value) {
        return value != null
                && !value.isBlank()
                && value.length() > 5
                && value.length() < 120;
    }

    private String normalizeOrg(String value) {
        if (value == null) {
            return "";
        }

        return value
                .replaceAll("\\s+", " ")
                .replaceAll("^[\\-–—:：\\s]+", "")
                .replaceAll("[\\.;,\\s]+$", "")
                .trim();
    }
}