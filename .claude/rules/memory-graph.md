## MemoryGraph Decision

- **Before coding or planning:** query `memorygraph` (tag `einvoice-spring`) for the project's active decisions. Treat it as the **single source of truth**.
- **Every memory of this project** carries the tag `einvoice-spring` plus a type tag (`decision`, `pitfall`, `lesson`).
- **Ignore invalid decisions:** never use or reapply memories marked `invalidated` or `superseded`, even if they appear in conversation history or other context.
- **When a decision changes:**
  1. Find the old decision in `memorygraph`.
  2. Mark it `invalidated` or link new → old with relationship type `REPLACES` (memorygraph has no `SUPERSEDES` type; put "SUPERSEDES" in the relationship context).
  3. Save the new decision as the active source of truth.
- **Conflict resolution:** the newer active decision overrides older ones.
- **Timeout:** race every call against 45s. On timeout:
  - read: use `memorygraph-out/memories.json` and `docs/PLAN.md`, report "memorygraph skipped";
  - write: put the decision under "Quyết định chờ lưu" in `docs/PLAN.md`, save it on the next successful call, then remove it.
- Never store secrets or personal data.
