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
3. Read the matching NestJS commit in `D:\workspace\einvoice` (`git show --stat <hash>`, then the key files) to see what it built.
4. Spring feature not yet verified in this repo: run agent `spring-researcher` for current docs and versions.
5. Present the plan **before writing any code**:
   1. Concept (new terms explained in plain words)
   2. Why it matters + how NestJS did it
   3. Architecture (ASCII diagram)
   4. Files to create or change
   5. Step-by-step implementation plan, including tests
   6. New dependencies + why (only if needed)
6. Wait for my go-ahead, then implement ONLY this commit. Apply `code-simplifier` while coding.
7. When done, run the `commit-finish` skill.
