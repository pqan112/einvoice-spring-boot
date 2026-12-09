# PLAN — tiến độ học

Mở file này đầu mỗi buổi để biết: đã làm gì, đang ở đâu, làm gì tiếp. Cập nhật trong skill `commit-finish`.

## Trạng thái hiện tại

- **Commit đang làm:** 16 — log internal HTTP calls (xong, chờ bạn commit).
- **Commit tiếp theo:** 17 — standardize internal request and response (truyền `processId`, chuẩn phong bì nội bộ).

## Quyết định chờ lưu

(Quyết định chưa lưu được vào memorygraph vì timeout. Trống = không có.)


- 2026-12-09 — **HttpExchange ở commit 14** (tags: `einvoice-spring`, `decision`): hợp đồng HTTP nội bộ nằm trong lib mới `libs/invoice-api` (`InvoiceClient` `@HttpExchange("/invoices")` + record `InvoiceDto`), `bff` và `invoice` cùng phụ thuộc. Proxy dựng tay trong `bff` `InvoiceClientConfig` (`RestClient.Builder` Boot → `RestClientAdapter` → `HttpServiceProxyFactory`); commit 15 đổi sang `@ImportHttpServices`. URL qua record tạm `InvoiceClientProperties` (`einvoice.clients.invoice.base-url`, `${INVOICE_URL:http://localhost:8081}`). Client trả `ResponseDto<InvoiceDto>`; `bff` trả `.data()` và advice bọc lại bằng `processId` của `bff`. `bff` `GET /api/invoices/{id}` → `invoice` `GET /invoices/{id}`, khác route gateway `/api/invoice/**`. `bff` khai tường minh `spring-boot-starter-restclient` + `spring-boot-starter-validation`. Không chọn: OpenFeign, `RestClient` trong code nghiệp vụ, gRPC, interface + DTO copy trong `bff`, controller `implements` client interface, `@ImportHttpServices` ngay, `RestClient.create()`, `@Value`, `invoice` trả `String`, chuyển nguyên phong bì `invoice`, map lỗi/timeout/log/propagate `processId` (commit 24/15/16/17). Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-09 — **Pitfall `-parameters` trong libs (commit 14)** (tags: `einvoice-spring`, `pitfall`): `spring-library` không áp plugin Boot nên không có `-parameters`; interface `@HttpExchange` trong `libs/` phải ghi `@PathVariable("id")` tường minh, không thì proxy không biết tên tham số (lỗi lúc chạy). Controller trong `services/` không bị. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-09 — **Pitfall `RestClient.Builder` prototype (commit 14)** (tags: `einvoice-spring`, `pitfall`): bean `RestClient.Builder` của Boot là prototype, mỗi chỗ inject nhận bản sao; gọi `.baseUrl()` trên bản của mình, không giữ builder chung; `RestClient.create()` bỏ qua cấu hình Boot (converter, customizer). Chưa lưu: MCP memorygraph không kết nối.

- 2026-12-09 — **GlobalExceptionHandler + HandlerLoggingInterceptor ở commit 13** (tags: `einvoice-spring`, `decision`): trong `libs/common-web`, đăng ký bằng `@Bean` trong `CommonWebAutoConfiguration` (`GlobalExceptionHandler` và `WebMvcConfigurer` thêm interceptor). `GlobalExceptionHandler` = `@RestControllerAdvice` toàn cục KHÔNG `basePackages`, `extends ResponseEntityExceptionHandler`; body lỗi = `ProblemDetail` + property `processId` cấp trên cùng (không bọc `ResponseDto`); `@ExceptionHandler(Exception.class)` → 500 không `detail` (message, tên class, stack chỉ ở log); log ở 1 chỗ qua override `handleExceptionInternal` (5xx ERROR + stack, 4xx WARN 1 dòng, không URI); `processId` thêm ở `createResponseEntity`. `HandlerLoggingInterceptor`: DEBUG `HANDLER >> Bean#method in N ms`, chỉ `HandlerMethod`. Không đặt `spring.mvc.problemdetails.enabled` (handler của Boot lùi khi đã có `ResponseEntityExceptionHandler`); không route ném lỗi tạm; giữ `instance`. Không chọn: lỗi dạng `ResponseDto`, advice tự viết handler từng exception, log trong từng handler, interceptor INFO, `basePackages`. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-09 — **Pitfall exception handler (commit 13)** (tags: `einvoice-spring`, `pitfall`): `@RestControllerAdvice(basePackages=...)` không áp cho handler có type `null` (404 static resource, `HandlerFunction` của gateway) → lỗi rơi về `/error` của Boot; property `ProblemDetail` ra JSON cấp trên cùng nhờ `ProblemDetailJacksonMixin` của Boot; `ResponseEntityExceptionHandler` có field `logger` commons-logging (protected) nên dùng SLF4J logger riêng. Chưa lưu: MCP memorygraph không kết nối.

- 2026-12-09 — **Chia nhỏ CLAUDE.md, reviewer không chạy build** (tags: `einvoice-spring`, `decision`): `CLAUDE.md` 131 → ~55 dòng, chỉ còn tổng quan, stack, lệnh, luật commit, "Always" và bảng trỏ tới rules. Chuyển ra `.claude/rules/tools.md` (terminal, bảng timeout/fallback, graphify) và `commit-workflow.md` (orchestration). `architecture.md` có `paths:` (`services/**`, `libs/**`, `proto/**`, `docker/**`). Bỏ bảng agents/skills khỏi `CLAUDE.md` (Claude Code tự liệt kê). Rút gọn `code-simplifier`, `docs.md`, `memory-graph.md`. `reviewer` giữ `model: haiku`, REPLACES "reviewer chạy `./gradlew build`": chỉ đọc diff + kết quả build trong báo cáo coder (coder luôn chạy build cuối), không chạy `bootRun`. Lý do: build 45–67s bị lặp. Chưa lưu: MCP memorygraph không kết nối.

- 2026-12-09 — **Hoãn unit test tới commit 53–54** (tags: `einvoice-spring`, `decision`): REPLACES mục "Tests: JUnit 5, Mockito, AssertJ, Testcontainers" của stack ban đầu và định nghĩa xong "important code is tested". Xóa 15 file test của commit 01–12 (lịch sử còn trong git, các doc lesson cũ giữ nguyên mục Test); bỏ `testImplementation` ở `common-web`, `bff`, `invoice`, giữ `junit-platform-launcher` trong `java-conventions`. Từ giờ: planner ghi "Tests: none", coder không viết test, reviewer không báo thiếu test; lesson mới bỏ mục Test. Lý do: đang học, test gây nhiễu. Hệ quả: commit 14/20 mới thấy envelope chạy thật. Chưa lưu: MCP memorygraph không kết nối.

- 2026-12-09 — **Handoff bằng file plan** (tags: `einvoice-spring`, `decision`): REPLACES điều khoản "không dùng handoff file" trong quyết định agents 2026-12-08. `planner` ghi plan vào `.claude/tmp/commit-NN-plan.md` (git-ignored) và chỉ trả đường dẫn + tóm tắt + câu hỏi; main chép quyết định trong chat vào mục `## Decisions from chat` của file; `coder` và `reviewer` đọc file, không nhận plan dán trong prompt. Lý do: đỡ chép lại plan 2 lần vào prompt, không rơi chi tiết. Không áp: hook PostToolUse chạy build sau mỗi Edit (Gradle 15–45s mỗi lần, đã loại cùng lý do hook Stop). Chưa lưu: MCP memorygraph không kết nối.

- 2026-12-09 — **ResponseDto + ResponseDtoAdvice ở commit 12** (tags: `einvoice-spring`, `decision`): `record ResponseDto<T>(int statusCode, String message, String processId, T data)` trong `libs/common-web`; `ResponseDtoAdvice` (`ResponseBodyAdvice<Object>`, `@RestControllerAdvice(basePackages = "com.einvoice")`) đăng ký bằng `@Bean` trong `CommonWebAutoConfiguration`. `supports()` chỉ `true` khi converter là `JacksonJsonHttpMessageConverter`; `beforeBodyWrite` bỏ qua `ResponseDto` và `ProblemDetail`. `message` = tên `HttpStatus` (`OK`, `CREATED`), status đọc từ `ServletServerHttpResponse`; `processId` từ MDC (`null` nếu không có filter). Gateway proxy của `bff` không bọc (copy byte, không qua converter). Không có `duration`, không có enum `HttpMessage` (chờ controller thật, commit 20/22). Swagger hiện `T` thô tới khi có commit sau. Không chọn: module `libs/common-dto`, class có setter, đọc `@ResponseStatus` từ `returnType`, request attribute cho `processId`, bọc body `String`, advice toàn cục + kiểm `ErrorController`, springdoc `OperationCustomizer` ngay. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-09 — **Pitfall ResponseBodyAdvice (commit 12)** (tags: `einvoice-spring`, `pitfall`): body `String` đi qua `StringHttpMessageConverter`, `byte[]` (springdoc `/v3/api-docs`) qua `ByteArrayHttpMessageConverter`; bọc `ResponseDto` cho chúng gây `ClassCastException` → `supports()` chỉ nhận converter Jackson. Advice cũng chạy với giá trị trả về của `@ExceptionHandler` nên phải bỏ qua `ProblemDetail`. Spring 7 + Jackson 3: tên converter là `JacksonJsonHttpMessageConverter` (`org.springframework.http.converter.json`), `@Nullable` từ `org.jspecify.annotations`. Chưa lưu: MCP memorygraph không kết nối.

