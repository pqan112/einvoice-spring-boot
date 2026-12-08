# Web layer (tầng web)

> Commit 09 tạo doc này: tài liệu OpenAPI với springdoc, Swagger UI, test web bằng `MockMvcTester`. Các commit 10–13 (gom docs ở BFF, filter, response chung, xử lý lỗi) sẽ mở rộng doc này.

## Thuật ngữ (đọc trước)

- **(commit 09) OpenAPI:** chuẩn mô tả 1 HTTP API bằng 1 file JSON/YAML: có endpoint nào, nhận gì, trả gì. Giống "thực đơn" của nhà hàng: khách đọc thực đơn, không cần vào bếp.
- **(commit 09) Spec (OpenAPI document):** chính file JSON đó. Ở đây là `GET /v3/api-docs`.
- **(commit 09) Swagger UI:** trang web đọc spec và vẽ thành giao diện bấm thử được. Trang chỉ hiển thị, nội dung lấy từ spec.
- **(commit 09) springdoc-openapi:** thư viện quét các controller Spring MVC lúc chạy, tự sinh spec, kèm sẵn Swagger UI. Bản NestJS tương ứng: `@nestjs/swagger`.
- **(commit 09) Starter:** 1 dependency gom sẵn thư viện + auto-configuration. Thêm vào classpath là tính năng tự bật, không cần gọi hàm setup như `SwaggerModule.setup` của NestJS.
- **(commit 09) `@Configuration`:** class chứa các method tạo bean. `proxyBeanMethods = false`: Spring không bọc class bằng proxy, khởi động nhanh hơn; dùng được khi các method `@Bean` không gọi lẫn nhau.
- **(commit 09) `@Bean` method (factory method):** method trả về 1 object, Spring gọi 1 lần và giữ object đó làm bean. Giống `useFactory` trong provider của NestJS.
- **(commit 09) `OpenAPI`, `Info`:** class model của thư viện swagger-core (`io.swagger.v3.oas.models`). Bean `OpenAPI` mình khai báo được springdoc dùng làm phần đầu của spec (title, version).
- **(commit 09) MockMvc:** chạy request giả vào `DispatcherServlet` ngay trong test, không mở port thật. Nhanh, nhưng **không** áp `server.servlet.context-path`.
- **(commit 09) `MockMvcTester`:** lớp bọc MockMvc viết theo kiểu AssertJ (`assertThat().hasStatusOk().bodyJson()...`). Có từ Spring Framework 6.2, Boot tự tạo khi có AssertJ.
- **(commit 09) `@AutoConfigureMockMvc`:** bảo `@SpringBootTest` tạo sẵn bean MockMvc/`MockMvcTester`. Boot 4: package `org.springframework.boot.webmvc.test.autoconfigure`.
- **(commit 09) Test slice (`@WebMvcTest`):** test chỉ nạp 1 "lát" của app (controller, advice, filter), bỏ phần còn lại. Nhanh hơn `@SpringBootTest` nhưng chỉ nạp auto-configuration được khai báo cho lát đó.
- **(commit 09) Version catalog alias:** `libs.springdoc.openapi.webmvc.ui` trong `build.gradle.kts` là tên Gradle sinh ra từ key `springdoc-openapi-webmvc-ui` trong `gradle/libs.versions.toml` (dấu `-` thành `.`).
- Bean, auto-configuration, BOM, classpath: xem [01](01-architecture-and-communication.md), [02](02-gradle-multi-module.md#thuật-ngữ-đọc-trước). Profile, file import, context path: xem [03](03-configuration.md#thuật-ngữ-đọc-trước).

## What I learned

(commit 09) Thêm starter springdoc là mỗi service có spec `/v3/api-docs` và trang `/swagger-ui.html`, không cần code setup. Code chỉ cần khi muốn đổi phần đầu spec (title, version): khai báo 1 bean `OpenAPI`. Tắt theo môi trường bằng property, đặt trong file YAML theo profile.

## So sánh với bản NestJS

(commit 09)

| NestJS (`D:\workspace\einvoice`, commit `ae9b3e5`) | Repo này (commit 09) |
| --- | --- |
| `package.json`: `@nestjs/swagger` | `gradle/libs.versions.toml`: `org.springdoc:springdoc-openapi-starter-webmvc-ui` 3.2.1; `services/{bff,invoice}/build.gradle.kts`: `implementation(libs.springdoc.openapi.webmvc.ui)` |
| `apps/bff/src/bootstrap/setup-swagger.ts`: `new DocumentBuilder().setTitle('Einvoice-bff').setVersion('1.0')` | `services/bff/src/main/java/com/einvoice/bff/config/OpenApiConfig.java`: `@Bean OpenAPI` với `Info().title("eInvoice bff API").version("v1")` |
| `setup-swagger.ts`: `SwaggerModule.createDocument` + `SwaggerModule.setup(\`${globalPrefix}/docs\`)` | không có code: auto-configuration của springdoc phục vụ `/v3/api-docs` và `/swagger-ui.html` (ở `bff` thêm `/api` nhờ context path) |
| `apps/bff/src/main.ts`: gọi `setupSwagger(app, config)` | không cần gọi: starter có trên classpath là chạy |
| `setup-swagger.ts`: `if (appConfig.isDev) return` | `libs/common-web/src/main/resources/einvoice-common-prod.yaml`: tắt ở profile `prod` |
| `apps/bff/src/configuration/app/app.config.ts`: thêm `isDev` | không cần: profile là tính năng có sẵn |
| `.addBearerAuth(...)` | chưa có: bảo mật đến ở commit 27/31 |
| chỉ `apps/bff` có Swagger | `bff` **và** `invoice` (commit 10 gom spec của `invoice` vào `bff`) |

**Lỗi trong bản NestJS:** `if (appConfig.isDev) return` làm Swagger **tắt khi dev** và bật ở production, ngược với ý định. Repo này làm ngược lại: bật mặc định, tắt ở `prod`.

## Core concept

(commit 09)

- springdoc đọc các bean controller (`@RestController`, `@RequestMapping`...) lúc chạy, ghép thành spec. Chưa có controller thì spec vẫn hợp lệ, `"paths": {}`.
- Phần đầu spec (`info`, `servers`, `components`) lấy từ bean `OpenAPI` nếu có; `servers` springdoc tự điền theo request (ở `bff`: `http://localhost:8080/api`).
- Bật/tắt bằng `springdoc.api-docs.enabled` và `springdoc.swagger-ui.enabled` (mặc định `true`).
- Test endpoint của thư viện ngoài: dùng `@SpringBootTest` + `@AutoConfigureMockMvc`, vì slice `@WebMvcTest` chỉ nạp auto-configuration đã khai báo cho slice, mà springdoc không khai báo.

## Architecture

(commit 09)

```text
                    starter springdoc (auto-configuration)
                                │ quét controller + bean OpenAPI
                                ▼
bff     :8080  /api/v3/api-docs  (JSON)  ──► /api/swagger-ui.html ─302─► /api/swagger-ui/index.html
invoice :8081  /v3/api-docs      (JSON)  ──► /swagger-ui.html     ─302─► /swagger-ui/index.html

profile prod ─► einvoice-common-prod.yaml (lib) ─► springdoc.*.enabled=false ─► 4 URL trên trả 404
```

- Mỗi service tự có spec. Commit 10 cho `bff` lấy spec của `invoice` qua Gateway để 1 trang Swagger hiện cả 2.
- File `einvoice-common-prod.yaml` là biến thể profile của `einvoice-common.yaml` (commit 08), nên được nạp tự động khi bật `prod`, không phải sửa `application.yaml` của service.

## Implementation (commit 09)

- `gradle/libs.versions.toml`: `[versions] springdoc = "3.2.1"`, `[libraries] springdoc-openapi-webmvc-ui`. Đây là dependency đầu tiên của service đi qua catalog (xem Quyết định).
- `services/bff/build.gradle.kts`, `services/invoice/build.gradle.kts`: `implementation(libs.springdoc.openapi.webmvc.ui)`.
- `services/bff/src/main/java/com/einvoice/bff/config/OpenApiConfig.java` (mới), `services/invoice/src/main/java/com/einvoice/invoice/config/OpenApiConfig.java` (mới).
- `libs/common-web/src/main/resources/einvoice-common-prod.yaml` (mới).
- Test (mới) ở mỗi service, package `config`: `OpenApiDocsTest`, `OpenApiDocsDisabledInProdTest`.
- Không thêm endpoint. Endpoint thật đến ở commit 14 và 20.

Quyết định:

- **springdoc vào version catalog ngay**, ngoại lệ của quy ước "dependency dạng chuỗi tới commit 57": springdoc **không** có trong BOM của Boot, ghi chuỗi thì version `3.2.1` lặp ở 2 file. Dependency do BOM Boot quản lý vẫn ghi chuỗi (không có version để lặp).
- **3.2.1, không phải 3.2.0:** bảng tương thích của springdoc ghép Boot 4.2.x với 3.2.1; 3.2.0 build trên Boot 4.1.
- **Mỗi service 1 bean `OpenAPI`** (~5 dòng). Không đưa vào `common-web`: lib sẽ phải phụ thuộc springdoc và đăng ký auto-configuration (service không quét package của lib). Không dùng property `springdoc.open-api.info.*` (không có trong docs) hay `@OpenAPIDefinition`.
- **Tắt ở `prod` bằng YAML chung**, không bằng code `if` như NestJS, không bật ở mọi môi trường (lộ hợp đồng API).
- **Không thêm `GET /ping`** chỉ để Swagger có gì hiển thị.

## Important code

(commit 09) Bean phần đầu spec (`invoice` giống hệt, title `eInvoice invoice API`):

```java
@Configuration(proxyBeanMethods = false)
class OpenApiConfig {

    @Bean
    OpenAPI openApi() {
        return new OpenAPI().info(new Info().title("eInvoice bff API").version("v1"));
    }
}
```

Catalog và dùng trong service:

```toml
[versions]
springdoc = "3.2.1"

[libraries]
springdoc-openapi-webmvc-ui = { module = "org.springdoc:springdoc-openapi-starter-webmvc-ui", version.ref = "springdoc" }
```

```kotlin
implementation(libs.springdoc.openapi.webmvc.ui)
```

Tắt ở `prod`:

```yaml
# libs/common-web/src/main/resources/einvoice-common-prod.yaml
springdoc:
  api-docs:
    enabled: false
  swagger-ui:
    enabled: false
```

Test (`bff`; `invoice` thêm `properties = "einvoice.app.name=invoice"`):

```java
@SpringBootTest
@AutoConfigureMockMvc
class OpenApiDocsTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void servesOpenApiInfo() {
        mvc.get()
                .uri("/v3/api-docs")
                .assertThat()
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.info.title")
                .isEqualTo("eInvoice bff API");
        // lần gọi thứ 2 kiểm $.info.version = "v1"
    }
}
```

```java
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("prod")
class OpenApiDocsDisabledInProdTest {
    // GET /v3/api-docs -> 404
}
```

Kết quả thật khi chạy `bff`:

```json
{"openapi":"3.1.0","info":{"title":"eInvoice bff API","version":"v1"},
 "servers":[{"url":"http://localhost:8080/api", ...}],"paths":{},"components":{}}
```

## Common mistakes

(commit 09)

- **Dùng springdoc 3.2.0 hoặc 2.x với Boot 4.2:** 2.x cho Boot 3.5; 3.2.0 build trên Boot 4.1. Dùng 3.2.1.
- **Test bằng `@WebMvcTest`:** slice không nạp auto-configuration của springdoc, `/v3/api-docs` trả 404 dù app thật chạy đúng. Dùng `@SpringBootTest` + `@AutoConfigureMockMvc`. (Kết luận từ việc đọc mã nguồn springdoc, docs không ghi.)
- **Gọi `/api/v3/api-docs` trong test MockMvc của `bff`:** MockMvc không áp context path, phải gọi `/v3/api-docs`. Trình duyệt thì phải có `/api`.
- **Mở `http://localhost:8080/swagger-ui.html`:** 404, vì `bff` có context path `/api`.
- **Copy logic `if (isDev) return` của NestJS:** ngược điều kiện, Swagger tắt khi dev.
- **(commit 10, ghi trước) Sau proxy:** Boot 4.2 bỏ qua header `X-Forwarded-Prefix` trừ khi `server.request.header.forwarded.use-prefix=true`; `server.forward-headers-strategy` đã deprecated, dùng `server.request.header.forwarded.strategy`.

## Interview questions

(commit 09)

- springdoc sinh spec từ đâu? Vì sao chỉ thêm dependency là có `/v3/api-docs`?
- Muốn đổi title/version của spec thì làm thế nào trong springdoc? Trong NestJS?
- `@WebMvcTest` khác `@SpringBootTest` + `@AutoConfigureMockMvc` thế nào? Khi nào chọn cái nào?
- Vì sao nên tắt Swagger ở production? Tắt bằng cách nào?
- `proxyBeanMethods = false` nghĩa là gì?

## Things I should remember

(commit 09)

- springdoc 3.2.1 ↔ Boot 4.2.x; không có trong BOM Boot, version ghi ở catalog.
- `bff`: `/api/v3/api-docs`, `/api/swagger-ui.html`; `invoice`: `/v3/api-docs`, `/swagger-ui.html`.
- `prod` tắt cả 2 nhờ `einvoice-common-prod.yaml` trong `common-web`.
- Test thư viện ngoài: `@SpringBootTest` + `@AutoConfigureMockMvc` + `MockMvcTester`; MockMvc không có context path.

## Exercises

(commit 09)

1. Chạy `bff`, mở `http://localhost:8080/api/v3/api-docs.yaml`: khác bản JSON ở đâu?
2. Trong `OpenApiDocsTest`, thay `@SpringBootTest` + `@AutoConfigureMockMvc` bằng `@WebMvcTest`, chạy test, đọc lỗi; trả lại như cũ.
3. Chạy `invoice` với `SPRING_PROFILES_ACTIVE=prod` (cần `.env`), gọi `/v3/api-docs` và `/swagger-ui.html`: mã trả về là gì?
4. Xoá bean `OpenAPI` của `bff`, xem `info.title` mặc định là gì; trả lại như cũ.
