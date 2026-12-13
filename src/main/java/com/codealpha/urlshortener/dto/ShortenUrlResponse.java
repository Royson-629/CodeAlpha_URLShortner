package com.codealpha.urlshortener.dto;

import java.time.Instant;

/**
 * Response payload containing the generated short code and full shortened link.
 */
public record ShortenUrlResponse(
        String shortCode,
        String shortUrl,
        String originalUrl,
        Instant createdAt
) {
}
