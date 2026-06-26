package com.dsems.service;

import com.dsems.dto.CategoryRequest;
import com.dsems.dto.CategoryResponse;
import java.util.List;

public interface CategoryService {
    List<CategoryResponse> getCategoryTree();
    CategoryResponse create(CategoryRequest request);
    CategoryResponse update(Long id, CategoryRequest request);
    void softDelete(Long id);
}
