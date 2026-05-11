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
class ProjectControllerIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private ProjectRepository projectRepository;

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private String get(String path) throws Exception {
        HttpRequest req =
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build();
        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        assertThat(res.statusCode()).isEqualTo(200);
        return res.body();
    }

    @BeforeEach
    void seed() {
        projectRepository.deleteAll();
        projectRepository.save(sample("Alpha CPS", "Cyber-Physical Systems", true));
        projectRepository.save(sample("Beta IS", "Intelligent Systems", false));
    }

    private static Project sample(String title, String category, boolean featured) {
        Project p = new Project();
        p.setTitle(title);
        p.setFunder(null);
        p.setPartner("PartnerCo");
        p.setPeriod("2024");
        p.setCategory(category);
        p.setDescription("Desc");
        p.setImpact("high");
        p.setDisplayOrder(0);
        p.setFeatured(featured);
        return p;
    }

    @Test
    void listAllProjects() throws Exception {
        String body = get("/api/projects");
        JsonNode root = objectMapper.readTree(body);
        assertThat(root.isArray()).isTrue();
        assertThat(root.size()).isEqualTo(2);
    }

    @Test
    void listByCategory() throws Exception {
        String body = get("/api/projects?category=Cyber-Physical%20Systems");
        JsonNode root = objectMapper.readTree(body);
        assertThat(root.size()).isEqualTo(1);
        assertThat(root.get(0).path("title").asString()).isEqualTo("Alpha CPS");
    }

    @Test
    void listFeaturedOnly() throws Exception {
        String body = get("/api/projects?featured=true");
        JsonNode root = objectMapper.readTree(body);
        assertThat(root.size()).isEqualTo(1);
        assertThat(root.get(0).path("title").asString()).isEqualTo("Alpha CPS");
        assertThat(root.get(0).path("featured").asBoolean()).isTrue();
    }
}
