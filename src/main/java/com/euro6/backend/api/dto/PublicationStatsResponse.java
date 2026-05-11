package com.euro6.backend.api.dto;

public record PublicationStatsResponse(
        long totalPublications,
        long recentPublicationsYear2023Plus,
        int distinctIndexingServices) {}
