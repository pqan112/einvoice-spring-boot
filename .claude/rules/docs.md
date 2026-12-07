---
paths:
  - 'docs/**'
---

# Documentation

Docs are written in Vietnamese. Three folders:

| Folder          | One file per | Content                                                             |
| --------------- | ------------ | ------------------------------------------------------------------- |
| `docs/lessons/` | commit       | short checkpoint: goal, what was built, decisions, tests            |
| `docs/spring/`  | topic        | the knowledge, full template below; several commits extend one doc  |
| `docs/setup/`   | tool/env     | how to install and configure the machine (JDK, IDE, hot reload)     |

`docs/PLAN.md` tracks progress (roadmap, log, review list). It uses neither template.

## docs/spring/ (topic docs)

```text
01-architecture-and-communication  02-gradle-multi-module  03-configuration
04-web-layer  05-http-interface-client  06-mongodb  07-jpa-postgres
08-security-keycloak  09-redis-cache-rate-limit  10-grpc  11-pdf-media-payment
12-kafka-messaging  13-saga  14-testing  15-observability  16-containerization
```

Template:

```md
# <Topic>

## Thuật ngữ (đọc trước)

## What I learned

## So sánh với bản NestJS

## Core concept

## Architecture

## Implementation

## Important code

## Common mistakes

## Interview questions

## Things I should remember

## Exercises
```

- `Thuật ngữ (đọc trước)`: every jargon term the doc uses, 1–2 plain Vietnamese sentences each, with an analogy or example. A term explained in an earlier doc gets a link, not a repeat.
- `So sánh với bản NestJS`: real file paths from `D:\workspace\einvoice` vs this repo.
- When a commit extends a topic doc, mark which commit added which part.
- Questions I ask during a commit go in the relevant topic doc as `### Q: ... (câu hỏi của bạn trong buổi học)`. Only knowledge questions, not repo/tooling questions.

## docs/lessons/ (commit docs)

File name: `commit-NN-<slug>.md`.

```md
# Commit NN — <title>

- **Commit:** <hash or "(chờ commit)">
- **Kiến thức:** links to the docs/spring/ sections this commit wrote

## Mục tiêu

## Đã làm

## Quyết định

## Pitfall (if any)

## Test

## Quan sát (how to see it running)

## Câu hỏi trong buổi (one line each, link to the answer)
```

## All docs

- Explain the actual implementation in this repo (real paths and snippets), not textbook content.
- Link with relative paths.
