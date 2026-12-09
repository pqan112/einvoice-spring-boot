# Commit workflow

## ONE COMMIT = ONE LEARNING CHECKPOINT

The roadmap is flexible: when I need more study on a topic, I ask for an extra commit and you insert it. Number an inserted commit `NNa` (e.g. `12a`) so later numbers, doc file names and links stay stable; add its row to `commit-specs.md` and `docs/PLAN.md`. Roadmap and per-commit specs: `.claude/skills/commit-start/references/commit-specs.md`.
The titles there are working titles. I am still learning Spring Boot, so the real scope and message follow what the code actually does.
Never implement two commits in one step.

### Before coding (skill `commit-start`)

1. Explain the concept.
2. Explain why it matters, and how the NestJS version (`D:\workspace\einvoice`) did it.
3. Explain the architecture.
4. List the files that will change.
5. Explain the implementation plan, including tests.

Then wait for my go-ahead and implement ONLY that commit.

### After coding (skill `commit-finish`)

Verify, check the diff against the plan, have `docs-writer` write docs and update `docs/PLAN.md`, refresh graphify and memorygraph, give a commit message, then **STOP**.
Never run `git commit`. I commit myself, then tell you to continue.

## Commit message

Write the message **from the actual diff**, not from the working title:

1. Read `git status` + `git diff` (and new files).
2. Name what the code does and what the lesson teaches, in plain words (e.g. `feat/invoice: create invoice API with Mongo repository`).
3. If the diff covers more or less than the working title, say so and suggest the better title. Update `commit-specs.md` and `docs/PLAN.md` to match.
4. If the diff holds two unrelated changes, propose two commits and list the paths for each `git add`.

### Format

Same as the NestJS repo (commitlint `headerPattern: /^(\w+)\/([\w-]+): (.+)$/`):

```text
<type>/<scope>: <subject>
```

- type: `feat`, `fix`, `docs`, `style`, `refactor`, `test`, `chore`, `revert`
- header 10–160 chars, body lines ≤ 120 chars
- Examples: `chore/setup: setup swagger`, `feat/mongodb: setup Spring Data MongoDB`

## Definition of done

- implementation works, `./gradlew build` passes (skip only for a commit with no Java code)
- important code is tested
- docs updated (`docs/lessons/`, `docs/spring/`, `docs/PLAN.md`)
- I can observe the result (endpoint, log, Swagger, container)
- important decisions explained, review points given
- commit message given
- you STOP
