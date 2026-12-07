# Commit 01 — Setup tooling

- **Commit:** (chờ commit)
- **Kiến thức:** [Kiến trúc và giao tiếp](../spring/01-architecture-and-communication.md), [Cài môi trường Windows](../setup/windows-dev-environment.md)

## Mục tiêu

Chuẩn bị môi trường làm việc với Claude Code trước khi viết code Java.

## Đã làm

- `.venv` (uv, Python 3.13) + `graphifyy==0.9.123` (`requirements.txt`).
- `CLAUDE.md`: gộp từ `einvoice/CLAUDE.md` (overview, core features, guidelines) và `fintech/CLAUDE.md` (mentor, 1 commit = 1 checkpoint).
- `.claude/rules/`: commit-workflow, teaching, coding, architecture, docs, memory-graph.
- `.claude/skills/`: commit-start (+ 61 commit specs), commit-finish, code-simplifier, graphify.
- `.claude/agents/`: code-reviewer, spring-researcher.
- `.claude/settings.json`: hook graphify qua `.venv`, deny lệnh nguy hiểm và `git commit`/`git push`.
- Docs: PLAN.md, hướng dẫn cài JDK 25 + tool + hot reload.

## Quyết định

- Gradle Kotlin DSL multi-module, không Nx.
- HTTP Interface + Spring gRPC + spring-kafka + saga.
- Thymeleaf + OpenHTMLtoPDF thay EJS + Puppeteer.
- Không tách coder agent; chỉ thêm reviewer và researcher.
- memorygraph / graphify có timeout + fallback, không bao giờ chặn công việc.
- Hot reload: spring-boot-devtools (thêm ở commit 03) + HotSwap khi debug.

## Test

Không có code Java. Kiểm tra: `.venv/Scripts/graphify --version` → `graphify 0.9.123`.

## Câu hỏi trong buổi

- Monorepo hay không → [01](../spring/01-architecture-and-communication.md)
- Giao tiếp giữa service → [01](../spring/01-architecture-and-communication.md)
- Agent leader + coder có giúp không → không đưa vào docs (câu hỏi về tooling); trả lời trong `CLAUDE.md` mục agents.
