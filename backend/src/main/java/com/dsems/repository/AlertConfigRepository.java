package com.dsems.repository;

import com.dsems.entity.AlertConfig;
import com.dsems.entity.AlertConfigType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AlertConfigRepository extends JpaRepository<AlertConfig, Long> {

    Optional<AlertConfig> findByCategoryId(Long categoryId);

    Optional<AlertConfig> findByDocumentId(Long documentId);

    Optional<AlertConfig> findByConfigType(AlertConfigType configType);
}
