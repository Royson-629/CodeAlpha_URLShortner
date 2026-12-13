package com.codealpha.urlshortener.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/**
 * Bean Validation validator ensuring a value is a well-formed HTTP/HTTPS URL with a valid host.
 */
public class HttpUrlValidator implements ConstraintValidator<ValidHttpUrl, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            // Leave empty/blank checks to @NotBlank so validation errors are not duplicated.
            return true;
        }

        String candidate = value.trim();
        try {
            URI uri = new URI(candidate);
            String scheme = uri.getScheme();
            if (scheme == null) {
                return false;
            }
            String normalizedScheme = scheme.toLowerCase(Locale.ROOT);
            if (!"http".equals(normalizedScheme) && !"https".equals(normalizedScheme)) {
                return false;
            }

            String host = uri.getHost();
            if (host == null || host.isBlank() || host.startsWith(".") || host.endsWith(".") || host.contains("..")) {
                return false;
            }

            uri.toURL();
            return true;
        } catch (URISyntaxException | MalformedURLException | IllegalArgumentException ex) {
            return false;
        }
    }
}
