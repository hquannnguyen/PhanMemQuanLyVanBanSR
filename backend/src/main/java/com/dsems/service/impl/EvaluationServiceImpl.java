package com.dsems.service.impl;

import com.dsems.dto.EvaluationFileResponse;
import com.dsems.dto.EvaluationRequest;
import com.dsems.dto.EvaluationResponse;
import com.dsems.entity.*;
import com.dsems.exception.BusinessException;
import com.dsems.exception.ExceptionMessages;
import com.dsems.exception.NotFoundException;
import com.dsems.repository.DocumentRepository;
import com.dsems.repository.EvaluationFileRepository;
import com.dsems.repository.EvaluationReportRepository;
import com.dsems.repository.UserRepository;
import com.dsems.service.EvaluationService;
import com.dsems.service.FileStorageService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.dsems.annotation.Audit;
import com.dsems.enums.AuditAction;
import com.dsems.enums.AuditModule;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class EvaluationServiceImpl implements EvaluationService {

    private final EvaluationReportRepository evaluationReportRepository;
    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final EvaluationFileRepository evaluationFileRepository;
    private final FileStorageService fileStorageService;

    public EvaluationServiceImpl(EvaluationReportRepository evaluationReportRepository,
                                 DocumentRepository documentRepository,
                                 UserRepository userRepository,
                                 EvaluationFileRepository evaluationFileRepository,
                                 FileStorageService fileStorageService) {
        this.evaluationReportRepository = evaluationReportRepository;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.evaluationFileRepository = evaluationFileRepository;
        this.fileStorageService = fileStorageService;
    }

    @Override
    public List<EvaluationResponse> getByDocument(Long documentId) {
        if (!documentRepository.existsById(documentId)) {
            throw new NotFoundException(String.format(ExceptionMessages.DOCUMENT_NOT_FOUND, documentId));
        }
        List<EvaluationReport> reports = evaluationReportRepository.findByDocumentIdAndIsDeletedFalse(documentId);
        return reports.stream().map(this::mapToResponse).toList();
    }

    @Override
    @Transactional
    @Audit(action = AuditAction.CREATE, module = AuditModule.EVALUATION, description = "Tạo biên bản đánh giá")
    public EvaluationResponse create(EvaluationRequest request) {
        Document doc = documentRepository.findByIdAndIsDeletedFalse(request.getDocumentId())
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.DOCUMENT_NOT_FOUND, request.getDocumentId())));

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElse(null);

        // Phân quyền: USER chỉ tạo/sửa biên bản của văn bản mình phụ trách
        checkPermission(doc, currentUser);

        EvaluationReport report = EvaluationReport.builder()
                .document(doc)
                .evaluationDate(request.getEvaluationDate())
                .content(request.getContent())
                .conclusion(request.getConclusion())
                .evaluator(currentUser)
                .createdBy(currentUser)
                .createdAt(LocalDateTime.now())
                .updatedBy(currentUser)
                .updatedAt(LocalDateTime.now())
                .isDeleted(false)
                .build();

        EvaluationReport saved = evaluationReportRepository.save(report);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    @Audit(action = AuditAction.UPDATE, module = AuditModule.EVALUATION, description = "Cập nhật biên bản đánh giá")
    public EvaluationResponse update(Long id, EvaluationRequest request) {
        EvaluationReport report = evaluationReportRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.EVALUATION_NOT_FOUND, id)));

        Document doc = report.getDocument();

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElse(null);

        // Phân quyền: USER chỉ tạo/sửa biên bản của văn bản mình phụ trách
        checkPermission(doc, currentUser);

        report.setEvaluationDate(request.getEvaluationDate());
        report.setContent(request.getContent());
        report.setConclusion(request.getConclusion());
        report.setUpdatedBy(currentUser);
        report.setUpdatedAt(LocalDateTime.now());

        EvaluationReport saved = evaluationReportRepository.save(report);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    @Audit(action = AuditAction.DELETE, module = AuditModule.EVALUATION, description = "Xóa biên bản đánh giá")
    public void softDelete(Long id) {
        EvaluationReport report = evaluationReportRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.EVALUATION_NOT_FOUND, id)));

        Document doc = report.getDocument();

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElse(null);

        // Phân quyền: USER chỉ tạo/sửa biên bản của văn bản mình phụ trách
        checkPermission(doc, currentUser);

        report.setDeleted(true);
        report.setDeletedAt(LocalDateTime.now());
        report.setDeletedBy(currentUser);

        evaluationReportRepository.save(report);
    }

    @Override
    @Transactional
    @Audit(action = AuditAction.UPLOAD, module = AuditModule.EVALUATION, description = "Tải lên tài liệu đính kèm biên bản đánh giá")
    public EvaluationFileResponse uploadEvaluationFile(Long reportId, MultipartFile file) {
        EvaluationReport report = evaluationReportRepository.findByIdAndIsDeletedFalse(reportId)
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.EVALUATION_NOT_FOUND, reportId)));

        Document doc = report.getDocument();

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElse(null);

        // Phân quyền: USER chỉ tạo/sửa biên bản của văn bản mình phụ trách
        checkPermission(doc, currentUser);

        String storedName = fileStorageService.storeFile(file);

        EvaluationFile evaluationFile = EvaluationFile.builder()
                .report(report)
                .fileName(file.getOriginalFilename())
                .storedName(storedName)
                .filePath("./uploads/" + storedName)
                .fileSize(file.getSize())
                .mimeType(file.getContentType())
                .uploadedBy(currentUser)
                .uploadedAt(LocalDateTime.now())
                .build();

        EvaluationFile saved = evaluationFileRepository.save(evaluationFile);
        return mapToFileResponse(saved);
    }

    @Override
    public List<EvaluationFileResponse> getEvaluationFiles(Long reportId) {
        if (!evaluationReportRepository.existsById(reportId)) {
            throw new NotFoundException(String.format(ExceptionMessages.EVALUATION_NOT_FOUND, reportId));
        }
        List<EvaluationFile> files = evaluationFileRepository.findByReportId(reportId);
        return files.stream().map(this::mapToFileResponse).toList();
    }

    private void checkPermission(Document doc, User currentUser) {
        if (currentUser == null) {
            throw new AccessDeniedException(ExceptionMessages.ACCESS_DENIED_GENERIC);
        }
        boolean isAdminOrManager = currentUser.getRoles().stream()
                .anyMatch(r -> r.getRoleName().equals("ROLE_ADMIN") || r.getRoleName().equals("ROLE_MANAGER"));
        if (isAdminOrManager) {
            return;
        }

        if (doc.getResponsibleUser() == null || !doc.getResponsibleUser().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException(ExceptionMessages.ACCESS_DENIED_NOT_RESPONSIBLE);
        }
    }

    private EvaluationResponse mapToResponse(EvaluationReport report) {
        if (report == null) return null;
        return EvaluationResponse.builder()
                .id(report.getId())
                .documentId(report.getDocument() != null ? report.getDocument().getId() : null)
                .documentTitle(report.getDocument() != null ? report.getDocument().getTitle() : null)
                .evaluationDate(report.getEvaluationDate())
                .content(report.getContent())
                .conclusion(report.getConclusion())
                .evaluatorId(report.getEvaluator() != null ? report.getEvaluator().getId() : null)
                .evaluatorFullName(report.getEvaluator() != null ? report.getEvaluator().getFullName() : null)
                .createdAt(report.getCreatedAt())
                .build();
    }

    private EvaluationFileResponse mapToFileResponse(EvaluationFile ef) {
        if (ef == null) return null;
        return EvaluationFileResponse.builder()
                .id(ef.getId())
                .fileName(ef.getFileName())
                .storedName(ef.getStoredName())
                .fileSize(ef.getFileSize())
                .mimeType(ef.getMimeType())
                .uploadedByUsername(ef.getUploadedBy() != null ? ef.getUploadedBy().getUsername() : null)
                .uploadedAt(ef.getUploadedAt())
                .build();
    }
}
