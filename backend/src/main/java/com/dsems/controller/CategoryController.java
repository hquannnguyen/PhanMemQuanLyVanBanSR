package com.dsems.controller;

import com.dsems.annotation.AuditAction;
import com.dsems.dto.ApiResponse;
import com.dsems.dto.CategoryRequest;
import com.dsems.dto.CategoryResponse;
import com.dsems.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import com.dsems.config.EndpointConfig;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(EndpointConfig.CATEGORIES_BASE)
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping("/tree")
    @AuditAction(action = "VIEW_CATEGORY_TREE", entityType = "CATEGORY")
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> getCategoryTree() {
        List<CategoryResponse> tree = categoryService.getCategoryTree();
        return ResponseEntity.ok(ApiResponse.success(tree, "Lấy cây danh mục thành công"));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @AuditAction(action = "CREATE_CATEGORY", entityType = "CATEGORY")
    public ResponseEntity<ApiResponse<CategoryResponse>> createCategory(@Valid @RequestBody CategoryRequest request) {
        CategoryResponse response = categoryService.create(request);
        return ResponseEntity.ok(ApiResponse.success(response, "Tạo danh mục thành công"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @AuditAction(action = "UPDATE_CATEGORY", entityType = "CATEGORY")
    public ResponseEntity<ApiResponse<CategoryResponse>> updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        CategoryResponse response = categoryService.update(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Cập nhật danh mục thành công"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @AuditAction(action = "DELETE_CATEGORY", entityType = "CATEGORY")
    public ResponseEntity<ApiResponse<Void>> deleteCategory(@PathVariable Long id) {
        categoryService.softDelete(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Xoá danh mục thành công"));
    }
}
