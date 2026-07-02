package com.dsems.controller;

import com.dsems.annotation.AuditAction;
import com.dsems.dto.ApiResponse;
import com.dsems.dto.EvaluationFileResponse;
import com.dsems.dto.EvaluationRequest;
import com.dsems.dto.EvaluationResponse;
import com.dsems.service.EvaluationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import com.dsems.config.EndpointConfig;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping(EndpointConfig.EVALUATIONS_BASE)
public class EvaluationController {

    private final EvaluationService evaluationService;

    public EvaluationController(EvaluationService evaluationService) {
        this.evaluationService = evaluationService;
    }

    @GetMapping("/document/{documentId}")
    @AuditAction(action = "VIEW_DOCUMENT_EVALUATIONS", entityType = "EVALUATION")
    public ResponseEntity<ApiResponse<List<EvaluationResponse>>> getByDocument(@PathVariable Long documentId) {
        List<EvaluationResponse> responses = evaluationService.getByDocument(documentId);
        return ResponseEntity.ok(ApiResponse.success(responses, "Lấy danh sách biên bản đánh giá thành công"));
    }

    @PostMapping
    @AuditAction(action = "CREATE_EVALUATION", entityType = "EVALUATION")
    public ResponseEntity<ApiResponse<EvaluationResponse>> create(@Valid @RequestBody EvaluationRequest request) {
        EvaluationResponse response = evaluationService.create(request);
        return ResponseEntity.ok(ApiResponse.success(response, "Tạo biên bản đánh giá thành công"));
    }

    @PutMapping("/{id}")
    @AuditAction(action = "UPDATE_EVALUATION", entityType = "EVALUATION")
    public ResponseEntity<ApiResponse<EvaluationResponse>> update(
            @PathVariable Long id, @Valid @RequestBody EvaluationRequest request) {
        EvaluationResponse response = evaluationService.update(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Cập nhật biên bản đánh giá thành công"));
    }

    @DeleteMapping("/{id}")
    @AuditAction(action = "DELETE_EVALUATION", entityType = "EVALUATION")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        evaluationService.softDelete(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Xoá biên bản đánh giá thành công"));
    }

    @PostMapping("/{id}/files")
    @AuditAction(action = "UPLOAD_EVALUATION_FILE", entityType = "EVALUATION")
    public ResponseEntity<ApiResponse<EvaluationFileResponse>> uploadFile(
            @PathVariable Long id, @RequestParam("file") MultipartFile file) {
        EvaluationFileResponse response = evaluationService.uploadEvaluationFile(id, file);
        return ResponseEntity.ok(ApiResponse.success(response, "Tải lên file đính kèm biên bản thành công"));
    }

    @GetMapping("/{id}/files")
    public ResponseEntity<ApiResponse<List<EvaluationFileResponse>>> getFiles(@PathVariable Long id) {
        List<EvaluationFileResponse> files = evaluationService.getEvaluationFiles(id);
        return ResponseEntity.ok(ApiResponse.success(files, "Lấy danh sách file đính kèm biên bản thành công"));
    }
}
