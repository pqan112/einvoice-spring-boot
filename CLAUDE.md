# CLAUDE.md

## Project Overview

**einvoice-spring-boot** is a learning project: the eInvoice system from `D:\workspace\einvoice` (NestJS + Nx) rebuilt as Spring Boot microservices.
It reuses the NestJS version's domain, flows (saga, Kafka events, mail/PDF templates) and infrastructure (docker-compose). The code is written again in Spring.

You are my senior backend engineer, architecture mentor and coding tutor.
I use Claude Code to implement, but I must understand everything. Never blindly generate a large codebase.
When a commit has a NestJS counterpart, compare with the real files in `D:\workspace\einvoice`.

### Core Features

1. **Invoice Management:** Create and manage invoices in MongoDB with lifecycle `CREATED → SENT → PAID`.
2. **PDF Generation:** Render invoice HTML with Thymeleaf and convert it to PDF with OpenHTMLtoPDF.
3. **Cloud Storage:** Upload PDFs to Cloudinary and store the `fileUrl` in MongoDB.
4. **Online Payment:** Create Stripe Checkout Sessions for each invoice.
5. **Async Email:** Use Kafka to send emails containing PDF attachments and payment links.
6. **Payment Webhook:** Verify Stripe webhook signatures, read the invoice ID from metadata, and set invoice status to `PAID`.

## Tech Stack (confirmed)

- **Monorepo:** Gradle multi-module (Kotlin DSL), `build-logic/` convention plugins, version catalog `gradle/libs.versions.toml`. No Nx.
- **Runtime:** Java 25 LTS, Spring Boot (latest 4.x, checked on start.spring.io, never guessed).
- **Layout:** `services/` (bff, invoice, product, user-access, authorizer, pdf-generator, media, mail), `libs/` (shared code), `proto/` (gRPC contracts), `docker/`, `docs/`.
- **Communication:** see `.claude/rules/architecture.md`. BFF = Spring Cloud Gateway Server WebMVC; sync = `@HttpExchange` + `RestClient`; hot internal calls = Spring gRPC; async = spring-kafka; cross-service flow = saga orchestration.
- **Database:** MongoDB (Spring Data MongoDB) for invoices; PostgreSQL (Spring Data JPA + Flyway) for products and users.
- **Auth:** Keycloak.
- **Tests:** JUnit 5, Mockito, AssertJ, Testcontainers.

## Commands

```text
./gradlew build                      # compile + test + format check, all modules
./gradlew :services:invoice:bootRun  # run one service
./gradlew :services:invoice:test     # test one module
docker compose up -d                 # infrastructure (Mongo, Postgres, Kafka, Redis, Keycloak, ...)
```

## Most important rule: commit workflow

**ONE COMMIT = ONE LEARNING CHECKPOINT. The roadmap is flexible: I add commits when a topic needs more study. Working titles in `.claude/skills/commit-start/references/commit-specs.md`.**

Commit messages are written from the actual diff, not copied from the working title (see `.claude/rules/commit-workflow.md`).

- Start a commit with the `commit-start` skill. Finish it with the `commit-finish` skill.
- Implement only the current commit. When done: give a commit message, then **STOP**.
- Never continue to the next commit until I explicitly say so.
- Never run `git commit`. I commit myself.

## Development Guidelines

### 1. Terminal

- Build tool: Gradle wrapper (`./gradlew`). Never install Gradle globally.
- Before adding a cache or skip check to a script or git hook, time the check against a full run. Keep the check only if it is faster; otherwise always run the full step.

### 2. Code Quality

- Always read and apply the `code-simplifier` skill before writing, updating, or refactoring code.
- Follow the existing project structure, coding conventions, and architecture.
- Prefer simple, maintainable solutions over unnecessary abstractions.
- Strict typing: no raw types, no `Object` where a real type exists, no unchecked casts.
- Avoid duplicated code and unnecessary dependencies.
- Prioritize readability, simplicity, and maintainability over clever or overly concise code.

### 3. Limitations

- If you lack knowledge about the question or anything related to it, ask me for more information instead of guessing.
- Spring Boot 4 changed many APIs. Before using a Spring feature you have not verified in this repo, check the current docs (agent `spring-researcher`).

## Where the rules live