- 2026-12-09 — **Servlet filter ở commit 11** (tags: `einvoice-spring`, `decision`): `ProcessIdLoggingFilter` (`OncePerRequestFilter`) trong `libs/common-web`, bật bằng `CommonWebAutoConfiguration` (`@AutoConfiguration` + `@ConditionalOnWebApplication(SERVLET)`, đăng ký trong `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`) qua `FilterRegistrationBean` order `HIGHEST_PRECEDENCE + 10` (trước Security để 401 ở commit 31 vẫn có id). `processId` = `UUID.randomUUID()` (v4; JDK 25 và Spring không có v7) trong MDC; `einvoice-common.yaml` đặt `logging.pattern.level: "%5p [%X{processId:-}]"`. Log `HTTP >> start` DEBUG, `HTTP >> end ... -> status in N ms` INFO, lỗi ERROR rồi ném lại. Không header `X-Process-Id` trong response (commit 12 đưa id vào body), không log body, không log query string. Không chọn: `@Component` trong lib, `@Import`, copy filter, bean `Filter` trần, `HandlerInterceptor`, `CommonsRequestLoggingFilter`, `logging.pattern.correlation`. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-09 — **processId mỗi service riêng (commit 11)** (tags: `einvoice-spring`, `decision`): mỗi service tự sinh `processId`, không bao giờ tin header `X-Process-Id` client gửi (`bff` là cửa công khai). Truyền id giữa service là commit 17. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-09 — **Pitfall filter trong lib (commit 11)** (tags: `einvoice-spring`, `pitfall`): `@Component` trong lib không được service quét (service chỉ quét package của mình) → dùng `AutoConfiguration.imports`. MDC phải xoá trong `finally` vì Tomcat tái dùng thread. `logging.pattern.correlation` dành cho tracing; in MDC tự đặt dùng `logging.pattern.level`. Chưa lưu: MCP memorygraph không kết nối.

- 2026-12-09 — **Gateway route `invoice` ở commit 10** (tags: `einvoice-spring`, `decision`): Spring Cloud 2026.0.0 (Gateway 5.1.0); BOM `spring-cloud-dependencies` import chỉ ở `services/bff/build.gradle.kts` (không convention plugin, không `platform(...)`); starter `spring-cloud-starter-gateway-server-webmvc` trong catalog không version. Route YAML `invoice`: `Path=/invoice/**`, `RewritePath=/api/invoice/(?<segment>.*), /$\{segment}`, `uri: ${INVOICE_URL:http://localhost:8081}` (cấu hình có kiểu ở commit 15). Route cả `/invoice/**` (không chỉ docs): gateway thật, "Try it out" chạy; API invoice mở không xác thực tới commit 27. `springdoc.swagger-ui.urls` liệt kê `bff` + `invoice`, `urls-primary-name: bff`. Không ghi cứng `servers(...)`, không log URL docs như NestJS. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-09 — **Header forwarded (commit 10)** (tags: `einvoice-spring`, `decision`): `bff` đặt `spring.cloud.gateway.server.webmvc.trusted-proxies: '127\.0\.0\.1|0:0:0:0:0:0:0:1'` (thiếu thì gateway không gửi `X-Forwarded-*`). Chỉ `invoice` đặt `server.request.header.forwarded.strategy: framework` + `use-prefix: true`; không đặt ở file chung vì `bff` là cửa công khai, không tin header client tự gửi. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-09 — **Pitfall prefix ghép đôi (commit 10)** (tags: `einvoice-spring`, `pitfall`): `StripContextPath` + `StripPrefix=1` làm `X-Forwarded-Prefix` = `/api/invoice,/invoice` → URL server `.../api/invoice/invoice`; `prefix-append=false` thì mất `/api`. Dùng 1 `RewritePath`. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-09 — **Pitfall tên property gateway/Boot (commit 10)** (tags: `einvoice-spring`, `pitfall`): trang docs HttpHeadersFilters ghi sai `x-forwarded.*`, đúng là `spring.cloud.gateway.server.webmvc.x-forwarded-request-headers-filter.*`; `server.forward-headers-strategy` deprecated → `server.request.header.forwarded.strategy` (`native` cũ = `web-server`). Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-09 — **Pitfall NestJS f57f2d4 (commit 10)** (tags: `einvoice-spring`, `pitfall`): `f57f2d4` không gom docs, chỉ sửa điều kiện `isDev` bị ngược của `ae9b3e5` và log URL docs; NestJS không có gateway. Commit 10 là thiết kế riêng, tên đổi thành "route invoice API docs through bff gateway". Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-09 — **Thêm agent `reviewer` (Sonnet, chỉ đọc)** (tags: `einvoice-spring`, `decision`): REPLACES "bỏ `code-reviewer`" ở quyết định agents 2026-12-08. Vòng lặp: coder xong → reviewer (PASS/FAIL) → FAIL thì main gửi findings cho cùng coder bằng `SendMessage`, rồi nhờ cùng reviewer kiểm lại; tối đa 2 vòng sửa; PASS thì dừng ngay; còn FAIL sau vòng 2 thì dừng và báo lỗi cho bạn. Lý do: docs Claude Code khuyên reviewer chỉ đọc + tiêu chí pass/fail, không khuyên loop vô hạn. Không dùng `/loop` (dành cho polling) và không dùng hook Stop chạy build (tốn ~26s mỗi lượt). Chưa lưu: MCP memorygraph không kết nối.

