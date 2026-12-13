package com.codealpha.urlshortener.service;

import com.codealpha.urlshortener.config.ShortenerProperties;
import com.codealpha.urlshortener.dto.ShortenUrlResponse;
import com.codealpha.urlshortener.entity.ShortUrl;
import com.codealpha.urlshortener.exception.ShortCodeGenerationException;
import com.codealpha.urlshortener.exception.ShortCodeNotFoundException;
import com.codealpha.urlshortener.repository.ShortUrlRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business rules for creating unique short URL mappings and resolving short codes.
 */
@Service
public class UrlShortenerService {

    private final ShortUrlRepository shortUrlRepository;
    private final ShortUrlPersistenceHelper persistenceHelper;
    private final ShortCodeGenerator shortCodeGenerator;
    private final ShortenerProperties properties;

    public UrlShortenerService(
            ShortUrlRepository shortUrlRepository,
            ShortUrlPersistenceHelper persistenceHelper,
            ShortCodeGenerator shortCodeGenerator,
            ShortenerProperties properties
    ) {
        this.shortUrlRepository = shortUrlRepository;
        this.persistenceHelper = persistenceHelper;
        this.shortCodeGenerator = shortCodeGenerator;
        this.properties = properties;
    }

    public ShortenUrlResponse shortenUrl(String rawUrl) {
        String normalizedUrl = rawUrl.trim();

        for (int attempt = 1; attempt <= properties.maxGenerationAttempts(); attempt++) {
            String candidateCode = shortCodeGenerator.generate(properties.codeLength());
            if (shortUrlRepository.existsByShortCode(candidateCode)) {
                continue;
            }

            try {
                ShortUrl saved = persistenceHelper.saveNewMapping(candidateCode, normalizedUrl);
                return toResponse(saved);
            } catch (DataIntegrityViolationException ex) {
                // Concurrent collision on the unique short_code constraint; retry with a new code.
            }
        }

        throw new ShortCodeGenerationException(
                "Unable to allocate a unique short code after " + properties.maxGenerationAttempts() + " attempts"
        );
    }

    @Transactional(readOnly = true)
    public String resolveOriginalUrl(String shortCode) {
        return findByCodeOrThrow(shortCode).getOriginalUrl();
    }

    @Transactional(readOnly = true)
    public ShortenUrlResponse getUrlDetails(String shortCode) {
        return toResponse(findByCodeOrThrow(shortCode));
    }

    private ShortUrl findByCodeOrThrow(String shortCode) {
        return shortUrlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new ShortCodeNotFoundException(shortCode));
    }

    private ShortenUrlResponse toResponse(ShortUrl entity) {
        String baseUrl = properties.baseUrl().replaceAll("/+$", "");
        String shortUrl = baseUrl + "/" + entity.getShortCode();
        return new ShortenUrlResponse(
                entity.getShortCode(),
                shortUrl,
                entity.getOriginalUrl(),
                entity.getCreatedAt()
        );
    }
}
