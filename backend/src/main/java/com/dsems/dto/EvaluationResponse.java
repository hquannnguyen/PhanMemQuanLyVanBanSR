package com.dsems.dto;

import com.dsems.entity.EvaluationConclusion;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class EvaluationResponse {
    private Long id;
    private Long documentId;
    private String documentTitle;
    private LocalDate evaluationDate;
    private String content;
    private EvaluationConclusion conclusion;
    private Long evaluatorId;
    private String evaluatorFullName;
    private LocalDateTime createdAt;
}
