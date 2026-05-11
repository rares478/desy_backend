package com.euro6.backend.publication;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class PublicationIngestMapper {

    private static final int SHORT_DESC_MAX = 500;
    private static final int CATEGORY_MAX = 512;

    private final ObjectMapper objectMapper;

    public PublicationIngestMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public Publication fromPaperNode(JsonNode node) {
        String paperId = text(node, "paperId");
        if (paperId == null || paperId.isBlank()) {
            throw new IllegalArgumentException("paperId missing");
        }
        String title = text(node, "title");
        if (title == null) {
            title = "";
        }
        Integer year = readYear(node);
        String journal = readVenue(node);
        List<String> fieldsOfStudy = readMergedFieldsOfStudy(node);
        if (fieldsOfStudy.isEmpty()) {
            String inferred = inferFallbackCategory(title, journal);
            if (inferred != null) {
                fieldsOfStudy = new ArrayList<>(List.of(inferred));
            }
        }
        String fieldsOfStudyJson = writeFieldsOfStudyJson(fieldsOfStudy);
        String fieldsOfStudyMatch = buildFieldsOfStudyMatch(fieldsOfStudy);
        String category = displayCategory(fieldsOfStudy);
        String abstractFull = normalizeAbstract(readAbstract(node));
        String shortDesc = truncate(abstractFull, SHORT_DESC_MAX);
        List<String> authors = readAuthorNames(node);
        String authorsJson = writeAuthorsJson(authors);
        String openAccessPdfUrl = readOpenAccessPdfUrl(node);
        List<String> indexing = buildIndexing(node);
        String indexingJson;
        try {
            indexingJson = objectMapper.writeValueAsString(indexing);
        } catch (Exception e) {
            indexingJson = "[]";
        }

        Publication p = new Publication();
        p.setPaperId(paperId);
        p.setTitle(title);
        p.setYear(year);
        p.setJournal(journal);
        p.setCategory(truncate(category, CATEGORY_MAX));
        p.setFieldsOfStudyJson(fieldsOfStudyJson);
        p.setFieldsOfStudyMatch(fieldsOfStudyMatch);
        p.setShortDescription(shortDesc);
        p.setPaperAbstract(abstractFull);
        p.setAuthorsJson(authorsJson);
        p.setOpenAccessPdfUrl(openAccessPdfUrl);
        p.setIndexingJson(indexingJson);
        p.setTitleSearch(title.toLowerCase(Locale.ROOT));
        p.setJournalSearch(journal == null ? "" : journal.toLowerCase(Locale.ROOT));
        return p;
    }

    public void copyInto(Publication target, Publication source) {
        target.setTitle(source.getTitle());
        target.setYear(source.getYear());
        target.setJournal(source.getJournal());
        target.setCategory(source.getCategory());
        target.setFieldsOfStudyJson(source.getFieldsOfStudyJson());
        target.setFieldsOfStudyMatch(source.getFieldsOfStudyMatch());
        target.setShortDescription(source.getShortDescription());
        target.setPaperAbstract(source.getPaperAbstract());
        target.setAuthorsJson(source.getAuthorsJson());
        target.setOpenAccessPdfUrl(source.getOpenAccessPdfUrl());
        target.setIndexingJson(source.getIndexingJson());
        target.setTitleSearch(source.getTitleSearch());
        target.setJournalSearch(source.getJournalSearch());
    }

    private String writeFieldsOfStudyJson(List<String> fieldsOfStudy) {
        try {
            return objectMapper.writeValueAsString(fieldsOfStudy == null ? List.of() : fieldsOfStudy);
        } catch (Exception e) {
            return "[]";
        }
    }

    /** One token per FoS, lowercased, {@code |} in labels replaced with space, wrapped as {@code |a|b|}. */
    static String buildFieldsOfStudyMatch(List<String> fieldsOfStudy) {
        if (fieldsOfStudy == null || fieldsOfStudy.isEmpty()) {
            return "|unclassified|";
        }
        StringBuilder sb = new StringBuilder();
        for (String raw : fieldsOfStudy) {
            if (raw == null) {
                continue;
            }
            String t = raw.strip();
            if (t.isEmpty()) {
                continue;
            }
            String token = t.toLowerCase(Locale.ROOT).replace('|', ' ').replace('%', ' ').strip();
            if (token.isEmpty()) {
                continue;
            }
            sb.append('|').append(token);
        }
        if (sb.isEmpty()) {
            return "|unclassified|";
        }
        sb.append('|');
        return sb.toString();
    }

    /**
     * Display line for all distinct fields (Semantic Scholar often returns several). Single field unchanged;
     * multiple joined with {@code ·}. Empty input yields {@code Unclassified}.
     */
    static String displayCategory(List<String> fieldsOfStudy) {
        if (fieldsOfStudy == null || fieldsOfStudy.isEmpty()) {
            return "Unclassified";
        }
        List<String> labels = new ArrayList<>();
        for (String raw : fieldsOfStudy) {
            if (raw == null) {
                continue;
            }
            String t = raw.strip();
            if (!t.isEmpty()) {
                labels.add(t);
            }
        }
        if (labels.isEmpty()) {
            return "Unclassified";
        }
        if (labels.size() == 1) {
            return labels.getFirst();
        }
        return String.join(" · ", labels);
    }

    /**
     * Merges legacy string array {@code fieldsOfStudy} with {@code s2FieldsOfStudy} (objects with {@code category}),
     * deduped case-insensitively, preserving first-seen label casing.
     */
    static List<String> readMergedFieldsOfStudy(JsonNode node) {
        LinkedHashMap<String, String> seen = new LinkedHashMap<>();
        for (String s : readFieldsOfStudyStrings(node)) {
            addFieldToken(seen, s);
        }
        JsonNode s2 = node.get("s2FieldsOfStudy");
        if (s2 != null && s2.isArray()) {
            for (JsonNode entry : s2) {
                if (entry == null || entry.isNull()) {
                    continue;
                }
                if (entry.isTextual()) {
                    addFieldToken(seen, entry.asText());
                } else if (entry.isObject()) {
                    addFieldToken(seen, text(entry, "category"));
                }
            }
        }
        return new ArrayList<>(seen.values());
    }

    private static void addFieldToken(LinkedHashMap<String, String> seen, String raw) {
        if (raw == null) {
            return;
        }
        String t = raw.strip();
        if (t.isEmpty()) {
            return;
        }
        String key = t.toLowerCase(Locale.ROOT);
        seen.putIfAbsent(key, t);
    }

    /** Last-resort label from title and venue when SS sends no field lists (common for older papers). */
    static String inferFallbackCategory(String title, String journal) {
        String hay = ((title == null ? "" : title) + " " + (journal == null ? "" : journal))
                .toLowerCase(Locale.ROOT);
        if (hay.isBlank()) {
            return null;
        }
        // Order matters: first matching broad domain wins.
        if (containsAny(
                hay,
                "environmental",
                "ecology",
                "biodiversity",
                "sustainable",
                "climate",
                "emission",
                "renewable",
                "pollution",
                "ecosystem")) {
            return "Environmental Science";
        }
        if (containsAny(
                hay,
                "engineering",
                "structural",
                "mechanical",
                "electrical",
                "civil",
                "hydraulic",
                "aerospace",
                "manufacturing",
                "power system",
                "smart grid",
                "iot",
                "embedded system")) {
            return "Engineering";
        }
        if (containsAny(
                hay,
                "medical",
                "clinical",
                "patient",
                "hospital",
                "healthcare",
                "surgical",
                "diagnosis",
                "therapy",
                "epidemi")) {
            return "Medicine";
        }
        if (containsAny(hay, "biology", "genomic", "cellular", "protein", "gene ", "dna ", "rna ")) {
            return "Biology";
        }
        if (containsAny(hay, "chemistry", "polymer", "catalysis", "molecular", "synthesis")) {
            return "Chemistry";
        }
        if (containsAny(hay, "physics", "quantum", "photonic", "optical", "thermodynamic")) {
            return "Physics";
        }
        if (containsAny(
                hay,
                "mathematics",
                "algebra",
                "topology",
                "calculus",
                "stochastic",
                "graph theory",
                "combinatorics")) {
            return "Mathematics";
        }
        if (containsAny(hay, "economics", "finance", "market", "pricing", "portfolio")) {
            return "Business";
        }
        if (containsAny(hay, "psycholog", "cognitive", "behavioral", "neuroscience")) {
            return "Psychology";
        }
        if (containsAny(hay, "law", "legal", "judicial", "litigation")) {
            return "Law";
        }
        return null;
    }

    private static boolean containsAny(String hay, String... needles) {
        for (String n : needles) {
            if (hay.contains(n)) {
                return true;
            }
        }
        return false;
    }

    private static String readAbstract(JsonNode node) {
        return text(node, "abstract");
    }

    private static String normalizeAbstract(String raw) {
        if (raw == null) {
            return null;
        }
        String t = raw.strip();
        return t.isEmpty() ? null : t;
    }

    private String writeAuthorsJson(List<String> authors) {
        try {
            return objectMapper.writeValueAsString(authors == null ? List.of() : authors);
        } catch (Exception e) {
            return "[]";
        }
    }

    private static List<String> readAuthorNames(JsonNode node) {
        List<String> names = new ArrayList<>();
        JsonNode arr = node.get("authors");
        if (arr == null || !arr.isArray()) {
            return names;
        }
        for (JsonNode a : arr) {
            if (a == null || a.isNull()) {
                continue;
            }
            String n = text(a, "name");
            if (n != null && !n.isBlank()) {
                names.add(n.strip());
            }
        }
        return names;
    }

    private static String readOpenAccessPdfUrl(JsonNode node) {
        JsonNode oa = node.get("openAccessPdf");
        if (oa == null || oa.isNull() || !oa.isObject()) {
            return null;
        }
        String url = text(oa, "url");
        if (url == null || url.isBlank()) {
            return null;
        }
        return url.strip();
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        String t = s.strip();
        if (t.length() <= max) {
            return t;
        }
        return t.substring(0, max) + "…";
    }

    private static Integer readYear(JsonNode node) {
        if (node.hasNonNull("year") && node.get("year").canConvertToInt()) {
            return node.get("year").asInt();
        }
        String pd = text(node, "publicationDate");
        if (pd != null && !pd.isBlank()) {
            try {
                return LocalDate.parse(pd).getYear();
            } catch (Exception ignored) {
                // ignore
            }
        }
        return null;
    }

    private static String readVenue(JsonNode node) {
        JsonNode v = node.get("venue");
        if (v == null || v.isNull()) {
            return "";
        }
        if (v.isTextual()) {
            return v.asText("");
        }
        if (v.isObject()) {
            String name = text(v, "name");
            if (name != null) {
                return name;
            }
        }
        return "";
    }

    private static List<String> buildIndexing(JsonNode node) {
        Set<String> tags = new LinkedHashSet<>();
        JsonNode types = node.get("publicationTypes");
        if (types != null && types.isArray()) {
            for (JsonNode t : types) {
                if (t.isTextual()) {
                    tags.add(simplifyType(t.asText()));
                }
            }
        }
        if (readOpenAccessPdfUrl(node) != null) {
            tags.add("OpenAccess");
        }
        JsonNode ext = node.get("externalIds");
        if (ext != null && ext.isObject() && ext.hasNonNull("DOI")) {
            tags.add("DOI");
        }
        if (tags.isEmpty()) {
            tags.add("SemanticScholar");
        }
        return new ArrayList<>(tags);
    }

    private static String simplifyType(String raw) {
        return switch (raw) {
            case "JournalArticle" -> "Journal";
            case "Conference" -> "Conference";
            case "Book" -> "Book";
            case "Review" -> "Review";
            default -> raw;
        };
    }

    private static List<String> readFieldsOfStudyStrings(JsonNode node) {
        List<String> out = new ArrayList<>();
        JsonNode fos = node.get("fieldsOfStudy");
        if (fos != null && fos.isArray()) {
            for (JsonNode f : fos) {
                if (f.isTextual()) {
                    out.add(f.asText());
                }
            }
        }
        return out;
    }

    private static String text(JsonNode node, String field) {
        JsonNode v = node.get(field);
        if (v == null || v.isNull()) {
            return null;
        }
        return v.asText(null);
    }
}
