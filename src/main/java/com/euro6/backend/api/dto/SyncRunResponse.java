package com.euro6.backend.api.dto;

public record SyncRunResponse(
        long id,
        String status,
        int papersUpserted,
        int pagesFetched,
        String startedAt,
        String finishedAt,
        String errorMessage) {}
