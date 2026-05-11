package com.euro6.backend.api.dto;

import jakarta.validation.constraints.NotNull;

public record TrackedAuthorPatchRequest(@NotNull Boolean enabled) {}
