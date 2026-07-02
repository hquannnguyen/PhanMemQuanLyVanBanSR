package com.dsems.service.impl;

import com.dsems.dto.DocumentSuggestionResponse;
import com.dsems.service.FileMetadataExtractor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.ooxml.POIXMLProperties;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;

@Service
@Slf4j
public class FileMetadataExtractorImpl implements FileMetadataExtractor {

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
            baseName = baseName.substring(0, dotIndex);
        }

        String suggestedCode = baseName
                .replaceAll("[^\\p{L}\\p{N}_/\\-]", "-") 
                .replaceAll("-{2,}", "-") 
                .replaceAll("^-|-$", "");
        if (suggestedCode.startsWith("-")) {
            suggestedCode = suggestedCode.substring(1);
        }
        if (suggestedCode.endsWith("-")) {
            suggestedCode = suggestedCode.substring(0, suggestedCode.length() - 1);
        }
        String suggestedTitle = baseName;
        LocalDate suggestedIssuedDate = LocalDate.now();
        boolean isImage = false;
        String extractedText = null;

        if (contentType != null) {
            contentType = contentType.toLowerCase();
        }

        if ("pdf".equals(ext) || (contentType != null && contentType.contains("pdf"))) {
            try (InputStream is = file.getInputStream();
                    PDDocument doc = PDDocument.load(is)) {
                PDDocumentInformation info = doc.getDocumentInformation();
                if (info != null) {
                    if (info.getTitle() != null && !info.getTitle().trim().isEmpty()) {
                        suggestedTitle = info.getTitle().trim();
                    }
                    Calendar cal = info.getCreationDate();
                    if (cal != null) {
                        suggestedIssuedDate = cal.getTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
                    }
                }
                try {
                    PDFTextStripper stripper = new PDFTextStripper();
                    extractedText = stripper.getText(doc);
                } catch (Exception te) {
                    log.error("Lỗi trích xuất văn bản từ PDF", te);
                }
            } catch (Exception e) {
                log.error("Lỗi trích xuất metadata từ PDF", e);
            }
        } else if ("docx".equals(ext) || (contentType != null && contentType.contains("word"))
                || (contentType != null && contentType.contains("officedocument.wordprocessingml"))) {
            try (InputStream is = file.getInputStream();
                    XWPFDocument doc = new XWPFDocument(is)) {
                POIXMLProperties.CoreProperties coreProps = doc.getProperties().getCoreProperties();
                if (coreProps != null) {
                    if (coreProps.getTitle() != null && !coreProps.getTitle().trim().isEmpty()) {
                        suggestedTitle = coreProps.getTitle().trim();
                    }
                    Date createdDate = coreProps.getCreated();
                    if (createdDate != null) {
                        suggestedIssuedDate = createdDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
                    }
                }
                try (XWPFWordExtractor extractor = new XWPFWordExtractor(doc)) {
                    extractedText = extractor.getText();
                } catch (Exception te) {
                    log.error("Lỗi trích xuất văn bản từ DOCX", te);
                }
            } catch (Exception e) {
                log.error("Lỗi trích xuất metadata từ DOCX", e);
            }
        } else if (contentType != null && contentType.startsWith("image/")) {
            isImage = true;
        } else if ("png".equals(ext) || "jpg".equals(ext) || "jpeg".equals(ext)) {
            isImage = true;
        }

        DocumentSuggestionResponse.DocumentSuggestionResponseBuilder builder = DocumentSuggestionResponse.builder()
                .code(suggestedCode)
                .title(suggestedTitle)
                .issuedDate(suggestedIssuedDate)
                .isImage(isImage)
                .fileName(originalFilename)
                .storedName(storedName)
                .fileSize(size)
                .mimeType(contentType);

        parseTextMetadata(extractedText, builder);

        return builder.build();
    }

    private void parseTextMetadata(String text, DocumentSuggestionResponse.DocumentSuggestionResponseBuilder builder) {
        if (text == null || text.trim().isEmpty()) {
            return;
        }

        String lowerText = text.toLowerCase();

        // 1. Document Type
        if (lowerText.contains("hợp đồng") || lowerText.contains("hop dong")) {
            builder.documentType("VANBAN");
        } else if (lowerText.contains("quyết định") || lowerText.contains("quyet dinh")) {
            builder.documentType("VANBAN");
        } else if (lowerText.contains("công văn") || lowerText.contains("cong van")) {
            builder.documentType("VANBAN");
        } else {
            builder.documentType("VANBAN");
        }

        // 2. Issuing Org
        String searchRange = text.substring(0, Math.min(text.length(), 2000));
        String[] lines = searchRange.split("\\r?\\n");
        String suggestedOrg = null;
        for (String line : lines) {
            String cleanLine = line.trim();
            String lowerLine = cleanLine.toLowerCase();
            if (lowerLine.contains("công ty cổ phần") || lowerLine.contains("công ty tnhh") ||
                    lowerLine.contains("tập đoàn") || lowerLine.contains("ủy ban nhân dân") ||
                    lowerLine.contains("bộ giáo dục") || lowerLine.contains("trường đại học") ||
                    lowerLine.startsWith("bộ ") || lowerLine.startsWith("sở ") ||
                    lowerLine.contains("ngân hàng") || lowerLine.contains("công ty cp")) {

                if (cleanLine.length() > 5 && cleanLine.length() < 120 && !cleanLine.contains("...")) {
                    suggestedOrg = cleanLine;
                    break;
                }
            }
        }

        // Regex-based org extraction fallback
        String regexOrg = null;
        try {
            java.util.regex.Pattern pOrg = java.util.regex.Pattern
                    .compile("(?:Cơ quan ban hành|Đơn vị|ỦY BAN NHÂN DÂN|SỞ|PHÒNG)[:\\s]*(.*)");
            java.util.regex.Matcher mOrg = pOrg.matcher(text);
            if (mOrg.find()) {
                String fullMatch = mOrg.group(0);
                String captured = mOrg.group(1);
                if (captured != null && !captured.trim().isEmpty()) {
                    if (fullMatch.contains(":") || fullMatch.contains("：") || fullMatch.contains("-")) {
                        regexOrg = captured.trim();
                    } else {
                        regexOrg = fullMatch.trim();
                    }
                }
            }
        } catch (Exception e) {
            log.error("Lỗi trích xuất đơn vị bằng regex", e);
        }

        if (suggestedOrg != null) {
            builder.issuingOrg(suggestedOrg);
            builder.suggestedIssuingOrg(suggestedOrg);
        } else if (regexOrg != null && regexOrg.length() < 120) {
            builder.issuingOrg(regexOrg);
            builder.suggestedIssuingOrg(regexOrg);
        }

        // 3. Date extraction
        java.util.regex.Pattern datePattern = java.util.regex.Pattern.compile(
                "(?:ngày\\s+(\\d{1,2})\\s+tháng\\s+(\\d{1,2})\\s+năm\\s+(\\d{4}))|(\\d{1,2}[/\\-]\\d{1,2}[/\\-]\\d{4})");

        java.util.List<DateMatch> dateMatches = new java.util.ArrayList<>();
        java.util.regex.Matcher matcher = datePattern.matcher(text);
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
                // Ignore
            }
        }

        LocalDate signed = null;
        LocalDate effective = null;
        LocalDate expiration = null;

        if (!dateMatches.isEmpty()) {
            int signedIndex = -1;
            String[] signKeywords = { "ngày ký", "ký ngày", "lập ngày", "ngày lập" };
            for (String kw : signKeywords) {
                signedIndex = lowerText.indexOf(kw);
                if (signedIndex != -1)
                    break;
            }
            if (signedIndex != -1) {
                for (DateMatch dm : dateMatches) {
                    if (dm.start >= signedIndex && (dm.start - signedIndex) < 200) {
                        signed = dm.date;
                        break;
                    }
                }
            }
            if (signed == null) {
                signed = dateMatches.get(0).date;
            }

            int effectiveIndex = -1;
            String[] effKeywords = { "hiệu lực từ ngày", "hiệu lực kể từ ngày", "có hiệu lực từ",
                    "có hiệu lực kể từ ngày", "bắt đầu từ ngày" };
            for (String kw : effKeywords) {
                effectiveIndex = lowerText.indexOf(kw);
                if (effectiveIndex != -1)
                    break;
            }
            if (effectiveIndex != -1) {
                for (DateMatch dm : dateMatches) {
                    if (dm.start >= effectiveIndex && (dm.start - effectiveIndex) < 200) {
                        effective = dm.date;
                        break;
                    }
                }
            }
            if (effective == null) {
                effective = signed;
            }

            int expirationIndex = -1;
            String[] expKeywords = { "hết hạn", "hết hiệu lực", "đến ngày", "đến hết ngày", "thời hạn hợp đồng",
                    "hiệu lực đến" };
            for (String kw : expKeywords) {
                expirationIndex = lowerText.indexOf(kw);
                if (expirationIndex != -1)
                    break;
            }
            if (expirationIndex != -1) {
                for (DateMatch dm : dateMatches) {
                    if (dm.start >= expirationIndex && (dm.start - expirationIndex) < 200) {
                        if (effective == null || dm.date.isAfter(effective)) {
                            expiration = dm.date;
                            break;
                        }
                    }
                }
            }
            if (expiration == null) {
                for (DateMatch dm : dateMatches) {
                    if (dm.date.isAfter(effective)) {
                        expiration = dm.date;
                        break;
                    }
                }
            }
            if (expiration == null && effective != null) {
                expiration = effective.plusYears(1);
            }

            builder.issuedDate(signed);
            builder.effectiveDate(effective);
            builder.expirationDate(expiration);
        } else {
            builder.issuedDate(LocalDate.now());
            builder.effectiveDate(LocalDate.now());
            builder.expirationDate(LocalDate.now().plusYears(1));
        }

        // Enhanced sign and expiry date suggestion
        String regexSignDate = extractDate(text, "(?:ngày|Ngày|Ký ngày|ngày ký|Lập ngày|ngày lập)");
        if (regexSignDate != null) {
            builder.suggestedSignDate(regexSignDate);
        } else if (signed != null) {
            builder.suggestedSignDate(signed.toString());
        }

        String regexExpiryDate = extractDate(text, "(?:hết hạn|có hiệu lực đến|đến ngày|đến hết ngày|hiệu lực đến)");
        if (regexExpiryDate != null) {
            builder.suggestedExpiryDate(regexExpiryDate);
        } else if (expiration != null) {
            builder.suggestedExpiryDate(expiration.toString());
        }

        // 4. Notes / Description
        String suggestedNotes = "";
        for (String line : lines) {
            String cleanLine = line.trim();
            String lowerLine = cleanLine.toLowerCase();
            if (lowerLine.contains("về việc:") || lowerLine.contains("v/v:") ||
                    lowerLine.contains("nội dung:") || lowerLine.contains("chủ đề:")) {
                suggestedNotes = cleanLine;
                break;
            }
        }
        if (suggestedNotes.isEmpty()) {
            for (String line : lines) {
                String cleanLine = line.trim();
                if (cleanLine.length() > 30 &&
                        !cleanLine.startsWith("CỘNG HÒA") &&
                        !cleanLine.startsWith("Độc lập") &&
                        !cleanLine.contains("---") &&
                        !cleanLine.toLowerCase().contains("kính gửi") &&
                        !cleanLine.toLowerCase().contains("công ty")) {
                    suggestedNotes = cleanLine;
                    break;
                }
            }
        }
        if (!suggestedNotes.isEmpty()) {
            builder.notes(suggestedNotes);
        }

        // 5. Sign User
        String suggestedSignUser = null;
        int repIndex = lowerText.indexOf("người ký");
        if (repIndex == -1)
            repIndex = lowerText.indexOf("đại diện");
        if (repIndex == -1)
            repIndex = lowerText.indexOf("giám đốc");
        if (repIndex == -1)
            repIndex = lowerText.indexOf("chủ tịch");
        if (repIndex != -1) {
            String afterRep = text.substring(repIndex, Math.min(text.length(), repIndex + 300));
            String[] repLines = afterRep.split("\\r?\\n");
            for (String rLine : repLines) {
                String clean = rLine.trim();
                if (clean.length() > 3 && clean.length() < 40 &&
                        !clean.toLowerCase().contains("đại diện") &&
                        !clean.toLowerCase().contains("giám đốc") &&
                        !clean.toLowerCase().contains("chủ tịch") &&
                        !clean.toLowerCase().contains("ký") &&
                        !clean.toLowerCase().contains("bên a") &&
                        !clean.toLowerCase().contains("bên b")) {
                    suggestedSignUser = clean;
                    break;
                }
            }
        }
        if (suggestedSignUser != null) {
            builder.signUser(suggestedSignUser);
        }

        // 6. Effective Type
        if (lowerText.contains("bản quét") || lowerText.contains("scan") || lowerText.contains("số hóa")) {
            builder.effectiveType("File số hóa");
        } else if (lowerText.contains("bản gốc") || lowerText.contains("văn bản giấy")) {
            builder.effectiveType("Văn bản giấy");
        } else if (lowerText.contains("điện tử") || lowerText.contains("chữ ký số")) {
            builder.effectiveType("Văn bản điện tử");
        } else {
            builder.effectiveType("File số hóa");
        }

        // 7. Suggested Code from text
        String codeFromText = extractByRegex(text, "(?:Số|Mã số|Số hiệu)[:\\s]*([\\p{L}\\d\\-/.\\_]+)");
        if (codeFromText != null) {
            builder.suggestedCodeFromText(codeFromText);
        }
    }

    private String extractDate(String text, String prefixRegex) {
        if (text == null)
            return null;

        // 1. Try dd/MM/yyyy format first
        try {
            java.util.regex.Pattern p1 = java.util.regex.Pattern
                    .compile(prefixRegex + "\\s*(\\d{1,2}[/\\-]\\d{1,2}[/\\-]\\d{4})");
            java.util.regex.Matcher m1 = p1.matcher(text);
            if (m1.find()) {
                String val = m1.group(1);
                String[] parts = val.split("[/\\-]");
                if (parts.length == 3) {
                    int day = Integer.parseInt(parts[0].trim());
                    int month = Integer.parseInt(parts[1].trim());
                    int year = Integer.parseInt(parts[2].trim());
                    return String.format("%04d-%02d-%02d", year, month, day);
                }
            }
        } catch (Exception e) {
            // ignore
        }

        // 2. Try ngày dd tháng MM năm yyyy format
        try {
            java.util.regex.Pattern p2 = java.util.regex.Pattern
                    .compile(prefixRegex + "\\s*(\\d{1,2})\\s+tháng\\s+(\\d{1,2})\\s+năm\\s+(\\d{4})");
            java.util.regex.Matcher m2 = p2.matcher(text);
            if (m2.find()) {
                int day = Integer.parseInt(m2.group(1).trim());
                int month = Integer.parseInt(m2.group(2).trim());
                int year = Integer.parseInt(m2.group(3).trim());
                return String.format("%04d-%02d-%02d", year, month, day);
            }
        } catch (Exception e) {
            // ignore
        }

        return null;
    }

    private String extractByRegex(String text, String regex) {
        if (text == null)
            return null;
        try {
            java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(regex);
            java.util.regex.Matcher matcher = pattern.matcher(text);
            if (matcher.find()) {
                String val = matcher.group(1);
                if (val != null) {
                    return val.trim();
                }
            }
        } catch (Exception e) {
            log.error("Lỗi extractByRegex", e);
        }
        return null;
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
