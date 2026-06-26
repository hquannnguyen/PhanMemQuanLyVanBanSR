package com.dsems.repository;

import com.dsems.entity.EvaluationReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EvaluationReportRepository extends JpaRepository<EvaluationReport, Long> {

    Optional<EvaluationReport> findByIdAndIsDeletedFalse(Long id);

    List<EvaluationReport> findByDocumentIdAndIsDeletedFalse(Long documentId);
}
