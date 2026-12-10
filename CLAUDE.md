# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

Spring Boot 4 (Java 21) + Thymeleaf keyword search UI on Apache Solr 9 via SolrJ. The owner is also using it to learn Solr, so Japanese explanations are welcome.

## Commands

```
docker compose up -d --build          # Solr (8983) + app (8080)
docker compose up -d --build app      # rebuild only the app after Java changes
mvn -B clean package -DskipTests      # build the jar locally
mvn spring-boot:run                   # run locally; needs Solr at http://localhost:8983/solr/mycore
```

No tests exist yet. Solr data and its auto-created schema persist in the `solr_data` volume across `docker compose down`; reset the core with `docker compose down -v`.

## Architecture

- `SolrConfig` creates one `HttpSolrClient` from `solr.url`; docker-compose overrides it via the `SOLR_URL` env var.
- `GET /?q=&page=` -> `SearchController` -> `SearchService.search` -> Solr `/select`, rendered by `templates/search.html`. The URL parameter is `q`, but the Java variable is `keyword`.
- `SampleDataLoader` upserts 4 sample documents on every startup. Remove it before using real data.

## Solr specifics

- `mycore` comes from `solr-precreate` with the `_default` configset in schemaless mode: `id`, `title`, `content` were auto-created from the first documents (`title`/`content` are `text_general`, multivalued, hence `getFirstValue` in `SearchService`).
- Solr 9's `_default` has no `df` and no `_text_` copyField, so a bare `q=foo` matches nothing. `SearchService` sets `defType=edismax` and `qf=title^2 content`; add any new searchable field to `qf`.
- Analysis is defined by the field type in the schema, not by Java parameters. `text_general` splits Japanese into single characters; `text_ja` exists in the core. Changing an index-time analyzer requires re-indexing.

## Conventions

- No abbreviated names in Java (`solrQuery`, not `q`; `queryResponse`, not `res`). Prefer SolrJ constants (`CommonParams.DEFTYPE`, `DisMaxParams.QF`) over raw parameter-name strings.
- Commit messages: English, Conventional Commits (`feat: ...`).

## CodeGraph

Index lives in `.codegraph/` (git-ignored). For "how / where" questions about the code, use `codegraph explore "<question>"`; check the index with `codegraph status`.
