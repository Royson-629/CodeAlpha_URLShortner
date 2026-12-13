package com.codealpha.urlshortener;

import com.codealpha.urlshortener.config.ShortenerProperties;
import com.codealpha.urlshortener.dto.ShortenUrlResponse;
import com.codealpha.urlshortener.entity.ShortUrl;
import com.codealpha.urlshortener.exception.ShortCodeGenerationException;
import com.codealpha.urlshortener.repository.ShortUrlRepository;
import com.codealpha.urlshortener.service.ShortCodeGenerator;
import com.codealpha.urlshortener.service.ShortUrlPersistenceHelper;
import com.codealpha.urlshortener.service.UrlShortenerService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UrlShortenerCollisionTest {

    @Mock
    private ShortUrlRepository shortUrlRepository;

    @Mock
    private ShortUrlPersistenceHelper persistenceHelper;

    @Mock
    private ShortCodeGenerator shortCodeGenerator;

    @Test
    void shouldRetryWhenGeneratedCodeAlreadyExistsOrCollidesOnInsert() {
        ShortenerProperties properties = new ShortenerProperties("http://localhost:8081", 7, 5);
        UrlShortenerService service = new UrlShortenerService(
                shortUrlRepository,
                persistenceHelper,
                shortCodeGenerator,
                properties
        );

        when(shortCodeGenerator.generate(7)).thenReturn("taken01", "raced02", "fresh03");
        when(shortUrlRepository.existsByShortCode("taken01")).thenReturn(true);
        when(shortUrlRepository.existsByShortCode("raced02")).thenReturn(false);
        when(shortUrlRepository.existsByShortCode("fresh03")).thenReturn(false);

        when(persistenceHelper.saveNewMapping("raced02", "https://example.com"))
                .thenThrow(new DataIntegrityViolationException("duplicate key value violates unique constraint"));
        when(persistenceHelper.saveNewMapping("fresh03", "https://example.com"))
                .thenReturn(new ShortUrl("fresh03", "https://example.com"));

        ShortenUrlResponse response = service.shortenUrl("https://example.com");

        assertThat(response.shortCode()).isEqualTo("fresh03");
        assertThat(response.shortUrl()).isEqualTo("http://localhost:8081/fresh03");
        verify(shortCodeGenerator, times(3)).generate(7);
    }

    @Test
    void shouldFailWhenAllCollisionRetriesAreExhausted() {
        ShortenerProperties properties = new ShortenerProperties("http://localhost:8081", 7, 3);
        UrlShortenerService service = new UrlShortenerService(
                shortUrlRepository,
                persistenceHelper,
                shortCodeGenerator,
                properties
        );

        when(shortCodeGenerator.generate(7)).thenReturn("dup0001", "dup0002", "dup0003");
        when(shortUrlRepository.existsByShortCode("dup0001")).thenReturn(true);
        when(shortUrlRepository.existsByShortCode("dup0002")).thenReturn(true);
        when(shortUrlRepository.existsByShortCode("dup0003")).thenReturn(true);

        assertThatThrownBy(() -> service.shortenUrl("https://example.com"))
                .isInstanceOf(ShortCodeGenerationException.class);
    }
}
