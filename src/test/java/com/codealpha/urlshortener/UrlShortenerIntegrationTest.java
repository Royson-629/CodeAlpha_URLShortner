package com.codealpha.urlshortener;

import com.codealpha.urlshortener.entity.ShortUrl;
import com.codealpha.urlshortener.repository.ShortUrlRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UrlShortenerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ShortUrlRepository shortUrlRepository;

    @BeforeEach
    void setUp() {
        shortUrlRepository.deleteAll();
    }

    @Test
    void shouldCreateShortUrlAndRedirectToOriginalUrl() throws Exception {
        String longUrl = "https://example.com/docs/spring-boot?section=jpa";
        String requestBody = objectMapper.writeValueAsString(new UrlPayload(longUrl));

        MvcResult createResult = mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shortCode").isNotEmpty())
                .andExpect(jsonPath("$.shortUrl").isNotEmpty())
                .andExpect(jsonPath("$.originalUrl").value(longUrl))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andReturn();

        JsonNode json = objectMapper.readTree(createResult.getResponse().getContentAsString());
        String shortCode = json.get("shortCode").asText();
        String shortUrl = json.get("shortUrl").asText();

        assertThat(shortCode).hasSize(7);
        assertThat(shortUrl).isEqualTo("http://localhost:8081/" + shortCode);
        assertThat(shortUrlRepository.findByShortCode(shortCode)).isPresent();

        mockMvc.perform(get("/{shortCode}", shortCode))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", longUrl));

        mockMvc.perform(get("/api/urls/{shortCode}", shortCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shortCode").value(shortCode))
                .andExpect(jsonPath("$.originalUrl").value(longUrl));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "   ",
            "not-a-url",
            "ftp://example.com/archive.zip",
            "javascript:alert(1)",
            "https:///missing-host",
            "http://..invalid"
    })
    void shouldReturn400ForInvalidUrls(String invalidUrl) throws Exception {
        String requestBody = objectMapper.writeValueAsString(new UrlPayload(invalidUrl));

        mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void shouldReturn400ForMalformedJson() throws Exception {
        mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void shouldReturn404ForUnknownShortCode() throws Exception {
        mockMvc.perform(get("/{shortCode}", "missing1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(get("/api/urls/{shortCode}", "missing1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void shouldServeFrontendPageAndAssetsWithoutRedirectConflict() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("index.html"));

        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Simple URL Shortener")));

        mockMvc.perform(get("/assets/styles.css"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/assets/app.js"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldEnforceUniqueShortCodeConstraintInDatabase() {
        shortUrlRepository.saveAndFlush(new ShortUrl("dupCode", "https://example.com/one"));

        assertThatThrownBy(() ->
                shortUrlRepository.saveAndFlush(new ShortUrl("dupCode", "https://example.com/two"))
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    private record UrlPayload(String url) {
    }
}
