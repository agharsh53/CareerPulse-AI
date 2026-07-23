package com.careerpulse.careerpulse_backend.repository;

import com.careerpulse.careerpulse_backend.entity.AnalysisHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface AnalysisHistoryRepository extends JpaRepository<AnalysisHistory, Long>, JpaSpecificationExecutor<AnalysisHistory> {

    Optional<AnalysisHistory> findByAnalysisId(Long analysisId);

    Optional<AnalysisHistory> findByIdAndUserId(Long id, Long userId);
}
