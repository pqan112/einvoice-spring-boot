# Reviewer memory

- Verify Boot property prefixes without network: unzip the `*-javadoc.jar` of the module from `~/.gradle/caches/modules-2` and grep the `.html` (sources jar also works). `strings` is not on this Git Bash.
- bff gateway (Spring Cloud Gateway 5.1.0 WebMVC) overrides the global `ClientHttpRequestFactory` on every RestClient builder: per-group timeouts under `spring.http.serviceclient.<group>` are ignored there; use global `spring.http.clients.*`.
- Commit 15 review (2026-12-09): PASS. `@ImportHttpServices` + `libs/common-http` + `spring.config.import` block list; no stale `InvoiceClientProperties` refs in code.
- Commit 16 review (2026-12-09): PASS. Per-group interceptor via `RestClientHttpServiceGroupConfigurer` (not `RestClientCustomizer`, which would reach the gateway proxy). Check that the interceptor is not registered on the Boot `RestClient.Builder` bean.
