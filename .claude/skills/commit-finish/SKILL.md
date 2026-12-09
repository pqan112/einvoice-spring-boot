---
name: commit-finish
description: Finish a commit of the einvoice-spring-boot learning project. Use after a commit's implementation is done. Verifies, has the planner write docs, refreshes graphify and memorygraph, gives a commit message, then STOPS.
---

# commit-finish

Run the steps in order. Report each result faithfully. If anything fails, fix it or report it; never hide it.

1. `./gradlew build` passes (compile, tests, format check). Skip only for commits with no Java code; say so.
2. Manual check where practical: `bootRun` the service, call the endpoint (curl / Swagger UI), show the log line or response I should see.
3. Check the diff against the approved plan (`git status`, `git diff`, new files): all steps done, no scope creep, tests present. Gaps: send them to the same `coder` with `SendMessage`. If the `reviewer` has not passed this diff yet, run the review loop of `commit-start` step 6 (max 2 fix rounds).
4. Docs: send to the same `planner` with `SendMessage` (mode docs): the diff summary, coder report, build result, my questions and decisions from this chat (it never sees the conversation). It writes `docs/lessons/commit-NN-<slug>.md`, the `docs/spring/` topic doc and `docs/PLAN.md`. Skim what it wrote (format in `.claude/rules/docs.md`).
5. `.venv/Scripts/graphify update .` (120s timeout; on timeout report it).
6. memorygraph (45s timeout each): store the key decisions (with why) and pitfalls, tags `einvoice-spring` + `decision`/`pitfall`; link a new decision to the one it replaces with relationship type `REPLACES`. On timeout: write them under "Quyết định chờ lưu" in `docs/PLAN.md`.
7. Report:
   - what changed (files, grouped)
   - decisions + rejected alternatives
   - what to review (`file:line` pointers)
   - commit message written from the actual diff (rules in `.claude/rules/commit-workflow.md` "Commit message"); the working title in `references/commit-specs.md` is only a hint. Explain in one line why this message fits the code. If the diff should be two commits, give both messages and the `git add` paths for each.
8. **STOP.** Never run `git commit`. Do not start the next commit.
