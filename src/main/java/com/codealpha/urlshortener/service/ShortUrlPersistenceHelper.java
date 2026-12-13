package com.codealpha.urlshortener.service;

import com.codealpha.urlshortener.entity.ShortUrl;
import com.codealpha.urlshortener.repository.ShortUrlRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Isolates each insert attempt in its own transaction so a unique-constraint collision
 * rolls back cleanly without marking the retry loop's persistence context as rollback-only.
 */
@Service
public class ShortUrlPersistenceHelper {

    private final ShortUrlRepository shortUrlRepository;

    public ShortUrlPersistenceHelper(ShortUrlRepository shortUrlRepository) {
        this.shortUrlRepository = shortUrlRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ShortUrl saveNewMapping(String shortCode, String originalUrl) {
        return shortUrlRepository.saveAndFlush(new ShortUrl(shortCode, originalUrl));
    }
}
