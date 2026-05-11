package com.euro6.backend.api;

import com.euro6.backend.api.dto.ProjectCreateRequest;
import com.euro6.backend.api.dto.ProjectResponse;
import com.euro6.backend.api.dto.ProjectUpdateRequest;
import com.euro6.backend.project.Project;
import com.euro6.backend.project.ProjectRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProjectApiService {

    private final ProjectRepository projectRepository;

    public ProjectApiService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    public List<ProjectResponse> listPublic(String category, Boolean featured) {
        String c = category == null || category.isBlank() || "All".equalsIgnoreCase(category) ? null : category.strip();
        boolean onlyFeatured = Boolean.TRUE.equals(featured);
        List<Project> rows;
        if (onlyFeatured) {
            rows = c == null
                    ? projectRepository.findAllByFeaturedIsTrueOrderByDisplayOrderAscIdAsc()
                    : projectRepository.findAllByCategoryAndFeaturedIsTrueOrderByDisplayOrderAscIdAsc(c);
        } else {
            rows = c == null
                    ? projectRepository.findAllByOrderByDisplayOrderAscIdAsc()
                    : projectRepository.findAllByCategoryOrderByDisplayOrderAscIdAsc(c);
        }
        return rows.stream().map(this::toResponse).toList();
    }

    public List<ProjectResponse> listAll() {
        return projectRepository.findAllByOrderByDisplayOrderAscIdAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ProjectResponse create(ProjectCreateRequest req) {
        Project p = new Project();
        apply(
                p,
                req.title(),
                req.funder(),
                req.partner(),
                req.period(),
                req.category(),
                req.description(),
                req.impact(),
                req.displayOrder(),
                req.featured());
        return toResponse(projectRepository.save(p));
    }

    @Transactional
    public ProjectResponse update(long id, ProjectUpdateRequest req) {
        Project p = projectRepository
                .findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
        apply(
                p,
                req.title(),
                req.funder(),
                req.partner(),
                req.period(),
                req.category(),
                req.description(),
                req.impact(),
                req.displayOrder(),
                req.featured());
        return toResponse(projectRepository.save(p));
    }

    @Transactional
    public void delete(long id) {
        if (!projectRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found");
        }
        projectRepository.deleteById(id);
    }

    private void apply(
            Project p,
            String title,
            String funder,
            String partner,
            String period,
            String category,
            String description,
            String impact,
            int displayOrder,
            boolean featured) {
        p.setTitle(title.strip());
        p.setFunder(nullIfBlank(funder));
        p.setPartner(nullIfBlank(partner));
        p.setPeriod(period.strip());
        p.setCategory(category.strip());
        p.setDescription(description.strip());
        p.setImpact(impact.toLowerCase(Locale.ROOT));
        p.setDisplayOrder(displayOrder);
        p.setFeatured(featured);
    }

    private static String nullIfBlank(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        return s.strip();
    }

    private ProjectResponse toResponse(Project p) {
        return new ProjectResponse(
                p.getId() != null ? p.getId() : 0L,
                p.getTitle(),
                p.getFunder(),
                p.getPartner(),
                p.getPeriod(),
                p.getCategory(),
                p.getDescription(),
                p.getImpact(),
                p.getDisplayOrder(),
                p.isFeatured());
    }
}
