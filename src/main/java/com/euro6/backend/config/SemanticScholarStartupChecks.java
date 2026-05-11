package com.euro6.backend.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class SemanticScholarStartupChecks implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SemanticScholarStartupChecks.class);

    private final SemanticScholarProperties semanticScholarProperties;

    public SemanticScholarStartupChecks(SemanticScholarProperties semanticScholarProperties) {
        this.semanticScholarProperties = semanticScholarProperties;
    }

    @Override
    public void run(ApplicationArguments args) {
        boolean hasKey =
                semanticScholarProperties.getApiKey() != null
                        && !semanticScholarProperties.getApiKey().isBlank();
        if (!hasKey) {
            log.warn(
                    "SEMANTIC_SCHOLAR_API_KEY / semanticscholar.api-key is empty; outbound Semantic Scholar calls "
                            + "use the shared unauthenticated quota (strict rate limits).");
        }
    }
}
