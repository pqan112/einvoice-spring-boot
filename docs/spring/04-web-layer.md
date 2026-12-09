# Web layer (tầng web)

> Commit 09 tạo doc này: tài liệu OpenAPI với springdoc, Swagger UI, test web bằng `MockMvcTester`. Commit 10 thêm gateway (Spring Cloud Gateway Server WebMVC), header forwarded, danh sách spec ở Swagger UI của `bff`. Các commit 11–13 (filter, response chung, xử lý lỗi) sẽ mở rộng doc này.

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
- **(commit 10) API gateway / reverse proxy:** 1 server đứng trước các service, nhận request của client rồi chuyển tiếp sang service phía sau, trả lại kết quả. Giống lễ tân khách sạn: khách chỉ nói với lễ tân, lễ tân gọi đúng phòng.
- **(commit 10) Spring Cloud Gateway Server WebMVC:** thư viện gateway chạy trên Spring MVC (servlet, code chặn bình thường), không cần WebFlux. Starter `spring-cloud-starter-gateway-server-webmvc`.
- **(commit 10) Route:** 1 luật chuyển tiếp = `id` + `uri` (đích) + **predicate** (điều kiện khớp, vd `Path=/invoice/**`) + **filter** (sửa request/response trước khi gửi, vd `RewritePath`).
- **(commit 10) `RouterFunction` (WebMvc.fn):** cách khai báo route của Spring MVC bằng hàm thay cho `@RequestMapping`. Gateway biến mỗi route YAML thành 1 `RouterFunction`, nên request vẫn đi qua `DispatcherServlet`.
- **(commit 10) Header `X-Forwarded-*`:** header proxy gắn vào để service phía sau biết request gốc: `-Host` (host client gọi), `-Proto` (http/https), `-Port`, `-Prefix` (phần path proxy đã cắt bỏ, ở đây `/api/invoice`).
- **(commit 10) Trusted proxies:** danh sách (regex) địa chỉ được tin. Gateway chỉ tạo header forwarded khi property này có giá trị.
- **(commit 10) `ForwardedHeaderFilter`:** filter của Spring đọc `X-Forwarded-*` và sửa request để code bên trong thấy URL gốc. Boot đăng ký khi `server.request.header.forwarded.strategy=framework`.
- **(commit 10) Release train / BOM Spring Cloud:** Spring Cloud phát hành theo "chuyến tàu" (2026.0.0) gồm nhiều project có version khớp nhau; BOM `spring-cloud-dependencies` ghi version cho cả chuyến. Không nằm trong BOM Boot nên phải import thêm.
- **(commit 10) `swagger-ui.urls` / `swagger-config`:** danh sách spec cho dropdown của Swagger UI; springdoc trả cấu hình này ở `/v3/api-docs/swagger-config`.
- **(commit 10) Stub server:** server giả tối giản trong test, đứng thay service thật, ghi lại request nhận được để test kiểm.
- **(commit 10) `@DynamicPropertySource`:** method static trong test, thêm property lúc chạy (vd port ngẫu nhiên của stub) trước khi context Spring khởi động.
- Bean, auto-configuration, BOM, classpath: xem [01](01-architecture-and-communication.md), [02](02-gradle-multi-module.md#thuật-ngữ-đọc-trước). Profile, file import, context path: xem [03](03-configuration.md#thuật-ngữ-đọc-trước).

## What I learned

(commit 09) Thêm starter springdoc là mỗi service có spec `/v3/api-docs` và trang `/swagger-ui.html`, không cần code setup. Code chỉ cần khi muốn đổi phần đầu spec (title, version): khai báo 1 bean `OpenAPI`. Tắt theo môi trường bằng property, đặt trong file YAML theo profile.

(commit 10) `bff` thành gateway: 1 route YAML chuyển `/api/invoice/**` sang `invoice`. Swagger UI của `bff` liệt kê thêm spec `invoice` qua route đó. Để "Try it out" đúng, gateway phải gửi `X-Forwarded-*` (cần `trusted-proxies`) và `invoice` phải đọc chúng (`forwarded.strategy=framework` + `use-prefix`). Test route không cần `invoice` thật: stub bằng `HttpServer` của JDK.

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


(commit 10)

| NestJS (`D:\workspace\einvoice`, commit `f57f2d4`) | Repo này (commit 10) |
| --- | --- |
| `apps/bff/src/bootstrap/setup-swagger.ts`: sửa `if (appConfig.isDev) return` thành `if (!appConfig.isDev) return` | không cần: commit 09 đã tắt ở `prod` bằng `einvoice-common-prod.yaml` |
| `apps/bff/src/main.ts`: bọc `try/catch`, log `Application Document is running on: .../docs` | không log thêm: Boot đã log port + context path |
| không có gateway: `bff` có controller riêng, gọi service sau qua TCP; Swagger chỉ có API của `bff` | `services/bff/src/main/resources/application.yaml`: route `invoice` (Spring Cloud Gateway Server WebMVC) + `springdoc.swagger-ui.urls` liệt kê `bff` và `invoice` |
| không có | `services/invoice/src/main/resources/application.yaml`: `server.request.header.forwarded.*` để spec ghi URL qua `bff` |

NestJS **không** gom docs (kể cả ở HEAD): `f57f2d4` chỉ sửa lỗi điều kiện của `ae9b3e5`. Gom docs qua gateway là thiết kế riêng của repo này.

## Core concept

(commit 09)

- springdoc đọc các bean controller (`@RestController`, `@RequestMapping`...) lúc chạy, ghép thành spec. Chưa có controller thì spec vẫn hợp lệ, `"paths": {}`.
- Phần đầu spec (`info`, `servers`, `components`) lấy từ bean `OpenAPI` nếu có; `servers` springdoc tự điền theo request (ở `bff`: `http://localhost:8080/api`).
- Bật/tắt bằng `springdoc.api-docs.enabled` và `springdoc.swagger-ui.enabled` (mặc định `true`).
- Test endpoint của thư viện ngoài: dùng `@SpringBootTest` + `@AutoConfigureMockMvc`, vì slice `@WebMvcTest` chỉ nạp auto-configuration đã khai báo cho slice, mà springdoc không khai báo.


(commit 10)

- Gateway WebMVC: mỗi route YAML thành 1 `RouterFunction`; request khớp predicate được gửi đi bằng `RestClient` (JDK `HttpClient`). Predicate `Path` so với path **không** có context path (`/invoice/**`), còn `RewritePath` thấy path **có** context path (`/api/invoice/...`).
- Header forwarded đi 2 đầu: gateway **gửi** (`XForwardedRequestHeadersFilter`, chỉ bật khi có `trusted-proxies`), service phía sau **đọc** (`ForwardedHeaderFilter` khi `strategy=framework`; `X-Forwarded-Prefix` chỉ được dùng khi `use-prefix=true`).
- springdoc tính `servers[0].url` từ request hiện tại mỗi lần gọi, nên khi request đã được `ForwardedHeaderFilter` sửa thì URL là `http://localhost:8080/api/invoice`.
- Khi đặt `springdoc.swagger-ui.urls`, springdoc **bỏ** spec của chính app khỏi dropdown, nên phải tự liệt kê `bff` (đọc mã nguồn springdoc 3.2.1, docs không ghi).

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


(commit 10)

```text
Trình duyệt ─► bff :8080 /api/swagger-ui.html
                │ /api/v3/api-docs/swagger-config: urls = [bff: /api/v3/api-docs, invoice: /api/invoice/v3/api-docs]
                │ GET /api/invoice/v3/api-docs
                ▼
         route "invoice": Path=/invoice/**  ─►  RewritePath /api/invoice/(?<segment>.*) -> /$\{segment}
                │ + X-Forwarded-Host/Proto/Port, X-Forwarded-Prefix: /api/invoice   (nhờ trusted-proxies)
                ▼
         invoice :8081 GET /v3/api-docs ─► ForwardedHeaderFilter (framework + use-prefix)
                                        ─► servers[0].url = http://localhost:8080/api/invoice
```

- Tắt `invoice`: gateway trả 500 cho `/api/invoice/**`, phần còn lại của `bff` vẫn chạy.
- Spec của `bff` không chứa route gateway (springdoc không quét route của gateway).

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

## Implementation (commit 10)

- `gradle/libs.versions.toml`: `spring-cloud = "2026.0.0"`; library `spring-cloud-gateway-server-webmvc` không version.
- `services/bff/build.gradle.kts`: khối `dependencyManagement { imports { mavenBom(...) } }` + starter gateway.
- `services/bff/src/main/resources/application.yaml`: route, `trusted-proxies`, `springdoc.swagger-ui.urls`.
- `services/bff/.env.example`: `INVOICE_URL`.
- `services/invoice/src/main/resources/application.yaml`: `server.request.header.forwarded.*`.
- Test mới: `bff/.../gateway/InvoiceRouteTest.java`, `bff/.../gateway/SwaggerUrlsTest.java`, `invoice/.../config/ForwardedServerUrlTest.java`.

Quyết định:

- **Route cả `/invoice/**`** (không chỉ đường docs): gateway thật, "Try it out" chạy được. Đánh đổi: API `invoice` mở không xác thực tới commit 27.
- **BOM Spring Cloud chỉ trong build của `bff`**, không trong convention `spring-service`, không dùng `platform(...)`.
- **1 filter `RewritePath`** thay cho `StripContextPath` + `StripPrefix=1` của plan (xem Common mistakes).
- **`trusted-proxies` chỉ localhost** (`127\.0\.0\.1|0:0:0:0:0:0:0:1`).
- **Cấu hình forwarded chỉ ở `invoice`**, không ở file chung: `bff` là cửa công khai, không tin header client tự gửi.
- **Không ghi cứng `servers(...)`** trong bean `OpenAPI`; **không log URL docs** như NestJS.
- URL `invoice` = placeholder `INVOICE_URL`; cấu hình có kiểu cho URL service ở commit 15.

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


(commit 10) Route và danh sách spec ở `bff`:

```yaml
# services/bff/src/main/resources/application.yaml
spring:
  cloud:
    gateway:
      server:
        webmvc:
          trusted-proxies: '127\.0\.0\.1|0:0:0:0:0:0:0:1'
          routes:
            - id: invoice
              uri: ${INVOICE_URL:http://localhost:8081}
              predicates:
                - Path=/invoice/**
              filters:
                - RewritePath=/api/invoice/(?<segment>.*), /$\{segment}

springdoc:
  swagger-ui:
    urls:
      - name: bff
        url: /api/v3/api-docs
      - name: invoice
        url: /api/invoice/v3/api-docs
    urls-primary-name: bff
```

BOM Spring Cloud (chỉ `bff`):

```kotlin
// services/bff/build.gradle.kts
dependencyManagement {
    imports {
        mavenBom("org.springframework.cloud:spring-cloud-dependencies:${libs.versions.spring.cloud.get()}")
    }
}

dependencies {
    implementation(libs.spring.cloud.gateway.server.webmvc)
}
```

`invoice` đọc header forwarded:

```yaml
# services/invoice/src/main/resources/application.yaml
server:
  request:
    header:
      forwarded:
        strategy: framework
        use-prefix: true
```

Test route với stub JDK (rút gọn):

```java
@SpringBootTest
@AutoConfigureMockMvc
class InvoiceRouteTest {

    private static final AtomicReference<String> seenPath = new AtomicReference<>();
    private static final AtomicReference<String> seenPrefix = new AtomicReference<>();
    private static final HttpServer invoiceStub = startInvoiceStub(); // HttpServer.create(localhost:0), ghi path + X-Forwarded-Prefix, trả {}

    @DynamicPropertySource
    static void invoiceUrl(DynamicPropertyRegistry registry) {
        registry.add("INVOICE_URL", () -> "http://localhost:" + invoiceStub.getAddress().getPort());
    }

    @Test
    void forwardsInvoiceDocsWithPrefixHeader() {
        mvc.get().uri("/api/invoice/v3/api-docs").contextPath("/api").assertThat().hasStatusOk();

        assertThat(seenPath.get()).isEqualTo("/v3/api-docs");
        assertThat(seenPrefix.get()).isEqualTo("/api/invoice");
    }
}
```

- MockMvc chạy được route gateway (route là `RouterFunction`), nhưng gateway vẫn gọi HTTP thật ra ngoài, nên cần stub đang nghe.
- `.contextPath("/api")`: MockMvc không tự áp `server.servlet.context-path`; phải khai để `RewritePath` thấy `/api/invoice/...`.
- Không dùng WireMock (chưa rõ hỗ trợ Boot 4) hay `MockRestServiceServer` (không gắn được vào `RestClient` bên trong gateway).

## Common mistakes

(commit 09)

- **Dùng springdoc 3.2.0 hoặc 2.x với Boot 4.2:** 2.x cho Boot 3.5; 3.2.0 build trên Boot 4.1. Dùng 3.2.1.
- **Test bằng `@WebMvcTest`:** slice không nạp auto-configuration của springdoc, `/v3/api-docs` trả 404 dù app thật chạy đúng. Dùng `@SpringBootTest` + `@AutoConfigureMockMvc`. (Kết luận từ việc đọc mã nguồn springdoc, docs không ghi.)
- **Gọi `/api/v3/api-docs` trong test MockMvc của `bff`:** MockMvc không áp context path, phải gọi `/v3/api-docs`. Trình duyệt thì phải có `/api`.
- **Mở `http://localhost:8080/swagger-ui.html`:** 404, vì `bff` có context path `/api`.
- **Copy logic `if (isDev) return` của NestJS:** ngược điều kiện, Swagger tắt khi dev.
- **(commit 10, ghi trước) Sau proxy:** Boot 4.2 bỏ qua header `X-Forwarded-Prefix` trừ khi `server.request.header.forwarded.use-prefix=true`; `server.forward-headers-strategy` đã deprecated, dùng `server.request.header.forwarded.strategy`.


(commit 10)

- **`StripContextPath` + `StripPrefix=1`:** gateway ghi `X-Forwarded-Prefix` thành `/api/invoice,/invoice` (mỗi filter cắt path góp 1 prefix), URL server thành `.../api/invoice/invoice`. Đặt `x-forwarded-request-headers-filter.prefix-append=false` thì chỉ còn `/invoice`, mất `/api`. Đúng: 1 filter `RewritePath` cắt cả `/api/invoice` một lần.
- **Quên `trusted-proxies`:** gateway không gửi header `X-Forwarded-*` nào, spec `invoice` ghi `http://localhost:8081`, "Try it out" ở trang 8080 bị CORS chặn.
- **Tin docs trang HttpHeadersFilters:** tên `spring.cloud.gateway.server.webmvc.x-forwarded.*` sai; đúng là `...x-forwarded-request-headers-filter.*` (appendix + mã nguồn).
- **Dùng `spring.cloud.gateway.mvc.*`:** prefix cũ, 5.1 (Spring Cloud 2026.0.0) không còn.
- **Dùng `server.forward-headers-strategy`:** deprecated ở Boot 4.2; dùng `server.request.header.forwarded.strategy`. Giá trị `native` cũ giờ là `web-server`.
- **Bật forwarded ở `bff` (file chung):** client tự gửi `X-Forwarded-Host` giả là đổi được URL app tự thấy. Chỉ bật ở service sau gateway.
- **`RewritePath` cần phần đuôi:** `/api/invoice` (không `/` cuối) không khớp regex `/api/invoice/(?<segment>.*)`.

## Interview questions

(commit 09)

- springdoc sinh spec từ đâu? Vì sao chỉ thêm dependency là có `/v3/api-docs`?
- Muốn đổi title/version của spec thì làm thế nào trong springdoc? Trong NestJS?
- `@WebMvcTest` khác `@SpringBootTest` + `@AutoConfigureMockMvc` thế nào? Khi nào chọn cái nào?
- Vì sao nên tắt Swagger ở production? Tắt bằng cách nào?
- `proxyBeanMethods = false` nghĩa là gì?


(commit 10)

- API gateway khác BFF ở đâu? Vì sao `bff` ở repo này vừa là gateway vừa (từ commit 14) có controller riêng?
- Predicate và filter của 1 route khác nhau thế nào?
- `X-Forwarded-Prefix` dùng để làm gì? Vì sao không bật đọc header forwarded ở cửa công khai?
- Làm sao test 1 route gateway mà không chạy service đích?

## Things I should remember

(commit 09)

- springdoc 3.2.1 ↔ Boot 4.2.x; không có trong BOM Boot, version ghi ở catalog.
- `bff`: `/api/v3/api-docs`, `/api/swagger-ui.html`; `invoice`: `/v3/api-docs`, `/swagger-ui.html`.
- `prod` tắt cả 2 nhờ `einvoice-common-prod.yaml` trong `common-web`.
- Test thư viện ngoài: `@SpringBootTest` + `@AutoConfigureMockMvc` + `MockMvcTester`; MockMvc không có context path.


(commit 10)

- Spring Cloud 2026.0.0 (Gateway 5.1.0) ↔ Boot 4.2.0; BOM `spring-cloud-dependencies` import ở build `bff`.
- Route ở `spring.cloud.gateway.server.webmvc.routes`; `Path` không có `/api`, `RewritePath` có `/api`.
- Không có `trusted-proxies` = không có header forwarded.
- `invoice`: `forwarded.strategy=framework` + `use-prefix=true`.
- `urls` đặt rồi thì phải tự liệt kê spec của chính `bff`.

## Exercises

(commit 09)

1. Chạy `bff`, mở `http://localhost:8080/api/v3/api-docs.yaml`: khác bản JSON ở đâu?
2. Trong `OpenApiDocsTest`, thay `@SpringBootTest` + `@AutoConfigureMockMvc` bằng `@WebMvcTest`, chạy test, đọc lỗi; trả lại như cũ.
3. Chạy `invoice` với `SPRING_PROFILES_ACTIVE=prod` (cần `.env`), gọi `/v3/api-docs` và `/swagger-ui.html`: mã trả về là gì?
4. Xoá bean `OpenAPI` của `bff`, xem `info.title` mặc định là gì; trả lại như cũ.

(commit 10)

1. Xoá `trusted-proxies`, chạy 2 service, gọi `/api/invoice/v3/api-docs`: `servers[0].url` đổi thành gì? Trả lại như cũ.
2. Đổi filter thành `StripContextPath` + `StripPrefix=1`, chạy `InvoiceRouteTest`, đọc giá trị `X-Forwarded-Prefix` trong lỗi.
3. Bỏ `use-prefix: true` ở `invoice`, chạy `ForwardedServerUrlTest`: URL thiếu phần nào?
4. Tắt `invoice`, gọi `/api/invoice/v3/api-docs` và `/api/v3/api-docs`: mã trả về là gì?
