package com.careerpulse.careerpulse_backend.util;

import com.careerpulse.careerpulse_backend.dto.response.ResumeAnalysisResponse;
import com.careerpulse.careerpulse_backend.entity.ResumeAnalysis;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Shared entity-to-DTO mapping for {@link ResumeAnalysis}, used by both
 * {@code ResumeAnalysisServiceImpl} (Phase 7, no job description) and
 * {@code JobMatchServiceImpl} (Phase 8, with one) so the two services
 * don't drift out of sync on how fields are represented.
 */
public final class ResumeAnalysisMapper {

    private static final String LIST_DELIMITER = "\n";

    private ResumeAnalysisMapper() {
    }

    public static String join(List<String> items) {
        return items == null || items.isEmpty() ? "" : String.join(LIST_DELIMITER, items);
    }

    public static List<String> split(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return Arrays.stream(text.split(LIST_DELIMITER))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }

    public static ResumeAnalysisResponse toResponse(ResumeAnalysis analysis) {
        return ResumeAnalysisResponse.builder()
                .analysisId(analysis.getId())
                .resumeId(analysis.getResume().getId())
                .atsScore(analysis.getAtsScore())
                .strengths(split(analysis.getStrengths()))
                .weaknesses(split(analysis.getWeaknesses()))
                .missingSkills(split(analysis.getMissingSkills()))
                .grammarSuggestions(split(analysis.getGrammarSuggestions()))
                .formattingSuggestions(split(analysis.getFormattingSuggestions()))
                .projectSuggestions(split(analysis.getProjectSuggestions()))
                .careerSuggestions(split(analysis.getCareerSuggestions()))
                .jobDescriptionId(analysis.getJobDescription() != null ? analysis.getJobDescription().getId() : null)
                .jobTitle(analysis.getJobDescription() != null ? analysis.getJobDescription().getJobTitle() : null)
                .skillMatchPercent(analysis.getSkillMatchPercent())
                .keywordMatchPercent(analysis.getKeywordMatchPercent())
                .experienceMatchPercent(analysis.getExperienceMatchPercent())
                .interviewProbability(analysis.getInterviewProbability())
                .analyzedAt(analysis.getAnalyzedAt())
                .build();
    }
}
