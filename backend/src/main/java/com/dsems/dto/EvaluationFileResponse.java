package com.dsems.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class EvaluationFileResponse {
    private Long id;
    private String fileName;
    private String storedName;
    private Long fileSize;
    private String mimeType;
    private String uploadedByUsername;
    private LocalDateTime uploadedAt;
}
