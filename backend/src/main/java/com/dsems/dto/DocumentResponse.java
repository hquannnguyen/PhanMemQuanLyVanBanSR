package com.dsems.dto;

import com.dsems.entity.DocumentStatus;
import com.dsems.entity.DocumentType;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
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
}

