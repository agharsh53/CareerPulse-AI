package com.careerpulse.careerpulse_backend.service;

import com.careerpulse.careerpulse_backend.dto.response.AnalysisHistoryResponse;
import com.careerpulse.careerpulse_backend.dto.response.PageResponse;
import com.careerpulse.careerpulse_backend.entity.AnalysisHistory;
import com.careerpulse.careerpulse_backend.entity.ResumeAnalysis;
import com.careerpulse.careerpulse_backend.entity.User;
import com.careerpulse.careerpulse_backend.exception.HistoryNotFoundException;
import com.careerpulse.careerpulse_backend.repository.AnalysisHistoryRepository;
import com.careerpulse.careerpulse_backend.util.AnalysisHistorySpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AnalysisHistoryServiceImpl implements AnalysisHistoryService {

    private final AnalysisHistoryRepository analysisHistoryRepository;

    @Override
    @Transactional
    public void record(ResumeAnalysis analysis, User owner) {
        // Idempotency guard: analyzing the same resume twice must never
        // produce two history rows for the same analysis id (the schema
        // also enforces this with a UNIQUE constraint on analysis_id).
        if (analysisHistoryRepository.findByAnalysisId(analysis.getId()).isPresent()) {
            return;
        }

        AnalysisHistory history = AnalysisHistory.builder()
                .user(owner)
                .analysis(analysis)
                .resumeName(analysis.getResume().getFileName())
                .atsScore(analysis.getAtsScore())
                .build();

        analysisHistoryRepository.save(history);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AnalysisHistoryResponse> list(
            User owner,
            String search,
            Integer minScore,
            Integer maxScore,
            LocalDateTime from,
            LocalDateTime to,
            Pageable pageable) {

        var spec = AnalysisHistorySpecifications.build(owner.getId(), search, minScore, maxScore, from, to);
        Page<AnalysisHistory> page = analysisHistoryRepository.findAll(spec, pageable);

        return PageResponse.from(page.map(this::toResponse));
    }

    @Override
    @Transactional
    public void delete(Long historyId, User owner) {
        AnalysisHistory history = analysisHistoryRepository.findByIdAndUserId(historyId, owner.getId())
                .orElseThrow(() -> new HistoryNotFoundException(historyId));
        analysisHistoryRepository.delete(history);
    }

    private AnalysisHistoryResponse toResponse(AnalysisHistory history) {
        return AnalysisHistoryResponse.builder()
                .historyId(history.getId())
                .analysisId(history.getAnalysis().getId())
                .resumeId(history.getAnalysis().getResume().getId())
                .resumeName(history.getResumeName())
                .atsScore(history.getAtsScore())
                .createdAt(history.getCreatedAt())
                .build();
    }
}
