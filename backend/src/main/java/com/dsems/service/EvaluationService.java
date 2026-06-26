package com.dsems.service;

import com.dsems.dto.EvaluationFileResponse;
import com.dsems.dto.EvaluationRequest;
import com.dsems.dto.EvaluationResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface EvaluationService {
    List<EvaluationResponse> getByDocument(Long documentId);
    EvaluationResponse create(EvaluationRequest request);
    EvaluationResponse update(Long id, EvaluationRequest request);
    void softDelete(Long id);

    EvaluationFileResponse uploadEvaluationFile(Long reportId, MultipartFile file);
    List<EvaluationFileResponse> getEvaluationFiles(Long reportId);
}
