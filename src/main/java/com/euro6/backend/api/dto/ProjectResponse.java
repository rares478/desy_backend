package com.euro6.backend.api.dto;

public record ProjectResponse(
        long id,
        String title,
        String funder,
        String partner,
        String period,
        String category,
        String description,
        String impact,
        int displayOrder,
        boolean featured) {}
