package com.dsems.controller;

import com.dsems.dto.ApiResponse;
import com.dsems.dto.NodeResponse;
import com.dsems.entity.Node;
import com.dsems.repository.NodeRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/nodes")
public class NodeController {

    private final NodeRepository nodeRepository;

    public NodeController(NodeRepository nodeRepository) {
        this.nodeRepository = nodeRepository;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<NodeResponse>>> getNodes(@RequestParam(required = false) Long parentId) {
        List<Node> nodes;
        if (parentId == null || parentId == 0) {
            nodes = nodeRepository.findRootNodes();
        } else {
            nodes = nodeRepository.findChildren(parentId);
        }

        List<NodeResponse> responses = nodes.stream()
                .map(n -> NodeResponse.builder()
                        .id(n.getId())
                        .parentId(n.getParent() != null ? n.getParent().getId() : null)
                        .name(n.getName())
                        .type(n.getType())
                        .createdAt(n.getCreatedAt())
                        .createdByUsername(n.getCreatedBy() != null ? n.getCreatedBy().getUsername() : null)
                        .build())
                .toList();

        return ResponseEntity.ok(ApiResponse.success(responses, "Lấy danh sách node thành công"));
    }
}
