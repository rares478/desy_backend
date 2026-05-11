package com.euro6.backend.project;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    List<Project> findAllByOrderByDisplayOrderAscIdAsc();

    List<Project> findAllByCategoryOrderByDisplayOrderAscIdAsc(String category);

    List<Project> findAllByFeaturedIsTrueOrderByDisplayOrderAscIdAsc();

    List<Project> findAllByCategoryAndFeaturedIsTrueOrderByDisplayOrderAscIdAsc(String category);
}
