package com.euro6.backend.api;

import com.euro6.backend.api.dto.ProjectResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectApiService projectApiService;

    public ProjectController(ProjectApiService projectApiService) {
        this.projectApiService = projectApiService;
    }

    @GetMapping
    public List<ProjectResponse> list(
            @RequestParam(required = false) String category, @RequestParam(required = false) Boolean featured) {
        return projectApiService.listPublic(category, featured);
    }
}
