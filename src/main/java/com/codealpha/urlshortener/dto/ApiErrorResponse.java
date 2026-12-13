package com.codealpha.urlshortener.dto;

import java.time.Instant;
import java.util.List;

/**
 * Standardized error payload returned for validation, lookup, and server errors.
 */
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<String> details
) {
}
