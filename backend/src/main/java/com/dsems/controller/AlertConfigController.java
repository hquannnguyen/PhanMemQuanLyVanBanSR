package com.dsems.controller;

import com.dsems.dto.ApiResponse;
import com.dsems.dto.AlertConfigDTO;
import com.dsems.entity.AlertConfig;
import com.dsems.entity.AlertConfigType;
import com.dsems.entity.Category;
import com.dsems.entity.Document;
import com.dsems.repository.AlertConfigRepository;
import com.dsems.repository.CategoryRepository;
import com.dsems.repository.DocumentRepository;
import com.dsems.config.EndpointConfig;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.Optional;

@RestController
@RequestMapping(EndpointConfig.ALERT_CONFIGS_BASE)
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
public class AlertConfigController {

    private final AlertConfigRepository alertConfigRepository;
    private final CategoryRepository categoryRepository;
    private final DocumentRepository documentRepository;

    public AlertConfigController(AlertConfigRepository alertConfigRepository,
                                 CategoryRepository categoryRepository,
                                 DocumentRepository documentRepository) {
        this.alertConfigRepository = alertConfigRepository;
        this.categoryRepository = categoryRepository;
        this.documentRepository = documentRepository;
    }

    @GetMapping("/global")
    public ResponseEntity<ApiResponse<AlertConfigDTO>> getGlobalConfig() {
        AlertConfig config = alertConfigRepository.findByConfigType(AlertConfigType.GLOBAL)
                .orElseGet(() -> {
                    AlertConfig newConfig = AlertConfig.builder()
                            .configType(AlertConfigType.GLOBAL)
                            .alertDays(30)
                            .emailNotify(false)
                            .inAppNotify(true)
                            .continuousNotify(false)
                            .notifyInterval("1d")
                            .build();
                    return alertConfigRepository.save(newConfig);
                });

        return ResponseEntity.ok(ApiResponse.success(mapToDTO(config), "Lấy cấu hình toàn cục thành công"));
    }

    @PostMapping("/global")
    @org.springframework.cache.annotation.CacheEvict(value = {"globalAlertConfig", "categoryAlertConfig"}, allEntries = true)
    public ResponseEntity<ApiResponse<AlertConfigDTO>> saveGlobalConfig(@RequestBody AlertConfigDTO dto) {
        AlertConfig config = alertConfigRepository.findByConfigType(AlertConfigType.GLOBAL)
                .orElseGet(() -> AlertConfig.builder().configType(AlertConfigType.GLOBAL).build());

        config.setAlertDays(dto.getAlertDays());
        config.setEmailNotify(dto.isEmailNotify());
        config.setInAppNotify(dto.isInAppNotify());
        config.setContinuousNotify(dto.isContinuousNotify());
        config.setNotifyInterval(dto.getNotifyInterval());

        AlertConfig saved = alertConfigRepository.save(config);
        return ResponseEntity.ok(ApiResponse.success(mapToDTO(saved), "Lưu cấu hình toàn cục thành công"));
    }

    @GetMapping("/category/{categoryId}")
    public ResponseEntity<ApiResponse<AlertConfigDTO>> getCategoryConfig(@PathVariable Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new com.dsems.exception.NotFoundException("Không tìm thấy danh mục với ID: " + categoryId));
        
        Optional<AlertConfig> customConfig = alertConfigRepository.findByCategoryId(categoryId);
        if (customConfig.isPresent()) {
            AlertConfigDTO dto = mapToDTO(customConfig.get());
            dto.setInherited(false);
            return ResponseEntity.ok(ApiResponse.success(dto, "Lấy cấu hình danh mục thành công"));
        }

