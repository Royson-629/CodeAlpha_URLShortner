package com.codealpha.urlshortener.service;

/**
 * Strategy for generating candidate short codes.
 */
public interface ShortCodeGenerator {

    String generate(int length);
}
