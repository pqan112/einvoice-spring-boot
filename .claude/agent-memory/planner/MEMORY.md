# planner memory

Durable lessons for planning this repo. Short lines. Not per-commit plans.

## Repo facts

- Gradle multi-module since commit 03: root `settings.gradle.kts`, `gradle/libs.versions.toml`, `services/invoice`. Spring Boot 4.2.0, Gradle 9.9.3, Java 25.
- BOM via plugin `io.spring.dependency-management` (not `platform(...)`).

## Planning lessons

- Verified 2026-12-08: precompiled script plugins (build-logic) have no type-safe `libs`; plugins block can't use the catalog. Put plugin jars as [libraries] (spring-boot-gradle-plugin, io.spring.gradle:dependency-management-plugin) in build-logic deps.
- Spring lib modules: dependency-management plugin alone + mavenBom(SpringBootPlugin.BOM_COORDINATES); never apply boot plugin to libs (bootJar not auto-disabled).
- NestJS repo is a full later snapshot; check `git show --stat <hash>` for what that commit really added (da10011 added only libs/constants + apps/bff).
- Ask spring-researcher in parallel, one question per agent; ~40-70s each.
