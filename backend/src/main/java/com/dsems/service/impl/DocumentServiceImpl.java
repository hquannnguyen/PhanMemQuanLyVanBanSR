package com.dsems.service.impl;

import com.dsems.dto.DocumentFileResponse;
import com.dsems.dto.DocumentFilter;
import com.dsems.dto.DocumentRequest;
import com.dsems.dto.DocumentResponse;
import com.dsems.dto.NextMilestoneDto;
import com.dsems.entity.*;
import com.dsems.exception.BusinessException;
import com.dsems.exception.ExceptionMessages;
import com.dsems.exception.NotFoundException;
import com.dsems.repository.CategoryRepository;
import com.dsems.repository.DocumentFileRepository;
import com.dsems.repository.DocumentRepository;
import com.dsems.repository.UserRepository;
import com.dsems.service.AlertConfigService;
import com.dsems.service.DocumentService;
import com.dsems.service.FileStorageService;
import jakarta.persistence.criteria.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class DocumentServiceImpl implements DocumentService {

    private final DocumentRepository documentRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final DocumentFileRepository documentFileRepository;
    private final FileStorageService fileStorageService;
    private final AlertConfigService alertConfigService;
    private final com.dsems.repository.AlertConfigRepository alertConfigRepository;
    private final com.dsems.service.FileMetadataExtractor fileMetadataExtractor;

    public DocumentServiceImpl(DocumentRepository documentRepository,
                               CategoryRepository categoryRepository,
                               UserRepository userRepository,
                               DocumentFileRepository documentFileRepository,
                               FileStorageService fileStorageService,
                               AlertConfigService alertConfigService,
                               com.dsems.repository.AlertConfigRepository alertConfigRepository,
                               com.dsems.service.FileMetadataExtractor fileMetadataExtractor) {
        this.documentRepository = documentRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.documentFileRepository = documentFileRepository;
        this.fileStorageService = fileStorageService;
        this.alertConfigService = alertConfigService;
        this.alertConfigRepository = alertConfigRepository;
        this.fileMetadataExtractor = fileMetadataExtractor;
    }

    @Override
    public Page<DocumentResponse> getDocuments(DocumentFilter filter, Pageable pageable) {
        Specification<Document> spec = buildSpecification(filter);
        Page<Document> docs = documentRepository.findAll(spec, pageable);
        return docs.map(this::mapToResponse);
    }

    @Override
    public DocumentResponse getById(Long id) {
        Document doc = documentRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.DOCUMENT_NOT_FOUND, id)));
        return mapToResponse(doc);
    }

    @Override
    @Transactional
    public DocumentResponse create(DocumentRequest request) {
        // BR-01: unique code case-insensitive
        if (documentRepository.existsByCodeIgnoreCaseAndIsDeletedFalse(request.getCode())) {
            throw new BusinessException(ExceptionMessages.DOCUMENT_CODE_EXIST);
        }

        // BR-02: expiration_date > effective_date
        if (request.getEffectiveDate() != null && !request.getExpirationDate().isAfter(request.getEffectiveDate())) {
            throw new BusinessException(ExceptionMessages.DOCUMENT_DATE_INVALID);
        }

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.CATEGORY_NOT_FOUND, request.getCategoryId())));
        if (category.isDeleted()) {
            throw new BusinessException(ExceptionMessages.DOCUMENT_CATEGORY_DELETED);
        }

        User responsibleUser = null;
        if (request.getResponsibleUserId() != null) {
            responsibleUser = userRepository.findById(request.getResponsibleUserId())
                    .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.DOCUMENT_RESPONSIBLE_NOT_FOUND, request.getResponsibleUserId())));
            if (!responsibleUser.isEnabled()) {
                throw new BusinessException(ExceptionMessages.DOCUMENT_RESPONSIBLE_DISABLED);
            }
        }

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElse(null);

        Document doc = Document.builder()
                .code(request.getCode())
                .title(request.getTitle())
                .documentType(request.getDocumentType())
                .issuedDate(request.getIssuedDate())
                .effectiveDate(request.getEffectiveDate())
                .expirationDate(request.getExpirationDate())
                .issuingOrg(request.getIssuingOrg())
                .notes(request.getNotes())
                .category(category)
                .responsibleUser(responsibleUser)
                .createdBy(currentUser)
                .createdAt(LocalDateTime.now())
                .updatedBy(currentUser)
                .updatedAt(LocalDateTime.now())
                .isDeleted(false)
                .build();

        // Tính trạng thái tài liệu
        doc.setStatus(calculateStatus(doc));

        Document saved = documentRepository.save(doc);

        if (request.getAttachments() != null && !request.getAttachments().isEmpty()) {
            for (DocumentRequest.AttachmentDto att : request.getAttachments()) {
                if (att.getStoredName() != null && !att.getStoredName().trim().isEmpty()) {
                    DocumentFile documentFile = DocumentFile.builder()
                            .document(saved)
                            .fileName(att.getFileName())
                            .storedName(att.getStoredName())
                            .filePath(storagePathStr() + "/" + att.getStoredName())
                            .fileSize(att.getFileSize())
                            .mimeType(att.getMimeType())
                            .uploadedBy(currentUser)
                            .uploadedAt(LocalDateTime.now())
                            .build();
                    documentFileRepository.save(documentFile);
                }
            }
        } else if (request.getAttachmentStoredName() != null && !request.getAttachmentStoredName().trim().isEmpty()) {
            DocumentFile documentFile = DocumentFile.builder()
                    .document(saved)
                    .fileName(request.getAttachmentFileName())
                    .storedName(request.getAttachmentStoredName())
                    .filePath(storagePathStr() + "/" + request.getAttachmentStoredName())
                    .fileSize(request.getAttachmentFileSize())
                    .mimeType(request.getAttachmentMimeType())
                    .uploadedBy(currentUser)
                    .uploadedAt(LocalDateTime.now())
                    .build();
            documentFileRepository.save(documentFile);
        }

        if (request.getAlertDays() != null) {
            com.dsems.entity.AlertConfig alertConfig = alertConfigRepository.findByDocumentId(saved.getId())
                    .orElseGet(() -> com.dsems.entity.AlertConfig.builder()
                            .configType(com.dsems.entity.AlertConfigType.DOCUMENT)
                            .document(saved)
                            .build());
            alertConfig.setAlertDays(request.getAlertDays());
            alertConfigRepository.save(alertConfig);
        }

        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public DocumentResponse update(Long id, DocumentRequest request) {
        Document doc = documentRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.DOCUMENT_NOT_FOUND, id)));

        // BR-01: unique code case-insensitive
        if (documentRepository.existsByCodeIgnoreCaseAndIdNotAndIsDeletedFalse(request.getCode(), id)) {
            throw new BusinessException(ExceptionMessages.DOCUMENT_CODE_EXIST);
        }

        // BR-02: expiration_date > effective_date
        if (request.getEffectiveDate() != null && !request.getExpirationDate().isAfter(request.getEffectiveDate())) {
            throw new BusinessException(ExceptionMessages.DOCUMENT_DATE_INVALID);
        }

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.CATEGORY_NOT_FOUND, request.getCategoryId())));
        if (category.isDeleted()) {
            throw new BusinessException(ExceptionMessages.DOCUMENT_CATEGORY_DELETED);
        }

        User responsibleUser = null;
        if (request.getResponsibleUserId() != null) {
            responsibleUser = userRepository.findById(request.getResponsibleUserId())
                    .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.DOCUMENT_RESPONSIBLE_NOT_FOUND, request.getResponsibleUserId())));
            if (!responsibleUser.isEnabled()) {
                throw new BusinessException(ExceptionMessages.DOCUMENT_RESPONSIBLE_DISABLED);
            }
        }

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElse(null);

        doc.setCode(request.getCode());
        doc.setTitle(request.getTitle());
        doc.setDocumentType(request.getDocumentType());
        doc.setIssuedDate(request.getIssuedDate());
        doc.setEffectiveDate(request.getEffectiveDate());
        doc.setExpirationDate(request.getExpirationDate());
        doc.setIssuingOrg(request.getIssuingOrg());
        doc.setNotes(request.getNotes());
        doc.setCategory(category);
        doc.setResponsibleUser(responsibleUser);
        doc.setUpdatedBy(currentUser);
        doc.setUpdatedAt(LocalDateTime.now());

        // Tính trạng thái tài liệu
        doc.setStatus(calculateStatus(doc));

        Document saved = documentRepository.save(doc);

        if (request.getAlertDays() != null) {
            com.dsems.entity.AlertConfig alertConfig = alertConfigRepository.findByDocumentId(saved.getId())
                    .orElseGet(() -> com.dsems.entity.AlertConfig.builder()
                            .configType(com.dsems.entity.AlertConfigType.DOCUMENT)
                            .document(saved)
                            .build());
            alertConfig.setAlertDays(request.getAlertDays());
            alertConfigRepository.save(alertConfig);
        } else {
            alertConfigRepository.findByDocumentId(saved.getId())
                    .ifPresent(alertConfigRepository::delete);
        }

        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public void softDelete(Long id) {
        Document doc = documentRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.DOCUMENT_NOT_FOUND, id)));

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElse(null);

        doc.setDeleted(true);
        doc.setDeletedAt(LocalDateTime.now());
        doc.setDeletedBy(currentUser);

        documentRepository.save(doc);
    }

    @Override
    @Transactional
    public DocumentResponse renew(Long id, com.dsems.dto.DocumentRenewRequest request) {
        Document doc = documentRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.DOCUMENT_NOT_FOUND, id)));

        if (!request.getExpirationDate().isAfter(request.getEffectiveDate())) {
            throw new BusinessException(ExceptionMessages.DOCUMENT_NEW_DATE_INVALID);
        }

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElse(null);

        doc.setEffectiveDate(request.getEffectiveDate());
        doc.setExpirationDate(request.getExpirationDate());
        doc.setStatus(calculateStatus(doc));
        doc.setUpdatedBy(currentUser);
        doc.setUpdatedAt(LocalDateTime.now());

        Document saved = documentRepository.save(doc);
        return mapToResponse(saved);
    }

    @Override
    public boolean existsByCode(String code, Long excludeId) {
        if (excludeId != null) {
            return documentRepository.existsByCodeIgnoreCaseAndIdNotAndIsDeletedFalse(code, excludeId);
        }
        return documentRepository.existsByCodeIgnoreCaseAndIsDeletedFalse(code);
    }

    @Override
    public DocumentStatus calculateStatus(Document doc) {
        LocalDate now = LocalDate.now();

        if (doc.getEffectiveDate() != null && now.isBefore(doc.getEffectiveDate())) {
            return DocumentStatus.UPCOMING;
        }

        if (doc.getExpirationDate() != null && now.isAfter(doc.getExpirationDate())) {
            return DocumentStatus.EXPIRED;
        }

        return DocumentStatus.ACTIVE;
    }


    @Override
    @Transactional
    public DocumentFileResponse uploadDocumentFile(Long id, MultipartFile file) {
        Document doc = documentRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.DOCUMENT_NOT_FOUND, id)));

        String storedName = fileStorageService.storeFile(file);
        
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElse(null);

        DocumentFile documentFile = DocumentFile.builder()
                .document(doc)
                .fileName(file.getOriginalFilename())
                .storedName(storedName)
                .filePath(storagePathStr() + "/" + storedName)
                .fileSize(file.getSize())
                .mimeType(file.getContentType())
                .uploadedBy(currentUser)
                .uploadedAt(LocalDateTime.now())
                .build();

        DocumentFile saved = documentFileRepository.save(documentFile);
        return mapToFileResponse(saved);
    }

    @Override
    public List<DocumentFileResponse> getDocumentFiles(Long id) {
        if (!documentRepository.existsById(id)) {
            throw new NotFoundException(String.format(ExceptionMessages.DOCUMENT_NOT_FOUND, id));
        }
        List<DocumentFile> files = documentFileRepository.findByDocumentId(id);
        return files.stream().map(this::mapToFileResponse).toList();
    }

    @Override
    @Transactional
    public void deleteDocumentFile(Long fileId) {
        DocumentFile docFile = documentFileRepository.findById(fileId)
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.DOCUMENT_FILE_NOT_FOUND, fileId)));

        try {
            fileStorageService.deleteFile(docFile.getStoredName());
        } catch (Exception e) {
            log.error("Lỗi khi xóa file vật lý: {}", docFile.getStoredName(), e);
        }

        documentFileRepository.delete(docFile);
    }

    private String storagePathStr() {
        return "./uploads";
    }

    private Specification<Document> buildSpecification(DocumentFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.equal(root.get("isDeleted"), false));

            if (filter.getSearch() != null && !filter.getSearch().trim().isEmpty()) {
                String searchPattern = "%" + filter.getSearch().trim().toLowerCase() + "%";
                Predicate titlePredicate = cb.like(cb.lower(root.get("title")), searchPattern);
                Predicate codePredicate = cb.like(cb.lower(root.get("code")), searchPattern);
                predicates.add(cb.or(titlePredicate, codePredicate));
            }

            if (filter.getCode() != null && !filter.getCode().trim().isEmpty()) {
                String codePattern = "%" + filter.getCode().trim().toLowerCase() + "%";
                predicates.add(cb.like(cb.lower(root.get("code")), codePattern));
            }

            if (filter.getTitle() != null && !filter.getTitle().trim().isEmpty()) {
                String titlePattern = "%" + filter.getTitle().trim().toLowerCase() + "%";
                predicates.add(cb.like(cb.lower(root.get("title")), titlePattern));
            }

            if (filter.getCategoryId() != null) {
                predicates.add(cb.equal(root.get("category").get("id"), filter.getCategoryId()));
            }

            if (filter.getStatus() != null && !filter.getStatus().trim().isEmpty()) {
                String statusStr = filter.getStatus().trim().toUpperCase();
                if ("EXPIRING".equals(statusStr)) {
                    predicates.add(cb.equal(root.get("status"), DocumentStatus.ACTIVE));
                    predicates.add(cb.isNotNull(root.get("expirationDate")));
                    
                    Subquery<Integer> docSub = query.subquery(Integer.class);
                    Root<AlertConfig> docRoot = docSub.from(AlertConfig.class);
                    docSub.select(docRoot.get("alertDays"))
                          .where(cb.equal(docRoot.get("document").get("id"), root.get("id")));

                    Subquery<Integer> catSub = query.subquery(Integer.class);
                    Root<AlertConfig> catRoot = catSub.from(AlertConfig.class);
                    catSub.select(catRoot.get("alertDays"))
                          .where(cb.equal(catRoot.get("category").get("id"), root.get("category").get("id")));

                    Subquery<Integer> globSub = query.subquery(Integer.class);
                    Root<AlertConfig> globRoot = globSub.from(AlertConfig.class);
                    globSub.select(globRoot.get("alertDays"))
                           .where(cb.equal(globRoot.get("configType"), AlertConfigType.GLOBAL));

                    Expression<Integer> effectiveAlertDays = cb.<Integer>coalesce()
                        .value(docSub)
                        .value(catSub)
                        .value(globSub);

                    Expression<Integer> daysLeftExpr = cb.function("date_mi", Integer.class, root.get("expirationDate"), cb.currentDate());
                    predicates.add(cb.greaterThanOrEqualTo(daysLeftExpr, 0));
                    predicates.add(cb.lessThanOrEqualTo(daysLeftExpr, effectiveAlertDays));
                } else if ("CRITICAL".equals(statusStr)) {
                    predicates.add(cb.equal(root.get("status"), DocumentStatus.ACTIVE));
                    predicates.add(cb.isNotNull(root.get("expirationDate")));
                    
                    Expression<Integer> daysLeftExpr = cb.function("date_mi", Integer.class, root.get("expirationDate"), cb.currentDate());
                    predicates.add(cb.equal(daysLeftExpr, 0));
                } else {
                    try {
                        predicates.add(cb.equal(root.get("status"), DocumentStatus.valueOf(statusStr)));
                    } catch (IllegalArgumentException e) {
                        log.warn("Invalid document status: {}", statusStr);
                    }
                }
            }

            if (filter.getDocumentType() != null) {
                predicates.add(cb.equal(root.get("documentType"), filter.getDocumentType()));
            }

            if (filter.getResponsibleUserId() != null) {
                predicates.add(cb.equal(root.get("responsibleUser").get("id"), filter.getResponsibleUserId()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private DocumentResponse mapToResponse(Document doc) {
        if (doc == null) return null;

        Integer daysLeft = null;
        Boolean isExpiring = null;
        Boolean isCritical = null;
        NextMilestoneDto nextMilestoneDto = null;
        int alertDays = alertConfigService.getEffectiveAlertDays(doc);

        if (doc.getExpirationDate() != null) {
            LocalDate now = LocalDate.now();
            LocalDateTime nowDateTime = LocalDateTime.now();
            LocalDateTime expiryDateTime = doc.getExpirationDate().plusDays(1).atStartOfDay();

            daysLeft = (int) java.time.temporal.ChronoUnit.DAYS.between(now, doc.getExpirationDate());
            long hoursLeft = java.time.temporal.ChronoUnit.HOURS.between(nowDateTime, expiryDateTime);

            isExpiring = doc.getStatus() == DocumentStatus.ACTIVE && daysLeft <= alertDays;
            isCritical = doc.getStatus() == DocumentStatus.ACTIVE && hoursLeft <= 24 && hoursLeft > 0;

            if (doc.getStatus() == DocumentStatus.ACTIVE) {
                List<AlertMilestone> milestones = alertConfigService.getEffectiveMilestones(doc);
                AlertMilestone nextMilestoneEntity = null;
                long maxHoursBelowCurrent = -1;
                for (AlertMilestone m : milestones) {
                    long milestoneHours = m.getUnit().equalsIgnoreCase("DAY") ? m.getValue() * 24L : m.getValue();
                    if (milestoneHours < hoursLeft && milestoneHours > maxHoursBelowCurrent) {
                        maxHoursBelowCurrent = milestoneHours;
                        nextMilestoneEntity = m;
                    }
                }
                if (nextMilestoneEntity != null) {
                    nextMilestoneDto = NextMilestoneDto.builder()
                            .value(nextMilestoneEntity.getValue())
                            .unit(nextMilestoneEntity.getUnit())
                            .build();
                }
            }
        }

        return DocumentResponse.builder()
                .id(doc.getId())
                .code(doc.getCode())
                .title(doc.getTitle())
                .documentType(doc.getDocumentType())
                .issuedDate(doc.getIssuedDate())
                .effectiveDate(doc.getEffectiveDate())
                .expirationDate(doc.getExpirationDate())
                .status(doc.getStatus())
                .issuingOrg(doc.getIssuingOrg())
                .notes(doc.getNotes())
                .categoryId(doc.getCategory() != null ? doc.getCategory().getId() : null)
                .categoryName(doc.getCategory() != null ? doc.getCategory().getName() : null)
                .responsibleUserId(doc.getResponsibleUser() != null ? doc.getResponsibleUser().getId() : null)
                .responsibleFullName(doc.getResponsibleUser() != null ? doc.getResponsibleUser().getFullName() : null)
                .createdByUsername(doc.getCreatedBy() != null ? doc.getCreatedBy().getUsername() : null)
                .createdAt(doc.getCreatedAt())
                .updatedByUsername(doc.getUpdatedBy() != null ? doc.getUpdatedBy().getUsername() : null)
                .updatedAt(doc.getUpdatedAt())
                .alertDays(alertDays)
                .daysLeft(daysLeft)
                .isExpiring(isExpiring)
                .isCritical(isCritical)
                .nextMilestone(nextMilestoneDto)
                .build();
    }


    private DocumentFileResponse mapToFileResponse(DocumentFile df) {
        if (df == null) return null;
        return DocumentFileResponse.builder()
                .id(df.getId())
                .fileName(df.getFileName())
                .storedName(df.getStoredName())
                .fileSize(df.getFileSize())
                .mimeType(df.getMimeType())
                .uploadedByUsername(df.getUploadedBy() != null ? df.getUploadedBy().getUsername() : null)
                .uploadedAt(df.getUploadedAt())
                .build();
    }

    @Override
    public com.dsems.dto.DocumentSuggestionResponse extractMetadata(MultipartFile file) {
        fileStorageService.validateFile(file);
        String storedName = fileStorageService.storeFile(file);
        return fileMetadataExtractor.extract(file, storedName);
    }
}
