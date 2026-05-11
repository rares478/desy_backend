package com.euro6.backend.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.euro6.backend.project.Project;
import com.euro6.backend.project.ProjectRepository;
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
class AdminProjectsIntegrationTest {

    private static final String TOKEN = "test-admin-token";

    @LocalServerPort
    private int port;

    @Autowired
    private ProjectRepository projectRepository;

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void clean() {
        projectRepository.deleteAll();
    }

    @Test
    void listProjects_withoutToken_returns401() throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/admin/projects"))
                .GET()
                .build();
        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        assertThat(res.statusCode()).isEqualTo(401);
    }

    @Test
    void crud_withToken() throws Exception {
        String base = "http://localhost:" + port + "/admin/projects";

        String createBody =
                """
                {"title":"New Proj","funder":null,"partner":"ACME","period":"2025","category":"Multi-domain","description":"Hello","impact":"medium","displayOrder":3,"featured":false}
                """;
        HttpRequest createReq = HttpRequest.newBuilder(URI.create(base))
                .header("X-Admin-Token", TOKEN)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(createBody))
                .build();
        HttpResponse<String> createRes = httpClient.send(createReq, HttpResponse.BodyHandlers.ofString());
        assertThat(createRes.statusCode()).isEqualTo(201);
        JsonNode created = objectMapper.readTree(createRes.body());
        long id = created.path("id").asLong();
        assertThat(id).isPositive();
        assertThat(created.path("title").asString()).isEqualTo("New Proj");

        HttpRequest listReq = HttpRequest.newBuilder(URI.create(base))
                .header("X-Admin-Token", TOKEN)
                .GET()
                .build();
        HttpResponse<String> listRes = httpClient.send(listReq, HttpResponse.BodyHandlers.ofString());
        assertThat(listRes.statusCode()).isEqualTo(200);
        assertThat(objectMapper.readTree(listRes.body()).size()).isEqualTo(1);

        String updateBody =
                """
                {"title":"Updated","funder":"EU","partner":null,"period":"2025-2026","category":"Multi-domain","description":"Hi","impact":"high","displayOrder":0,"featured":true}
                """;
        HttpRequest putReq = HttpRequest.newBuilder(URI.create(base + "/" + id))
                .header("X-Admin-Token", TOKEN)
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(updateBody))
                .build();
        HttpResponse<String> putRes = httpClient.send(putReq, HttpResponse.BodyHandlers.ofString());
        assertThat(putRes.statusCode()).isEqualTo(200);
        JsonNode updated = objectMapper.readTree(putRes.body());
        assertThat(updated.path("title").asString()).isEqualTo("Updated");
        assertThat(updated.path("featured").asBoolean()).isTrue();

        HttpRequest delReq = HttpRequest.newBuilder(URI.create(base + "/" + id))
                .header("X-Admin-Token", TOKEN)
                .DELETE()
                .build();
        HttpResponse<String> delRes = httpClient.send(delReq, HttpResponse.BodyHandlers.ofString());
        assertThat(delRes.statusCode()).isEqualTo(204);
        assertThat(projectRepository.count()).isZero();
    }
}
