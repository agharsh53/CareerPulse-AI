package com.careerpulse.careerpulse_backend.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Minimal request/response models for Google's Gemini
 * {@code generateContent} REST endpoint — only the fields CareerPulse
 * actually uses, not the full API surface.
 */
public final class GeminiModels {

    private GeminiModels() {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record GeminiRequest(
            List<Content> contents,
            GenerationConfig generationConfig) {

        public static GeminiRequest of(String prompt) {
            return new GeminiRequest(
                    List.of(new Content(List.of(new Part(prompt)))),
                    new GenerationConfig(0.4, "application/json"));
        }
    }

    public record Content(List<Part> parts) {
    }

    public record Part(String text) {
    }

    public record GenerationConfig(Double temperature, String responseMimeType) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GeminiResponse(List<Candidate> candidates) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Candidate(Content content, String finishReason) {
    }
}
