package com.codealpha.urlshortener.exception;

public class ShortCodeNotFoundException extends RuntimeException {

    public ShortCodeNotFoundException(String shortCode) {
        super("Short URL not found for code: " + shortCode);
    }
}
