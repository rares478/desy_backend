package com.euro6.backend.publication;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/** JPA {@link Specification} helpers for publication list filtering (portable across H2 and PostgreSQL). */
public final class PublicationSpecifications {

    private PublicationSpecifications() {}

    public static Specification<Publication> hasSearch(String search) {
        if (search == null || search.isBlank()) {
            return (root, query, cb) -> cb.conjunction();
        }
        String s = sanitizeLikePattern(search.strip().toLowerCase(Locale.ROOT));
        if (s.isEmpty()) {
            return (root, query, cb) -> cb.conjunction();
        }
        String like = "%" + s + "%";
        return (root, query, cb) -> cb.or(
                cb.like(root.get("titleSearch"), like),
                cb.like(root.get("journalSearch"), like),
                cb.like(cb.lower(root.get("authorsJson")), like));
    }

    public static Specification<Publication> hasYear(Integer year) {
        if (year == null) {
            return (root, query, cb) -> cb.conjunction();
        }
        return (root, query, cb) -> cb.equal(root.get("year"), year);
    }

    /**
     * When {@code fieldsOfStudyMatch} is populated, match any FoS token. Otherwise fall back to legacy
     * exact match on {@code category} (pre–fields-of-study migration rows).
     */
    public static Specification<Publication> hasCategory(String category) {
        if (category == null || category.isBlank() || "All".equalsIgnoreCase(category.strip())) {
            return (root, query, cb) -> cb.conjunction();
        }
        String token = sanitizeLikePattern(category.strip().toLowerCase(Locale.ROOT));
        if (token.isEmpty()) {
            return (root, query, cb) -> cb.conjunction();
        }
        String like = "%|" + token + "|%";
        return (root, query, cb) -> {
            Predicate legacyNoFos = cb.or(
                    cb.isNull(root.get("fieldsOfStudyMatch")), cb.equal(root.get("fieldsOfStudyMatch"), ""));
            Predicate legacy = cb.and(legacyNoFos, cb.equal(cb.lower(root.get("category")), token));
            Predicate fos = cb.and(
                    cb.isNotNull(root.get("fieldsOfStudyMatch")),
                    cb.notEqual(root.get("fieldsOfStudyMatch"), ""),
                    cb.like(root.get("fieldsOfStudyMatch"), like));
            return cb.or(legacy, fos);
        };
    }

    /** Match publications whose {@code fieldsOfStudyMatch} contains any configured token. */
    public static Specification<Publication> matchesAnyFoSToken(List<String> tokens) {
        if (tokens == null || tokens.isEmpty()) {
            return (root, query, cb) -> cb.disjunction();
        }
        List<String> cleaned = new ArrayList<>();
        for (String t : tokens) {
            if (t == null) {
                continue;
            }
            String tok = sanitizeLikePattern(t.strip().toLowerCase(Locale.ROOT));
            if (!tok.isEmpty()) {
                cleaned.add(tok);
            }
        }
        if (cleaned.isEmpty()) {
            return (root, query, cb) -> cb.disjunction();
        }
        return (root, query, cb) -> {
            List<Predicate> ors = new ArrayList<>();
            for (String tok : cleaned) {
                ors.add(cb.like(root.get("fieldsOfStudyMatch"), "%|" + tok + "|%"));
            }
            return cb.or(ors.toArray(Predicate[]::new));
        };
    }

    public static Specification<Publication> hasAuthor(String author) {
        if (author == null || author.isBlank() || "All".equalsIgnoreCase(author.strip())) {
            return (root, query, cb) -> cb.conjunction();
        }
        String s = sanitizeLikePattern(author.strip().toLowerCase(Locale.ROOT));
        if (s.isEmpty()) {
            return (root, query, cb) -> cb.conjunction();
        }
        String like = "%" + s + "%";
        return (root, query, cb) -> cb.and(
                cb.isNotNull(root.get("authorsJson")), cb.like(cb.lower(root.get("authorsJson")), like));
    }

    /** Remove characters that would broaden or break LIKE patterns. */
    static String sanitizeLikePattern(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace("%", "").replace("_", "").replace("|", " ").strip();
    }
}
