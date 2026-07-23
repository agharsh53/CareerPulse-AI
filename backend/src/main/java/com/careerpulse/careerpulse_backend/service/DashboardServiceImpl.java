package com.careerpulse.careerpulse_backend.service;

import com.careerpulse.careerpulse_backend.dto.response.*;
import com.careerpulse.careerpulse_backend.entity.Resume;
import com.careerpulse.careerpulse_backend.entity.User;
import com.careerpulse.careerpulse_backend.repository.ResumeAnalysisRepository;
import com.careerpulse.careerpulse_backend.repository.ResumeRepository;
import com.careerpulse.careerpulse_backend.util.ResumeSectionParser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private static final int RECENT_ANALYSES_LIMIT = 5;
    private static final int MONTHLY_CHART_LOOKBACK_MONTHS = 6;
    private static final int SKILL_DISTRIBUTION_LIMIT = 15;

    private final ResumeRepository resumeRepository;
    private final ResumeAnalysisRepository resumeAnalysisRepository;
    private final AnalysisHistoryService analysisHistoryService;

    @Override
    @Transactional(readOnly = true)
    public DashboardSummaryResponse getSummary(User owner) {
        long totalResumes = resumeRepository.countByUserId(owner.getId());
        Double averageAtsScore = resumeAnalysisRepository.findAverageAtsScoreByUserId(owner.getId());
        Integer highestAtsScore = resumeAnalysisRepository.findMaxAtsScoreByUserId(owner.getId());

        List<AnalysisHistoryResponse> recent = analysisHistoryService.list(
                owner, null, null, null, null, null,
                PageRequest.of(0, RECENT_ANALYSES_LIMIT, Sort.by(Sort.Direction.DESC, "createdAt"))
        ).getContent();

        return DashboardSummaryResponse.builder()
                .totalResumes(totalResumes)
                .averageAtsScore(averageAtsScore == null ? null : roundToOneDecimal(averageAtsScore))
                .highestAtsScore(highestAtsScore)
                .recentAnalyses(recent)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardChartsResponse getCharts(User owner) {
        return DashboardChartsResponse.builder()
                .monthlyAnalysisChart(buildMonthlyChart(owner))
                .skillDistribution(buildSkillDistribution(owner))
                .build();
    }

    private List<MonthlyAnalysisCount> buildMonthlyChart(User owner) {
        LocalDateTime since = LocalDateTime.now().minusMonths(MONTHLY_CHART_LOOKBACK_MONTHS - 1L)
                .withDayOfMonth(1).toLocalDate().atStartOfDay();

        List<Object[]> rows = resumeAnalysisRepository.countMonthlyAnalyses(owner.getId(), since);

        return rows.stream()
                .map(row -> new MonthlyAnalysisCount((String) row[0], ((Number) row[1]).longValue()))
                .collect(Collectors.toList());
    }

    /**
     * Skill distribution is computed on demand from each resume's already-
     * extracted text (Phase 6's {@link ResumeSectionParser}), rather than
     * from a dedicated skills table — the project has no such table, and
     * adding one just for this one chart would be schema scope creep for
     * a value that's fully derivable from data already stored. Cost is
     * bounded by how many resumes one user has, which is small.
     */
    private List<SkillCount> buildSkillDistribution(User owner) {
        List<Resume> resumes = resumeRepository.findByUserIdOrderByUploadedAtDesc(owner.getId());

        Map<String, Long> counts = new LinkedHashMap<>();
        for (Resume resume : resumes) {
            if (resume.getParsedText() == null || resume.getParsedText().isBlank()) {
                continue;
            }
            List<String> skills = ResumeSectionParser.parse(resume.getParsedText()).getSkills();
            for (String skill : skills) {
                String normalized = skill.trim();
                if (normalized.isEmpty()) continue;
                counts.merge(normalized, 1L, Long::sum);
            }
        }

        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(SKILL_DISTRIBUTION_LIMIT)
                .map(e -> new SkillCount(e.getKey(), e.getValue()))
                .collect(Collectors.toList());
    }

    private double roundToOneDecimal(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