- 2026-12-08 — **springdoc ở commit 09** (tags: `einvoice-spring`, `decision`): `org.springdoc:springdoc-openapi-starter-webmvc-ui` 3.2.1 (hợp Boot 4.2.x; không dùng 3.2.0 vì build trên Boot 4.1) cho `bff` và `invoice`. Không thêm endpoint (spec rỗng; endpoint thật ở 14, 20). Title/version: bean `OpenAPI` trong `OpenApiConfig` mỗi service, không đưa vào `common-web` (lib sẽ phải phụ thuộc springdoc + auto-config). Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-08 — **Ngoại lệ catalog** (tags: `einvoice-spring`, `decision`): dependency không có trong BOM Boot (springdoc) vào `gradle/libs.versions.toml` ngay, dùng `libs.springdoc.openapi.webmvc.ui`; dependency do BOM Boot quản lý vẫn ghi chuỗi tới commit 57. Lý do: tránh lặp version ở nhiều file. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-08 — **Tắt Swagger ở prod** (tags: `einvoice-spring`, `decision`): `libs/common-web/src/main/resources/einvoice-common-prod.yaml` đặt `springdoc.api-docs.enabled=false`, `springdoc.swagger-ui.enabled=false`; nạp tự động như biến thể profile của `einvoice-common.yaml`. Không dùng `if` trong code như NestJS `ae9b3e5` (ngược điều kiện: tắt khi dev). Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-08 — **Pitfall test springdoc** (tags: `einvoice-spring`, `pitfall`): `@WebMvcTest` không nạp auto-config springdoc → dùng `@SpringBootTest` + `@AutoConfigureMockMvc` (`org.springframework.boot.webmvc.test.autoconfigure`) + `MockMvcTester`; MockMvc không áp `server.servlet.context-path` nên test `bff` gọi `/v3/api-docs`. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-08 — **Pitfall Boot 4.2 forwarded prefix (cho commit 10)** (tags: `einvoice-spring`, `pitfall`): Boot 4.2 bỏ qua `X-Forwarded-Prefix` trừ khi `server.request.header.forwarded.use-prefix=true`; `server.forward-headers-strategy` deprecated, dùng `server.request.header.forwarded.strategy`. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-08 — **Chỉ thêm `bff` ở commit 08** (tags: `einvoice-spring`, `decision`): service khác đến cùng tính năng của nó (product 22, user-access 26, authorizer 27, pdf-generator 45/46, media 47, mail 51). Không tạo module rỗng; NestJS `d7e7816` chỉ có `bff` và `api`. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-08 — **Port 808x** (tags: `einvoice-spring`, `decision`): bff 8080 (công khai), invoice 8081, giữ chỗ product 8082, user-access 8083, authorizer 8084, pdf-generator 8085, media 8086, mail 8087. Mỗi service `server.port: ${PORT:<mặc định>}` + `.env` riêng. Không dùng 3001–3006 của NestJS. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-08 — **Cấu hình chung = YAML trong `libs/common-web`** (tags: `einvoice-spring`, `decision`): `einvoice-common.yaml` (import `optional:file:.env[.properties]`, `spring.profiles.default: dev`) + `einvoice-common-dev.yaml`; service import bằng `classpath:einvoice-common.yaml`. Không chọn: copy từng service, `application.yaml` trong lib, `EnvironmentPostProcessor`, lib `common-config`. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-08 — **Pitfall: file import thắng file gọi nó** (tags: `einvoice-spring`, `pitfall`): key ở cả file chung và `application.yaml` của service → file chung thắng, không cảnh báo. File chung chỉ chứa key service không đặt; `-dev` không chứa `spring.profiles.*`. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-08 — **Prefix `/api` = context path của `bff`** (tags: `einvoice-spring`, `decision`): `server.servlet.context-path: /api` trong YAML của bff; service nội bộ không prefix. Không chọn `addPathPrefix`, `spring.mvc.servlet.path`, biến `GLOBAL_PREFIX`. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-08 — **Spring Cloud Gateway ở commit 10** (tags: `einvoice-spring`, `decision`): Spring Cloud 2026.0.0 (hợp Boot 4.2.x), `spring-cloud-starter-gateway-server-webmvc`, route ở `spring.cloud.gateway.server.webmvc.routes`, filter `StripContextPath` đặt đầu tiên. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-08 — **Docker-compose theo tính năng (commit 07)** (tags: `einvoice-spring`, `decision`): commit 07 không có compose. Mỗi container thêm ở commit dùng nó: Mongo 19, Postgres 21, Keycloak 27, Redis 35, Kafka 50. Lý do: NestJS `78a59f8` không có compose; rule không thêm thứ "để sau". Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-08 — **`.env` theo service (commit 07)** (tags: `einvoice-spring`, `decision`): `services/<svc>/.env` (git-ignored), mẫu ở `.env.example`, import bằng `optional:file:.env[.properties]`, đọc qua placeholder `${KEY:}`. Lý do: `bootRun` chạy trong thư mục module, không sửa Gradle, mỗi service tự quản cấu hình. Pitfall: biến OS thắng `.env`; relaxed binding kiểu env không áp cho key trong `.env`. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-08 — **Không prefix `/api` ở service nội bộ (commit 07)** (tags: `einvoice-spring`, `decision`): prefix công khai thuộc BFF (commit 08). Không có `WebConfig`/`addPathPrefix`. Field `AppProperties.name` chỉ để học, sẽ thay khi có cấu hình thật. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-08 — **Dependency dạng chuỗi tới commit 57** (tags: `einvoice-spring`, `decision`): giữ `implementation("group:artifact")` trong `build.gradle.kts` cho đồng nhất; chuyển vào `libs.versions.toml` ở commit 57 (coding.md yêu cầu catalog, code hiện tại chưa theo). Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-08 — **Hook commit-msg (commit 06)** (tags: `einvoice-spring`, `decision`): `.githooks/commit-msg` (wrapper `sh`) gọi `.venv/Scripts/python.exe .githooks/check-commit-msg.py` (Python stdlib). Luật port từ NestJS `2de44d6` (`commitlint.config.js`): regex `^(\w+)/([\w-]+): (.+)$` với `re.ASCII`, 8 type, header 10–160 ký tự, mọi dòng sau header ≤ 120; thêm đúng 1 luật "dòng trống sau header" (không thêm cấm dấu chấm, không ép scope chữ thường). Bỏ qua `Merge `, `Revert "`, `fixup! `, `squash! `, `amend! `. Thiếu `.venv` → chỉ cảnh báo, `exit 0` (người khác có thể dùng tool khác). Lý do không chọn: `sh`/`awk` đếm byte với tiếng Việt; commitlint Node cần Node trong repo Java; task Gradle tốn ≥ 2.6s JVM. Chưa lưu: MCP memorygraph không kết nối.

- 2026-12-08 — **Spotless + git hook (commit 05)** (tags: `einvoice-spring`, `decision`): Spotless 8.12.0 áp trong `java-conventions`, `palantirJavaFormat()` không ghim version (theo Spotless), chỉ format Java viết tay `src/*/java/**`, loại `build/`, `generated/`, `generated-sources/`; `.kts` để commit 57. Hook tracked ở `.githooks/`, cài tay `git config core.hooksPath .githooks` (không task Gradle). Lỗi format CHẶN commit; graphify (timeout 120) và memorygraph export (timeout 30) chỉ cảnh báo. Bỏ qua Gradle khi không có Java staged (đã đo: tiết kiệm ~2.6s). Lý do: đơn giản, không cần Node/plugin hook. Pitfall: `graphify hook install` ghi vào `.git/hooks` bị bỏ qua khi có `core.hooksPath`; python đọc JSON memorygraph cần `encoding="utf-8"` trên Windows; `python` trần treo vì đọc stdin. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-08 — **Agents: planner (Opus) + coder (Sonnet)** (tags: `einvoice-spring`, `decision`): REPLACES "agents = main session codes, reviewer + researcher subagents" (id 480bc715, đánh dấu `invalidated`). Main session điều phối + giảng bài (mẫu trong docs Claude Code: subagent trả về main, main chuyển ngữ cảnh cho con sau): main → `planner` lấy plan → bạn duyệt → main → `coder` (plan + quyết định trong chat) → sửa bằng `SendMessage` cùng coder. Mỗi con có `MEMORY.md` riêng (`memory: project`). Không dùng handoff file, không lồng planner → coder. Sau khi code xong, main gửi diff + câu hỏi/quyết định trong chat cho cùng `planner` (`SendMessage`) để viết docs (`docs/lessons`, `docs/spring`, `docs/PLAN.md`); planner chỉ được ghi dưới `docs/`. Bỏ `code-reviewer` (xoá `.claude/agents/code-reviewer.md`): đang học, đỡ tốn token. Main chỉ giảng khái niệm, đối chiếu plan/chat/diff, trả lời, đề xuất commit message. Lý do: học multi-agent; Opus cho plan, Sonnet rẻ hơn cho code; theo best practice docs. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-08 — **BOM Spring Boot** (tags: `einvoice-spring`, `decision`): dùng plugin `io.spring.dependency-management` 1.1.7 (version trong `gradle/libs.versions.toml`), không dùng `platform(...)`. Lý do: giống Initializr, đổi version bằng 1 property, `platform` phải khai báo riêng cho `developmentOnly`/`annotationProcessor`. Xem lại ở commit 57. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-08 — **Pitfall: Initializr sinh application.yaml sai cú pháp** (tags: `einvoice-spring`, `pitfall`): file `.yaml` chứa `spring.application.name=invoice` (cú pháp properties), YAML bỏ qua im lặng. Kiểm tra `[tên-app]` trong log. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-08 — **HTTP client nội bộ** (tags: `einvoice-spring`, `decision`): mọi lời gọi HTTP giữa service dùng `@HttpExchange` (interface + DTO record trong `libs/`). `RestClient` chỉ để cấu hình chung (base URL, timeout, header, interceptor) trong `libs/common-http`. Gọi `RestClient` trực tiếp chỉ khi có ngoại lệ thật (stream file lớn, URL ghép lúc chạy), kèm comment lý do. Dịch vụ ngoài (Stripe, Cloudinary) dùng SDK chính thức. Không dùng OpenFeign. Lý do: path và kiểu dữ liệu viết 1 lần, compiler kiểm tra, code đồng nhất. Chưa lưu vì MCP memorygraph không kết nối trong phiên này. Rule đã ghi ở `.claude/rules/coding.md`.
- 2026-12-08 — **build-logic convention plugins** (tags: `einvoice-spring`, `decision`): `build-logic/` là included build với 3 precompiled plugin (`java-conventions`, `spring-service`, `spring-library`). Jar plugin Spring khai trong `[libraries]` của catalog vì `plugins {}` trong precompiled plugin không đọc được catalog. `spring-library` = dependency-management + import BOM, KHÔNG áp plugin Boot (lib không cần `bootJar`). Không `group`/`version`. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-08 — **Khi nào tạo lib** (tags: `einvoice-spring`, `decision`): chỉ tạo `libs/*` khi ≥ 2 service dùng. Commit 04 chỉ tạo `libs/common-web` rỗng; `invoice` đã `implementation(project(":libs:common-web"))`. Chưa lưu: MCP memorygraph không kết nối.
- 2026-12-08 — **Pitfall: settings + launcher** (tags: `einvoice-spring`, `pitfall`): `pluginManagement {}` phải là khối đầu tiên trong `settings.gradle.kts`; version `junit-platform-launcher` dựa vào BOM Boot, nên chỉ áp `java-conventions` qua plugin `spring-*`. Chưa lưu: MCP memorygraph không kết nối.

## Roadmap

