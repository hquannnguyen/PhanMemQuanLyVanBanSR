package com.dsems.service.impl;

import com.dsems.dto.CategoryRequest;
import com.dsems.dto.CategoryResponse;
import com.dsems.entity.Node;
import com.dsems.enums.NodeType;
import com.dsems.entity.User;
import com.dsems.exception.BusinessException;
import com.dsems.exception.ExceptionMessages;
import com.dsems.exception.NotFoundException;
import com.dsems.repository.DocumentRepository;
import com.dsems.repository.NodeRepository;
import com.dsems.repository.UserRepository;
import com.dsems.service.CategoryService;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.dsems.annotation.Audit;
import com.dsems.enums.AuditAction;
import com.dsems.enums.AuditModule;

import java.util.ArrayList;
import java.util.List;

@Service
public class CategoryServiceImpl implements CategoryService {

    private final NodeRepository nodeRepository;
    private final UserRepository userRepository;
    private final DocumentRepository documentRepository;

    public CategoryServiceImpl(NodeRepository nodeRepository,
                               UserRepository userRepository,
                               DocumentRepository documentRepository) {
        this.nodeRepository = nodeRepository;
        this.userRepository = userRepository;
        this.documentRepository = documentRepository;
    }

    @Override
    public List<CategoryResponse> getCategoryTree() {
        List<Node> all = nodeRepository.findByType(NodeType.FOLDER);
        List<Node> roots = all.stream()
                .filter(n -> n.getParent() == null)
                .toList();

        List<CategoryResponse> tree = new ArrayList<>();
        for (Node root : roots) {
            tree.add(mapToResponseWithChildren(root, all));
        }
        return tree;
    }

    @Override
    @Transactional
    @Audit(action = AuditAction.CREATE, module = AuditModule.CATEGORY, description = "Tạo mới danh mục/thư mục")
    public CategoryResponse create(CategoryRequest request) {
        Node parent = null;
        if (request.getParentId() != null) {
            parent = nodeRepository.findById(request.getParentId())
                    .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.CATEGORY_PARENT_NOT_FOUND, request.getParentId())));
            if (parent.getType() != NodeType.FOLDER) {
                throw new BusinessException("Thư mục cha không hợp lệ");
            }
        }

        if (nodeRepository.existsByNameAndParentId(request.getName(), request.getParentId())) {
            throw new BusinessException(ExceptionMessages.CATEGORY_NAME_EXIST);
        }

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElse(null);

        Node node = Node.builder()
                .name(request.getName())
                .parent(parent)
                .type(NodeType.FOLDER)
                .createdBy(currentUser)
                .build();

        Node saved = nodeRepository.save(node);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    @Audit(action = AuditAction.UPDATE, module = AuditModule.CATEGORY, description = "Cập nhật thông tin danh mục/thư mục")
    public CategoryResponse update(Long id, CategoryRequest request) {
        Node node = nodeRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.CATEGORY_NOT_FOUND, id)));
        if (node.getType() != NodeType.FOLDER) {
            throw new NotFoundException("Thư mục không tồn tại");
        }

        Node parent = null;
        if (request.getParentId() != null) {
            if (request.getParentId().equals(id)) {
                throw new BusinessException(ExceptionMessages.CATEGORY_PARENT_SELF);
            }
            parent = nodeRepository.findById(request.getParentId())
                    .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.CATEGORY_PARENT_NOT_FOUND, request.getParentId())));
            if (parent.getType() != NodeType.FOLDER) {
                throw new BusinessException("Thư mục cha không hợp lệ");
            }
        }

        if (!node.getName().equals(request.getName()) || 
            (node.getParent() != null && !node.getParent().getId().equals(request.getParentId())) ||
            (node.getParent() == null && request.getParentId() != null)) {
            if (nodeRepository.existsByNameAndParentId(request.getName(), request.getParentId())) {
                throw new BusinessException(ExceptionMessages.CATEGORY_NAME_EXIST);
            }
        }

        node.setName(request.getName());
        node.setParent(parent);

        Node saved = nodeRepository.save(node);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    @Audit(action = AuditAction.DELETE, module = AuditModule.CATEGORY, description = "Xóa danh mục/thư mục")
    public void softDelete(Long id) {
        Node node = nodeRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.CATEGORY_NOT_FOUND, id)));
        if (node.getType() != NodeType.FOLDER) {
            throw new NotFoundException("Thư mục không tồn tại");
        }

        List<Node> children = nodeRepository.findChildren(id);
        if (!children.isEmpty()) {
            boolean hasSubFolders = children.stream().anyMatch(n -> n.getType() == NodeType.FOLDER);
            boolean hasActiveDocuments = documentRepository.countByCategoryIdAndIsDeletedFalse(id) > 0;
            if (hasSubFolders) {
                throw new BusinessException(ExceptionMessages.CATEGORY_DELETE_HAS_CHILDREN);
            }
            if (hasActiveDocuments) {
                throw new BusinessException(ExceptionMessages.CATEGORY_DELETE_HAS_DOCUMENTS);
            }
        }

        nodeRepository.delete(node);
    }

    private CategoryResponse mapToResponse(Node node) {
        if (node == null) return null;
        return CategoryResponse.builder()
                .id(node.getId())
                .name(node.getName())
                .description("") // Không dùng trường description nữa
                .parentId(node.getParent() != null ? node.getParent().getId() : null)
                .build();
    }

    private CategoryResponse mapToResponseWithChildren(Node node, List<Node> allNodes) {
        CategoryResponse response = mapToResponse(node);
        List<CategoryResponse> children = allNodes.stream()
                .filter(n -> n.getParent() != null && n.getParent().getId().equals(node.getId()))
                .map(n -> mapToResponseWithChildren(n, allNodes))
                .toList();
        response.setChildren(children);
        return response;
    }
}
