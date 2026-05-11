package com.euro6.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "semanticscholar")
public class SemanticScholarProperties {

    /** API key for header {@code x-api-key}. */
    private String apiKey = "";

    private String baseUrl = "https://api.semanticscholar.org/graph/v1";

    /** Minimum spacing between outbound Semantic Scholar HTTP calls. */
    private long minIntervalMs = 1100L;

    /** Default page size for {@code /author/search}. */
    private int authorSearchLimit = 20;

    /**
     * Comma-separated fields for {@code GET /author/{id}} including nested papers.* (used during sync).
     */
    private String authorPaperFields =
            "name,url,papers.paperId,papers.title,papers.year,papers.abstract,papers.publicationDate,"
                    + "papers.venue,papers.publicationTypes,papers.fieldsOfStudy,papers.s2FieldsOfStudy,"
                    + "papers.isOpenAccess,papers.externalIds,papers.authors,papers.openAccessPdf";

    /** Fields returned for admin author search (lightweight). */
    private String authorSearchFields = "name,url";

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public long getMinIntervalMs() {
        return minIntervalMs;
    }

    public void setMinIntervalMs(long minIntervalMs) {
        this.minIntervalMs = minIntervalMs;
    }

    public int getAuthorSearchLimit() {
        return authorSearchLimit;
    }

    public void setAuthorSearchLimit(int authorSearchLimit) {
        this.authorSearchLimit = authorSearchLimit;
    }

    public String getAuthorPaperFields() {
        return authorPaperFields;
    }

    public void setAuthorPaperFields(String authorPaperFields) {
        this.authorPaperFields = authorPaperFields;
    }

    public String getAuthorSearchFields() {
        return authorSearchFields;
    }

    public void setAuthorSearchFields(String authorSearchFields) {
        this.authorSearchFields = authorSearchFields;
    }
}
