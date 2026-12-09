# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Overview

This repo is the backend of a Book Manager CRUD app. Books have `id`, `title`, `description`, `author`, `isbn` and `price`. The system spans three sibling folders on this machine:

| Folder | Contents | Git |
|---|---|---|
| `book_manager_ai/` (this repo) | Spring Boot 4.2 REST API, Java 17, MySQL | own repo |
| `../book-management-system-frontend-agentic-development/` | Angular 22 UI that calls the API | own repo |
| `../docs/` | `spec.md` and `architecture.md` | not under git |

The design in `../docs/` is the source of truth. Check the code for how much of it is implemented so far.

- `spec.md` covers behaviour: the API contract (§5), validation rules with their exact messages (§4.3, shared word for word by both apps), UI behaviour (§7), acceptance criteria (§11) and decisions still to confirm (§12).
- `architecture.md` covers structure: packages and folders, dependency rules, and request and data flows.
- A change to the API contract goes into `spec.md` first, then into both apps. Where the two documents overlap on structure, `architecture.md` wins.

## Git workflow

- Start new work from `development`: commit to it, or to a `feature/<name>` branch made from it. `feature/create-crud`, which built the first version, is already merged into `main` and `development`.
- Commit after every completed feature, with its tests passing: one commit per feature, not one large commit at the end.

## Commands

Backend, from this repo (Maven wrapper):

```bash
./mvnw spring-boot:run                       # API on http://localhost:8080; needs MySQL (see below)
./mvnw test                                  # all tests
./mvnw test -Dtest=ClassName                 # one test class
./mvnw test -Dtest='ClassName#methodName'    # one test method
./mvnw package                               # target/book_manager_ai-0.0.1-SNAPSHOT.war
```

- MySQL settings come from environment variables: `DB_USERNAME`, `DB_PASSWORD`, and optionally `DB_URL` (spec §6.3). The `book_manager` database and its table are created on first start.
- Tests are meant to run on in-memory H2 (a test-scoped dependency), so `./mvnw test` must pass with MySQL stopped. The generated `contextLoads` test starts the full context and therefore needs that datasource.
- No linter is configured.

## Backend architecture

The backend is layered, under `com.lolctech.book_manager_ai`:

`controller` → `service` (`BookService` interface) → `service.impl` (`BookServiceImpl`) → `repository` → `entity`

It also has `dto`, `mapper`, `exception` and `config`. Full rules are in architecture.md §3. The ones that span several files:

- **Interface and DTOs only.** The controller depends on the `BookService` interface and the DTO records, nothing else. The JPA entity never crosses the service boundary: the service takes and returns DTOs, and `BookMapper` converts.
- **Input is normalised at construction.** `BookRequest` normalises its values when it's created: text is trimmed, a blank description becomes `null`, and the ISBN loses spaces and hyphens, with `x` upper-cased. Bean Validation then sees exactly what will be saved.
- **One place turns errors into responses.** `GlobalExceptionHandler`, which extends `ResponseEntityExceptionHandler`, returns RFC 9457 Problem Details:
  - Validation failures return 400 with an `errors` map (field → message).
  - A missing book returns 404.
  - A duplicate ISBN returns 409. The service checks for duplicates, and a unique index on `isbn` covers concurrent saves.
- **Transactions.** They are declared on `BookServiceImpl` (read-only by default), not on the interface. `spring.jpa.open-in-view=false`.
- **ISBN validation needs two checks.** Use `@Pattern` (10 or 13 characters) together with Hibernate Validator's `@ISBN(type = ANY)`. `@ISBN` on its own ignores characters that aren't digits or `X`, so it accepts input that won't fit the `VARCHAR(13)` column.
- **CORS.** Allowed origins come from `app.cors.allowed-origins`, bound to a `@ConfigurationProperties` record. The frontend runs on :4200 in dev and :4000 when built.

Spring Boot 4 differs from Boot 3 in ways that break copied examples:

- Starters are modular: `spring-boot-starter-webmvc`, not `-web`. Test slices come from `spring-boot-starter-webmvc-test` and `spring-boot-starter-data-jpa-test`, and `@WebMvcTest` lives in `org.springframework.boot.webmvc.test.autoconfigure`.
- `@MockBean` has been removed; use `@MockitoBean`.
- JSON goes through Jackson 3 (`tools.jackson.*`). The annotations are still in `com.fasterxml.jackson.annotation`.
- Packaging is WAR, with `ServletInitializer` and Tomcat at `provided` scope. Keep both.
- The project has no Lombok. The entity uses plain getters and setters, and the DTOs are Java records.

## Frontend

The frontend has its own `CLAUDE.md`, with its commands, architecture and Angular 22 rules: `../book-management-system-frontend-agentic-development/CLAUDE.md`. Read it before changing frontend code.
