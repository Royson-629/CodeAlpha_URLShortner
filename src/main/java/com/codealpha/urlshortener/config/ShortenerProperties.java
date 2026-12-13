package com.codealpha.urlshortener.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties controlling shortened link formatting and code generation.
 */
@ConfigurationProperties(prefix = "app.shortener")
public record ShortenerProperties(
        String baseUrl,
        int codeLength,
        int maxGenerationAttempts
) {
    public ShortenerProperties {
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "http://localhost:8081";
        }
        if (codeLength < 4) {
            codeLength = 7;
        }
        if (maxGenerationAttempts < 1) {
            maxGenerationAttempts = 5;
        }
    }
}
