package com.euro6.backend.api;

import com.euro6.backend.api.dto.ProjectCreateRequest;
import com.euro6.backend.api.dto.ProjectResponse;
import com.euro6.backend.api.dto.ProjectUpdateRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/projects")
@Validated
public class AdminProjectsController {

    private final AdminTokenVerifier adminTokenVerifier;
    private final ProjectApiService projectApiService;

    public AdminProjectsController(AdminTokenVerifier adminTokenVerifier, ProjectApiService projectApiService) {
        this.adminTokenVerifier = adminTokenVerifier;
        this.projectApiService = projectApiService;
    }

    @GetMapping
    public ResponseEntity<?> list(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        ResponseEntity<Void> denied = adminTokenVerifier.validate(token);
        if (denied != null) {
            return denied;
        }
        List<ProjectResponse> list = projectApiService.listAll();
        return ResponseEntity.ok(list);
    }

    @PostMapping
    public ResponseEntity<?> create(
            @RequestHeader(value = "X-Admin-Token", required = false) String token,
            @Valid @RequestBody ProjectCreateRequest body) {
        ResponseEntity<Void> denied = adminTokenVerifier.validate(token);
        if (denied != null) {
            return denied;
        }
        ProjectResponse created = projectApiService.create(body);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(
            @RequestHeader(value = "X-Admin-Token", required = false) String token,
            @PathVariable long id,
            @Valid @RequestBody ProjectUpdateRequest body) {
        ResponseEntity<Void> denied = adminTokenVerifier.validate(token);
        if (denied != null) {
            return denied;
        }
        return ResponseEntity.ok(projectApiService.update(id, body));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(
            @RequestHeader(value = "X-Admin-Token", required = false) String token, @PathVariable long id) {
        ResponseEntity<Void> denied = adminTokenVerifier.validate(token);
        if (denied != null) {
            return denied;
        }
        projectApiService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
