package com.dsems.dto;

import com.dsems.entity.DocumentStatus;
import com.dsems.entity.DocumentType;
import lombok.Data;

@Data
public class DocumentFilter {
    private String search;
    private Long categoryId;
    private DocumentStatus status;
    private DocumentType documentType;
}
