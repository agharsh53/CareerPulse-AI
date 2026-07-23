package com.careerpulse.careerpulse_backend.client;

import com.careerpulse.careerpulse_backend.client.GeminiModels.GeminiRequest;
import com.careerpulse.careerpulse_backend.client.GeminiModels.GeminiResponse;
import com.careerpulse.careerpulse_backend.client.GeminiModels.Part;
import com.careerpulse.careerpulse_backend.exception.GeminiApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Thin client around Google's Gemini {@code generateContent} REST endpoint.
 *
 * Retries only on transient failures — server-side errors (5xx) and
 * network/timeout issues. Client errors (4xx: bad API key, malformed
 * request, quota exceeded) are not retried since retrying won't change
 * the outcome.
 */
@Component
@Slf4j
public class GeminiClient {

    private final RestClient restClient;
    private final String apiUrl;
    private final String apiKey;

    public GeminiClient(
            RestClient geminiRestClient,
            @Value("${gemini.api.url}") String apiUrl,
            @Value("${gemini.api.key}") String apiKey) {
        this.restClient = geminiRestClient;
        this.apiUrl = apiUrl;
        this.apiKey = apiKey;
    }

    @Retryable(
            value = {HttpServerErrorException.class, ResourceAccessException.class},
            maxAttemptsExpression = "${gemini.api.max-retries:3}",
            backoff = @Backoff(delayExpression = "${gemini.api.retry-backoff-ms:1000}", multiplier = 2))
    public String generateContent(String prompt) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new GeminiApiException(
                    "GEMINI_API_KEY is not configured. Set it as an environment variable before calling the analysis endpoint.");
        }

        GeminiRequest request = GeminiRequest.of(prompt);

        try {
            GeminiResponse response = restClient.post()
                    .uri(apiUrl)
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(GeminiResponse.class);

            return extractText(response);

        } catch (HttpClientErrorException ex) {
            // 4xx — not retried, fails fast with a clear message.
            throw new GeminiApiException(
                    "Gemini API rejected the request (" + ex.getStatusCode() + "): " + ex.getMessage(), ex);
        }
    }

    private String extractText(GeminiResponse response) {
        if (response == null || response.candidates() == null || response.candidates().isEmpty()) {
            throw new GeminiApiException("Gemini API returned no candidates");
        }

        List<Part> parts = response.candidates().get(0).content().parts();
        if (parts == null || parts.isEmpty() || parts.get(0).text() == null) {
            throw new GeminiApiException("Gemini API returned an empty response");
        }

        return parts.get(0).text();
    }
}
