---
paths:
  - '**/*.java'
  - '**/*.kts'
  - '**/*.toml'
  - '**/*.proto'
---

# Coding rules (Java / Spring)

- Read the `code-simplifier` skill before writing or refactoring code. Follow the existing structure and conventions; prefer simple code over new abstractions or layers.

- Java 25: use `record` for DTOs and events, `sealed` + pattern matching `switch` for closed type sets, `var` only when the type is obvious.
- No Lombok. Records and IDE generation cover it.
- Constructor injection only (no field `@Autowired`). One constructor, no `@Autowired` needed.
- Configuration through `@ConfigurationProperties` records with `@Validated`. No `@Value` scattered in code.
- Validate input at the edge (`@Valid` + Jakarta Validation on request records).
- Errors: throw domain exceptions; one `@RestControllerAdvice` maps them to `ProblemDetail`.
- No raw types, no unchecked casts, no `Object` where a real type exists. `Optional` only as a return type.
- Package by feature inside a service: `com.einvoice.<service>.<feature>` (controller, service, repository, dto together).
- Service-to-service HTTP calls: only `@HttpExchange` interfaces (interface + DTO records in `libs/`). Business code never calls `restClient.get().uri(...)`.
- `RestClient` is only the base: configure base URL, timeouts, headers, interceptors once in `libs/common-http`.
- Direct `RestClient` calls only for a real exception (streaming a large file, URL built at runtime), with a comment saying why.
- External providers (Stripe, Cloudinary): official SDK, no hand-written HTTP. No OpenFeign.
- Shared code goes in `libs/` only when two or more services use it.
- Dependencies and versions only in `gradle/libs.versions.toml`. Do not add a dependency for a few lines.
- Every new dependency: say why in the commit-start plan.

## Layout

```text
build-logic/    convention plugins (java-conventions, spring-service, spring-library)
gradle/         libs.versions.toml, wrapper
libs/           shared code (common-web, common-http, common-security, ...)
proto/          .proto contracts for gRPC
services/       bff, invoice, product, user-access, authorizer, pdf-generator, media, mail
docker/         compose files and infra config
docs/           PLAN.md, lessons/, spring/, setup/
```

## Testing focus

No tests before commits 53–54 (user decision). Then test what has learning value: service logic, controllers (`@WebMvcTest`), repositories with Testcontainers, saga steps and compensation, Kafka listeners, gRPC contracts.