        AlertConfig inherited = getInheritedCategoryConfig(category.getParent());
        AlertConfigDTO dto = AlertConfigDTO.builder()
                .id(null)
                .configType(AlertConfigType.CATEGORY)
                .categoryId(categoryId)
                .alertDays(inherited != null ? inherited.getAlertDays() : 30)
                .emailNotify(inherited != null && inherited.isEmailNotify())
                .inAppNotify(inherited == null || inherited.isInAppNotify())
                .continuousNotify(inherited != null && inherited.isContinuousNotify())
                .notifyInterval(inherited != null ? inherited.getNotifyInterval() : "1d")
                .isInherited(true)
                .build();
        return ResponseEntity.ok(ApiResponse.success(dto, "Lấy cấu hình danh mục kế thừa thành công"));
    }

    @PostMapping("/category/{categoryId}")
    @org.springframework.cache.annotation.CacheEvict(value = {"globalAlertConfig", "categoryAlertConfig"}, allEntries = true)
    public ResponseEntity<ApiResponse<AlertConfigDTO>> saveCategoryConfig(@PathVariable Long categoryId, @RequestBody AlertConfigDTO dto) {
        AlertConfig config = alertConfigRepository.findByCategoryId(categoryId)
                .orElseGet(() -> {
                    Category category = categoryRepository.findById(categoryId).orElseThrow();
                    return AlertConfig.builder()
                            .configType(AlertConfigType.CATEGORY)
                            .category(category)
                            .build();
                });

        config.setAlertDays(dto.getAlertDays());
        config.setEmailNotify(dto.isEmailNotify());
        config.setInAppNotify(dto.isInAppNotify());
        config.setContinuousNotify(dto.isContinuousNotify());
        config.setNotifyInterval(dto.getNotifyInterval());

        AlertConfig saved = alertConfigRepository.save(config);
        AlertConfigDTO savedDto = mapToDTO(saved);
        savedDto.setInherited(false);
        return ResponseEntity.ok(ApiResponse.success(savedDto, "Lưu cấu hình danh mục thành công"));
    }

    @DeleteMapping("/category/{categoryId}")
    @org.springframework.cache.annotation.CacheEvict(value = {"globalAlertConfig", "categoryAlertConfig"}, allEntries = true)
    public ResponseEntity<ApiResponse<Void>> deleteCategoryConfig(@PathVariable Long categoryId) {
        alertConfigRepository.findByCategoryId(categoryId).ifPresent(alertConfigRepository::delete);
        return ResponseEntity.ok(ApiResponse.success(null, "Reset cấu hình danh mục về kế thừa thành công"));
    }

    @GetMapping("/document/{documentId}")
    public ResponseEntity<ApiResponse<AlertConfigDTO>> getDocumentConfig(@PathVariable Long documentId) {
        Document doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new com.dsems.exception.NotFoundException("Không tìm thấy văn bản với ID: " + documentId));

        Optional<AlertConfig> customConfig = alertConfigRepository.findByDocumentId(documentId);
        if (customConfig.isPresent()) {
            AlertConfigDTO dto = mapToDTO(customConfig.get());
            dto.setInherited(false);
            return ResponseEntity.ok(ApiResponse.success(dto, "Lấy cấu hình văn bản thành công"));
        }

        AlertConfig inherited = getInheritedDocumentConfig(doc);
        AlertConfigDTO dto = AlertConfigDTO.builder()
                .id(null)
                .configType(AlertConfigType.DOCUMENT)
                .documentId(documentId)
                .alertDays(inherited != null ? inherited.getAlertDays() : 30)
                .emailNotify(inherited != null && inherited.isEmailNotify())
                .inAppNotify(inherited == null || inherited.isInAppNotify())
                .continuousNotify(inherited != null && inherited.isContinuousNotify())
                .notifyInterval(inherited != null ? inherited.getNotifyInterval() : "1d")
                .isInherited(true)
                .build();
        return ResponseEntity.ok(ApiResponse.success(dto, "Lấy cấu hình văn bản kế thừa thành công"));
    }

    @PostMapping("/document/{documentId}")
    public ResponseEntity<ApiResponse<AlertConfigDTO>> saveDocumentConfig(@PathVariable Long documentId, @RequestBody AlertConfigDTO dto) {
        AlertConfig config = alertConfigRepository.findByDocumentId(documentId)
                .orElseGet(() -> {
                    Document doc = documentRepository.findById(documentId).orElseThrow();
                    return AlertConfig.builder()
                            .configType(AlertConfigType.DOCUMENT)
                            .document(doc)
                            .build();
                });

        config.setAlertDays(dto.getAlertDays());
        config.setEmailNotify(dto.isEmailNotify());
        config.setInAppNotify(dto.isInAppNotify());
        config.setContinuousNotify(dto.isContinuousNotify());
        config.setNotifyInterval(dto.getNotifyInterval());

        AlertConfig saved = alertConfigRepository.save(config);
        AlertConfigDTO savedDto = mapToDTO(saved);
        savedDto.setInherited(false);
        return ResponseEntity.ok(ApiResponse.success(savedDto, "Lưu cấu hình văn bản thành công"));
    }

    @DeleteMapping("/document/{documentId}")
    public ResponseEntity<ApiResponse<Void>> deleteDocumentConfig(@PathVariable Long documentId) {
        alertConfigRepository.findByDocumentId(documentId).ifPresent(alertConfigRepository::delete);
        return ResponseEntity.ok(ApiResponse.success(null, "Reset cấu hình văn bản về kế thừa thành công"));
    }

    private AlertConfig getInheritedCategoryConfig(Category category) {
        Category current = category;
        while (current != null) {
            Optional<AlertConfig> config = alertConfigRepository.findByCategoryId(current.getId());
            if (config.isPresent()) {
                return config.get();
            }
            current = current.getParent();
        }
        return alertConfigRepository.findByConfigType(AlertConfigType.GLOBAL).orElse(null);
    }

    private AlertConfig getInheritedDocumentConfig(Document doc) {
        if (doc.getCategory() != null) {
            AlertConfig catConfig = getInheritedCategoryConfig(doc.getCategory());
            if (catConfig != null) {
                return catConfig;
            }
        }
        return alertConfigRepository.findByConfigType(AlertConfigType.GLOBAL).orElse(null);
    }

    private AlertConfigDTO mapToDTO(AlertConfig config) {
        return AlertConfigDTO.builder()
                .id(config.getId())
                .configType(config.getConfigType())
                .categoryId(config.getCategory() != null ? config.getCategory().getId() : null)
                .documentId(config.getDocument() != null ? config.getDocument().getId() : null)
                .alertDays(config.getAlertDays())
                .emailNotify(config.isEmailNotify())
                .inAppNotify(config.isInAppNotify())
                .continuousNotify(config.isContinuousNotify())
                .notifyInterval(config.getNotifyInterval())
                .isInherited(false)
                .build();
    }
}
