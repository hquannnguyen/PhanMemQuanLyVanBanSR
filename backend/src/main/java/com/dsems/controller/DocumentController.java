package com.dsems.controller;

import com.dsems.annotation.AuditAction;
import com.dsems.dto.*;
import com.dsems.service.DocumentService;
import com.dsems.service.FileStorageService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import com.dsems.config.EndpointConfig;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@RestController
@RequestMapping(EndpointConfig.DOCUMENTS_BASE)
public class DocumentController {

    private final DocumentService documentService;
    private final FileStorageService fileStorageService;
    private final com.dsems.service.ExportService exportService;

    public DocumentController(DocumentService documentService,
                              FileStorageService fileStorageService,
                              com.dsems.service.ExportService exportService) {
        this.documentService = documentService;
        this.fileStorageService = fileStorageService;
        this.exportService = exportService;
    }

    @GetMapping("/export")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @AuditAction(action = "EXPORT_DOCUMENTS_EXCEL", entityType = "DOCUMENT")
    public ResponseEntity<byte[]> exportToExcel(DocumentFilter filter) {
        byte[] excelBytes = exportService.exportToExcel(filter);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"documents_export.xlsx\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excelBytes);
    }

    @GetMapping
    @AuditAction(action = "VIEW_DOCUMENTS", entityType = "DOCUMENT")
    public ResponseEntity<ApiResponse<Page<DocumentResponse>>> getDocuments(
            DocumentFilter filter, Pageable pageable) {
        Page<DocumentResponse> page = documentService.getDocuments(filter, pageable);
        return ResponseEntity.ok(ApiResponse.success(page, "Lấy danh sách văn bản thành công"));
    }

    @GetMapping("/{id}")
    @AuditAction(action = "GET_DOCUMENT", entityType = "DOCUMENT")
    public ResponseEntity<ApiResponse<DocumentResponse>> getById(@PathVariable Long id) {
        DocumentResponse response = documentService.getById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Lấy chi tiết văn bản thành công"));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @AuditAction(action = "CREATE_DOCUMENT", entityType = "DOCUMENT")
    public ResponseEntity<ApiResponse<DocumentResponse>> create(@Valid @RequestBody DocumentRequest request) {
        DocumentResponse response = documentService.create(request);
        return ResponseEntity.ok(ApiResponse.success(response, "Tạo văn bản thành công"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @AuditAction(action = "UPDATE_DOCUMENT", entityType = "DOCUMENT")
    public ResponseEntity<ApiResponse<DocumentResponse>> update(
            @PathVariable Long id, @Valid @RequestBody DocumentRequest request) {
        DocumentResponse response = documentService.update(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Cập nhật văn bản thành công"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @AuditAction(action = "DELETE_DOCUMENT", entityType = "DOCUMENT")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        documentService.softDelete(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Xoá văn bản thành công"));
    }

    @PostMapping("/{id}/files")
    @AuditAction(action = "UPLOAD_DOCUMENT_FILE", entityType = "DOCUMENT")
    public ResponseEntity<ApiResponse<DocumentFileResponse>> uploadFile(
            @PathVariable Long id, @RequestParam("file") MultipartFile file) {
        // Có thể phân quyền thêm ở mức Service: chỉ ADMIN, MANAGER, hoặc responsible user của document
        DocumentFileResponse response = documentService.uploadDocumentFile(id, file);
        return ResponseEntity.ok(ApiResponse.success(response, "Tải lên tài liệu đính kèm thành công"));
    }

    @GetMapping("/{id}/files")
    public ResponseEntity<ApiResponse<List<DocumentFileResponse>>> getFiles(@PathVariable Long id) {
        List<DocumentFileResponse> files = documentService.getDocumentFiles(id);
        return ResponseEntity.ok(ApiResponse.success(files, "Lấy danh sách file đính kèm thành công"));
    }

    @GetMapping("/check-code")
    public ResponseEntity<ApiResponse<Boolean>> checkCode(
            @RequestParam String code, @RequestParam(required = false) Long excludeId) {
        boolean exists = documentService.existsByCode(code, excludeId);
        return ResponseEntity.ok(ApiResponse.success(exists, "Kiểm tra trùng mã văn bản thành công"));
    }

    @PostMapping("/{id}/renew")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @AuditAction(action = "RENEW_DOCUMENT", entityType = "DOCUMENT")
    public ResponseEntity<ApiResponse<DocumentResponse>> renew(
            @PathVariable Long id, @Valid @RequestBody com.dsems.dto.DocumentRenewRequest request) {
        DocumentResponse response = documentService.renew(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Gia hạn văn bản thành công"));
    }


    @DeleteMapping("/files/{fileId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @AuditAction(action = "DELETE_DOCUMENT_FILE", entityType = "DOCUMENT")
    public ResponseEntity<ApiResponse<Void>> deleteFile(@PathVariable Long fileId) {
        documentService.deleteDocumentFile(fileId);
        return ResponseEntity.ok(ApiResponse.success(null, "Xoá file đính kèm thành công"));
    }

    @GetMapping("/files/{storedName}/download")
    public ResponseEntity<Resource> downloadFile(@PathVariable String storedName) {
        Resource resource = fileStorageService.getFile(storedName);
        
        String contentType = "application/octet-stream";
        try {
            contentType = resource.getURL().openConnection().getContentType();
        } catch (Exception ignored) {}

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }

    @GetMapping("/files/{storedName}/view")
    public ResponseEntity<Resource> viewFile(@PathVariable String storedName) {
        Resource resource = fileStorageService.getFile(storedName);
        
        String contentType = "application/octet-stream";
        try {
            contentType = resource.getURL().openConnection().getContentType();
        } catch (Exception ignored) {}

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }

    @PostMapping(value = "/extract-metadata", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<com.dsems.dto.DocumentSuggestionResponse>> extractMetadata(
            @RequestParam("file") MultipartFile file) {
        com.dsems.dto.DocumentSuggestionResponse response = documentService.extractMetadata(file);
        return ResponseEntity.ok(ApiResponse.success(response, "Trích xuất metadata thành công"));
    }

    @PostMapping(value = "/suggest", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<com.dsems.dto.DocumentSuggestionResponse>> suggest(
            @RequestParam("file") MultipartFile file) {
        com.dsems.dto.DocumentSuggestionResponse response = documentService.extractMetadata(file);
        return ResponseEntity.ok(ApiResponse.success(response, "Gợi ý thông tin thành công"));
    }
}
