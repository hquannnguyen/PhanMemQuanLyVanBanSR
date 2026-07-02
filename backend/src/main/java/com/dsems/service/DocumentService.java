package com.dsems.service;

import com.dsems.dto.DocumentFileResponse;
import com.dsems.dto.DocumentFilter;
import com.dsems.dto.DocumentRequest;
import com.dsems.dto.DocumentResponse;
import com.dsems.entity.Document;
import com.dsems.entity.DocumentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface DocumentService {
    Page<DocumentResponse> getDocuments(DocumentFilter filter, Pageable pageable);
    DocumentResponse getById(Long id);
    DocumentResponse create(DocumentRequest request);
    DocumentResponse update(Long id, DocumentRequest request);
    void softDelete(Long id);
    DocumentStatus calculateStatus(Document doc);
    
    DocumentFileResponse uploadDocumentFile(Long id, MultipartFile file);
    List<DocumentFileResponse> getDocumentFiles(Long id);
    void deleteDocumentFile(Long fileId);
    DocumentResponse renew(Long id, com.dsems.dto.DocumentRenewRequest request);
    boolean existsByCode(String code, Long excludeId);
    com.dsems.dto.DocumentSuggestionResponse extractMetadata(MultipartFile file);
}
