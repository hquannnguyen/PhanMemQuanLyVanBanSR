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

    @Query("SELECT COUNT(d) FROM Document d WHERE d.isDeleted = false AND d.node.parent.id = :categoryId")
    long countByCategoryIdAndIsDeletedFalse(Long categoryId);

    @Query("SELECT DISTINCT d FROM Document d " +
           "LEFT JOIN FETCH d.responsibleUser " +
           "LEFT JOIN FETCH d.createdBy " +
           "WHERE d.isDeleted = false " +
           "AND d.status = 'ACTIVE' " +
           "AND d.expirationDate IS NOT NULL " +
           "AND d.expirationDate <= :maxAlertDate")
    List<Document> findActiveDocumentsNeedingAlertCheck(@org.springframework.data.repository.query.Param("maxAlertDate") java.time.LocalDate maxAlertDate);
}

