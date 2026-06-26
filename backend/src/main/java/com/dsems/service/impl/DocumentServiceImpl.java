package com.dsems.service.impl;

import com.dsems.dto.DocumentFileResponse;
import com.dsems.dto.DocumentFilter;
import com.dsems.dto.DocumentRequest;
import com.dsems.dto.DocumentResponse;
import com.dsems.entity.*;
import com.dsems.exception.BusinessException;
import com.dsems.exception.NotFoundException;
import com.dsems.repository.CategoryRepository;
import com.dsems.repository.DocumentFileRepository;
import com.dsems.repository.DocumentRepository;
import com.dsems.repository.UserRepository;
import com.dsems.service.AlertConfigService;
import com.dsems.service.DocumentService;
import com.dsems.service.FileStorageService;
import jakarta.persistence.criteria.Predicate;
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

    public DocumentServiceImpl(DocumentRepository documentRepository,
                               CategoryRepository categoryRepository,
                               UserRepository userRepository,
                               DocumentFileRepository documentFileRepository,
                               FileStorageService fileStorageService,
                               AlertConfigService alertConfigService) {
        this.documentRepository = documentRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.documentFileRepository = documentFileRepository;
        this.fileStorageService = fileStorageService;
        this.alertConfigService = alertConfigService;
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
                .orElseThrow(() -> new NotFoundException("Không tìm thấy văn bản với ID: " + id));
        return mapToResponse(doc);
    }

    @Override
    @Transactional
    public DocumentResponse create(DocumentRequest request) {
        // BR-01: unique code case-insensitive
        if (documentRepository.existsByCodeIgnoreCaseAndIsDeletedFalse(request.getCode())) {
            throw new BusinessException("Mã văn bản đã tồn tại");
        }

        // BR-02: expiration_date > effective_date
        if (request.getEffectiveDate() != null && !request.getExpirationDate().isAfter(request.getEffectiveDate())) {
            throw new BusinessException("Ngày hết hạn phải sau ngày hiệu lực");
        }

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new NotFoundException("Không tìm thấy danh mục với ID: " + request.getCategoryId()));
        if (category.isDeleted()) {
            throw new BusinessException("Danh mục đã bị xoá");
        }

        User responsibleUser = null;
        if (request.getResponsibleUserId() != null) {
            responsibleUser = userRepository.findById(request.getResponsibleUserId())
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy người chịu trách nhiệm với ID: " + request.getResponsibleUserId()));
            if (!responsibleUser.isEnabled()) {
                throw new BusinessException("Người chịu trách nhiệm đã bị vô hiệu hoá");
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
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public DocumentResponse update(Long id, DocumentRequest request) {
        Document doc = documentRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy văn bản với ID: " + id));

        // BR-01: unique code case-insensitive
        if (documentRepository.existsByCodeIgnoreCaseAndIdNotAndIsDeletedFalse(request.getCode(), id)) {
            throw new BusinessException("Mã văn bản đã tồn tại");
        }

        // BR-02: expiration_date > effective_date
        if (request.getEffectiveDate() != null && !request.getExpirationDate().isAfter(request.getEffectiveDate())) {
            throw new BusinessException("Ngày hết hạn phải sau ngày hiệu lực");
        }

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new NotFoundException("Không tìm thấy danh mục với ID: " + request.getCategoryId()));
        if (category.isDeleted()) {
            throw new BusinessException("Danh mục đã bị xoá");
        }

        User responsibleUser = null;
        if (request.getResponsibleUserId() != null) {
            responsibleUser = userRepository.findById(request.getResponsibleUserId())
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy người chịu trách nhiệm với ID: " + request.getResponsibleUserId()));
            if (!responsibleUser.isEnabled()) {
                throw new BusinessException("Người chịu trách nhiệm đã bị vô hiệu hoá");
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
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public void softDelete(Long id) {
        Document doc = documentRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy văn bản với ID: " + id));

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
                .orElseThrow(() -> new NotFoundException("Không tìm thấy văn bản với ID: " + id));

        if (!request.getExpirationDate().isAfter(request.getEffectiveDate())) {
            throw new BusinessException("Ngày hết hạn mới phải sau ngày hiệu lực mới");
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
        int alertDays = alertConfigService.getEffectiveAlertDays(doc);

        if (doc.getEffectiveDate() != null && now.isBefore(doc.getEffectiveDate())) {
            return DocumentStatus.UPCOMING;
        }

        if (!now.isBefore(doc.getExpirationDate())) {
            return DocumentStatus.EXPIRED;
        }

        LocalDate warningDate = doc.getExpirationDate().minusDays(alertDays);
        if (!now.isBefore(warningDate)) {
            return DocumentStatus.EXPIRING;
        }

        return DocumentStatus.ACTIVE;
    }

    @Override
    @Transactional
    public DocumentFileResponse uploadDocumentFile(Long id, MultipartFile file) {
        Document doc = documentRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy văn bản với ID: " + id));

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
            throw new NotFoundException("Không tìm thấy văn bản với ID: " + id);
        }
        List<DocumentFile> files = documentFileRepository.findByDocumentId(id);
        return files.stream().map(this::mapToFileResponse).toList();
    }

    @Override
    @Transactional
    public void deleteDocumentFile(Long fileId) {
        DocumentFile docFile = documentFileRepository.findById(fileId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy file đính kèm với ID: " + fileId));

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

            if (filter.getCategoryId() != null) {
                predicates.add(cb.equal(root.get("category").get("id"), filter.getCategoryId()));
            }

            if (filter.getStatus() != null) {
                predicates.add(cb.equal(root.get("status"), filter.getStatus()));
            }

            if (filter.getDocumentType() != null) {
                predicates.add(cb.equal(root.get("documentType"), filter.getDocumentType()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private DocumentResponse mapToResponse(Document doc) {
        if (doc == null) return null;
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
}
