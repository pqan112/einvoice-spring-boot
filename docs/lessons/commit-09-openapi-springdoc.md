# Commit 09 — OpenAPI với springdoc

- **Commit:** (chờ commit)
- **Kiến thức:** [Thuật ngữ](../spring/04-web-layer.md#thuật-ngữ-đọc-trước) · [So sánh NestJS](../spring/04-web-layer.md#so-sánh-với-bản-nestjs) · [Implementation (commit 09)](../spring/04-web-layer.md#implementation-commit-09) · [Common mistakes](../spring/04-web-layer.md#common-mistakes)

## Mục tiêu

- `bff` và `invoice` mỗi service có spec OpenAPI (`/v3/api-docs`) và trang Swagger UI (`/swagger-ui.html`), title/version đặt trong code.
- Tắt cả 2 ở profile `prod`.
- Chuẩn bị cho commit 10 (gom spec của `invoice` vào `bff`).
- Bản NestJS tương ứng: `ae9b3e5 chore/setup: setup swagger` (`apps/bff/src/bootstrap/setup-swagger.ts`).

## Đã làm

- `gradle/libs.versions.toml`: `springdoc = "3.2.1"`, library `springdoc-openapi-webmvc-ui` (`org.springdoc:springdoc-openapi-starter-webmvc-ui`).
- `services/bff/build.gradle.kts`, `services/invoice/build.gradle.kts`: `implementation(libs.springdoc.openapi.webmvc.ui)`.
- `OpenApiConfig` (mới) ở `com.einvoice.bff.config` và `com.einvoice.invoice.config`: `@Configuration(proxyBeanMethods = false)`, `@Bean OpenAPI` với title `eInvoice bff API` / `eInvoice invoice API`, version `v1`.
- `libs/common-web/src/main/resources/einvoice-common-prod.yaml` (mới): `springdoc.api-docs.enabled: false`, `springdoc.swagger-ui.enabled: false`.
- Test (mới) mỗi service: `OpenApiDocsTest`, `OpenApiDocsDisabledInProdTest`.
- Không thêm endpoint.

## Quyết định

- **Cả `bff` và `invoice`** (NestJS chỉ `bff`): commit 10 cần spec của `invoice` để gom.
- **Không thêm endpoint:** spec rỗng (`"paths": {}`) đủ để thấy springdoc chạy. Không thêm `GET /ping`. Endpoint thật ở commit 14 và 20.
- **springdoc vào version catalog ngay** (ngoại lệ của "dạng chuỗi tới commit 57"): không có trong BOM Boot, ghi chuỗi thì version lặp ở 2 file. Dependency do BOM Boot quản lý vẫn ghi chuỗi.
- **3.2.1**, không phải 3.2.0 (build trên Boot 4.1).
- **Tắt ở `prod` bằng `einvoice-common-prod.yaml`** trong lib dùng chung. Không chọn: bật mọi môi trường, hay `if` trong code như NestJS.
- **Title theo service trong bean `OpenApiConfig`.** Không chọn: bean chung trong `common-web` (lib phải phụ thuộc springdoc + đăng ký auto-configuration), property `springdoc.open-api.info.*` (không có trong docs), `@OpenAPIDefinition`.

## Pitfall

- Bản NestJS có lỗi: `if (appConfig.isDev) return` tắt Swagger **khi dev**.
- Swagger của `bff` nằm dưới `/api` (`/api/swagger-ui.html`); `invoice` nằm ở gốc.
- MockMvc không áp context path: test của `bff` gọi `/v3/api-docs`, không phải `/api/v3/api-docs`.
- `@WebMvcTest` không nạp springdoc, nên không dùng cho test này.
- Cho commit 10: Boot 4.2 bỏ qua `X-Forwarded-Prefix` trừ khi `server.request.header.forwarded.use-prefix=true`.

## Test

- `OpenApiDocsTest` (`@SpringBootTest` + `@AutoConfigureMockMvc`, `MockMvcTester`): `GET /v3/api-docs` trả 200, `$.info.title` đúng tên service, `$.info.version` = `v1` (2 lần `mvc.get()`, mỗi lần 1 giá trị).
- `OpenApiDocsDisabledInProdTest` (`@ActiveProfiles("prod")`): `GET /v3/api-docs` trả 404. Chứng minh `einvoice-common-prod.yaml` được nạp tự động như biến thể profile của file import.
- Test `invoice` truyền `einvoice.app.name=invoice`.
- `./gradlew spotlessApply build` xanh (1m36s); springdoc resolve ra 3.2.1.

## Quan sát

```bash
./gradlew :services:bff:bootRun
curl http://localhost:8080/api/v3/api-docs
# {"openapi":"3.1.0","info":{"title":"eInvoice bff API","version":"v1"},
#  "servers":[{"url":"http://localhost:8080/api",...}],"paths":{},"components":{}}
curl -i http://localhost:8080/api/swagger-ui.html   # 302 -> /api/swagger-ui/index.html ("No operations defined in spec")

./gradlew :services:invoice:bootRun                 # terminal khác
curl http://localhost:8081/v3/api-docs              # title "eInvoice invoice API"
curl -i http://localhost:8081/swagger-ui.html       # 302 -> /swagger-ui/index.html

SPRING_PROFILES_ACTIVE=prod ./gradlew :services:bff:bootRun   # cả 4 URL trả 404
```

## Câu hỏi trong buổi

- Không có câu hỏi kiến thức trong buổi này.
