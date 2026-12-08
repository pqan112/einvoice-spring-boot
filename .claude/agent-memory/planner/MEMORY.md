# planner memory

Durable lessons for planning this repo. Short lines. Not per-commit plans.

## Repo facts

- Gradle multi-module since commit 03: root `settings.gradle.kts`, `gradle/libs.versions.toml`, `services/invoice`. Spring Boot 4.2.0, Gradle 9.9.3, Java 25.
- BOM via plugin `io.spring.dependency-management` (not `platform(...)`).

## Planning lessons

- Verified 2026-12-08: precompiled script plugins (build-logic) have no type-safe `libs`; plugins block can't use the catalog. Put plugin jars as [libraries] (spring-boot-gradle-plugin, io.spring.gradle:dependency-management-plugin) in build-logic deps.
- Spring lib modules: dependency-management plugin alone + mavenBom(SpringBootPlugin.BOM_COORDINATES); never apply boot plugin to libs (bootJar not auto-disabled).
- NestJS repo is a full later snapshot; check `git show --stat <hash>` for what that commit really added (da10011 added only libs/constants + apps/bff).
- Verified 2026-12-08: Spotless plugin `com.diffplug.spotless:spotless-plugin-gradle` 8.12.0 (id `com.diffplug.spotless`), default palantir 2.103.0; `check` depends on `spotlessCheck` by default. Palantir Java 25 syntax support undocumented.
- Hooks: no Node here. Tracked `.githooks/` + `core.hooksPath`; Git Bash has `/usr/bin/timeout`; `memorygraph` CLI at ~/.local/bin; graphify-out/ and memorygraph-out/ are git-ignored (NestJS hook `git add`ed them, we must not).
- CLAUDE.md rule: any skip/cache check in a hook must be timed vs full run; put the timing step in the plan.
- Ask spring-researcher in parallel, one question per agent; ~40-70s each.
