package com.euro6.backend.api.dto;

public record TrackedAuthorResponse(
        long id, String authorId, String name, String url, boolean enabled, String lastSyncedAt) {}
