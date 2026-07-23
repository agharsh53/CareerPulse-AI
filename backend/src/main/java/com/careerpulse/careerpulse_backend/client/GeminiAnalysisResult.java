package com.careerpulse.careerpulse_backend.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Deserialized from Gemini's raw text response.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record GeminiAnalysisResult(
        Integer atsScore,
        List<String> strengths,
        List<String> weaknesses,
        List<String> missingSkills,
        List<String> grammarSuggestions,
        List<String> formattingSuggestions,
        List<String> projectSuggestions,
        List<String> careerSuggestions) {
}
