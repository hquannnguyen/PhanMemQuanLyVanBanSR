package com.dsems.dto;

import com.dsems.enums.NodeType;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class NodeResponse {
    private Long id;
    private Long parentId;
    private String name;
    private NodeType type;
    private LocalDateTime createdAt;
    private String createdByUsername;
}
