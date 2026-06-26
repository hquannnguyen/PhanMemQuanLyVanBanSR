package com.dsems.dto;

import com.dsems.entity.EvaluationConclusion;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.time.LocalDate;

@Data
public class EvaluationRequest {

    @NotNull(message = "ID văn bản không được để trống")
    private Long documentId;

    @NotNull(message = "Ngày đánh giá không được để trống")
    private LocalDate evaluationDate;

    private String content;

    @NotNull(message = "Kết luận không được để trống")
    private EvaluationConclusion conclusion;
}
