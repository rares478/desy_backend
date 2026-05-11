package com.euro6.backend.api.dto;

import java.util.List;

public record PublicationDetailResponse(
        long id,
        String paperId,
        String title,
        Integer year,
        String journal,
        String category,
        String shortDescription,
        List<String> indexing,
        List<String> authors,
        String openAccessPdfUrl,
        List<String> fieldsOfStudy,
        String fullAbstract) {}
