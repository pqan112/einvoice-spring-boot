---
name: commit-finish
description: Finish a commit of the einvoice-spring-boot learning project. Use after a commit's implementation is done. Verifies, writes docs, refreshes graphify and memorygraph, runs code-reviewer, gives a commit message, then STOPS.
---

# commit-finish

Run the steps in order. Report each result faithfully. If anything fails, fix it or report it; never hide it.

1. `./gradlew build` passes (compile, tests, format check). Skip only for commits with no Java code; say so.
2. Manual check where practical: `bootRun` the service, call the endpoint (curl / Swagger UI), show the log line or response I should see.
3. Run agent `code-reviewer` on the uncommitted diff. Fix real findings; list the ones you skipped and why.
4. Docs (format in `.claude/rules/docs.md`):
   - write `docs/lessons/commit-NN-<slug>.md`;
   - create or extend the `docs/spring/` topic doc named in `references/commit-specs.md`;
   - answer my questions from this session in the topic doc.
5. `.venv/Scripts/graphify update .` (120s timeout; on timeout report it).
6. memorygraph (45s timeout each): store the key decisions (with why) and pitfalls, tags `einvoice-spring` + `decision`/`pitfall`; link a new decision to the one it replaces with relationship type `REPLACES`. On timeout: write them under "Quyết định chờ lưu" in `docs/PLAN.md`.
7. Update `docs/PLAN.md`: roadmap row status + doc link, current/next commit, dated log entry (đã làm, quyết định, câu hỏi của bạn, để sau), 2–3 review items.
8. Report:
   - what changed (files, grouped)
   - decisions + rejected alternatives
   - what to review (`file:line` pointers)
   - commit message written from the actual diff (rules in `.claude/rules/commit-workflow.md` "Commit message"); the working title in `references/commit-specs.md` is only a hint. Explain in one line why this message fits the code. If the diff should be two commits, give both messages and the `git add` paths for each.
9. **STOP.** Never run `git commit`. Do not start the next commit.
