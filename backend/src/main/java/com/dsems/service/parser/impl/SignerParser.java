package com.dsems.service.parser.impl;

import com.dsems.dto.Confidence;
import com.dsems.dto.DocumentSuggestionResponse.DocumentSuggestionResponseBuilder;
import com.dsems.dto.SuggestionField;
import com.dsems.service.parser.DocumentMetadataParser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(50)
@Slf4j
public class SignerParser implements DocumentMetadataParser {

    @Override
    public void parse(String text, DocumentSuggestionResponseBuilder builder, String fileName) {
        String signer = null;
        double confidence = Confidence.NONE;
        String source = "NOT_FOUND";

        if (text != null && !text.trim().isEmpty()) {
            String lowerText = text.toLowerCase();
            int repIndex = lowerText.indexOf("người ký");
            if (repIndex == -1) {
                repIndex = lowerText.indexOf("người lập");
            }
            if (repIndex == -1) {
                repIndex = lowerText.indexOf("đại diện");
            }
            if (repIndex == -1) {
                repIndex = lowerText.indexOf("giám đốc");
            }
            if (repIndex == -1) {
                repIndex = lowerText.indexOf("chủ tịch");
            }
            if (repIndex == -1) {
                repIndex = lowerText.indexOf("trưởng phòng");
            }

            if (repIndex != -1) {
                String afterRep = text.substring(repIndex, Math.min(text.length(), repIndex + 300));
                String[] repLines = afterRep.split("\\r?\\n");
                for (String rLine : repLines) {
                    String clean = rLine.trim();
                    String cleanLower = clean.toLowerCase();
                    if (clean.length() > 3 && clean.length() < 40 &&
                            !cleanLower.contains("đại diện") &&
                            !cleanLower.contains("giám đốc") &&
                            !cleanLower.contains("chủ tịch") &&
                            !cleanLower.contains("trưởng phòng") &&
                            !cleanLower.contains("người ký") &&
                            !cleanLower.contains("người lập") &&
                            !cleanLower.contains("ký tên") &&
                            !cleanLower.contains("bên a") &&
                            !cleanLower.contains("bên b") &&
                            !cleanLower.contains("chức vụ")) {
                        signer = clean;
                        confidence = Confidence.HIGH;
                        source = "TEXT";
                        break;
                    }
                }
            }
        }

        if (signer == null || signer.trim().isEmpty()) {
            builder.signUser(new SuggestionField<>(null, Confidence.NONE, "NOT_FOUND"));
        } else {
            builder.signUser(new SuggestionField<>(signer, confidence, source));
        }
    }
}
