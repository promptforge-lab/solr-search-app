# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

Spring Boot 4 (Java 21) + Thymeleaf keyword search UI on Apache Solr 9 via SolrJ. The owner is also using it to learn Solr, so Japanese explanations are welcome.

## Commands

```
docker compose up -d --build          # PostgreSQL (5432) + Solr (8983) + app (8080)
docker compose up -d --build app      # rebuild only the app after Java changes
docker compose restart app            # re-run the DB -> Solr reindex after editing DB rows
mvn -B clean verify                   # tests + JaCoCo coverage check (what CI runs)
mvn test -Dtest=SearchServiceTest     # a single test class (add #method for one method)
mvn spring-boot:run                   # needs Solr (localhost:8983/solr/mycore) and PostgreSQL (localhost:5432/appdb)
```

`docker compose down -v` deletes both volumes (`solr_data`: core and auto-created schema; `db_data`: DB, so `db/init.sql` runs again).

## Testing

- `mvn verify` fails unless JaCoCo reports 100% branch (C2) and line coverage (`pom.xml`).
- Test through public methods only, with `SolrClient`/`JdbcClient` mocked; schema and SQL mistakes are therefore not caught.

## Architecture

- `SolrConfig` creates two `HttpSolrClient`s (Solr 9: `solr9.url`/`SOLR9_URL`, Solr 6: `solr6.url`/`SOLR6_URL`, host port 8984) (datasource: `DB_URL`/`DB_USER`/`DB_PASSWORD`; defaults point to localhost).
- PostgreSQL is the source of truth; Solr is a rebuildable derivative. `db/init.sql` creates `articles` and seeds 4 rows on the first container start only.
- `DatabaseIndexer` (a `CommandLineRunner`) runs only at app startup: reads all `articles` rows, then for each Solr does `deleteByQuery *:*`, commits, forces `title`/`content` to `text_general` via the Schema API (Solr 6 schemaless creates them as non-tokenized `strings`, so nothing matched), adds every row, commits. Failures are logged as warnings, not thrown; one Solr failing does not skip the other.
- `GET /?q=&page=` -> `SearchController` -> `Solr9SearchService` and `Solr6SearchService` (both extend the abstract `SearchService`; each fails independently) -> Solr `/select`, rendered side by side by `templates/search.html`. The URL parameter is `q`, but the Java variable is `keyword`.

## Solr specifics

- `mycore` comes from `solr-precreate` with the `_default` configset in schemaless mode: `id`, `title`, `content` were auto-created from the first documents (`title`/`content` are `text_general`, multivalued, hence `getFirstValue` in `SearchService`).
- Solr 9's `_default` has no `df` and no `_text_` copyField, so a bare `q=foo` matches nothing. `SearchService` sets `defType=edismax` and `qf=title^2 content`; add any new searchable field to `qf`.
- Analysis is defined by the field type in the schema, not by Java parameters. `text_general` splits Japanese into single characters; `text_ja` exists in the core. Changing an index-time analyzer requires re-indexing.

## Conventions

- No abbreviated names in Java (`solrQuery`, not `q`; `queryResponse`, not `res`). Prefer SolrJ constants (`DisMaxParams.QF`) over raw parameter-name strings; SolrJ 9.9 has no `defType` constant, so `SearchService` defines its own.
- Early returns: handle invalid/empty cases first and return (or throw) immediately; keep the main path un-nested (see `SearchController.search`). Avoid `else` after a return.
- Commit messages: English, Conventional Commits (`feat: ...`).
- When updating this file, review it for redundancy first: delete duplicated, obvious, or stale lines instead of only appending.

## CodeGraph

Index lives in `.codegraph/` (git-ignored). For "how / where" questions about the code, use `codegraph explore "<question>"`; check the index with `codegraph status`.
