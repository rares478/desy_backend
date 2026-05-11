# DeSy Backend

Spring Boot API that caches Semantic Scholar publications locally and serves the frontend from the database (no outbound Semantic Scholar calls per page view).

Publications are synced **only for professors you explicitly track** (Semantic Scholar `authorId` rows in the `tracked_authors` table), via admin APIs or the frontend admin page.

## Configuration

| Variable / property | Purpose |
| --- | --- |
| `SEMANTIC_SCHOLAR_API_KEY` | `x-api-key` for authenticated API tier (~1 rps outbound). |
| `ADMIN_SYNC_TOKEN` | Required for admin endpoints header `X-Admin-Token`. |
| `APP_CORS_ALLOWED_ORIGINS` | Comma-separated origins for browser access. |
| `semanticscholar.author-search-limit` | Default page size for author search (admin). |
| `semanticscholar.author-paper-fields` | `fields=` for `GET /author/{id}` during sync; includes `papers.fieldsOfStudy` and **`papers.s2FieldsOfStudy`** (S2 classifier fills many papers when legacy `fieldsOfStudy` is empty). |
| `app.publications.expertise.*` | In [`application.yml`](F:/Faculta/Desy/Backend/src/main/resources/application.yml): maps site pillars (`cps`, `dependability`, `intelligent`) to Semantic Scholar **fields of study** strings for `GET /api/publications?expertise=...`. |

## Publications and fields of study

Each synced paper merges **`fieldsOfStudy`** (strings) and **`s2FieldsOfStudy`** (objects with `category`) from Semantic Scholar, deduped case-insensitively. The `category` column lists **all** distinct labels joined with ` · ` (truncated to 512 chars). If both are still empty, a **light title/venue keyword** guess is used before `Unclassified`. **Re-run publication sync** after upgrading so rows pick up `s2FieldsOfStudy`.

## Run

```bash
./gradlew bootRun
```

## Sync workflow

1. **Track professors:** `POST /admin/authors/tracked` with JSON `{ "authorId", "name", "url?" }` (or use the frontend `/admin` page, Sync tab).
2. **Import papers:** `POST /admin/sync/publications` — loads each enabled tracked author via `GET /graph/v1/author/{id}?fields=...` and upserts their `papers` into the local DB.
3. **Scheduled:** cron from `publications.sync.cron` (default 02:00 daily) runs the same sync (skipped if no enabled tracked authors).

## Admin API (requires `X-Admin-Token`)

- `GET /admin/authors/search?query=...&limit=&offset=` — proxies Semantic Scholar author search.
- `GET /admin/authors/tracked` — list tracked professors.
- `POST /admin/authors/tracked` — add a tracked professor.
- `PATCH /admin/authors/tracked/{authorId}` — body `{ "enabled": true|false }`.
- `DELETE /admin/authors/tracked/{authorId}` — remove from tracking.
- `POST /admin/sync/publications` — run publication sync.

## Public API

- `GET /api/publications` — query params: `search`, `year`, `category` (matches any stored field of study), `author`, `expertise` (`cps` \| `dependability` \| `intelligent`), `page`, `size`
- `GET /api/publications/facets`
- `GET /api/publications/stats`
