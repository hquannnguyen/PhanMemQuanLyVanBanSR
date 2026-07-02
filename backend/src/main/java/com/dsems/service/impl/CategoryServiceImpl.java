package com.dsems.service.impl;

import com.dsems.dto.CategoryRequest;
import com.dsems.dto.CategoryResponse;
import com.dsems.entity.Category;
import com.dsems.entity.User;
import com.dsems.exception.BusinessException;
import com.dsems.exception.ExceptionMessages;
import com.dsems.exception.NotFoundException;
import com.dsems.repository.CategoryRepository;
import com.dsems.repository.DocumentRepository;
import com.dsems.repository.UserRepository;
import com.dsems.service.CategoryService;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;

    public CategoryServiceImpl(CategoryRepository categoryRepository,
                               DocumentRepository documentRepository,
                               UserRepository userRepository) {
        this.categoryRepository = categoryRepository;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
    }

    @Override
    public List<CategoryResponse> getCategoryTree() {
        List<Category> all = categoryRepository.findByIsDeletedFalse();
        List<Category> roots = all.stream()
                .filter(c -> c.getParent() == null)
                .toList();

        List<CategoryResponse> tree = new ArrayList<>();
        for (Category root : roots) {
            tree.add(mapToResponseWithChildren(root, all));
        }
        return tree;
    }

    @Override
    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        Category parent = null;
        if (request.getParentId() != null) {
            parent = categoryRepository.findById(request.getParentId())
                    .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.CATEGORY_PARENT_NOT_FOUND, request.getParentId())));
            if (parent.isDeleted()) {
                throw new BusinessException(ExceptionMessages.CATEGORY_PARENT_DELETED);
            }
        }

        if (categoryRepository.existsByNameAndParentIdAndIsDeletedFalse(request.getName(), request.getParentId())) {
            throw new BusinessException(ExceptionMessages.CATEGORY_NAME_EXIST);
        }

        Category category = Category.builder()
                .name(request.getName())
                .description(request.getDescription())
                .parent(parent)
                .isDeleted(false)
                .build();

        Category saved = categoryRepository.save(category);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.CATEGORY_NOT_FOUND, id)));
        if (category.isDeleted()) {
            throw new BusinessException(ExceptionMessages.CATEGORY_DELETED);
        }

        Category parent = null;
        if (request.getParentId() != null) {
            if (request.getParentId().equals(id)) {
                throw new BusinessException(ExceptionMessages.CATEGORY_PARENT_SELF);
            }
            parent = categoryRepository.findById(request.getParentId())
                    .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.CATEGORY_PARENT_NOT_FOUND, request.getParentId())));
            if (parent.isDeleted()) {
                throw new BusinessException(ExceptionMessages.CATEGORY_PARENT_DELETED);
            }
        }

        if (!category.getName().equals(request.getName()) || 
            (category.getParent() != null && !category.getParent().getId().equals(request.getParentId())) ||
            (category.getParent() == null && request.getParentId() != null)) {
            if (categoryRepository.existsByNameAndParentIdAndIsDeletedFalse(request.getName(), request.getParentId())) {
                throw new BusinessException(ExceptionMessages.CATEGORY_NAME_EXIST);
            }
        }

        category.setName(request.getName());
        category.setDescription(request.getDescription());
        category.setParent(parent);

        Category saved = categoryRepository.save(category);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public void softDelete(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.CATEGORY_NOT_FOUND, id)));
        if (category.isDeleted()) {
            return;
        }

        // BR-03: không có con active
        List<Category> children = categoryRepository.findChildren(id);
        if (!children.isEmpty()) {
            throw new BusinessException(ExceptionMessages.CATEGORY_DELETE_HAS_CHILDREN);
        }

        long activeDocsCount = documentRepository.countByCategoryIdAndIsDeletedFalse(id);
        if (activeDocsCount > 0) {
            throw new BusinessException(ExceptionMessages.CATEGORY_DELETE_HAS_DOCUMENTS);
        }

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElse(null);

        category.setDeleted(true);
        category.setDeletedAt(LocalDateTime.now());
        category.setDeletedBy(currentUser);

        categoryRepository.save(category);
    }

    private CategoryResponse mapToResponse(Category category) {
        if (category == null) return null;
        return CategoryResponse.builder()
                .id(category.getId())
                .name(category.getName())
                .description(category.getDescription())
                .parentId(category.getParent() != null ? category.getParent().getId() : null)
                .build();
    }

    private CategoryResponse mapToResponseWithChildren(Category category, List<Category> allCategories) {
        CategoryResponse response = mapToResponse(category);
        List<CategoryResponse> children = allCategories.stream()
                .filter(c -> c.getParent() != null && c.getParent().getId().equals(category.getId()))
                .map(c -> mapToResponseWithChildren(c, allCategories))
                .toList();
        response.setChildren(children);
        return response;
    }
}
