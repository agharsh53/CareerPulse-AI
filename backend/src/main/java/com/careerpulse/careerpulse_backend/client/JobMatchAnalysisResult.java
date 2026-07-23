package com.careerpulse.careerpulse_backend.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Matches the JSON shape requested in
 * {@link# com.careerpulse.util.GeminiPromptBuilder#buildJobMatchPrompt}.
 *
 * Superset of {@link GeminiAnalysisResult}: same base fields (repurposed
 * slightly in this context — see the prompt for the exact framing) plus
 * the four match-percentage fields the job-description-matching phase
 * requires. Kept as a separate record rather than reusing
 * {@code GeminiAnalysisResult} so the two response contracts can evolve
 * independently without one prompt accidentally breaking the other.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record JobMatchAnalysisResult(
        Integer atsCompatibility,
        List<String> strengths,
        List<String> weaknesses,
        List<String> missingKeywords,
        List<String> grammarSuggestions,
        List<String> formattingSuggestions,
        List<String> projectSuggestions,
        List<String> careerSuggestions,
        Double skillMatchPercent,
        Double keywordMatchPercent,
        Double experienceMatchPercent,
        Double interviewProbability) {
}
