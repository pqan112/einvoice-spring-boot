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
- Verified 2026-12-08 (Boot 4.2.0): spring.config.import of classpath yaml also loads its -<profile> variant; nested imports OK; IMPORTED file BEATS the importing application.yaml, so shared yaml must hold only keys services never set.
- Verified 2026-12-08: Spring Cloud 2026.0.0 fits Boot 4.2.x (2025.1.x stops <4.2); gateway starter spring-cloud-starter-gateway-server-webmvc, routes under spring.cloud.gateway.server.webmvc.routes; with server.servlet.context-path, Path predicates ignore it, add StripContextPath filter first.
- NestJS ports (HEAD): bff 8080, bff-mobile 8081, invoice 3001, product 3002, user-access 3003, authorizer 3004, pdf 3005, media 3006, grpc 5100/5101. d7e7816 had only apps bff + api.
- Verified by test (commit 08): spring.profiles.default inside an imported classpath yaml works; its -dev variant loads.
- Mode docs: insert sections by anchoring on the NEXT heading (text lands at end of previous section); fill previous lesson's "(chờ commit)" hash too.
- Verified 2026-12-08: springdoc-openapi 3.2.1 = Boot 4.2.x (3.2.0 built on 4.1); not in Boot BOM, needs explicit version. Title via @Bean OpenAPI (no springdoc.info.* prop). @WebMvcTest does NOT load springdoc: use @SpringBootTest+@AutoConfigureMockMvc (org.springframework.boot.webmvc.test.autoconfigure), MockMvcTester available. Boot 4.2 ignores X-Forwarded-Prefix unless server.request.header.forwarded.use-prefix=true.
- NestJS ae9b3e5 setup-swagger.ts has inverted guard (if isDev return): don't copy NestJS logic blindly.
- Verified 2026-12-09: Spring Cloud 2026.0.0 GA = Gateway 5.1.0, built on Boot 4.2.0; BOM org.springframework.cloud:spring-cloud-dependencies. Gateway X-Forwarded-* headers are OFF unless spring.cloud.gateway.server.webmvc.trusted-proxies (regex) is set; toggles are x-forwarded-request-headers-filter.* (httpheadersfilters doc page names are wrong). Proxy = RestClient on JDK HttpClient.
- Verified 2026-12-09 (springdoc 3.2.1 source): swagger-ui.urls set => own spec NOT in dropdown unless listed; relative urls get context-path; assert via /v3/api-docs/swagger-config. Downstream needs server.request.header.forwarded.strategy=framework (+use-prefix); servers bean disables auto server url.
- Test a gateway route without backend: JDK com.sun.net.httpserver.HttpServer stub + @DynamicPropertySource; MockMvc runs gateway RouterFunctions but proxy makes a real HTTP call. WireMock Boot 4 support unclear (skip).
- NestJS f57f2d4 "setup swagger docs" only fixed the isDev guard + logged docs URL; NestJS never aggregated docs. Commit-spec titles may describe our own design, not NestJS.
- Verified by test (commit 10): gateway StripContextPath + StripPrefix=1 => X-Forwarded-Prefix "/api/invoice,/invoice" (each path filter appends). Use one RewritePath=/api/invoice/(?<segment>.*), /$\{segment}. Path predicate excludes context-path; RewritePath sees it.
- Verified 2026-12-09 (Boot 4.2.0): FilterRegistrationBean still org.springframework.boot.web.servlet (jar spring-boot); Ordered*Filter moved to org.springframework.boot.servlet.filter; imports file META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports. Orders: Forwarded/CharacterEncoding MIN, observation MIN+1, FormContent -9900, RequestContext -105, Security -100. @AutoConfigureMockMvc adds FilterRegistrationBean filters (addFilters=true).
- Verified 2026-12-09: MDC in default log line via logging.pattern.level "%5p [%X{key:-}]"; logging.pattern.correlation empty without Micrometer tracing. OutputCaptureExtension in org.springframework.boot.test.system.
- Boot 4.2.0 = Spring Framework 7.1.0 (not 7.0), Jackson 3.1.x. Sources jars in ~/.gradle/caches/modules-2/files-2.1/org.springframework/<mod>/7.1.0/*/ : unzip -p to verify APIs fast, often quicker than spring-researcher.
- tools.Agent(spring-researcher) launches ASYNC: result comes as a hand-back message after Poll; don't expect it in the REPL return.
- Verified 2026-12-09 (7.1.0 source): ResponseBodyAdvice signature unchanged; Jackson 3 converter org.springframework.http.converter.json.JacksonJsonHttpMessageConverter (base org.springframework.http.converter.AbstractJacksonHttpMessageConverter); advice also runs on @ExceptionHandler returns; NOT on gateway/WebMvc.fn responses; springdoc api-docs returns byte[]; @RestControllerAdvice via @Bean in auto-config is detected.
- memories.json: python -c multi-line breaks in Git Bash here; read it with file().json() in JS.
- Verified 2026-12-09 (7.1.0 source): @ControllerAdvice with basePackages does NOT apply to ResourceHttpRequestHandler (404 NoResourceFound) or HandlerFunction (gateway): handlerType null fails HandlerTypePredicate. Exception advice must be global.
- Verified 2026-12-09: Boot 4.2 JsonMapper gets ProblemDetailJacksonMixin (properties top-level). ResponseEntityExceptionHandler hooks: handleExceptionInternal, createResponseEntity; Boot ProblemDetailsExceptionHandler backs off if any REEH bean. Registry interceptors also reach RouterFunctionMapping.
- Verified 2026-12-09 (jars): Boot 4.2.0 RestClient.Builder auto-config in jar spring-boot-restclient (starter spring-boot-starter-restclient, in BOM); also HttpServiceClientAutoConfiguration (spring.http.serviceclient.*). spring-web 7.1.0 has RestClientAdapter.create, HttpServiceProxyFactory.builderFor, web.service.registry.ImportHttpServices. Gateway starter pulls restclient + validation transitively.
- Verified 2026-12-09 (Boot 4.2.0 sources): spring.http.serviceclient.<group>.* = HttpClientProperties (base-url, default-header, apiversion, connect/read-timeout, redirects, ssl.bundle); group settings orElse spring.http.clients.*; every RestClientCustomizer bean is applied to each group. Gateway 5.1.0 EnvironmentPostProcessor sets spring.http.clients.redirects=dont-follow + factory jdk.
- Bash rm -rf is denied: use a fresh scratchpad subdir name instead of cleaning one.
- Verified 2026-12-09 (sources): in bff, gateway's gatewayRestClientCustomizer (RestClientCustomizer) sets the global ClientHttpRequestFactory on every HTTP service group AFTER per-group props (order 0 vs HIGHEST+10): spring.http.serviceclient.<g>.*timeout ignored there; use spring.http.clients.*. base-url survives.
- Sources jars for spring-boot-http-client, spring-boot-restclient, gateway-server-webmvc 5.1.0 ARE in gradle cache now (unzip -p works).
- Verified 2026-12-09 (sources): per-group-only RestClient config = RestClientHttpServiceGroupConfigurer bean (groups.forEachClient). RestClientCustomizer also hits gateway proxy (built from Boot RestClient.Builder bean); interceptors make RestClient buffer request bodies.
- memorygraph MCP connected 2026-12-09 (mcp__memorygraph__search_memories, tags filter): try it before the json fallback.
- Quick classpath check: `./gradlew -q :services:<svc>:dependencies --configuration runtimeClasspath` + grep; javap on cached jar for signatures (no researcher needed).
