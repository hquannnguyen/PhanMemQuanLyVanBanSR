package com.dsems.dto;

import com.dsems.enums.DocumentStatus;
import com.dsems.enums.DocumentType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentResponse {
    private Long id;
    private String code;
    private String title;
    private DocumentType documentType;
    private LocalDate issuedDate;
    private LocalDate effectiveDate;
    private LocalDate expirationDate;
    private DocumentStatus status;
    private String issuingOrg;
    private String notes;
    private Long categoryId;
    private String categoryName;
    private Long responsibleUserId;
    private String responsibleFullName;
    private String createdByUsername;
    private LocalDateTime createdAt;
    private String updatedByUsername;
    private LocalDateTime updatedAt;
    private Integer alertDays;
    private Integer daysLeft;
    private Boolean isExpiring;
    private Boolean isCritical;
    private NextMilestoneDto nextMilestone;
    private String signUser;
    private String effectiveType;
}

