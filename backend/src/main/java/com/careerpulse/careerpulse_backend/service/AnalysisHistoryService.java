package com.careerpulse.careerpulse_backend.service;

import com.careerpulse.careerpulse_backend.dto.response.AnalysisHistoryResponse;
import com.careerpulse.careerpulse_backend.dto.response.PageResponse;
import com.careerpulse.careerpulse_backend.entity.ResumeAnalysis;
import com.careerpulse.careerpulse_backend.entity.User;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;

public interface AnalysisHistoryService {

    /**
     * Records a history entry for a just-saved analysis. Called once per
     * analysis, right after it's persisted — see
     * {@code ResumeAnalysisServiceImpl} and {@code JobMatchServiceImpl}.
     */
    void record(ResumeAnalysis analysis, User owner);

    PageResponse<AnalysisHistoryResponse> list(
            User owner,
            String search,
            Integer minScore,
            Integer maxScore,
            LocalDateTime from,
            LocalDateTime to,
            Pageable pageable);

    void delete(Long historyId, User owner);
}
