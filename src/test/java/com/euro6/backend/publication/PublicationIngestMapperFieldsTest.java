package com.euro6.backend.publication;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

class PublicationIngestMapperFieldsTest {

    private static final ObjectMapper OM = new ObjectMapper();

    @Test
    void buildFieldsOfStudyMatch_wrapsTokens() {
        assertThat(PublicationIngestMapper.buildFieldsOfStudyMatch(List.of("Computer Science", "AI")))
                .isEqualTo("|computer science|ai|");
    }

    @Test
    void buildFieldsOfStudyMatch_empty_isUnclassified() {
        assertThat(PublicationIngestMapper.buildFieldsOfStudyMatch(List.of())).isEqualTo("|unclassified|");
    }

    @Test
    void displayCategory_joinsMultiple() {
        assertThat(PublicationIngestMapper.displayCategory(List.of("Medicine", "Computer Science")))
                .isEqualTo("Medicine · Computer Science");
    }

    @Test
    void displayCategory_singleLabel() {
        assertThat(PublicationIngestMapper.displayCategory(List.of("Physics"))).isEqualTo("Physics");
    }

    @Test
    void readMergedFieldsOfStudy_combinesArrays() throws Exception {
        JsonNode node = OM.readTree(
                """
                {
                  "fieldsOfStudy": ["Engineering"],
                  "s2FieldsOfStudy": [
                    {"category": "Environmental Science", "source": "s2-fos-model"},
                    {"category": "Engineering", "source": "external"}
                  ]
                }
                """);
        assertThat(PublicationIngestMapper.readMergedFieldsOfStudy(node))
                .containsExactly("Engineering", "Environmental Science");
    }

    @Test
    void inferFallbackCategory_detectsEnvironmentalFromTitle() {
        assertThat(PublicationIngestMapper.inferFallbackCategory("Climate policy for cities", null))
                .isEqualTo("Environmental Science");
    }
}
