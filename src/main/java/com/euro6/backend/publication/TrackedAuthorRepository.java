package com.euro6.backend.publication;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrackedAuthorRepository extends JpaRepository<TrackedAuthor, Long> {

    Optional<TrackedAuthor> findByAuthorId(String authorId);

    List<TrackedAuthor> findAllByEnabledTrueOrderByNameAsc();

    List<TrackedAuthor> findAllByOrderByNameAsc();
}
