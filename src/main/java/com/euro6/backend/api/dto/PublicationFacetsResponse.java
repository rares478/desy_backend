package com.euro6.backend.api.dto;

import java.util.List;

public record PublicationFacetsResponse(List<Integer> years, List<String> categories, List<String> authors) {}
