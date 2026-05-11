package com.euro6.backend.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProjectUpdateRequest(
        @NotBlank @Size(max = 512) String title,
        @Size(max = 512) String funder,
        @Size(max = 512) String partner,
        @NotBlank @Size(max = 64) String period,
        @NotBlank @Size(max = 128) String category,
        @NotBlank String description,
        @NotBlank @Pattern(regexp = "high|medium", flags = Pattern.Flag.CASE_INSENSITIVE) String impact,
        int displayOrder,
        boolean featured) {}
