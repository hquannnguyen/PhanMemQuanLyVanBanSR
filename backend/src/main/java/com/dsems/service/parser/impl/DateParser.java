package com.dsems.service.parser.impl;

import com.dsems.dto.Confidence;
import com.dsems.dto.DocumentSuggestionResponse.DocumentSuggestionResponseBuilder;
import com.dsems.dto.SuggestionField;
import com.dsems.service.parser.DocumentMetadataParser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@Order(30)
@Slf4j
public class DateParser implements DocumentMetadataParser {

    private static final Pattern DATE_PATTERN = Pattern.compile(
            "(?i)(?:ngày\\s+(\\d{1,2})\\s+tháng\\s+(\\d{1,2})\\s+năm\\s+(\\d{4}))|(\\d{1,2}[/\\-]\\d{1,2}[/\\-]\\d{4})"
    );

    @Override
    public void parse(String text, DocumentSuggestionResponseBuilder builder, String fileName) {
        if (text == null || text.trim().isEmpty()) {
            builder.signDate(new SuggestionField<>(null, Confidence.NONE, "NOT_FOUND"));
            builder.effectiveDate(new SuggestionField<>(null, Confidence.NONE, "NOT_FOUND"));
            builder.expirationDate(new SuggestionField<>(null, Confidence.NONE, "NOT_FOUND"));
            return;
        }

        String lowerText = text.toLowerCase();
        List<DateMatch> dateMatches = new ArrayList<>();
        Matcher matcher = DATE_PATTERN.matcher(text);
        while (matcher.find()) {
            try {
                LocalDate date = null;
                if (matcher.group(4) != null) {
                    String[] parts = matcher.group(4).split("[/\\-]");
                    int day = Integer.parseInt(parts[0]);
                    int month = Integer.parseInt(parts[1]);
                    int year = Integer.parseInt(parts[2]);
                    date = LocalDate.of(year, month, day);
                } else {
                    int day = Integer.parseInt(matcher.group(1));
                    int month = Integer.parseInt(matcher.group(2));
                    int year = Integer.parseInt(matcher.group(3));
                    date = LocalDate.of(year, month, day);
                }
                if (date != null && date.getYear() > 1990 && date.getYear() < 2100) {
                    dateMatches.add(new DateMatch(date, matcher.start(), matcher.end()));
                }
            } catch (Exception e) {
                // Ignore parsing errors
            }
        }

        if (dateMatches.isEmpty()) {
            builder.signDate(new SuggestionField<>(null, Confidence.NONE, "NOT_FOUND"));
            builder.effectiveDate(new SuggestionField<>(null, Confidence.NONE, "NOT_FOUND"));
            builder.expirationDate(new SuggestionField<>(null, Confidence.NONE, "NOT_FOUND"));
            return;
        }

        // 1. Sign Date
        LocalDate signDate = null;
        double signConfidence = Confidence.NONE;
        String signSource = "NOT_FOUND";

        String[] signKeywords = { "ngày ký", "ký ngày", "lập ngày", "ngày lập" };
        int signIndex = -1;
        for (String kw : signKeywords) {
            signIndex = lowerText.indexOf(kw);
            if (signIndex != -1) {
                break;
            }
        }

        if (signIndex != -1) {
            for (DateMatch dm : dateMatches) {
                if (dm.start >= signIndex && (dm.start - signIndex) < 200) {
                    signDate = dm.date;
                    signConfidence = Confidence.HIGH;
                    signSource = "TEXT";
                    break;
                }
            }
        }

        if (signDate == null) {
            // Fallback to first found date
            signDate = dateMatches.get(0).date;
            signConfidence = Confidence.MEDIUM;
            signSource = "TEXT";
        }

        // 2. Effective Date
        LocalDate effectiveDate = null;
        double effectiveConfidence = Confidence.NONE;
        String effectiveSource = "NOT_FOUND";

        String[] effKeywords = { "hiệu lực từ ngày", "hiệu lực kể từ ngày", "có hiệu lực từ", "có hiệu lực kể từ ngày", "bắt đầu từ ngày" };
        int effectiveIndex = -1;
        for (String kw : effKeywords) {
            effectiveIndex = lowerText.indexOf(kw);
            if (effectiveIndex != -1) {
                break;
            }
        }

        if (effectiveIndex != -1) {
            for (DateMatch dm : dateMatches) {
                if (dm.start >= effectiveIndex && (dm.start - effectiveIndex) < 200) {
                    effectiveDate = dm.date;
                    effectiveConfidence = Confidence.HIGH;
                    effectiveSource = "TEXT";
                    break;
                }
            }
        }

        if (effectiveDate == null) {
            // Fallback to sign date
            effectiveDate = signDate;
            effectiveConfidence = Confidence.MEDIUM;
            effectiveSource = "TEXT";
        }

        // 3. Expiration Date
        LocalDate expirationDate = null;
        double expirationConfidence = Confidence.NONE;
        String expirationSource = "NOT_FOUND";

        String[] expKeywords = { "hết hạn", "hết hiệu lực", "đến ngày", "đến hết ngày", "thời hạn hợp đồng", "hiệu lực đến" };
        int expirationIndex = -1;
        for (String kw : expKeywords) {
            expirationIndex = lowerText.indexOf(kw);
            if (expirationIndex != -1) {
                break;
            }
        }

        if (expirationIndex != -1) {
            for (DateMatch dm : dateMatches) {
                if (dm.start >= expirationIndex && (dm.start - expirationIndex) < 200) {
                    if (effectiveDate == null || dm.date.isAfter(effectiveDate)) {
                        expirationDate = dm.date;
                        expirationConfidence = Confidence.HIGH;
                        expirationSource = "TEXT";
                        break;
                    }
                }
            }
        }

        if (expirationDate == null) {
            // Try to find any date after effective date
            for (DateMatch dm : dateMatches) {
                if (effectiveDate != null && dm.date.isAfter(effectiveDate)) {
                    expirationDate = dm.date;
                    expirationConfidence = Confidence.MEDIUM;
                    expirationSource = "TEXT";
                    break;
                }
            }
        }

        // Output results
        builder.signDate(new SuggestionField<>(signDate, signConfidence, signSource));
        builder.effectiveDate(new SuggestionField<>(effectiveDate, effectiveConfidence, effectiveSource));
        builder.expirationDate(new SuggestionField<>(expirationDate, expirationConfidence, expirationSource));
    }

    private static class DateMatch {
        LocalDate date;
        int start;
        int end;

        DateMatch(LocalDate date, int start, int end) {
            this.date = date;
            this.start = start;
            this.end = end;
        }
    }
}
