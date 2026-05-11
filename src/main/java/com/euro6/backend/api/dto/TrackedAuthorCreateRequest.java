package com.euro6.backend.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TrackedAuthorCreateRequest(
        @NotBlank @Size(max = 64) String authorId,
        @NotBlank @Size(max = 512) String name,
        @Size(max = 1024) String url) {}
