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
    private SuggestionField<String> code;
    private SuggestionField<String> title;
    private SuggestionField<LocalDate> signDate;
    private SuggestionField<LocalDate> effectiveDate;
    private SuggestionField<LocalDate> expirationDate;
    private SuggestionField<String> issuingOrg;
    private SuggestionField<String> signUser;
    private SuggestionField<String> effectiveType;
    private SuggestionField<String> documentType;
    private SuggestionField<String> detectedDocumentKind;
    private SuggestionField<String> description;
    // File details to be used when creating the document
    private boolean isImage;
    private String fileName;
    private String storedName;
    private Long fileSize;
    private String mimeType;

    // Log and debug metadata
    private Boolean ocrUsed;
    private Integer extractedTextLength;
    private String extractorName;
}
