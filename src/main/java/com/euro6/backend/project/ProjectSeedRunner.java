package com.euro6.backend.project;

import java.io.InputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Seeds {@code projects} from {@code classpath:seed-projects.json} when the table is empty (dev profile only).
 */
@Component
@Profile("dev")
public class ProjectSeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ProjectSeedRunner.class);

    private final ProjectRepository projectRepository;
    private final ObjectMapper objectMapper;

    public ProjectSeedRunner(ProjectRepository projectRepository, ObjectMapper objectMapper) {
        this.projectRepository = projectRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (projectRepository.count() > 0) {
            return;
        }
        ClassPathResource res = new ClassPathResource("seed-projects.json");
        if (!res.exists()) {
            log.warn("seed-projects.json missing; skipping project seed");
            return;
        }
        try (InputStream in = res.getInputStream()) {
            var root = objectMapper.readTree(in);
            if (!root.isArray()) {
                log.warn("seed-projects.json must be a JSON array");
                return;
            }
            int n = 0;
            for (var node : root) {
                Project p = new Project();
                p.setTitle(text(node, "title"));
                p.setFunder(nullIfBlank(text(node, "funder")));
                p.setPartner(nullIfBlank(text(node, "partner")));
                p.setPeriod(text(node, "period"));
                p.setCategory(text(node, "category"));
                p.setDescription(text(node, "description"));
                p.setImpact(text(node, "impact"));
                p.setDisplayOrder(node.path("displayOrder").asInt(n));
                p.setFeatured(node.path("featured").asBoolean(false));
                projectRepository.save(p);
                n++;
            }
            log.info("Seeded {} projects from seed-projects.json", n);
        }
    }

    private static String text(JsonNode node, String field) {
        var v = node.get(field);
        return v == null || v.isNull() ? "" : v.asText("");
    }

    private static String nullIfBlank(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
