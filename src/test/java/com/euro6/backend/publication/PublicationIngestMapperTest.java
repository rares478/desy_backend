package com.euro6.backend.publication;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@ActiveProfiles("test")
class PublicationIngestMapperTest {

    @Autowired
    private PublicationIngestMapper mapper;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void mapsSemanticScholarPaperPayload() throws Exception {
        String json =
                """
                {
                  "paperId": "649def34f8be52c8b66281af98ae884c09eaf0a8",
                  "title": "Machine learning for intrusion detection",
                  "abstract": "We study ML for IDS.",
                  "year": 2022,
                  "publicationDate": null,
                  "venue": "Computers & Security",
                  "publicationTypes": ["JournalArticle"],
                  "fieldsOfStudy": ["Computer Science", "Computer Security"],
                  "isOpenAccess": false,
                  "externalIds": {"DOI": "10.1000/xyz"},
                  "authors": [{"name": "Alice Researcher"}, {"name": "Bob Author"}],
                  "openAccessPdf": {"url": "https://example.org/paper.pdf", "status": "GREEN"}
                }
                """;
        JsonNode node = objectMapper.readTree(json);
        Publication p = mapper.fromPaperNode(node);
        assertThat(p.getPaperId()).isEqualTo("649def34f8be52c8b66281af98ae884c09eaf0a8");
        assertThat(p.getYear()).isEqualTo(2022);
        assertThat(p.getJournal()).contains("Security");
        assertThat(p.getCategory()).isEqualTo("Computer Science · Computer Security");
        assertThat(p.getFieldsOfStudyJson()).contains("Computer Science").contains("Computer Security");
        assertThat(p.getFieldsOfStudyMatch()).isEqualTo("|computer science|computer security|");
        assertThat(p.getShortDescription()).contains("ML for IDS");
        assertThat(p.getPaperAbstract()).isEqualTo("We study ML for IDS.");
        assertThat(p.getAuthorsJson()).contains("Alice Researcher").contains("Bob Author");
        assertThat(p.getOpenAccessPdfUrl()).isEqualTo("https://example.org/paper.pdf");
        assertThat(p.getIndexingJson()).contains("OpenAccess");
    }

    @Test
    void doesNotTagOpenAccessWhenPdfObjectHasNoUrl() throws Exception {
        String json =
                """
                {
                  "paperId": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                  "title": "Closed access paper",
                  "abstract": "Abstract.",
                  "year": 2021,
                  "venue": "Some Venue",
                  "publicationTypes": ["JournalArticle"],
                  "fieldsOfStudy": ["Computer Science"],
                  "isOpenAccess": true,
                  "openAccessPdf": {"status": "CLOSED"}
                }
                """;
        JsonNode node = objectMapper.readTree(json);
        Publication p = mapper.fromPaperNode(node);
        assertThat(p.getOpenAccessPdfUrl()).isNull();
        assertThat(p.getIndexingJson()).doesNotContain("OpenAccess");
    }

    @Test
    void mergesS2FieldsOfStudyWhenPresent() throws Exception {
        String json =
                """
                {
                  "paperId": "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
                  "title": "Soil carbon under warming",
                  "abstract": "Abstract.",
                  "year": 2020,
                  "venue": "Global Change Biology",
                  "publicationTypes": ["JournalArticle"],
                  "fieldsOfStudy": [],
                  "s2FieldsOfStudy": [
                    {"category": "Environmental Science", "source": "s2-fos-model"},
                    {"category": "Biology", "source": "s2-fos-model"}
                  ],
                  "isOpenAccess": false,
                  "authors": []
                }
                """;
        JsonNode node = objectMapper.readTree(json);
        Publication p = mapper.fromPaperNode(node);
        assertThat(p.getCategory()).isEqualTo("Environmental Science · Biology");
        assertThat(p.getFieldsOfStudyJson()).contains("Environmental Science").contains("Biology");
        assertThat(p.getFieldsOfStudyMatch()).isEqualTo("|environmental science|biology|");
    }

    @Test
    void dedupesCaseInsensitiveAcrossFieldsAndS2() throws Exception {
        String json =
                """
                {
                  "paperId": "cccccccccccccccccccccccccccccccccccccccc",
                  "title": "Cross paper",
                  "abstract": "A.",
                  "year": 2019,
                  "venue": "Venue",
                  "publicationTypes": ["JournalArticle"],
                  "fieldsOfStudy": ["Computer Science"],
                  "s2FieldsOfStudy": [
                    {"category": "computer science", "source": "external"},
                    {"category": "Medicine", "source": "s2-fos-model"}
                  ],
                  "isOpenAccess": false,
                  "authors": []
                }
                """;
        JsonNode node = objectMapper.readTree(json);
        Publication p = mapper.fromPaperNode(node);
        assertThat(p.getCategory()).isEqualTo("Computer Science · Medicine");
    }
}
