package com.careerpulse.careerpulse_backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.web.client.RestClient;

/**
 * Uses {@link SimpleClientHttpRequestFactory} rather than the newer
 * ClientHttpRequestFactoryBuilder APIs, since those have shifted across
 * recent Spring Framework versions — this keeps the config compiling
 * whether your local Maven resolves Spring Boot 3.3.x or a newer line.
 */
@Configuration
@EnableRetry
public class GeminiConfig {

    @Bean
    public RestClient geminiRestClient(
            @Value("${gemini.api.connect-timeout-ms:5000}") int connectTimeoutMs,
            @Value("${gemini.api.read-timeout-ms:30000}") int readTimeoutMs) {

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeoutMs);
        factory.setReadTimeout(readTimeoutMs);

        return RestClient.builder()
                .requestFactory(factory)
                .build();
    }
}
