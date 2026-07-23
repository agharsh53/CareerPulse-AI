package com.careerpulse.careerpulse_backend.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResumeAnalysisResponse {

    private Long analysisId;
    private Long resumeId;
    private Integer atsScore;
    private List<String> strengths;
    private List<String> weaknesses;
    private List<String> missingSkills;
    private List<String> grammarSuggestions;
    private List<String> formattingSuggestions;
    private List<String> projectSuggestions;
    private List<String> careerSuggestions;

    // Populated only for analyses run against a job description
    // (Phase 8) — null on a plain analysis (Phase 7).
    private Long jobDescriptionId;
    private String jobTitle;
    private BigDecimal skillMatchPercent;
    private BigDecimal keywordMatchPercent;
    private BigDecimal experienceMatchPercent;
    private BigDecimal interviewProbability;

    private LocalDateTime analyzedAt;
}
