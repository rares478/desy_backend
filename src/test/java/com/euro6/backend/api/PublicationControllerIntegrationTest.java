package com.euro6.backend.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.euro6.backend.publication.Publication;
import com.euro6.backend.publication.PublicationRepository;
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
class PublicationControllerIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private PublicationRepository publicationRepository;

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
        publicationRepository.deleteAll();
        Publication p = new Publication();
        p.setPaperId("abc123");
        p.setTitle("Neural Networks for Safety");
        p.setYear(2023);
        p.setJournal("IEEE Access");
        p.setCategory("Computer Science");
        p.setFieldsOfStudyJson("[\"Computer Science\",\"Robotics\"]");
        p.setFieldsOfStudyMatch("|computer science|robotics|");
        p.setShortDescription("Short abstract here.");
        p.setPaperAbstract("This is the full abstract text for integration testing.");
        p.setAuthorsJson("[\"Alice Example\",\"Bob Example\"]");
        p.setOpenAccessPdfUrl("https://example.com/open.pdf");
        p.setIndexingJson("[\"Journal\",\"OpenAccess\"]");
        p.setTitleSearch("neural networks for safety");
        p.setJournalSearch("ieee access");
        publicationRepository.save(p);
    }

    @Test
    void listPublications_supportsSearchAndCategory() throws Exception {
        String body = get("/api/publications?search=neural&category=Computer%20Science");
        JsonNode root = objectMapper.readTree(body);
        assertThat(root.path("totalElements").asLong()).isEqualTo(1L);
        JsonNode first = root.path("content").get(0);
        assertThat(first.path("title").asString()).isEqualTo("Neural Networks for Safety");
        assertThat(first.path("authors").get(0).asString()).isEqualTo("Alice Example");
        assertThat(first.path("openAccessPdfUrl").asString()).isEqualTo("https://example.com/open.pdf");
        assertThat(first.path("fieldsOfStudy").get(0).asString()).isEqualTo("Computer Science");
    }

    @Test
    void listPublications_expertiseCps_matchesRoboticsField() throws Exception {
        String body = get("/api/publications?expertise=cps&size=20");
        JsonNode root = objectMapper.readTree(body);
        assertThat(root.path("totalElements").asLong()).isEqualTo(1L);
    }

    @Test
    void listPublications_invalidExpertise_returns400() throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/publications?expertise=unknown"))
                .GET()
                .build();
        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        assertThat(res.statusCode()).isEqualTo(400);
    }

    @Test
    void getById_returnsFullAbstract() throws Exception {
        Publication saved = publicationRepository.findAll().getFirst();
        String body = get("/api/publications/" + saved.getId());
        JsonNode root = objectMapper.readTree(body);
        assertThat(root.path("title").asString()).isEqualTo("Neural Networks for Safety");
        assertThat(root.path("fullAbstract").asString()).contains("full abstract");
        assertThat(root.path("authors").get(1).asString()).isEqualTo("Bob Example");
    }

    @Test
    void stats_returnsCounts() throws Exception {
        String body = get("/api/publications/stats");
        JsonNode root = objectMapper.readTree(body);
        assertThat(root.path("totalPublications").asLong()).isEqualTo(1L);
        assertThat(root.path("recentPublicationsYear2023Plus").asLong()).isEqualTo(1L);
        assertThat(root.path("distinctIndexingServices").asInt()).isEqualTo(2);
    }

    @Test
    void listPublications_searchMatchesAuthorInJson() throws Exception {
        String body = get("/api/publications?search=alice");
        JsonNode root = objectMapper.readTree(body);
        assertThat(root.path("totalElements").asLong()).isEqualTo(1L);
        assertThat(root.path("content").get(0).path("title").asString()).isEqualTo("Neural Networks for Safety");
    }

    @Test
    void listPublications_filterByAuthorParam() throws Exception {
        String body = get("/api/publications?author=Bob%20Example");
        JsonNode root = objectMapper.readTree(body);
        assertThat(root.path("totalElements").asLong()).isEqualTo(1L);
    }

    @Test
    void facets_returnsYearsAndCategories() throws Exception {
        String body = get("/api/publications/facets");
        JsonNode root = objectMapper.readTree(body);
        assertThat(root.path("years").get(0).asInt()).isEqualTo(2023);
        assertThat(root.path("categories").isArray()).isTrue();
        assertThat(root.path("categories").toString()).contains("Computer Science");
        assertThat(root.path("authors").isArray()).isTrue();
        assertThat(root.path("authors").toString()).contains("Alice Example");
    }

    @Test
    void listPublications_ordersNullYearLast() throws Exception {
        Publication noYear = new Publication();
        noYear.setPaperId("no-year-1");
        noYear.setTitle("AAAA Early Title");
        noYear.setYear(null);
        noYear.setJournal("Journal X");
        noYear.setCategory("Computer Science");
        noYear.setFieldsOfStudyJson("[\"Computer Science\"]");
        noYear.setFieldsOfStudyMatch("|computer science|");
        noYear.setShortDescription("Short.");
        noYear.setPaperAbstract("Abstract.");
        noYear.setAuthorsJson("[\"Carol Example\"]");
        noYear.setOpenAccessPdfUrl(null);
        noYear.setIndexingJson("[\"Journal\"]");
        noYear.setTitleSearch("aaaa early title");
        noYear.setJournalSearch("journal x");
        publicationRepository.save(noYear);

        String body = get("/api/publications?size=20");
        JsonNode root = objectMapper.readTree(body);
        assertThat(root.path("totalElements").asLong()).isEqualTo(2L);
        JsonNode first = root.path("content").get(0);
        JsonNode second = root.path("content").get(1);
        assertThat(first.path("year").asInt()).isEqualTo(2023);
        assertThat(first.path("title").asString()).isEqualTo("Neural Networks for Safety");
        assertThat(second.path("year").isNull()).isTrue();
        assertThat(second.path("title").asString()).isEqualTo("AAAA Early Title");
    }
}
