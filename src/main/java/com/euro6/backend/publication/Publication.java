package com.euro6.backend.publication;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "publications")
public class Publication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "paper_id", nullable = false, length = 64, unique = true)
    private String paperId;

    @Column(nullable = false, length = 2048)
    private String title;

    @Column(name = "pub_year")
    private Integer year;

    @Column(length = 512)
    private String journal;

    /**
     * Human-readable field-of-study line: all distinct labels joined with {@code ·} (from Semantic Scholar
     * {@code fieldsOfStudy} + {@code s2FieldsOfStudy}), truncated to fit the column.
     */
    @Column(nullable = false, length = 512)
    private String category;

    /** JSON array of strings from Semantic Scholar {@code fieldsOfStudy}. */
    @Column(name = "fields_of_study_json", columnDefinition = "TEXT")
    private String fieldsOfStudyJson;

    /**
     * Lowercase pipe-delimited tokens for portable filtering, e.g. {@code |computer science|robotics|}. Tokens
     * have {@code |} replaced with spaces before wrapping.
     */
    @Column(name = "fields_of_study_match", columnDefinition = "TEXT")
    private String fieldsOfStudyMatch;

    @Column(name = "short_description", length = 4000)
    private String shortDescription;

    @Column(name = "paper_abstract", columnDefinition = "TEXT")
    private String paperAbstract;

    @Column(name = "authors_json", columnDefinition = "TEXT")
    private String authorsJson;

    @Column(name = "open_access_pdf_url", length = 2048)
    private String openAccessPdfUrl;

    @Column(name = "indexing_json", nullable = false, length = 4000)
    private String indexingJson;

    @Column(name = "title_search", nullable = false, length = 2048)
    private String titleSearch;

    @Column(name = "journal_search", nullable = false, length = 512)
    private String journalSearch;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getPaperId() {
        return paperId;
    }

    public void setPaperId(String paperId) {
        this.paperId = paperId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Integer getYear() {
        return year;
    }

    public void setYear(Integer year) {
        this.year = year;
    }

    public String getJournal() {
        return journal;
    }

    public void setJournal(String journal) {
        this.journal = journal;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getFieldsOfStudyJson() {
        return fieldsOfStudyJson;
    }

    public void setFieldsOfStudyJson(String fieldsOfStudyJson) {
        this.fieldsOfStudyJson = fieldsOfStudyJson;
    }

    public String getFieldsOfStudyMatch() {
        return fieldsOfStudyMatch;
    }

    public void setFieldsOfStudyMatch(String fieldsOfStudyMatch) {
        this.fieldsOfStudyMatch = fieldsOfStudyMatch;
    }

    public String getShortDescription() {
        return shortDescription;
    }

    public void setShortDescription(String shortDescription) {
        this.shortDescription = shortDescription;
    }

    public String getPaperAbstract() {
        return paperAbstract;
    }

    public void setPaperAbstract(String paperAbstract) {
        this.paperAbstract = paperAbstract;
    }

    public String getAuthorsJson() {
        return authorsJson;
    }

    public void setAuthorsJson(String authorsJson) {
        this.authorsJson = authorsJson;
    }

    public String getOpenAccessPdfUrl() {
        return openAccessPdfUrl;
    }

    public void setOpenAccessPdfUrl(String openAccessPdfUrl) {
        this.openAccessPdfUrl = openAccessPdfUrl;
    }

    public String getIndexingJson() {
        return indexingJson;
    }

    public void setIndexingJson(String indexingJson) {
        this.indexingJson = indexingJson;
    }

    public String getTitleSearch() {
        return titleSearch;
    }

    public void setTitleSearch(String titleSearch) {
        this.titleSearch = titleSearch;
    }

    public String getJournalSearch() {
        return journalSearch;
    }

    public void setJournalSearch(String journalSearch) {
        this.journalSearch = journalSearch;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
