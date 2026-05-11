package com.euro6.backend.publication;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface PublicationRepository extends JpaRepository<Publication, Long>, JpaSpecificationExecutor<Publication> {

    java.util.Optional<Publication> findByPaperId(String paperId);

    @Query("SELECT DISTINCT p.year FROM Publication p WHERE p.year IS NOT NULL ORDER BY p.year DESC")
    List<Integer> findDistinctYears();

    @Query(
            "SELECT p.fieldsOfStudyJson FROM Publication p WHERE p.fieldsOfStudyJson IS NOT NULL AND TRIM(p.fieldsOfStudyJson) <> '' AND p.fieldsOfStudyJson <> '[]'")
    List<String> findAllNonEmptyFieldsOfStudyJson();

    long countByYearGreaterThanEqual(int year);

    @Query("select p.indexingJson from Publication p")
    List<String> findAllIndexingJson();

    @Query(
            "SELECT p.authorsJson FROM Publication p WHERE p.authorsJson IS NOT NULL AND TRIM(p.authorsJson) <> ''")
    List<String> findAllAuthorsJson();
}
