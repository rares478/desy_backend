package com.euro6.backend.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.euro6.backend.publication.TrackedAuthorRepository;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AdminAuthorsIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TrackedAuthorRepository trackedAuthorRepository;

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String TOKEN = "test-admin-token";

    @BeforeEach
    void clean() {
        trackedAuthorRepository.deleteAll();
    }

    private String get(String path, String adminToken) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET();
        if (adminToken != null) {
            b.header("X-Admin-Token", adminToken);
        }
        HttpResponse<String> res = httpClient.send(b.build(), HttpResponse.BodyHandlers.ofString());
        return res.body();
    }

    private int getStatus(String path, String adminToken) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET();
        if (adminToken != null) {
            b.header("X-Admin-Token", adminToken);
        }
        HttpResponse<String> res = httpClient.send(b.build(), HttpResponse.BodyHandlers.ofString());
        return res.statusCode();
    }

    private HttpResponse<String> postJson(String path, String json, String adminToken) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json));
        if (adminToken != null) {
            b.header("X-Admin-Token", adminToken);
        }
        return httpClient.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> postEmpty(String path, String adminToken) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .POST(HttpRequest.BodyPublishers.noBody());
        if (adminToken != null) {
            b.header("X-Admin-Token", adminToken);
        }
        return httpClient.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void trackedList_requiresToken() throws Exception {
        assertThat(getStatus("/admin/authors/tracked", null)).isEqualTo(401);
        assertThat(getStatus("/admin/authors/tracked", "wrong")).isEqualTo(401);
    }

    @Test
    void trackedList_emptyWithValidToken() throws Exception {
        String body = get("/admin/authors/tracked", TOKEN);
        assertThat(body).isEqualTo("[]");
    }

    @Test
    void addAndListTracked() throws Exception {
        HttpResponse<String> res = postJson(
                "/admin/authors/tracked",
                "{\"authorId\":\"123\",\"name\":\"Test Professor\",\"url\":\"https://example.com\"}",
                TOKEN);
        assertThat(res.statusCode()).isEqualTo(200);
        JsonNode node = objectMapper.readTree(res.body());
        assertThat(node.path("authorId").asString()).isEqualTo("123");

        String list = get("/admin/authors/tracked", TOKEN);
        assertThat(objectMapper.readTree(list)).hasSize(1);
    }

    @Test
    void sync_returnsSkippedWhenNoTrackedAuthors() throws Exception {
        HttpResponse<String> res = postEmpty("/admin/sync/publications", TOKEN);
        assertThat(res.statusCode()).isEqualTo(200);
        JsonNode n = objectMapper.readTree(res.body());
        assertThat(n.path("status").asString()).isEqualTo("SKIPPED");
    }
}
