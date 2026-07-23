package com.careerpulse.careerpulse_backend.util;

import com.careerpulse.careerpulse_backend.client.GeminiAnalysisResult;
import com.careerpulse.careerpulse_backend.client.JobMatchAnalysisResult;
import com.careerpulse.careerpulse_backend.exception.GeminiApiException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses Gemini's raw text response into {@link GeminiAnalysisResult}.
 * The request already sets {@code responseMimeType: application/json},
 * which makes Gemini emit valid JSON in the vast majority of cases — but
 * this still defensively strips markdown code fences (```json ... ```)
 * in case a future model revision wraps its output despite that setting.
 */
@Component
public class GeminiResponseParser {

    private static final Pattern CODE_FENCE = Pattern.compile("```(?:json)?\\s*([\\s\\S]*?)\\s*```");

    private final ObjectMapper objectMapper = new ObjectMapper();

    public GeminiAnalysisResult parse(String rawResponse) {
        String cleaned = stripCodeFences(rawResponse);

        try {
            GeminiAnalysisResult result = objectMapper.readValue(cleaned, GeminiAnalysisResult.class);
            return normalize(result);
        } catch (Exception ex) {
            throw new GeminiApiException(
                    "Failed to parse Gemini's response as the expected JSON structure", ex);
        }
    }

    private String stripCodeFences(String raw) {
        if (raw == null) return "";
        Matcher matcher = CODE_FENCE.matcher(raw.trim());
        return matcher.find() ? matcher.group(1).trim() : raw.trim();
    }

    /**
     * Guards against Gemini omitting a field or sending null instead of
     * the requested empty array, so downstream code never has to
     * null-check each field individually.
     */
    private GeminiAnalysisResult normalize(GeminiAnalysisResult result) {
        return new GeminiAnalysisResult(
                result.atsScore() == null ? 0 : Math.max(0, Math.min(100, result.atsScore())),
                orEmpty(result.strengths()),
                orEmpty(result.weaknesses()),
                orEmpty(result.missingSkills()),
                orEmpty(result.grammarSuggestions()),
                orEmpty(result.formattingSuggestions()),
                orEmpty(result.projectSuggestions()),
                orEmpty(result.careerSuggestions()));
    }

    private List<String> orEmpty(List<String> list) {
        return list == null ? List.of() : list;
    }

    public JobMatchAnalysisResult parseJobMatch(String rawResponse) {
        String cleaned = stripCodeFences(rawResponse);

        try {
            JobMatchAnalysisResult result = objectMapper.readValue(cleaned, JobMatchAnalysisResult.class);
            return normalizeJobMatch(result);
        } catch (Exception ex) {
            throw new GeminiApiException(
                    "Failed to parse Gemini's job-match response as the expected JSON structure", ex);
        }
    }

    private JobMatchAnalysisResult normalizeJobMatch(JobMatchAnalysisResult result) {
        return new JobMatchAnalysisResult(
                clampIntPercent(result.atsCompatibility()),
                orEmpty(result.strengths()),
                orEmpty(result.weaknesses()),
                orEmpty(result.missingKeywords()),
                orEmpty(result.grammarSuggestions()),
                orEmpty(result.formattingSuggestions()),
                orEmpty(result.projectSuggestions()),
                orEmpty(result.careerSuggestions()),
                clampDoublePercent(result.skillMatchPercent()),
                clampDoublePercent(result.keywordMatchPercent()),
                clampDoublePercent(result.experienceMatchPercent()),
                clampDoublePercent(result.interviewProbability()));
    }

    private int clampIntPercent(Integer value) {
        int v = value == null ? 0 : value;
        return Math.max(0, Math.min(100, v));
    }

    private double clampDoublePercent(Double value) {
        double v = value == null ? 0.0 : value;
        return Math.max(0.0, Math.min(100.0, v));
    }
}
