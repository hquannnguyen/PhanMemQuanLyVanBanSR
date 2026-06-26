package com.dsems.repository;

import com.dsems.entity.EvaluationFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EvaluationFileRepository extends JpaRepository<EvaluationFile, Long> {

    List<EvaluationFile> findByReportId(Long reportId);
}
