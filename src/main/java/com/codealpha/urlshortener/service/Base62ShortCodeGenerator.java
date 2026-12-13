package com.codealpha.urlshortener.service;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Generates URL-safe Base62 short codes using a cryptographically strong random generator.
 */
@Component
public class Base62ShortCodeGenerator implements ShortCodeGenerator {

    private static final String BASE62_ALPHABET =
            "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";

    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public String generate(int length) {
        StringBuilder builder = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            int index = secureRandom.nextInt(BASE62_ALPHABET.length());
            builder.append(BASE62_ALPHABET.charAt(index));
        }
        return builder.toString();
    }
}
