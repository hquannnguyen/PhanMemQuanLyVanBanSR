package com.dsems.repository;

import com.dsems.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentRepository extends JpaRepository<Document, Long>, JpaSpecificationExecutor<Document> {

    Optional<Document> findByIdAndIsDeletedFalse(Long id);

    boolean existsByCodeIgnoreCaseAndIsDeletedFalse(String code);

    boolean existsByCodeIgnoreCaseAndIdNotAndIsDeletedFalse(String code, Long id);

    List<Document> findByIsDeletedFalse();

    @Query("SELECT COUNT(d) FROM Document d WHERE d.isDeleted = false AND d.category.id = :categoryId")
    long countByCategoryIdAndIsDeletedFalse(Long categoryId);
}