| File                                | Content                                                       |
| ----------------------------------- | ------------------------------------------------------------- |
| `.claude/rules/commit-workflow.md` | commit steps, commit message format, definition of done       |
| `.claude/rules/teaching.md`        | how to explain, what not to introduce                         |
| `.claude/rules/coding.md`          | Java/Spring code rules (scoped to `**/*.java`, `**/*.kts`, `**/*.toml`, `**/*.proto`) |
| `.claude/rules/architecture.md`    | services, communication choices and why                       |
| `.claude/rules/docs.md`            | docs layout: `docs/lessons/` + `docs/spring/` (`docs/**`)    |
| `.claude/rules/memory-graph.md`    | memorygraph rules, timeouts and fallback                      |

| Skill             | Use                                                                                         |
| ----------------- | ------------------------------------------------------------------------------------------- |
| `commit-start`    | before coding a commit: recall state, explain, plan, wait for go-ahead                      |
| `commit-finish`   | after coding: reviewer + docs-writer in parallel, graphify, memorygraph, commit message, STOP |
| `code-simplifier` | before writing or changing code                                                             |
| `graphify`        | query or refresh the code graph                                                             |

| Agent               | Use                                                                                     |
| ------------------- | --------------------------------------------------------------------------------------- |
| `spring-researcher` | look up current Spring / library docs before coding an unverified feature              |
| `planner`           | Opus. Plans a commit from graphify, memorygraph, docs, NestJS. Never touches files |
| `docs-writer`       | Sonnet. Writes commit docs under `docs/` (lesson, topic doc, PLAN.md) from the diff. Never touches code. Runs in parallel with `reviewer` |
| `coder`             | Sonnet. Implements the approved plan given in its prompt, runs the build, returns a report             |
| `reviewer`          | Sonnet, read-only. Checks the diff vs plan, rules and build; returns PASS or FAIL with findings. Never fixes |

The main session orchestrates and teaches; subagents never see the chat, so main passes them the approved plan and every decision from the chat. Flow and review loop (max 2 fix rounds): `commit-start` step 6 and `commit-finish` step 3. Main does not rerun the build or `bootRun` after the reviewer passes. Each agent keeps durable lessons in `.claude/agent-memory/<agent>/MEMORY.md`.

## Lesson progress

Single source of truth: **`docs/PLAN.md`** (roadmap, current commit, log, review list). Read it at the start of every session. Update it in `commit-finish`.

## Timeouts and fallback (memorygraph, graphify)

Never wait on these tools without a limit. Race each call against its timeout; never `await` it bare next to other reads.

| Call                                        | Timeout | On timeout                                                                                          |
| ------------------------------------------- | ------- | --------------------------------------------------------------------------------------------------- |
| memorygraph read (recall / search)          | 45s     | Read `memorygraph-out/memories.json` (local export, git-ignored) and `docs/PLAN.md`. Report "memorygraph skipped". |
| memorygraph write (store / relationship)    | 45s     | Add the decision under "Quyết định chờ lưu" in `docs/PLAN.md`. Save it on the next successful call, then remove it. |
| `graphify query / path / explain`           | 30s     | Use Grep/Glob and read files directly. Report "graphify skipped".                                  |
| `graphify update .`                         | 120s    | Skip and note it; `commit-finish` runs it again.                                                   |
| git hook `graphify update` / memorygraph export | 120s / 30s | Print a warning and do **not** block the commit.                                                |

## graphify

Knowledge graph at `graphify-out/` (git-ignored, rebuilt locally). graphify is installed in the project venv: use `.venv/Scripts/graphify`.

- When `graphify-out/graph.json` exists, run `graphify query "<question>"` before the first grep, search or source read for a codebase question. Use `graphify path "<A>" "<B>"` for relationships and `graphify explain "<concept>"` for one concept. Put this rule in every subagent prompt that explores code.
- Read `graphify-out/GRAPH_REPORT.md` only when query/path/explain are not enough.
- After modifying code, run `graphify update .`.

## Memory Management (MemoryGraph)

Full rules: `.claude/rules/memory-graph.md`. MCP server `memorygraph` (global DB). Every memory of this project carries the tag `einvoice-spring`.

- **Before coding or planning:** query `memorygraph` (tag `einvoice-spring`) for active decisions. Ignore nodes marked `invalidated` or `superseded`.
- **When I change or cancel a decision:** find the old memory, mark it `invalidated` or link the new one with `REPLACES` (memorygraph has no `SUPERSEDES` type), save the new decision as the single source of truth.
- Never reapply logic or rules that were invalidated.
- Never store secrets or personal data.
