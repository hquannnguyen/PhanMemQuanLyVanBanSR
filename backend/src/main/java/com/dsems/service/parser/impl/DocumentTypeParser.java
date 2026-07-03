package com.dsems.service.parser.impl;

import com.dsems.dto.Confidence;
import com.dsems.dto.DocumentSuggestionResponse.DocumentSuggestionResponseBuilder;
import com.dsems.dto.SuggestionField;
import com.dsems.service.parser.DocumentMetadataParser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(70)
@Slf4j
public class DocumentTypeParser implements DocumentMetadataParser {

    @Override
    public void parse(String text, DocumentSuggestionResponseBuilder builder, String fileName) {
        String generalType = "VANBAN";
        double generalConf = Confidence.MEDIUM;
        String generalSource = "DEFAULT";

        String kind = "KHAC";
        double kindConf = Confidence.LOW;
        String kindSource = "DEFAULT";

        if (text != null && !text.trim().isEmpty()) {
            String lowerText = text.toLowerCase();

            // Determine if it is SR
            if (lowerText.contains("service request") || lowerText.contains("yêu cầu dịch vụ") || lowerText.contains("phiếu yêu cầu")) {
                generalType = "SR";
                generalConf = Confidence.HIGH;
                generalSource = "TEXT";
            }

            // Determine document kind
            if (lowerText.contains("hợp đồng") || lowerText.contains("hop dong")) {
                kind = "HOP_DONG";
                kindConf = Confidence.HIGH;
                kindSource = "TEXT";
            } else if (lowerText.contains("quyết định") || lowerText.contains("quyet dinh")) {
                kind = "QUYET_DINH";
                kindConf = Confidence.HIGH;
                kindSource = "TEXT";
            } else if (lowerText.contains("công văn") || lowerText.contains("cong van")) {
                kind = "CONG_VAN";
                kindConf = Confidence.HIGH;
                kindSource = "TEXT";
            } else if (lowerText.contains("thông báo") || lowerText.contains("thong bao")) {
                kind = "THONG_BAO";
                kindConf = Confidence.HIGH;
                kindSource = "TEXT";
            } else if (lowerText.contains("tờ trình") || lowerText.contains("to trinh")) {
                kind = "TO_TRINH";
                kindConf = Confidence.HIGH;
                kindSource = "TEXT";
            } else if (lowerText.contains("biên bản") || lowerText.contains("bien ban")) {
                kind = "BIEN_BAN";
                kindConf = Confidence.HIGH;
                kindSource = "TEXT";
            } else if (lowerText.contains("quy chế") || lowerText.contains("quy che")) {
                kind = "QUY_CHE";
                kindConf = Confidence.HIGH;
                kindSource = "TEXT";
            } else if (lowerText.contains("kế hoạch") || lowerText.contains("ke hoach")) {
                kind = "KE_HOACH";
                kindConf = Confidence.HIGH;
                kindSource = "TEXT";
            }
        }

        // If kind is still KHAC and text is empty, check filename as fallback
        if ("KHAC".equals(kind) && fileName != null) {
            String lowerName = fileName.toLowerCase();
            if (lowerName.contains("hop dong") || lowerName.contains("hop_dong") || lowerName.contains("hợp đồng")) {
                kind = "HOP_DONG";
                kindConf = Confidence.MEDIUM;
                kindSource = "FILENAME";
            } else if (lowerName.contains("quyet dinh") || lowerName.contains("quyet_dinh") || lowerName.contains("quyết định")) {
                kind = "QUYET_DINH";
                kindConf = Confidence.MEDIUM;
                kindSource = "FILENAME";
            } else if (lowerName.contains("cong van") || lowerName.contains("cong_van") || lowerName.contains("công văn")) {
                kind = "CONG_VAN";
                kindConf = Confidence.MEDIUM;
                kindSource = "FILENAME";
            } else if (lowerName.contains("thong bao") || lowerName.contains("thong_bao") || lowerName.contains("thông báo")) {
                kind = "THONG_BAO";
                kindConf = Confidence.MEDIUM;
                kindSource = "FILENAME";
            }
        }

        builder.documentType(new SuggestionField<>(generalType, generalConf, generalSource));
        builder.detectedDocumentKind(new SuggestionField<>(kind, kindConf, kindSource));
    }
}
