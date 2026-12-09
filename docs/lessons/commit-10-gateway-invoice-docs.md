# Commit 10 — Route docs API của invoice qua gateway ở bff

- **Commit:** (chờ commit)
- **Kiến thức:** [Thuật ngữ](../spring/04-web-layer.md#thuật-ngữ-đọc-trước) · [So sánh NestJS](../spring/04-web-layer.md#so-sánh-với-bản-nestjs) · [Implementation (commit 10)](../spring/04-web-layer.md#implementation-commit-10) · [Common mistakes](../spring/04-web-layer.md#common-mistakes) · [Q: chữ `libs`](../spring/02-gradle-multi-module.md#q-trong-implementationlibsspringcloudgatewayserverwebmvc-chữ-libs-ở-đâu-ra-vì-sao-cần-câu-hỏi-của-bạn-trong-buổi-học)

## Mục tiêu

- `bff` thành gateway thật (Spring Cloud Gateway Server WebMVC) với 1 route: `/api/invoice/**` → `invoice` (bỏ `/api/invoice`).
- Swagger UI của `bff` (`/api/swagger-ui.html`) có dropdown 2 spec: `bff` và `invoice`; spec `invoice` tải qua gateway.
- Spec `invoice` có `servers[0].url = http://localhost:8080/api/invoice`, nên "Try it out" gọi qua `bff`.
- Tên tạm "aggregate OpenAPI docs at bff" đổi thành "route invoice API docs through bff gateway" theo diff.
- Bản NestJS `f57f2d4 chore/setup: setup swagger docs` **không** gom docs: chỉ sửa điều kiện `isDev` bị ngược và thêm log URL docs. Commit này là thiết kế riêng của repo.

## Đã làm

- `gradle/libs.versions.toml`: `[versions] spring-cloud = "2026.0.0"`; library `spring-cloud-gateway-server-webmvc` (`org.springframework.cloud:spring-cloud-starter-gateway-server-webmvc`, không version).
- `services/bff/build.gradle.kts`: import BOM `spring-cloud-dependencies` bằng khối `dependencyManagement`, thêm `implementation(libs.spring.cloud.gateway.server.webmvc)`.
- `services/bff/src/main/resources/application.yaml`: route `invoice` (`uri: ${INVOICE_URL:http://localhost:8081}`, `Path=/invoice/**`, filter `RewritePath`), `trusted-proxies`, `springdoc.swagger-ui.urls` + `urls-primary-name: bff`.
- `services/bff/.env.example`: `INVOICE_URL=http://localhost:8081`.
- `services/invoice/src/main/resources/application.yaml`: `server.request.header.forwarded.strategy: framework`, `use-prefix: true`.
- Test mới: `services/bff/src/test/java/com/einvoice/bff/gateway/InvoiceRouteTest.java`, `services/bff/src/test/java/com/einvoice/bff/gateway/SwaggerUrlsTest.java`, `services/invoice/src/test/java/com/einvoice/invoice/config/ForwardedServerUrlTest.java`.
- Không thêm code Java ở `main`, không thêm endpoint.

## Quyết định

- **Route cả `/invoice/**`**, không chỉ đường docs: `bff` là gateway thật và "Try it out" chạy được. Đánh đổi: API `invoice` mở qua `bff` không cần đăng nhập tới commit 27 (Keycloak). Lúc này `invoice` chưa có endpoint.
- **BOM Spring Cloud chỉ trong `services/bff/build.gradle.kts`.** Không đặt trong convention `spring-service` (`invoice` không cần). Không dùng `platform(...)` (repo đã chọn plugin dependency-management).
- **Starter vào catalog, không version:** dependency ngoài BOM Boot vào catalog; version do BOM Spring Cloud quyết định.
- **Route viết bằng YAML**, không viết bean `RouterFunction` Java (1 route, YAML ngắn hơn).
- **URL `invoice` lấy từ placeholder `INVOICE_URL`.** Cấu hình có kiểu cho URL service để commit 15 (`common-http`).
- **Bật `trusted-proxies`** (chỉ localhost): thiếu nó gateway không gửi header `X-Forwarded-*` nào.
- **Cấu hình forwarded chỉ ở `invoice`**, không ở file chung `einvoice-common.yaml`: `bff` là cửa công khai, không được tin header `X-Forwarded-*` client tự gửi.
- **Không ghi cứng `servers(...)` trong bean `OpenAPI`:** ghi cứng thì springdoc không tính URL theo header nữa.
- **Không log URL docs lúc khởi động** như NestJS: Boot đã log port + context path.

## Pitfall

- `StripContextPath` + `StripPrefix=1` (theo plan) làm `X-Forwarded-Prefix` thành `/api/invoice,/invoice`, URL server thành `.../api/invoice/invoice`. Đặt `prefix-append=false` thì mất `/api`. Sửa: 1 filter `RewritePath=/api/invoice/(?<segment>.*), /$\{segment}`.
- Không có `trusted-proxies` → không có header forwarded → spec `invoice` ghi `http://localhost:8081`, "Try it out" từ trang 8080 bị CORS chặn.
- Docs gateway (trang HttpHeadersFilters) ghi sai tên `x-forwarded.*`; tên đúng `spring.cloud.gateway.server.webmvc.x-forwarded-request-headers-filter.*`.
- `server.forward-headers-strategy` đã deprecated; dùng `server.request.header.forwarded.strategy` (giá trị `framework` / `web-server` / `none`).
- `RewritePath` cần có phần sau `/api/invoice/`: gọi đúng `/api/invoice` (không dấu `/` cuối) thì regex không khớp (reviewer ghi nhận, chấp nhận).

## Test

- `InvoiceRouteTest`: stub `com.sun.net.httpserver.HttpServer` (có sẵn trong JDK) ở port ngẫu nhiên, `@DynamicPropertySource` đặt `INVOICE_URL` trỏ vào stub. Gọi `/api/invoice/v3/api-docs` với `.contextPath("/api")`. Kiểm: 200, stub nhận path `/v3/api-docs`, header `X-Forwarded-Prefix` đúng `/api/invoice`.
- `SwaggerUrlsTest`: `/v3/api-docs/swagger-config` có `urls[0].name = bff`, `urls[1]` = `invoice` / `/api/invoice/v3/api-docs`, `urls.primaryName = bff`. Thêm test spec `bff` không chứa route gateway (`doesNotContain("/invoice")`, hơi lỏng).
- `ForwardedServerUrlTest` (`invoice`): gửi `X-Forwarded-Host/Proto/Prefix`, kiểm `$.servers[0].url = http://localhost:8080/api/invoice`.
- `./gradlew spotlessApply build` xanh. Reviewer: PASS.

## Quan sát

```bash
./gradlew :services:invoice:bootRun     # terminal 1
./gradlew :services:bff:bootRun         # terminal 2
curl http://localhost:8080/api/invoice/v3/api-docs
# ... "servers":[{"url":"http://localhost:8080/api/invoice", ...}] ...
curl http://localhost:8080/api/v3/api-docs/swagger-config
# "urls":[{"url":"/api/v3/api-docs","name":"bff"},{"url":"/api/invoice/v3/api-docs","name":"invoice"}],"urls.primaryName":"bff"
# trình duyệt: http://localhost:8080/api/swagger-ui.html -> dropdown bff / invoice
# tắt invoice: /api/invoice/v3/api-docs -> 500 từ gateway; /api/v3/api-docs của bff vẫn 200
```

## Câu hỏi trong buổi

- Chữ `libs` trong `implementation(libs.spring.cloud.gateway.server.webmvc)` ở đâu ra: [trả lời](../spring/02-gradle-multi-module.md#q-trong-implementationlibsspringcloudgatewayserverwebmvc-chữ-libs-ở-đâu-ra-vì-sao-cần-câu-hỏi-của-bạn-trong-buổi-học)
