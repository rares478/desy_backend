package com.euro6.backend.integration.semanticscholar;

import com.euro6.backend.config.SemanticScholarProperties;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class SemanticScholarHttpClient {

    private static final Logger log = LoggerFactory.getLogger(SemanticScholarHttpClient.class);

    private final SemanticScholarProperties properties;
    private final GlobalSemanticScholarRateLimiter rateLimiter;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public SemanticScholarHttpClient(
            SemanticScholarProperties properties,
            GlobalSemanticScholarRateLimiter rateLimiter,
            ObjectMapper objectMapper) {
        this.properties = properties;
        this.rateLimiter = rateLimiter;
        this.objectMapper = objectMapper;
        this.httpClient =
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(30)).build();
    }

    /**
     * Any Academic Graph GET under {@code semanticscholar.base-url}, with global rate limit and retries.
     */
    public JsonNode getGraph(URI requestUri) throws IOException, InterruptedException {
        int maxAttempts = 6;
        long backoffMs = 1500L;

        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            rateLimiter.acquireSlot();
            HttpRequest.Builder rb = HttpRequest.newBuilder(requestUri)
                    .timeout(Duration.ofMinutes(2))
                    .header("Accept", "application/json")
                    .GET();
            String key = properties.getApiKey();
            if (key != null && !key.isBlank()) {
                rb.header("x-api-key", key.trim());
            }

            HttpResponse<String> response = httpClient.send(rb.build(), HttpResponse.BodyHandlers.ofString());
            int code = response.statusCode();
            if (code == 429) {
                log.warn("Semantic Scholar returned 429 Too Many Requests; backing off (attempt {})", attempt + 1);
                Thread.sleep(backoffMs * (attempt + 1));
                continue;
            }
            if (code >= 500 && code <= 599) {
                log.warn("Semantic Scholar returned {} ; retrying (attempt {})", code, attempt + 1);
                Thread.sleep(backoffMs * (attempt + 1));
                continue;
            }
            if (code != 200) {
                throw new IOException("Semantic Scholar HTTP " + code + ": " + truncate(response.body(), 500));
            }
            return objectMapper.readTree(response.body());
        }
        throw new IOException("Semantic Scholar request failed after retries");
    }

    public URI buildAuthorSearchUri(String query, String fields, int limit, int offset) {
        String base = properties.getBaseUrl().replaceAll("/+$", "");
        return URI.create(base + "/author/search?query=" + URLEncoder.encode(query, StandardCharsets.UTF_8)
                + "&fields=" + URLEncoder.encode(fields, StandardCharsets.UTF_8)
                + "&limit=" + limit
                + "&offset=" + offset);
    }

    public URI buildAuthorDetailUri(String authorId, String fields) {
        String base = properties.getBaseUrl().replaceAll("/+$", "");
        String encFields = URLEncoder.encode(fields, StandardCharsets.UTF_8);
        return URI.create(base + "/author/" + URLEncoder.encode(authorId, StandardCharsets.UTF_8) + "?fields=" + encFields);
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }
}
