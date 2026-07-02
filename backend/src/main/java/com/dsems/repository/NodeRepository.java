package com.dsems.repository;

import com.dsems.entity.Node;
import com.dsems.enums.NodeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NodeRepository extends JpaRepository<Node, Long> {

    @Query("SELECT n FROM Node n WHERE n.parent IS NULL")
    List<Node> findRootNodes();

    @Query("SELECT n FROM Node n WHERE n.parent.id = :parentId")
    List<Node> findChildren(Long parentId);

    List<Node> findByType(NodeType type);

    boolean existsByNameAndParentId(String name, Long parentId);

    @Query("SELECT n FROM Node n WHERE n.parent IS NULL AND n.name = :name")
    Optional<Node> findRootByName(String name);
}
