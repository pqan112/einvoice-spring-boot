# PLAN — tiến độ học

Mở file này đầu mỗi buổi để biết: đã làm gì, đang ở đâu, làm gì tiếp. Cập nhật trong skill `commit-finish`.

## Trạng thái hiện tại

- **Commit đang làm:** không (01 + 02 đã commit chung trong 3526416; thêm Q&A + đáp án bài tập Gradle, chờ commit)
- **Commit tiếp theo:** 03 — init Gradle multi-module. JDK 25 đã cài. Project mẫu Initializr (Boot 4.2.0, Gradle 9.9.3, YAML) đang ở `invoice/`, commit 03 sẽ chuyển vào đúng chỗ.

## Quyết định chờ lưu

(Quyết định chưa lưu được vào memorygraph vì timeout. Trống = không có.)

- 2026-12-08 — **HTTP client nội bộ** (tags: `einvoice-spring`, `decision`): mọi lời gọi HTTP giữa service dùng `@HttpExchange` (interface + DTO record trong `libs/`). `RestClient` chỉ để cấu hình chung (base URL, timeout, header, interceptor) trong `libs/common-http`. Gọi `RestClient` trực tiếp chỉ khi có ngoại lệ thật (stream file lớn, URL ghép lúc chạy), kèm comment lý do. Dịch vụ ngoài (Stripe, Cloudinary) dùng SDK chính thức. Không dùng OpenFeign. Lý do: path và kiểu dữ liệu viết 1 lần, compiler kiểm tra, code đồng nhất. Chưa lưu vì MCP memorygraph không kết nối trong phiên này. Rule đã ghi ở `.claude/rules/coding.md`.

## Roadmap

| #   | Commit (tên tạm; message thật lấy theo diff) | Trạng thái | Doc | Hash |
| --- | --- | --- | --- | --- |
| 01 | `chore/setup: setup venv, graphify, CLAUDE.md, rules, skills, agents` | ✅ | [C01](lessons/commit-01-setup-tooling.md) | 3526416 |
| 02 | `docs/gradle: add Gradle basics lesson` | ✅ | [C02](lessons/commit-02-gradle-basics.md) · [02](spring/02-gradle-multi-module.md) | 3526416 |
| 03 | `chore/init: init Gradle multi-module with Spring Boot` | ⬜ |  | |
| 04 | `chore/setup: generate common libraries and build-logic convention plugins` | ⬜ |  | |
| 05 | `chore/setup: setup git hooks and Spotless format` | ⬜ |  | |
| 06 | `chore/setup: setup commitlint for commit-msg` | ⬜ |  | |
| 07 | `chore/setup: setup global configuration` | ⬜ |  | |
| 08 | `chore/setup: create base configuration across services` | ⬜ |  | |
| 09 | `chore/setup: setup OpenAPI with springdoc` | ⬜ |  | |
| 10 | `chore/setup: aggregate OpenAPI docs at bff` | ⬜ |  | |
| 11 | `chore/setup: setup servlet filter` | ⬜ |  | |
| 12 | `chore/setup: setup common response dto` | ⬜ |  | |
| 13 | `chore/setup: setup exception handler and logging interceptor` | ⬜ |  | |
| 14 | `feat/http-client: call invoice service from bff with HttpExchange` | ⬜ |  | |
| 15 | `feat/config: shared HTTP service client config` | ⬜ |  | |
| 16 | `chore/setup: log internal HTTP calls` | ⬜ |  | |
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

## Ôn lại nhanh trước buổi sau

- 3 pha của Gradle (initialization, configuration, execution).
- `implementation` khác `api` ở đâu.
- 4 cách giao tiếp và khi nào dùng cái nào.
- devtools restart hoạt động thế nào (2 classloader).
