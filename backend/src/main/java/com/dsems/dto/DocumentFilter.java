package com.dsems.dto;

import com.dsems.enums.DocumentStatus;
import com.dsems.enums.DocumentType;
import lombok.Data;

@Data
public class DocumentFilter {
    private String search;
    private String code;
    private String title;
    private Long categoryId;
    private String status;
    private DocumentType documentType;
    private Long responsibleUserId;
}
