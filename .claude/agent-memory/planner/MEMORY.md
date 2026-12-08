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
- NestJS commitlint: a149e73 only added config-conventional; headerPattern + rules came in 2de44d6. Check follow-up commits for the real config.
- Repo venv python is 3.13 (.venv/Scripts/python.exe); hook scripts use it, stdlib only, encoding="utf-8".
- commit-specs.md lives under .claude/: planner must not edit it; flag renames for main session.
- Ask spring-researcher in parallel, one question per agent; ~40-70s each.
- Commit-specs scope can exceed the NestJS commit: 78a59f8 had no docker-compose; NestJS added each container with its feature (mongo dee9029, sql 8949d7c, keycloak 9ae5bfb, redis 8101140, kafka 6656abf). Diff the spec vs the real commit.
- Verified 2026-12-08 (Boot 4.2.0): records bind via constructor, no @ConstructorBinding; @Validated needs spring-boot-starter-validation; fail-fast BindValidationException. Register with @ConfigurationPropertiesScan.
- Verified 2026-12-08: `spring.config.import: optional:file:.env[.properties]`; bootRun workingDir = module dir (services/<svc>); OS env beats .env; env-style relaxed binding does NOT apply to keys inside imported .env, so use ${KEY:} placeholders.
- Verified 2026-12-08: spring-boot-docker-compose service connections cover mongo/postgres/redis, NOT Kafka or Keycloak; skipped in tests by default.
- Mode docs: main may ask to fill "Quyết định chờ lưu" in PLAN.md; planner rules forbid it, so return draft entries for main to paste. Also fill the previous row's hash from git log.
- Boot 4.2.0 packages (verified by build, commit 07): ValidationAutoConfiguration in org.springframework.boot.validation.autoconfigure (jar spring-boot-validation); ApplicationContextRunner in org.springframework.boot.test.context.runner.
