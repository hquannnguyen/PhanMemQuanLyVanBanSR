package com.dsems.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentSuggestionResponse {
    private String code;
    private String title;
    private LocalDate issuedDate;
    private boolean isImage;
    
    private String notes;
    private LocalDate effectiveDate;
    private LocalDate expirationDate;
    private String issuingOrg;
    private String signUser;
    private String effectiveType;
    private String documentType;
    
    // File details to be used when creating the document
    private String fileName;
    private String storedName;
    private Long fileSize;
    private String mimeType;

    // Enhanced text extraction suggestions
    private String suggestedSignDate;      // Ngày ký gợi ý (yyyy-MM-dd)
    private String suggestedExpiryDate;    // Ngày hết hạn gợi ý
    private String suggestedIssuingOrg;    // Đơn vị ban hành gợi ý
    private String suggestedCodeFromText;  // Mã văn bản trích xuất từ text (ưu tiên hơn code từ tên file)
}