| #   | Commit (tên tạm; message thật lấy theo diff) | Trạng thái | Doc | Hash |
| --- | --- | --- | --- | --- |
| 01 | `chore/setup: setup venv, graphify, CLAUDE.md, rules, skills, agents` | ✅ | [C01](lessons/commit-01-setup-tooling.md) | 3526416 |
| 02 | `docs/gradle: add Gradle basics lesson` | ✅ | [C02](lessons/commit-02-gradle-basics.md) · [02](spring/02-gradle-multi-module.md) | 3526416 |
| 03 | `chore/init: init Gradle multi-module with Spring Boot` | ✅ | [C03](lessons/commit-03-init-gradle-multi-module.md) · [02](spring/02-gradle-multi-module.md#implementation-commit-03) | b70957d |
| 04 | `chore/setup: add build-logic convention plugins and common-web lib` | ✅ | [C04](lessons/commit-04-build-logic-convention-plugins.md) · [02](spring/02-gradle-multi-module.md#implementation-commit-04) | 496f08d |
| 05 | `chore/setup: setup Spotless formatting and tracked pre-commit hook` | ✅ | [C05](lessons/commit-05-git-hooks-spotless.md) · [02](spring/02-gradle-multi-module.md#implementation-commit-05) | 7820328 |
| 06 | `chore/setup: add commit-msg hook to check message format` | ✅ | [C06](lessons/commit-06-commit-msg-hook.md) · [02](spring/02-gradle-multi-module.md#implementation-commit-06) | df3ecac |
| 07 | `chore/setup: setup typed configuration with profiles and .env` | ✅ | [C07](lessons/commit-07-global-configuration.md) · [03](spring/03-configuration.md#implementation-commit-07) | aeb2eb3 |
| 08 | `chore/setup: add bff module and shared base config in common-web` | ✅ | [C08](lessons/commit-08-base-configuration.md) · [03](spring/03-configuration.md#implementation-commit-08) | f70a06b |
| 09 | `chore/setup: setup OpenAPI with springdoc` | ✅ | [C09](lessons/commit-09-openapi-springdoc.md) · [04](spring/04-web-layer.md#implementation-commit-09) | e18f2ae |
| 10 | `chore/setup: route invoice API docs through bff gateway` | ✅ | [C10](lessons/commit-10-gateway-invoice-docs.md) · [04](spring/04-web-layer.md#implementation-commit-10) | 5b72dc0 |
| 11 | `chore/setup: setup servlet filter` | ✅ | [C11](lessons/commit-11-servlet-filter.md) · [04](spring/04-web-layer.md#implementation-commit-11) | b9d0a56 |
| 12 | `chore/setup: setup common response dto` (message thật: common JSON envelope `ResponseDto` + advice tự bọc body) | ✅ | [C12](lessons/commit-12-response-dto.md) · [04](spring/04-web-layer.md#implementation-commit-12) | b43afdf |
| 13 | `chore/setup: setup exception handler and logging interceptor` (diff khớp; gợi ý message: `feat/web: add global exception handler with ProblemDetail and handler logging interceptor`) | ✅ | [C13](lessons/commit-13-exception-handler.md) · [04](spring/04-web-layer.md#implementation-commit-13) | (chờ commit) |
| 14 | `feat/http-client: call invoice service from bff with HttpExchange` (diff khớp) | ✅ | [C14](lessons/commit-14-http-exchange-client.md) · [05](spring/05-http-interface-client.md#implementation-commit-14) | (chờ commit) |
| 15 | `feat/config: shared HTTP service client config` (diff khớp) | ✅ | [C15](lessons/commit-15-shared-http-client-config.md) · [05](spring/05-http-interface-client.md#implementation-commit-15) | (chờ commit) |
| 16 | `chore/setup: log internal HTTP calls` (diff khớp) | ✅ | [C16](lessons/commit-16-log-internal-http-calls.md) · [05](spring/05-http-interface-client.md#implementation-commit-16) | (chờ commit) |
| 17 | `feat/http-client: standardize internal request and response` | ⬜ |  | |
| 18 | `feat/resolver: resolve request data with argument resolver` | ⬜ |  | |
| 19 | `feat/mongodb: setup Spring Data MongoDB` | ⬜ |  | |
| 20 | `feat/invoice: create invoice API` | ⬜ |  | |
| 21 | `feat/sql: setup Spring Data JPA with PostgreSQL and Flyway` | ⬜ |  | |
| 22 | `feat/product-api: create product API` | ⬜ |  | |
| 23 | `refactor/consistency: improve code consistency` | ⬜ |  | |
| 24 | `feat/exception: map downstream errors to ProblemDetail` | ⬜ |  | |
| 25 | `feat/role: add user role` | ⬜ |  | |
| 26 | `feat/user: create user management API` | ⬜ |  | |
| 27 | `feat/authorizer: setup authorizer with Keycloak` | ⬜ |  | |
| 28 | `feat/bff: setup bff for mobile` | ⬜ |  | |
| 29 | `chore/claude: optimize claude refactor skill` | ⬜ |  | |
| 30 | `feat/login: login with username and password` | ⬜ |  | |
| 31 | `feat/verify: setup security filter chain and token verify` | ⬜ |  | |
| 32 | `feat/user-data: get user data via CurrentUser` | ⬜ |  | |
| 33 | `feat/permission: add permission check` | ⬜ |  | |
| 34 | `chore/git: update gitattributes and git config` | ⬜ |  | |
| 35 | `feat/redis: setup Redis` | ⬜ |  | |
| 36 | `refactor/code: refactor code` | ⬜ |  | |
| 37 | `feat/cache: cache user data with Cacheable` | ⬜ |  | |
| 38 | `feat/rate-limit: rate limiting with Bucket4j and Redis` | ⬜ |  | |
| 39 | `feat/rate-limit-group: setup rate limit groups` | ⬜ |  | |
| 40 | `feat/grpc-server: setup Spring gRPC server` | ⬜ |  | |
| 41 | `feat/grpc-client: setup Spring gRPC client` | ⬜ |  | |
| 42 | `feat/authorize-grpc: call authorizer via gRPC` | ⬜ |  | |
| 43 | `feat/user-access: call user-access via gRPC` | ⬜ |  | |
| 44 | `refactor/code: refactor code` | ⬜ |  | |
| 45 | `feat/render-html: render invoice HTML with Thymeleaf` | ⬜ |  | |
| 46 | `feat/pdf-generator: generate PDF with OpenHTMLtoPDF` | ⬜ |  | |
| 47 | `feat/cloudinary: upload invoice PDF to Cloudinary` | ⬜ |  | |
| 48 | `feat/payment: create Stripe Checkout Session` | ⬜ |  | |
| 49 | `feat/update-payment-status: update status with Stripe webhook` | ⬜ |  | |
| 50 | `feat/kafka: emit invoice-sent event to mail service` | ⬜ |  | |
| 51 | `feat/mail: send mail with Thymeleaf template` | ⬜ |  | |
| 52 | `feat/saga: apply saga orchestration for send invoice` | ⬜ |  | |
| 53 | `test/unit: add unit tests` | ⬜ |  | |
| 54 | `test/integration-test: add integration tests with Testcontainers` | ⬜ |  | |
| 55 | `feat/health-check: add Actuator health checks` | ⬜ |  | |
| 56 | `feat/logger: structured logging with PLG stack` | ⬜ |  | |
| 57 | `chore/optimize: optimize build` | ⬜ |  | |
| 58 | `feat/metrics: create metrics dashboard with Prometheus` | ⬜ |  | |
| 59 | `feat/tracing: distributed tracing` | ⬜ |  | |
| 60 | `feat/containerization: add Dockerfile` | ⬜ |  | |
| 61 | `feat/deps: separate deps stage` | ⬜ |  | |
| 62 | `feat/docker: deploy docker and run container` | ⬜ |  | |

## Nhật ký

### 2026-12-08 — Commit 01

**Đã làm:** venv + graphify, CLAUDE.md, rules, skills, agents, settings, docs setup Windows.

**Quyết định quan trọng:** Gradle multi-module; HTTP Interface + gRPC + Kafka + saga; Thymeleaf + OpenHTMLtoPDF; không tách coder agent; timeout + fallback cho memorygraph/graphify; devtools cho hot reload.

**Câu hỏi của bạn:** monorepo?, giao tiếp?, agent leader/coder? → [spring/01](spring/01-architecture-and-communication.md).

**Để sau:** cài JDK 25 + JAVA_HOME (Claude Code bị chặn tự cài, bạn chạy lệnh trong doc setup).

### 2026-12-08 — Commit 02 (bài Gradle)

**Đã làm:** bài học Gradle (lý thuyết + bài tập), chèn vào roadmap thành 02, roadmap thành 62 commit.

**Quyết định quan trọng:** commit message lấy theo nội dung diff thật, bảng specs chỉ là tên tạm; số commit có thể đổi.

**Để sau:** làm bài tập Gradle sau khi cài JDK.

### 2026-12-08 — Commit 03 (init Gradle multi-module)

**Đã làm:** wrapper lên gốc, `settings.gradle.kts`, `libs.versions.toml` (Boot 4.2.0), `services/invoice` chạy được (`bootRun`, port 8080, devtools), test `contextLoads`.

**Quyết định quan trọng:** BOM qua plugin dependency-management; chưa có root `build.gradle.kts`; bỏ `group`/`version` của project mẫu (jar thành `invoice.jar`), đưa vào convention plugin ở commit 04 nếu cần.

**Câu hỏi của bạn:** extension cho Devin → [setup](setup/windows-dev-environment.md#extension-vs-code).

**Để sau:** commit 04 convention plugins; commit 57 cân nhắc `platform(...)` + configuration cache.

### 2026-12-08 — Commit 04 (build-logic + common-web)

**Đã làm:** `build-logic/` (included build) với `java-conventions`, `spring-service`, `spring-library`; `libs/common-web` rỗng; `invoice` dùng `id("spring-service")` và phụ thuộc `common-web`; catalog đổi `[plugins]` sang `[libraries]` cho 2 jar plugin Spring. `./gradlew build` xanh, `bootRun` vẫn port 8080.

**Quyết định quan trọng:** chỉ 1 lib `common-web` (lib chỉ khi ≥ 2 service dùng); invoice phụ thuộc lib ngay; lib không áp plugin Boot; không `group`/`version`. Tên commit theo diff: `chore/setup: add build-logic convention plugins and common-web lib`.

**Câu hỏi của bạn:** dùng `common-web` có phải build riêng không? → không, [doc 02](spring/02-gradle-multi-module.md#q-dùng-common-web-thì-phải-build-gì-câu-hỏi-của-bạn-trong-buổi-học).

**Để sau:** xoá thư mục rỗng `invoice/` ở gốc; commit 11 đưa code thật vào `common-web`; kiểm output `buildEnvironment`; bài tập 4 (`api` vs `implementation`) làm được khi lib có code.

### 2026-12-08 — Commit 05 (Spotless + git hook)

**Đã làm:** Spotless 8.12.0 (palantir-java-format) trong `java-conventions`, nên `./gradlew build` kiểm format qua `spotlessCheck`. Thêm hook `.githooks/pre-commit`: format file Java đang stage, chặn khi lỗi; graphify (`timeout 120`) và memorygraph export (`timeout 30`) chỉ cảnh báo. Thêm `.githooks/filter-memories.py`, lọc theo tag `einvoice-spring`. Code Java có sẵn không cần format lại. `./gradlew build` xanh.

**Quyết định quan trọng:**
- Không ghi version palantir: Spotless quyết định.
- Chỉ format Java viết tay trong `src/`, bỏ `build/` và code sinh ra (bạn yêu cầu).
- Format `.kts` để commit 57.
- Cài hook bằng tay (`git config core.hooksPath .githooks`), không có task `installGitHooks`.
- Lỗi format chặn commit; graphify/memorygraph lỗi thì không chặn và không `git add` output.
- Bỏ qua Gradle khi không có file Java stage (đã đo: ~2.6s so với ~0s). Không kiểm tra mtime cho memorygraph.

**Câu hỏi của bạn:** có format code sinh ra không? → không, [doc 02](spring/02-gradle-multi-module.md#q-có-format-cả-code-sinh-ra-không-câu-hỏi-của-bạn-trong-buổi-học).

**Để sau:**
- Chạy `git config core.hooksPath .githooks` + `git add --chmod=+x .githooks/pre-commit`.
- Kiểm nhánh "có file Java stage" của hook khi commit commit 05.
- Xoá thư mục rỗng `services/invoice/src/main/java/generated/` và `invoice/` ở gốc.
- Thử palantir với record/sealed/pattern `switch` khi có code (commit 12+).
- Format `.kts` ở commit 57.

### 2026-12-08 — Commit 06 (hook commit-msg)

**Đã làm:** `.githooks/commit-msg` (wrapper `sh`), `.githooks/check-commit-msg.py` (Python stdlib, port luật commitlint của NestJS `2de44d6`), `.githooks/test_check_commit_msg.py` (25 test `unittest`, OK). Wrapper chạy 0.297s. `./gradlew build` xanh.

**Quyết định quan trọng:**
- Python stdlib qua `.venv`, không dùng `sh`/`awk` (đếm byte), commitlint Node (không có Node), task Gradle (chậm).
- Thêm luật "dòng trống sau header"; không thêm luật nào khác của config-conventional (bạn chọn).
- Thiếu `.venv` chỉ cảnh báo, không chặn (bạn chọn).
- Bỏ qua message git tự sinh: `Merge`, `Revert "`, `fixup!`, `squash!`, `amend!`.
- Commit message theo diff: `chore/setup: add commit-msg hook to check message format` (tên tạm "setup commitlint" sai vì không có commitlint).

**Câu hỏi của bạn:** không có câu hỏi kiến thức.

**Để sau:**
- Chạy `git config core.hooksPath .githooks` (repo này **chưa** đặt: hook 05 và 06 chưa chạy).
- `git add --chmod=+x .githooks/commit-msg`, rồi thử `git commit --allow-empty -m "bad"` / message đúng, rồi `git reset HEAD~1`.
- Sửa tên tạm hàng 06 trong `.claude/skills/commit-start/references/commit-specs.md` (planner không được sửa `.claude/`).
- Cân nhắc kiểm lại commit message ở CI (hook bị bỏ qua bởi `--no-verify`).

### 2026-12-08 — Commit 07 (cấu hình có kiểu, profile, `.env`)

**Đã làm:** `services/invoice`: record `AppProperties(@NotBlank String name)` (`@Validated`, `@ConfigurationProperties("einvoice.app")`), `@ConfigurationPropertiesScan`; `application.yaml` import `optional:file:.env[.properties]`, `spring.profiles.default: dev`, `server.port: ${PORT:8080}`, `einvoice.app.name: ${APP_NAME:}`; `application-dev.yaml` (log debug); `.env.example`; dependency validation + configuration-processor; `AppPropertiesTest` (3 ca). `./gradlew build` xanh. Đã thấy: thiếu `.env` → "APPLICATION FAILED TO START ... einvoice.app.name ... must not be blank"; có `.env` → profile `dev`, port 8080; `PORT=8081` → 8081.

**Quyết định quan trọng:**
- Không có docker-compose ở 07; mỗi container vào commit của nó (19, 21, 27, 35, 50), giống NestJS (`78a59f8` không có compose).
- `.env` theo từng service (`services/invoice/.env`), không ở gốc; `bootRun` chạy trong thư mục module nên không sửa Gradle.
- Service nội bộ không có prefix `/api`; prefix thuộc BFF (commit 08). Không có `WebConfig`.
- Field `name` chỉ để học, sẽ thay khi có cấu hình thật.
- Dependency giữ dạng chuỗi trong `build.gradle.kts`; chuyển vào catalog ở commit 57.
- Commit message theo diff: `chore/setup: setup typed configuration with profiles and .env` (tên tạm có cả compose, diff không có).

**Câu hỏi của bạn:** không có câu hỏi kiến thức.

**Để sau:**
- Tạo `.env` bằng tay: `cp services/invoice/.env.example services/invoice/.env` (mỗi service, mỗi máy).
- Commit 08: thêm `bff`, đưa phần cấu hình chung vào lib, prefix `/api` ở BFF.
- Thay field học `name` bằng cấu hình thật (mail, Stripe, Cloudinary).
- Commit 57: dependency vào `libs.versions.toml` (coding.md yêu cầu, code hiện tại chưa theo).
- Nhớ: Boot 4 tách module, package đổi (ví dụ `org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration`).
- Nhớ: relaxed binding kiểu biến môi trường không áp cho key trong `.env` import, dùng placeholder; biến môi trường OS thắng `.env`.
- Sửa tên hàng 07 trong `commit-specs.md` theo message thật (planner không sửa `.claude/`).

### 2026-12-08 — Commit 08 (`bff` + cấu hình chung)

**Đã làm:** module `services/bff` (port 8080, `server.servlet.context-path: /api`, 4 test); `libs/common-web/src/main/resources/einvoice-common.yaml` (import `.env`, `spring.profiles.default: dev`) và `einvoice-common-dev.yaml` (log debug); `invoice` import file chung, port 8081, xoá `application-dev.yaml`. Không thêm dependency. `./gradlew spotlessApply build` xanh. Đã thấy: `bff` "Tomcat started on port 8080 ... context path '/api'", profile `dev`; `invoice` 8081 chạy cùng lúc.

**Quyết định quan trọng:**
- Chỉ thêm `bff`; service khác đến cùng tính năng (22, 26, 27, 45/46, 47, 51).
- Port 808x: bff 8080, invoice 8081, giữ chỗ 8082–8087 (product, user-access, authorizer, pdf-generator, media, mail).
- File YAML chung trong `common-web`, import `classpath:`; file chung chỉ chứa key service không tự đặt (file import thắng file gọi nó).
- `/api` = context path trong YAML của `bff`; không có biến `GLOBAL_PREFIX`.
- Spring Cloud Gateway WebMVC ở commit 10 (bạn chọn): Spring Cloud 2026.0.0, `StripContextPath` đầu tiên.
- Commit message theo diff: `chore/setup: add bff module and shared base config in common-web` (tên tạm "all service modules" rộng hơn diff).

**Câu hỏi của bạn:** không có câu hỏi kiến thức.

**Để sau:**
- Sửa `services/invoice/.env` thành `PORT=8081`, tạo `services/bff/.env` từ `.env.example`.
- Sửa tên hàng 07 và 08 trong `commit-specs.md` theo message thật (main session làm, planner không sửa `.claude/`).
- Commit 10: thêm BOM Spring Cloud + starter gateway, route sang `invoice`.
- Chưa test thứ tự chính xác giữa `.env`, `einvoice-common-dev.yaml` và `application-<profile>.yaml` của service.

### 2026-12-08 — Commit 09 (OpenAPI với springdoc)

**Đã làm:** springdoc-openapi 3.2.1 (`springdoc-openapi-starter-webmvc-ui`, qua version catalog) cho `bff` và `invoice`; bean `OpenApiConfig` mỗi service (title `eInvoice bff API` / `eInvoice invoice API`, version `v1`); `libs/common-web/src/main/resources/einvoice-common-prod.yaml` tắt api-docs + swagger-ui ở `prod`; test `OpenApiDocsTest` + `OpenApiDocsDisabledInProdTest` mỗi service. Không thêm endpoint. `./gradlew spotlessApply build` xanh. Đã thấy: `/api/v3/api-docs` (bff) và `/v3/api-docs` (invoice) trả 200, `"paths": {}`; `swagger-ui.html` 302 sang `swagger-ui/index.html`; profile `prod` → 404.

**Quyết định quan trọng:**
- Cả `bff` và `invoice` có springdoc (commit 10 gom spec của `invoice`); NestJS chỉ `bff`.
- Không thêm endpoint (`GET /ping` bị loại); endpoint thật ở 14 và 20.
- springdoc vào `libs.versions.toml` ngay (không có trong BOM Boot); dependency của BOM Boot vẫn ghi chuỗi tới commit 57.
- 3.2.1, không 3.2.0 (build trên Boot 4.1).
- Tắt ở `prod` bằng YAML chung trong `common-web`; title theo service trong bean `OpenAPI`, không đưa vào lib.
- Bản NestJS `ae9b3e5` có lỗi `if (isDev) return` (tắt Swagger khi dev); không chép.

**Câu hỏi của bạn:** không có câu hỏi kiến thức.

**Để sau:**
- Commit 10: Spring Cloud 2026.0.0 + gateway WebMVC, route tới `invoice` (`StripContextPath` đầu tiên), `server.request.header.forwarded.use-prefix=true` nếu Swagger sau proxy cần prefix.
- Security scheme (bearer) cho spec ở commit 27/31.

### 2026-12-09 — Commit 10 (route docs `invoice` qua gateway ở `bff`)

**Đã làm:** Spring Cloud 2026.0.0 (BOM import chỉ ở `services/bff/build.gradle.kts`) + `spring-cloud-starter-gateway-server-webmvc` (catalog, không version); route `invoice` (`Path=/invoice/**`, `RewritePath=/api/invoice/(?<segment>.*), /$\{segment}`, `uri: ${INVOICE_URL:http://localhost:8081}`); `trusted-proxies` localhost; `springdoc.swagger-ui.urls` (`bff`, `invoice`), `urls-primary-name: bff`; `invoice` bật `server.request.header.forwarded.strategy: framework` + `use-prefix: true`. Test: `InvoiceRouteTest` (stub `HttpServer` JDK), `SwaggerUrlsTest`, `ForwardedServerUrlTest`. `./gradlew spotlessApply build` xanh, reviewer PASS. Đã thấy: `/api/invoice/v3/api-docs` trả spec với `servers[0].url = http://localhost:8080/api/invoice`; swagger-config có `bff` + `invoice`; tắt `invoice` → gateway 500, `bff` vẫn 200; spec `bff` không có route gateway.

**Quyết định quan trọng:**
- Route cả `/invoice/**` (gateway thật, "Try it out" chạy được); API `invoice` mở không xác thực tới commit 27.
- BOM Spring Cloud chỉ ở build `bff` (không convention plugin, không `platform(...)`); starter vào catalog không version.
- Route bằng YAML, không `RouterFunction` Java; URL từ `INVOICE_URL` (cấu hình có kiểu ở commit 15).
- `trusted-proxies` bắt buộc để gateway gửi `X-Forwarded-*`; cấu hình đọc forwarded chỉ ở `invoice`, không ở file chung (`bff` là cửa công khai).
- 1 filter `RewritePath` thay `StripContextPath` + `StripPrefix=1` của plan (prefix bị ghép đôi).
- Không ghi cứng `servers(...)`; không log URL docs như NestJS.
- Đổi tên tạm "aggregate OpenAPI docs at bff" → "route invoice API docs through bff gateway"; NestJS `f57f2d4` không gom docs, chỉ sửa điều kiện `isDev`.
- Quy trình: thêm agent `reviewer`, vòng sửa tối đa 2 lần (xem "Quyết định chờ lưu").

**Câu hỏi của bạn:** chữ `libs` trong `implementation(libs.spring.cloud.gateway.server.webmvc)` ở đâu ra → [02](spring/02-gradle-multi-module.md#q-trong-implementationlibsspringcloudgatewayserverwebmvc-chữ-libs-ở-đâu-ra-vì-sao-cần-câu-hỏi-của-bạn-trong-buổi-học).

**Để sau:**
- Xác thực cho route `/invoice/**` ở commit 27 (Keycloak).
- URL service có kiểu (`@ConfigurationProperties`) ở commit 15; xem lại `INVOICE_URL`.
- Test `doesNotContain("/invoice")` hơi lỏng; `RewritePath` không khớp `/api/invoice` không có `/` cuối.
- `trusted-proxies` khi chạy trong Docker (commit sau có compose cho service).

### 2026-12-09 — Commit 11 (servlet filter: processId + log request)

**Đã làm:** `libs/common-web`: `ProcessIdLoggingFilter` (`OncePerRequestFilter`, UUID v4 trong MDC `processId`, log `HTTP >> start` DEBUG và `HTTP >> end ... -> status in N ms` INFO, lỗi thì ERROR + ném lại, `finally` xoá MDC), `CommonWebAutoConfiguration` (`FilterRegistrationBean`, order `HIGHEST_PRECEDENCE + 10`), file `AutoConfiguration.imports`, `logging.pattern.level: "%5p [%X{processId:-}]"` trong `einvoice-common.yaml`; dependency `spring-boot-autoconfigure`, `spring-web`, `slf4j-api`, `compileOnly` servlet API. Test: `ProcessIdLoggingFilterTest`, `CommonWebAutoConfigurationTest`, `RequestLoggingTest` (invoice). `./gradlew build` xanh, reviewer PASS sau 1 vòng sửa (lần đầu FAIL vì test chỉ kiểm message, không kiểm `[uuid]`). Chưa chạy `bootRun`: bạn tự xem bằng `curl http://localhost:8080/api/invoice/v3/api-docs`, mỗi service log `[uuid]` riêng.

**Quyết định quan trọng:**
- Auto-configuration trong lib (không `@Component`, `@Import`, copy filter, bean `Filter` trần).
- Order `HIGHEST_PRECEDENCE + 10`: trước Security (commit 31).
- UUID v4, không v7 (JDK 25 và Spring chỉ có v4).
- Không header `X-Process-Id` trong response (commit 12 đưa id vào body); không tin header client gửi; mỗi service id riêng tới commit 17.
- Start log DEBUG, end log INFO; không log body, không log query string.
- Loại `HandlerInterceptor`, `CommonsRequestLoggingFilter`, `logging.pattern.correlation`.

**Câu hỏi của bạn:** Spring có UUID v7 không? → [04](spring/04-web-layer.md#q-spring-có-uuid-v7-không-câu-hỏi-của-bạn-trong-buổi-học) (chưa kiểm mã nguồn Spring 7).

**Để sau:**
- Commit 12: `processId` vào body response; commit 13: exception handler + logging interceptor; commit 17: truyền id giữa service.
- Commit 31: kiểm filter vẫn chạy trước Spring Security chain.
- Commit 59 (tracing): xem lại `logging.pattern.correlation` so với `processId`.

### 2026-12-09 — Commit 12 (response chung `ResponseDto` + advice)

**Đã làm:** `libs/common-web`: `ResponseDto<T>(statusCode, message, processId, data)` (record), `ResponseDtoAdvice` (`ResponseBodyAdvice<Object>`, `@RestControllerAdvice(basePackages = "com.einvoice")`) bọc body JSON của controller; đăng ký bằng `@Bean` trong `CommonWebAutoConfiguration`; thêm `spring-webmvc` (BOM). Test: `ResponseDtoAdviceTest`, `CommonWebAutoConfigurationTest` (thêm bean), `ResponseEnvelopeTest` (invoice: `processId` body = `[uuid]` log), `InvoiceRouteTest` (bff: body `{}` không bị bọc). `./gradlew build` xanh, reviewer PASS vòng đầu. Chưa chạy `bootRun`: `invoice` chưa có controller nên chưa endpoint thật nào hiện phong bì (đến commit 14/20); xem qua test.

**Quyết định quan trọng:**
- Commit 12 = DTO của NestJS `8ea24ab` + phần tự bọc của `78e85b1` (kéo lên sớm); tên theo diff: JSON envelope + advice tự bọc.
- Không `duration` (log end đã có ms); `message` = tên `HttpStatus`, không enum `HttpMessage` (`UPDATED`/`DELETED` không phải HTTP status).
- `processId` từ MDC, `null` khi không có filter.
- `supports()` chỉ nhận converter Jackson; bỏ qua `ResponseDto`, `ProblemDetail`, `String`, `byte[]`.
- Gateway proxy `bff` không bọc (copy byte, không qua converter).
- Swagger hiện kiểu `T` thô, chưa hiện phong bì.
- Không chọn: module `libs/common-dto`, class có setter, request attribute cho `processId`, bọc `String`.

**Câu hỏi của bạn:** không có câu hỏi kiến thức (bạn duyệt các mặc định ở trên).

**Để sau:**
- Swagger schema hiện `T` thô thay vì phong bì: springdoc `OperationCustomizer` hoặc commit sau.
- Nhánh status lạ (`HttpStatus.resolve` trả `null` → message là số) chưa có test (reviewer: minor).
- `duration` không thêm; xem lại nếu cần ở commit log/tracing.
- Enum message kiểu `HttpMessage` (`UPDATED`, `DELETED`) khi controller thật cần, commit 20/22.
- Phong bì cho lời gọi nội bộ giữa service: commit 17.
- Commit 13: `@ExceptionHandler` trả `ProblemDetail` (advice đã chừa sẵn).

### 2026-12-09 — Commit 13 (exception handler toàn cục + interceptor log controller method)

**Đã làm:** `libs/common-web`: `GlobalExceptionHandler` (`@RestControllerAdvice` toàn cục, `extends ResponseEntityExceptionHandler`; lỗi = `ProblemDetail` + `processId`; exception lạ → 500 không `detail`; log ở `handleExceptionInternal`: 5xx ERROR + stack, 4xx WARN 1 dòng), `HandlerLoggingInterceptor` (DEBUG `HANDLER >> Bean#method in N ms`, chỉ `HandlerMethod`); 2 `@Bean` mới trong `CommonWebAutoConfiguration`; `ResponseDtoAdvice` chỉ sửa Javadoc. Không dependency mới, không YAML, không test. `./gradlew build` xanh (báo cáo coder), reviewer PASS vòng đầu. Chưa chạy `bootRun`: các lệnh `curl` trong [lesson 13](lessons/commit-13-exception-handler.md#quan-sát-how-to-see-it-running) là bạn tự chạy; đường 500 (invoice tắt) là dự đoán từ đọc mã nguồn.

**Quyết định quan trọng:**
- Body lỗi = `ProblemDetail` + `processId` cấp trên cùng, không `ResponseDto` như NestJS `all-exceptions.filter.ts`.
- Kế thừa `ResponseEntityExceptionHandler` (~20 exception Spring MVC có sẵn) + 1 handler `Exception` → 500 không lộ chi tiết.
- Advice toàn cục không `basePackages`: 404 URL lạ và route gateway có handler type `null`.
- Log ở 1 chỗ (`handleExceptionInternal`); không URI vì dòng `HTTP >> end` của filter đã có.
- Interceptor DEBUG, chỉ `HandlerMethod`, bổ sung tên controller method mà filter không biết.
- Không bật `spring.mvc.problemdetails.enabled`, không route ném lỗi tạm, giữ `instance`; bạn duyệt toàn bộ mặc định của planner.

**Câu hỏi của bạn:** không có câu hỏi kiến thức.

**Để sau:**
- `invoice` tắt → `bff` có thể ra 500 thay vì 502/503: map lỗi service phía sau ở commit 24.
- Exception nghiệp vụ (not found, conflict...) ở commit 20.
- Truyền `processId` từ `bff` sang `invoice` ở commit 17 (hiện 2 id khác nhau).
- 4xx log WARN có thể ồn do bot dò URL, `/favicon.ico`; dòng WARN log `ex.getMessage()` (lỗi parse JSON có thể lặp nội dung request, reviewer ghi nhận).
- 500 khi gateway proxy thất bại chưa xác minh (jar gateway không có source): xem khi chạy thật.
- Test cho handler và interceptor hoãn tới commit 53–54.

### 2026-12-09 — Commit 14 (`bff` gọi `invoice` bằng `@HttpExchange`)

**Đã làm:** lib mới `libs/invoice-api` (`InvoiceClient` `@HttpExchange("/invoices")`, record `InvoiceDto`); `invoice`: `InvoiceController` `GET /invoices/{id}`; `bff`: `InvoiceClientConfig` (dựng proxy tay: `RestClient.Builder` → `RestClientAdapter` → `HttpServiceProxyFactory`), `InvoiceClientProperties` (`einvoice.clients.invoice.base-url`), `@ConfigurationPropertiesScan`, `InvoiceController` `GET /api/invoices/{id}` trả `.data()`; dependency `spring-boot-starter-restclient` + `spring-boot-starter-validation` ở `bff`. Không test. `./gradlew spotlessApply build` xanh (16s, báo cáo coder), reviewer PASS vòng 2 (vòng 1 FAIL: thiếu `@PathVariable("id")` tường minh vì lib không có `-parameters`). Chưa chạy `curl`: lệnh trong [lesson 14](lessons/commit-14-http-exchange-client.md#quan-sát-how-to-see-it-running) bạn tự chạy.

**Quyết định quan trọng:**
- HTTP + `@HttpExchange` thay TCP của NestJS `ef3130c`; không OpenFeign, `RestClient` trực tiếp, gRPC.
- Hợp đồng trong lib `libs/invoice-api` (bạn duyệt, kể cả tên lib); không copy record.
- Proxy dựng tay; commit 15 đổi sang `@ImportHttpServices`. `InvoiceClientProperties` là tạm.
- Mỗi hop 1 phong bì: client trả `ResponseDto<InvoiceDto>`, `bff` bóc `.data()` và bọc lại bằng `processId` của `bff`.
- Path `GET /api/invoices/{id}` (bạn duyệt); 2 đường tới `invoice`: gateway `/api/invoice/**` (byte, phong bì `invoice`) và HttpExchange (phong bì `bff`); 2 `processId` khác nhau tới commit 17.
- Không làm: map lỗi (24), timeout (15), log lời gọi (16), truyền `processId` (17). `invoice` tắt → `bff` 500 `ProblemDetail`, log `ResourceAccessException`.

**Câu hỏi của bạn:** không có câu hỏi kiến thức; bạn duyệt toàn bộ đề xuất của planner.

**Để sau:**
- Commit 15: bỏ `InvoiceClientProperties` + `InvoiceClientConfig`, dùng `@ImportHttpServices` + `spring.http.serviceclient.invoice.base-url`; thêm timeout.
- Commit 16–17: log lời gọi nội bộ, chuẩn phong bì, truyền `processId`.
- Commit 20: thay controller demo bằng CRUD thật; commit 24: map lỗi downstream.
- Mọi interface `@HttpExchange` trong `libs/` phải ghi tên `@PathVariable("...")`/`@RequestParam("...")` tường minh.

### 2026-12-09 — Commit 15 (cấu hình HTTP client dùng chung)

**Đã làm:** lib mới `libs/common-http` (`api(spring-boot-starter-restclient)` + `einvoice-http.yaml`: `spring.http.clients.connect-timeout: 2s`, `read-timeout: 5s`); `bff`: `InvoiceClientConfig` còn `@ImportHttpServices(group = "invoice", types = InvoiceClient.class)`, base URL ở `spring.http.serviceclient.invoice.base-url`, xóa `InvoiceClientProperties` + `@ConfigurationPropertiesScan`, bỏ `starter-validation` và `starter-restclient` khỏi `build.gradle.kts` (restclient đến qua `common-http`), `spring.config.import` thành danh sách. `./gradlew spotlessApply build` xanh (9s, báo cáo coder), reviewer PASS không finding. Chưa chạy `bootRun`: các lệnh `curl` trong [lesson 15](lessons/commit-15-shared-http-client-config.md#quan-sát-how-to-see-it-running) bạn tự chạy.

**Quyết định quan trọng:**
- `@ImportHttpServices` đặt ở `bff`, không trong `libs/invoice-api` (`invoice` sẽ tự gọi mình); `types` tường minh.
- Base URL qua property theo group, dùng lại `INVOICE_URL`; đổi lại mất fail-fast `@NotNull`.
- Timeout toàn cục (`spring.http.clients.*`) vì gateway ghi đè timeout theo group (từ đọc mã nguồn, chưa chạy thử); route `/api/invoice/**` cũng chịu timeout này.
- 2s/5s (bạn duyệt); tạo `libs/common-http` ngay (bạn duyệt); gỡ validation và `@ConfigurationPropertiesScan` (bạn duyệt).
- NestJS `9b8e9ce` (`TcpProvider`, không timeout): group `invoice` thay `TCP_SERVICES.INVOICE_SERVICE`, Boot bind property thay factory.

**Câu hỏi của bạn:** không có câu hỏi kiến thức.

**Để sau:**
- Chạy thử: connect timeout (`INVOICE_URL=http://10.255.255.1:8081`, ~2s) và read timeout (`SPRING_HTTP_CLIENTS_READ_TIMEOUT=1ms`); thử xác nhận pitfall timeout theo group bị gateway ghi đè.
- Commit 16: interceptor log lời gọi nội bộ trong `libs/common-http`; commit 17: header `processId` + chuẩn phong bì.
- Commit 24: map lỗi timeout/connect thành mã phù hợp (hiện 500).
- Khi thêm service thứ hai gọi HTTP: xem lại timeout toàn cục có đủ không.

### 2026-12-09 — Commit 16 (log lời gọi HTTP nội bộ)

**Đã làm:** `libs/common-http`: `HttpClientLoggingInterceptor` (`ClientHttpRequestInterceptor`; DEBUG `HTTP CLIENT >> METHOD URI -> status in N ms`; `IOException` thì WARN rồi ném lại; không log body/header), `CommonHttpAutoConfiguration` (`@Bean RestClientHttpServiceGroupConfigurer`, `forEachClient` → `requestInterceptor`), `AutoConfiguration.imports`. Không dependency mới, không sửa `bff`/`invoice`, không test. `./gradlew spotlessApply build` xanh (5s, báo cáo coder), reviewer PASS không finding. Chưa chạy `bootRun`: các lệnh `curl` trong [lesson 16](lessons/commit-16-log-internal-http-calls.md#quan-sát-how-to-see-it-running) bạn tự chạy.

**Quyết định quan trọng:**
- Log phía client (NestJS `a329eb4` log phía server bằng `TcpLoggingInterceptor`; server đã có `HandlerLoggingInterceptor` ở commit 13).
- Đăng ký bằng group configurer, không `RestClientCustomizer`: customizer chạm cả `RestClient.Builder` của gateway, log traffic proxy và buffer body (từ đọc mã nguồn, chưa chạy thử).
- Interceptor ở danh sách riêng nên không mất khi gateway thay request factory; không cần `@Order`.
- Bạn duyệt: thành công DEBUG, 5xx vẫn DEBUG (status trong dòng), log URI đầy đủ có query. Không log body/header.

**Câu hỏi của bạn:** không có câu hỏi kiến thức; bạn duyệt toàn bộ đề xuất của planner.

**Để sau:**
- Chạy thử 3 kịch bản ở lesson 16 (có log, gateway không log, `invoice` tắt → WARN) để xác nhận pitfall customizer.
- Commit 17: truyền `processId` qua header (dòng log hiện mang id của `bff`, `invoice` ghi id khác) + chuẩn phong bì nội bộ.
- Commit 24: map lỗi downstream; dòng WARN hiện chỉ cho `IOException`.
- Query string trong URI log: xem lại nếu sau này có dữ liệu nhạy cảm trong query.

## Ôn lại nhanh trước buổi sau

- `RestClientCustomizer` khác `RestClientHttpServiceGroupConfigurer` ở đâu? Vì sao customizer sẽ làm gateway log và buffer body?
- Vì sao interceptor không mất khi gateway thay `ClientHttpRequestFactory`, trong khi timeout theo group thì mất?
- Vì sao log client ở DEBUG, không log body/header, và `IOException` được ném lại sau khi log?

- `@ImportHttpServices` kích hoạt những gì (registry, auto-configuration)? Vì sao đặt ở `bff` chứ không ở `libs/invoice-api`?
- Vì sao timeout đặt ở `spring.http.clients.*` mà không theo group `invoice`? Gateway liên quan thế nào?
- Mất `@NotNull` fail-fast khi chuyển sang `spring.http.serviceclient.invoice.base-url`: chấp nhận vì sao?

- `RestClient`, `RestClientAdapter`, `HttpServiceProxyFactory` mỗi cái làm gì? Proxy của `InvoiceClient` được sinh lúc nào?
- Vì sao `@PathVariable("id")` phải ghi tên trong `libs/` mà ở `services/` thì không?
- Vì sao `bff` bóc `.data()` rồi để advice bọc lại thay vì trả nguyên phong bì của `invoice`?
- `/api/invoice/invoices/42` (gateway) và `/api/invoices/42` (HttpExchange) khác nhau ở đâu (phong bì, `processId`, cơ chế)?

- `@ExceptionHandler` chọn method theo exception gần nhất nghĩa là gì? Vì sao kế thừa `ResponseEntityExceptionHandler` thay vì tự viết từng handler?
- Vì sao advice lỗi không có `basePackages`, trong khi `ResponseDtoAdvice` có? (handler type `null`)
- Vì sao body 500 không có `detail`? Message và stack đi đâu? Vì sao log lỗi chỉ ở `handleExceptionInternal`?
- `HandlerInterceptor` biết gì mà servlet filter không biết? Khi nào interceptor không chạy hoặc không log?

- `ResponseBodyAdvice` chạy lúc nào so với `HttpMessageConverter`? Vì sao `supports()` phải kiểm converter Jackson?
- Vì sao `String` và `byte[]` (springdoc) không được bọc? Bọc thì lỗi gì?
- Vì sao advice phải bỏ qua `ProblemDetail` và `ResponseDto`?
- Vì sao advice là `@Bean` trong auto-configuration chứ không `@Component`? `basePackages = "com.einvoice"` loại những controller nào?

- `@Component` trong `libs/common-web` có chạy ở service không? Vì sao cần `AutoConfiguration.imports`?
- Vì sao phải `MDC.remove` trong `finally`? Thiếu thì lỗi gì?
- Vì sao order `HIGHEST_PRECEDENCE + 10` mà không phải `LOWEST_PRECEDENCE`? Chuyện gì xảy ra khi commit 31 thêm Security?
- Vì sao `bff` và `invoice` ghi 2 `processId` khác nhau cho cùng 1 lời gọi, và vì sao không tin `X-Process-Id` client gửi?

- Gateway cần property nào để gửi `X-Forwarded-*`? Thiếu thì spec `invoice` ghi URL gì?
- Vì sao `StripContextPath` + `StripPrefix=1` làm hỏng `X-Forwarded-Prefix`, còn `RewritePath` thì không?
- Vì sao chỉ `invoice` bật `server.request.header.forwarded.*` mà `bff` thì không?

- springdoc lấy spec từ đâu? Vì sao không cần code setup như `SwaggerModule.setup`?
- Vì sao test springdoc dùng `@SpringBootTest` + `@AutoConfigureMockMvc` mà không dùng `@WebMvcTest`? Vì sao test `bff` gọi `/v3/api-docs` không có `/api`?
- `einvoice-common-prod.yaml` được nạp nhờ cơ chế nào, dù không service nào import nó trực tiếp?

- Vì sao file chung trong `libs/common-web` tên `einvoice-common.yaml` mà không phải `application.yaml`?
- Key có ở cả `einvoice-common.yaml` và `application.yaml` của service: giá trị nào thắng? Vậy file chung được chứa key gì?
- `server.servlet.context-path: /api` khác `addPathPrefix` ở đâu? Vì sao service nội bộ không có `/api`?

- Vì sao `einvoice.app.name: ${APP_NAME:}` có dấu `:`? Bỏ đi thì lỗi khác thế nào?
- Thiếu `@Validated` hoặc `spring-boot-starter-validation` thì sao?
- `.env` của `invoice` phải nằm ở đâu, vì sao? Biến OS `PORT` và `.env` cái nào thắng?
- `application-dev.yaml` được nạp khi nào? Bật `prod` bằng cách nào?

- `commit-msg` nhận gì ở `$1`? Hook trả mã khác 0 thì sao?
- Vì sao script phải tự bỏ dòng `#` và phần sau dòng scissors?
- Vì sao đếm độ dài bằng ký tự chứ không bằng byte? `re.ASCII` để làm gì?
- Vì sao phải bỏ qua `Merge ` và `Revert "`?

- `spotlessCheck` và `spotlessApply` khác nhau thế nào? Vì sao `./gradlew build` fail khi format sai (`check` → `spotlessCheck`)?
- `core.hooksPath` làm gì? Vì sao không để hook trong `.git/hooks`?
- Vì sao hook dừng khi file Java vừa có phần staged vừa có phần unstaged?
- Vì sao loại `build/` và `generated/` khỏi `target` của Spotless?
- Vì sao lỗi format chặn commit, còn graphify/memorygraph chỉ cảnh báo? `timeout` trả mã gì khi hết giờ?

- Vì sao `build-logic/build.gradle.kts` phải khai jar plugin Spring, trong khi convention plugin chỉ ghi `id("org.springframework.boot")`?
- `spring-library` khác `spring-service` ở đâu? Vì sao lib không áp plugin Boot?
- `./gradlew :services:invoice:bootRun` có build `common-web` không? Task nào?
- `include("services:invoice")` tạo những project nào? (`./gradlew projects`)
- Vì sao `developmentOnly` cần `platform(...)` riêng nếu không dùng plugin dependency-management?
- Log `restartedMain` nghĩa là gì?

- 3 pha của Gradle (initialization, configuration, execution).
- `implementation` khác `api` ở đâu.
- 4 cách giao tiếp và khi nào dùng cái nào.
- devtools restart hoạt động thế nào (2 classloader).
