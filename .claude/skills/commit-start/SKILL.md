---
name: commit-start
description: Start a commit of the einvoice-spring-boot learning project. Use when the user says "start commit N", "continue", "next", "tiếp", or "bắt đầu commit N". Explains concept, NestJS comparison, architecture, files and plan BEFORE writing code.
---

# commit-start

1. Recall state (each call raced against its timeout, see CLAUDE.md "Timeouts and fallback"):
   - read `docs/PLAN.md`; set "Commit đang làm" to this commit;
   - `memorygraph` search with tag `einvoice-spring` (45s);
   - if "Quyết định chờ lưu" in PLAN.md is not empty and memorygraph answered, save those decisions now.
2. Identify the commit in `references/commit-specs.md` (working titles; scope may be adjusted). If it is not the next unchecked one, ask me.
3. Run agent `planner` for this commit. It reads graphify, memorygraph, docs and the matching NestJS commit, calls `spring-researcher` when needed, and returns the plan.
4. Check the plan against the conversation: decisions I made in chat must be in it; if not, add them.
5. Present the plan to me **before any code is written** (teach it; do not only paste the planner output):
   1. Concept (new terms explained in plain words)
   2. Why it matters + how NestJS did it
   3. Architecture (ASCII diagram)
   4. Files to create or change
   5. Step-by-step implementation plan, including tests
   6. New dependencies + why (only if needed)
6. Wait for my go-ahead. Run agent `coder` with the approved plan plus every decision and change I made in chat (it never sees the conversation). Check its report and the diff against the plan. Then run agent `reviewer` (prompt: plan, my chat decisions, coder report; it runs the build, not `bootRun`). Review loop: PASS = stop, no more loop. FAIL = send the findings to the same coder with `SendMessage`, then ask the same reviewer to re-check with `SendMessage`; at most 2 fix rounds. Still FAIL after round 2 = stop and show me the open findings (never loop further). Report deviations and open questions to me.
7. When done, run the `commit-finish` skill.
