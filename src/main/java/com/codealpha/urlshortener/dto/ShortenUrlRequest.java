package com.codealpha.urlshortener.dto;

import com.codealpha.urlshortener.validation.ValidHttpUrl;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for shortening an HTTP or HTTPS URL.
 */
public record ShortenUrlRequest(
        @NotBlank(message = "URL is required")
        @Size(max = 2048, message = "URL must be at most 2048 characters")
        @ValidHttpUrl
        String url
) {
}
