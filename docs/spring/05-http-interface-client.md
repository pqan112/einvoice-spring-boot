# 05 — HTTP Interface client (`@HttpExchange`)

Doc này được mở rộng qua nhiều commit. Phần nào do commit nào thêm thì ghi rõ ở tiêu đề.

- Commit 14: gọi `invoice` từ `bff` bằng `@HttpExchange`, tự dựng proxy bằng tay.
- Commit 15: đổi sang `@ImportHttpServices` + `spring.http.serviceclient.*`, thêm timeout dùng chung, lib `libs/common-http` (xem [Implementation (commit 15)](#implementation-commit-15)).
- Commit 16: interceptor log lời gọi nội bộ trong `libs/common-http`, đăng ký bằng group configurer (xem [Implementation (commit 16)](#implementation-commit-16)).
- Commit 17 (chưa làm): chuẩn hóa request/response, truyền `processId`.

## Thuật ngữ (đọc trước)

Thuật ngữ đã giải thích ở doc khác thì có link, không nhắc lại: `@ConfigurationProperties` và `record` cấu hình ở [03](03-configuration.md), `ResponseBodyAdvice` và `ResponseDto` ở [04](04-web-layer.md), OpenFeign vs HTTP Interface ở [01](01-architecture-and-communication.md).

- **HTTP Interface / `@HttpExchange` (thêm ở commit 14):** bạn viết 1 `interface` Java mô tả "gọi URL nào, method nào, trả kiểu gì", Spring tự sinh phần gọi HTTP. Giống đặt món theo thực đơn: bạn chỉ chọn tên món, bếp lo nấu. Bạn không viết `restClient.get().uri(...)` ở code nghiệp vụ.
- **`RestClient` (thêm ở commit 14):** "động cơ" gửi HTTP của Spring (thay `RestTemplate`). Có thể dùng trực tiếp, nhưng dự án này chỉ dùng nó làm động cơ bên dưới interface.
- **Adapter (`RestClientAdapter`):** bộ chuyển đổi. Interface nói chuyện bằng "ngôn ngữ `HttpExchangeAdapter`", `RestClient` nói ngôn ngữ riêng; adapter nối hai bên. Giống đầu chuyển phích cắm.
- **Proxy (JDK dynamic proxy):** đối tượng giả do JVM sinh lúc chạy, "đóng vai" interface của bạn. Khi bạn gọi `invoiceClient.getInvoice("42")`, proxy đọc annotation trên method rồi gọi `RestClient`. Interface không có class implement nào do bạn viết.
- **`HttpServiceProxyFactory`:** "nhà máy" tạo proxy trên: đưa adapter + class interface, nhận về đối tượng dùng được.
- **Builder prototype bean (`RestClient.Builder`):** Spring Boot khai sẵn 1 bean builder đã cấu hình (converter Jackson 3, observation...). "Prototype" nghĩa là mỗi chỗ inject nhận 1 bản sao mới, nên sửa bản của mình không ảnh hưởng chỗ khác.
- **Contract lib (`libs/invoice-api`):** module chứa "hợp đồng" giữa 2 service (interface + DTO). Bên gọi và bên phục vụ cùng đọc 1 file nên không lệch nhau.
- **Base URL:** địa chỉ gốc của service đích (`http://localhost:8081`); path trong `@HttpExchange` được nối vào sau.
- **`@ImportHttpServices` (thêm ở commit 15):** annotation bảo Boot "hãy tự dựng proxy cho các interface này". Giống thay vì tự nấu (commit 14) thì đăng ký món với bếp trưởng. Boot lo `RestClient`, adapter, factory.
- **Group (thêm ở commit 15):** tên nhóm client, ở đây là `invoice`. Mỗi group có 1 `RestClient` riêng và 1 bộ property riêng `spring.http.serviceclient.<group>.*` (base-url, header...). Giống "tài khoản" riêng cho mỗi service đích.
- **Timeout kết nối / đọc (commit 15):** `connect-timeout` là thời gian tối đa chờ bắt tay TCP với server; `read-timeout` là thời gian tối đa chờ server trả dữ liệu sau khi đã gửi request. Giống gọi điện: connect là chờ máy bên kia đổ chuông, read là chờ người ta trả lời.
- **`RestClientCustomizer` (commit 15):** bean "chỉnh builder" mà thư viện hoặc bạn đăng ký; Boot chạy nó trên mọi `RestClient.Builder`. Giống bộ lọc áp lên mọi bản sao của khuôn. Gateway có 1 cái, xem pitfall bên dưới.
- **`ClientHttpRequestFactory` (commit 15):** lớp thật sự mở kết nối HTTP bên dưới `RestClient` (ở đây dựa trên `HttpClient` của JDK). Timeout nằm ở lớp này.
- **`ClientHttpRequestInterceptor` (thêm ở commit 16):** "trạm kiểm soát" gắn vào `RestClient`: mọi request đi qua nó trước khi ra mạng, và response đi qua nó khi về. Giống nhân viên bảo vệ ở cổng: ghi giờ ra, giờ vào. Nó gọi `execution.execute(request, body)` để cho request đi tiếp.
- **`RestClientHttpServiceGroupConfigurer` (commit 16):** bean "chỉnh builder" nhưng chỉ áp cho builder của từng **group** HTTP service (như `invoice`), khác `RestClientCustomizer` áp cho mọi builder. Giống dán nhãn chỉ lên hộp của từng nhóm, không đụng khuôn gốc.
- **Auto-configuration (commit 16):** lớp `@AutoConfiguration` liệt kê trong `AutoConfiguration.imports`; Boot tự nạp khi service có lib trên classpath. Đã giải thích ở [04](04-web-layer.md).
- **MDC (commit 16):** ngăn kéo gắn theo thread chứa `processId`; mẫu log `%X{processId}` đọc từ đó. Giải thích ở [04](04-web-layer.md).
- **`-parameters`:** cờ của trình biên dịch Java giữ lại tên tham số (`id`) trong file `.class`. Thiếu cờ này Spring không biết tham số tên gì nếu bạn không ghi tên trong annotation. Xem pitfall bên dưới.

## What I learned

- (C14) Nối 3 lớp bằng tay: `RestClient.Builder` → `RestClientAdapter` → `HttpServiceProxyFactory` → proxy của `InvoiceClient`. Hiểu phần này rồi thì `@ImportHttpServices` ở commit 15 chỉ là Boot làm hộ.
- (C14) Interface đặt trong lib, DTO là `record`: bên phục vụ trả `InvoiceDto`, bên gọi đọc `InvoiceDto`. Không có 2 bản sao.
- (C14) Mỗi hop có phong bì (`ResponseDto`) riêng. `invoice` bọc, `bff` bóc `.data()` rồi bọc lại bằng `processId` của `bff`.
- (C15) 10 dòng dựng tay của commit 14 thu về 1 annotation: `@ImportHttpServices` làm đúng cùng 3 bước, và đọc base URL từ property theo tên group.
- (C15) Timeout là cấu hình của lớp `ClientHttpRequestFactory`, nên đặt ở đâu quyết định ai bị ảnh hưởng. Trong `bff` có gateway, đặt theo group sẽ bị ghi đè; đặt toàn cục thì chắc ăn.

## So sánh với bản NestJS

Commit NestJS tương ứng: `ef3130c` (repo `D:\workspace\einvoice`).

| Ý | NestJS | Repo này |
| --- | --- | --- |
| Gọi service | `apps/bff/src/app/app.controller.ts`: `ClientProxy.send('get_invoice', 1)` | `services/bff/src/main/java/com/einvoice/bff/invoice/InvoiceController.java`: `invoiceClient.getInvoice(id).data()` |
| Đường truyền | TCP, `ClientsModule.register` trong `apps/bff/src/app/app.module.ts` (`localhost:3301`) | HTTP, `RestClient` trong `InvoiceClientConfig.java` |
| Phía nhận | `apps/api/src/app/app.controller.ts`: `@MessagePattern('get_invoice')`; `apps/api/src/main.ts`: `connectMicroservice` | `services/invoice/src/main/java/com/einvoice/invoice/invoice/InvoiceController.java`: `@GetMapping("/{id}")` |
| Hợp đồng | chuỗi `'get_invoice'` ở 2 nơi, không có kiểu | interface `InvoiceClient` + record `InvoiceDto` trong `libs/invoice-api`, compiler kiểm |
| Địa chỉ | hard-code `localhost:3301` | `einvoice.clients.invoice.base-url` (`${INVOICE_URL:http://localhost:8081}`) |
| Dữ liệu trả | `String` (`"Invoice data: ..."`) | `InvoiceDto(id, data)` (vẫn `data = "Invoice data: " + id`) |

Commit 15, NestJS `9b8e9ce`:

| Ý | NestJS | Repo này |
| --- | --- | --- |
| Tên service | `libs/configuration/src/lib/tcp.config.ts`: enum `TCP_SERVICES` | tên group `invoice` trong `@ImportHttpServices` |
| Dựng cấu hình client | hàm `TcpProvider(name)` đọc `<NAME>_HOST/_PORT` từ env | Boot bind `spring.http.serviceclient.invoice.*`; không viết factory |
| Đăng ký | `ClientsModule.registerAsync([TcpProvider(...)])` trong `apps/bff/src/app/app.module.ts` | `@ImportHttpServices` trong `services/bff/.../InvoiceClientConfig.java` |
| Env | `TCP_INVOICE_SERVICE_HOST/PORT` trong schema env | `INVOICE_URL` (placeholder trong `application.yaml`) |
| Lib dùng chung | `libs/configuration` | `libs/common-http` |
| Timeout | không có | `connect 2s`, `read 5s` trong `einvoice-http.yaml` |

Commit 16, NestJS `a329eb4`:

| Ý | NestJS | Repo này |
| --- | --- | --- |
| Nơi log | phía server: `libs/interceptors/src/lib/tcpLogging.interceptor.ts` (`TcpLoggingInterceptor`), gắn bằng `@UseInterceptors` ở `apps/api/src/app/app.controller.ts` | phía client: `libs/common-http/.../HttpClientLoggingInterceptor.java`; phía server đã có `HandlerLoggingInterceptor` (commit 13) |
| Nội dung | "Start process" / "End process after Nms" + `processId` + `JSON.stringify(param)` | 1 dòng: method, URI, status, ms; không body, không header |
| Mức log | `Logger.log` (INFO) | DEBUG thành công, WARN khi `IOException` |
| Áp dụng | từng controller gắn tay | mọi group HTTP, tự động qua auto-configuration |

Khác biệt cốt lõi: Spring không có transport TCP kiểu `@MessagePattern`. Giao tiếp đồng bộ giữa service là HTTP ([`01`](01-architecture-and-communication.md), `.claude/rules/architecture.md`), nên NestJS "gửi message theo tên" thành Spring "gọi method của interface".

## Core concept

Gọi service khác qua HTTP mà không viết code HTTP: khai báo interface, annotation mô tả request, Spring sinh proxy. Lợi ích: path và kiểu dữ liệu viết 1 lần, compiler báo lỗi khi đổi DTO, code gọi đồng nhất.

Vì sao không chọn cách khác (quyết định commit 14):

- **OpenFeign:** thư viện cũ, ở chế độ bảo trì; Spring đã có HTTP Interface chính thức (xem Q ở [01](01-architecture-and-communication.md)).
- **`RestClient` trực tiếp trong code nghiệp vụ:** path viết tay ở nhiều nơi, cấm bởi `.claude/rules/coding.md` (chỉ dùng cho ngoại lệ thật).
- **gRPC:** dành cho `authorizer` và `user-access` (commit 40–43).
- **Interface + DTO trong `bff` và copy record sang `invoice`:** hai record lệch nhau mà compiler không biết.
- **Controller của `invoice` `implements InvoiceClient`:** buộc mapping phía server vào interface của client, khó đọc cho bài đầu.
- **`@ImportHttpServices` ngay:** là bài của commit 15; làm bằng tay trước để thấy "ma thuật".
- **`RestClient.create()`:** bỏ qua cấu hình Boot (converter, customizer mà commit 16 sẽ dùng).
- **`@Value` cho URL:** coding.md cấm; dùng record `@ConfigurationProperties`.
- **`invoice` trả `String` như NestJS:** `StringHttpMessageConverter` làm advice bỏ qua, body không có phong bì (bẫy commit 12).
- **`bff` trả nguyên phong bì của `invoice`:** lộ `processId` của `invoice`; chuẩn phong bì nội bộ là commit 17.

## Architecture

```text
client --GET /api/invoices/42--> bff  InvoiceController
                                   |  invoiceClient.getInvoice("42")   (proxy)
                                   v
                             RestClient --GET http://localhost:8081/invoices/42--> invoice  InvoiceController
                                   ^                                                    |
                                   |  ResponseDto<InvoiceDto> (phong bì của invoice)   |
                                   +----------------------------------------------------+
bff lấy .data() -> InvoiceDto -> ResponseDtoAdvice của bff bọc lại (processId của bff)
```

Có 2 đường từ `bff` tới `invoice` (cả hai cùng tồn tại, không trùng path):

| | Gateway (commit 10) | HttpExchange (commit 14) |
| --- | --- | --- |
| URL gọi `bff` | `/api/invoice/invoices/42` (số ít `invoice`) | `/api/invoices/42` (số nhiều `invoices`) |
| Cơ chế | proxy byte, không qua converter | `RestClient` + Jackson, `bff` có code Java đọc DTO |
| Phong bì | của `invoice` (`processId` của `invoice`) | của `bff` (`processId` của `bff`) |
| Dùng khi | chuyển tiếp thô (Swagger, "Try it out") | `bff` cần dữ liệu để xử lý/ghép |

Route gateway `Path=/invoice/**` chỉ khớp nguyên segment, nên `/invoices/...` không bị nó bắt.

## Implementation (commit 14)

Module mới `libs/invoice-api` (`include("libs:invoice-api")` trong `settings.gradle.kts`):

```kotlin
// libs/invoice-api/build.gradle.kts
plugins { id("spring-library") }
dependencies {
    api(project(":libs:common-web"))   // ResponseDto nằm trong chữ ký interface -> phải là api
    api("org.springframework:spring-web") // @HttpExchange
}
```

Hợp đồng:

```java
// libs/invoice-api/src/main/java/com/einvoice/invoice/api/InvoiceClient.java
@HttpExchange("/invoices")
public interface InvoiceClient {

    @GetExchange("/{id}")
    ResponseDto<InvoiceDto> getInvoice(@PathVariable("id") String id);
}

// InvoiceDto.java
public record InvoiceDto(String id, String data) {}
```

`ResponseDto<InvoiceDto>` vì `invoice` có `ResponseDtoAdvice` bọc body; Spring đọc kiểu generic từ chữ ký method để Jackson parse đúng `data`.

Phía `invoice` (`services/invoice/.../invoice/InvoiceController.java`): trả `InvoiceDto`, advice tự bọc.

```java
@GetMapping("/{id}")
public InvoiceDto getInvoice(@PathVariable String id) {
    return new InvoiceDto(id, "Invoice data: " + id);
}
```

Phía `bff`, dựng proxy bằng tay:

```java
// services/bff/.../invoice/InvoiceClientConfig.java
@Bean
InvoiceClient invoiceClient(RestClient.Builder builder, InvoiceClientProperties properties) {
    RestClient restClient = builder.baseUrl(properties.baseUrl().toString()).build();
    return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient))
            .build()
            .createClient(InvoiceClient.class);
}
```

Từng dòng:

1. `RestClient.Builder builder`: bean prototype do `RestClientAutoConfiguration` (jar `spring-boot-restclient`) khai. Có sẵn converter Jackson 3.
2. `.baseUrl(...).build()`: ra `RestClient` trỏ tới `invoice`.
3. `RestClientAdapter.create(restClient)`: bọc thành `HttpExchangeAdapter`.
4. `HttpServiceProxyFactory.builderFor(adapter).build()`: nhà máy.
5. `.createClient(InvoiceClient.class)`: sinh proxy; trả về làm bean. Controller inject `InvoiceClient` như bean thường.

Cấu hình URL có kiểu (tạm, commit 15 xóa):

```java
@Validated
@ConfigurationProperties("einvoice.clients.invoice")
public record InvoiceClientProperties(@NotNull URI baseUrl) {}
```

```yaml
# services/bff/src/main/resources/application.yaml
einvoice:
  clients:
    invoice:
      base-url: ${INVOICE_URL:http://localhost:8081}
```

`BffApplication` thêm `@ConfigurationPropertiesScan` để record được đăng ký (giống `invoice`). Dùng lại biến `INVOICE_URL` mà route gateway đã dùng.

Controller `bff` (`/api/invoices/{id}` vì context path `/api`):

```java
@GetMapping("/{id}")
public InvoiceDto getInvoice(@PathVariable String id) {
    return invoiceClient.getInvoice(id).data();
}
```

Dependency thêm ở `bff`: `spring-boot-starter-restclient` (trước đó `spring-boot-restclient` chỉ đến gián tiếp qua gateway) và `spring-boot-starter-validation` (`@NotNull`/`@Validated`; cũng đã có gián tiếp). Khai tường minh những thứ code dùng. Cả hai do BOM Boot quản lý, ghi chuỗi không version (catalog dời tới commit 57).

Chưa làm (cố ý, để commit sau): map lỗi (24), timeout (15), log lời gọi (16), truyền `processId` + chuẩn phong bì nội bộ (17).

## Implementation (commit 15)

Commit 15 thay phần dựng tay của commit 14 ("Implementation (commit 14)" ở trên giữ lại để so sánh; các đoạn `InvoiceClientConfig` với `@Bean` và `InvoiceClientProperties` ở đó không còn trong code).

Lib mới `libs/common-http` (`include("libs:common-http")` trong `settings.gradle.kts`):

```kotlin
// libs/common-http/build.gradle.kts
plugins { id("spring-library") }
dependencies {
    api("org.springframework.boot:spring-boot-starter-restclient")
}
```

```yaml
# libs/common-http/src/main/resources/einvoice-http.yaml
# Global, not per group: the Spring Cloud Gateway RestClientCustomizer in bff overwrites
# the request factory of every group, so spring.http.serviceclient.<group>.*-timeout would be ignored.
spring:
  http:
    clients:
      connect-timeout: 2s
      read-timeout: 5s
```

Starter là `api` vì service nào dùng lib này cũng cần `RestClient` lúc compile/chạy. Lib chưa có class Java; commit 16 thêm interceptor log, commit 17 thêm header `processId`, đều ở đây.

`bff` khai client chỉ bằng 1 annotation:

```java
// services/bff/.../invoice/InvoiceClientConfig.java
/** Group "invoice" gets its base URL from {@code spring.http.serviceclient.invoice.*}. */
@Configuration(proxyBeanMethods = false)
@ImportHttpServices(group = "invoice", types = InvoiceClient.class)
public class InvoiceClientConfig {}
```

```yaml
# services/bff/src/main/resources/application.yaml
spring:
  config:
    import:
      - classpath:einvoice-common.yaml
      - classpath:einvoice-http.yaml
  http:
    serviceclient:
      invoice:
        base-url: ${INVOICE_URL:http://localhost:8081}
```

"Ma thuật" nằm ở đâu:

1. `@ImportHttpServices` đăng ký bean `HttpServiceProxyRegistry` chứa các group và interface.
2. `HttpServiceClientAutoConfiguration` (jar `spring-boot-restclient`) chỉ bật khi bean registry này tồn tại (`@ConditionalOnBean`). Không có annotation thì không có gì xảy ra.
3. Với mỗi group, Boot tạo 1 `RestClient.Builder` rồi chạy các configurer theo thứ tự: `PropertiesRestClientHttpServiceGroupConfigurer` (order `HIGHEST_PRECEDENCE + 10`) áp `spring.http.serviceclient.<group>.*` (base-url, header, timeout...), sau đó `RestClientCustomizerHttpServiceGroupConfigurer` (order 0) áp mọi bean `RestClientCustomizer`.
4. Boot dựng proxy `InvoiceClient` y như commit 14 (adapter + `HttpServiceProxyFactory`) và đăng ký thành bean. `InvoiceController` vẫn inject `InvoiceClient` theo kiểu, không đổi dòng nào.

Dọn trong `bff`: xóa `InvoiceClientProperties` và `@ConfigurationPropertiesScan`; bỏ `spring-boot-starter-validation` (chỉ phục vụ record đó) và `spring-boot-starter-restclient` (nay đến qua `common-http`); thêm `implementation(project(":libs:common-http"))`.

Hệ quả timeout: vì đặt toàn cục (`spring.http.clients.*`) nên route gateway `/api/invoice/**` cũng chịu 2s/5s.

Tests: skip until commit 53.

## Implementation (commit 16)

Thêm 3 file vào `libs/common-http` (không đổi dependency, không đổi `bff`):

```java
// libs/common-http/src/main/java/com/einvoice/common/http/HttpClientLoggingInterceptor.java
public class HttpClientLoggingInterceptor implements ClientHttpRequestInterceptor {

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        long start = System.nanoTime();
        try {
            ClientHttpResponse response = execution.execute(request, body);
            log.debug("HTTP CLIENT >> {} {} -> {} in {} ms",
                    request.getMethod(), request.getURI(), response.getStatusCode().value(), elapsedMillis(start));
            return response;
        } catch (IOException ex) {
            log.warn("HTTP CLIENT >> {} {} failed in {} ms: {}",
                    request.getMethod(), request.getURI(), elapsedMillis(start), ex.toString());
            throw ex;
        }
    }
}
```

```java
// CommonHttpAutoConfiguration.java
@AutoConfiguration
public class CommonHttpAutoConfiguration {

    @Bean
    RestClientHttpServiceGroupConfigurer httpClientLoggingConfigurer() {
        var interceptor = new HttpClientLoggingInterceptor();
        return groups -> groups.forEachClient((group, builder) -> builder.requestInterceptor(interceptor));
    }
}
```

```text
# libs/common-http/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports
com.einvoice.common.http.CommonHttpAutoConfiguration
```

"Ma thuật" nằm ở đâu:

1. `bff` phụ thuộc `common-http`, nên `AutoConfiguration.imports` được Boot đọc và bean `httpClientLoggingConfigurer` được đăng ký. Không dòng nào trong `bff` nhắc tới nó.
2. Khi dựng các group của `@ImportHttpServices` (commit 15), `HttpServiceProxyRegistryFactoryBean` lấy mọi bean `RestClientHttpServiceGroupConfigurer` (đã sắp theo order) và gọi từng cái. `forEachClient` chạy lambda cho builder của từng group (hiện chỉ `invoice`).
3. `builder.requestInterceptor(interceptor)` thêm interceptor vào danh sách của builder. Order mặc định `LOWEST_PRECEDENCE` nên chạy sau configurer của Boot (properties `HIGHEST_PRECEDENCE + 10`, customizer `0`).
4. Từ giờ mỗi `invoiceClient.getInvoice(...)` đi qua `intercept(...)`: đo thời gian quanh `execution.execute`, log, trả response nguyên vẹn (không đọc body).

Vì sao `RestClientHttpServiceGroupConfigurer` mà không `RestClientCustomizer`: xem Pitfall (C16) bên dưới. Vì sao DEBUG: dev đã bật `com.einvoice: debug`, prod im lặng. 4xx/5xx từ `invoice` vẫn DEBUG (là response, status nằm trong dòng); chỉ `IOException` mới WARN.

Mẫu dòng log (đọc từ code, chưa chạy): `DEBUG [<processId>] ... HttpClientLoggingInterceptor : HTTP CLIENT >> GET http://localhost:8081/invoices/1 -> 200 in 12 ms`. `processId` là id của `bff`.

Tests: skip until commit 53.

## Important code

- `libs/invoice-api/.../InvoiceClient.java`: hợp đồng.
- `services/bff/.../InvoiceClientConfig.java`: (C14) ba lớp nối nhau bằng tay; (C15) chỉ còn `@ImportHttpServices`.
- `libs/common-http/src/main/resources/einvoice-http.yaml`: (C15) timeout dùng chung.
- `services/bff/.../InvoiceController.java`: `.data()` bóc phong bì.
- `libs/common-http/.../HttpClientLoggingInterceptor.java` và `CommonHttpAutoConfiguration.java`: (C16) log lời gọi nội bộ.

## Common mistakes

- **Pitfall (C14): thiếu `-parameters` trong `libs/`.** Convention plugin `spring-library` không áp plugin Boot nên không bật `-parameters` như `spring-service`. Hệ quả: `@PathVariable String id` trong interface ở `libs/` không biết tên tham số, proxy lỗi lúc chạy (không báo lúc build). Cách sửa: luôn ghi tên tường minh, `@PathVariable("id")`. Controller trong `services/` thì không cần. Reviewer bắt được lỗi này ở vòng 1.
- **Pitfall (C14): `RestClient.Builder` là prototype.** Phải inject builder rồi gọi `.baseUrl()` trên bản của mình. Nếu tự giữ 1 builder dùng chung và sửa nó, cấu hình sẽ rò sang chỗ khác. `RestClient.create()` thì bỏ qua cấu hình Boot.
- **Pitfall (C14): `ResponseDto` trong chữ ký.** `libs/invoice-api` phải `api(project(":libs:common-web"))` (không `implementation`), vì kiểu này lộ ra ngoài interface; bên gọi cần thấy nó khi compile.
- **Pitfall (C14): `invoice` trả `String`.** Sẽ không có phong bì, `ResponseDto<InvoiceDto>` ở client parse hỏng.
- **Pitfall (C15): timeout theo group bị `bff` ghi đè.** (Từ đọc mã nguồn, chưa chạy thử.) Spring Cloud Gateway 5.1.0 (`GatewayServerMvcAutoConfiguration#gatewayRestClientCustomizer`) đăng ký 1 `RestClientCustomizer` gán `ClientHttpRequestFactory` toàn cục vào mọi builder. Boot áp customizer cho mọi group SAU property của group, nên `spring.http.serviceclient.invoice.read-timeout` bị bỏ qua mà không cảnh báo (`base-url` vẫn sống vì customizer chỉ đụng request factory). Cách tránh: đặt `spring.http.clients.connect-timeout` / `read-timeout` (toàn cục). Bean `HttpClientSettings` toàn cục dựng ra chính request factory mà gateway dùng, nên timeout tới cả group lẫn route gateway. Phải thử khi `bootRun` để chắc.
- **Pitfall (C15): mất fail-fast.** Commit 14 có `@NotNull URI baseUrl` nên thiếu URL thì app không khởi động. Với `spring.http.serviceclient.invoice.base-url` thiếu giá trị chỉ lỗi lúc gọi. Hiện an toàn nhờ default `${INVOICE_URL:http://localhost:8081}`.
- **Pitfall (C15): file import thắng file gọi nó** (bài commit 08, xem [03](03-configuration.md)). `einvoice-http.yaml` chỉ chứa key service không tự đặt (timeout). Biến OS như `SPRING_HTTP_CLIENTS_READ_TIMEOUT` vẫn thắng cả hai.
- **Pitfall (C15): `@ImportHttpServices` trong `libs/invoice-api` sẽ sai.** `invoice` cũng phụ thuộc lib đó và sẽ có client gọi chính nó. Annotation đặt ở bên dùng (`bff`).
- **Pitfall (C16): `RestClientCustomizer` sẽ log và buffer cả traffic gateway.** (Từ đọc mã nguồn, chưa chạy thử.) Boot áp `RestClientCustomizer` cho mọi group **và** bean `RestClient.Builder`; `restClientProxyExchange(RestClient.Builder ...)` của Gateway 5.1.0 dựng client proxy từ bean đó. Interceptor trên builder biến request thành `InterceptingClientHttpRequest` (kế thừa `AbstractBufferingClientHttpRequest`): giữ cả body trong RAM, proxy mất streaming, và route `/api/invoice/**` cũng bị log. `RestClientHttpServiceGroupConfigurer` chỉ chạm builder của group nên tránh được.
- **Pitfall (C16): interceptor sống sót khi gateway thay request factory.** Timeout (request factory) bị ghi đè (pitfall C15), còn interceptor nằm ở danh sách riêng nên không mất. Không cần `@Order`.
- **Pitfall (C16): không log body/header.** Body có dữ liệu hóa đơn/khách, header sau này có token. Chỉ log method, URI (kể cả query), status, ms.
- `invoice` tắt: lời gọi ném `ResourceAccessException` (connection refused), rơi vào `GlobalExceptionHandler` thành `500 ProblemDetail`. 4xx/5xx từ `invoice` thành `HttpClientErrorException`/`HttpServerErrorException`, cũng 500. Map đúng mã ở commit 24.
- Hai `processId` khác nhau cho 1 lời gọi (`bff` và `invoice`) tới commit 17.

## Interview questions

- HTTP Interface khác OpenFeign ở đâu? Proxy được sinh thế nào?
- `RestClient`, `RestClientAdapter`, `HttpServiceProxyFactory` mỗi cái làm gì?
- Vì sao `RestClient.Builder` inject chứ không `RestClient.create()`?
- Vì sao interface và DTO đặt trong lib mà không copy record?
- Vì sao `@PathVariable("id")` phải ghi tên trong lib?
- (C15) `@ImportHttpServices` kích hoạt những gì? Thiếu nó thì Boot có dựng proxy không?
- (C15) Vì sao timeout đặt ở `spring.http.clients.*` chứ không `spring.http.serviceclient.invoice.*` trong `bff`?

- (C16) `RestClientCustomizer` và `RestClientHttpServiceGroupConfigurer` khác nhau ở đâu? Vì sao dùng cái sau cho interceptor trong `bff`?
- (C16) Vì sao interceptor không mất khi gateway thay `ClientHttpRequestFactory`, còn timeout theo group thì mất?
- (C16) Vì sao log thành công ở DEBUG và không log body?

## Things I should remember

- Interface là hợp đồng, proxy là thứ chạy; không có class implement do mình viết.
- `-parameters` chỉ có ở module áp plugin Boot; lib phải ghi tên tường minh.
- Mỗi hop 1 phong bì: bóc `.data()` rồi để advice bọc lại.
- `RestClient` chỉ là động cơ, code nghiệp vụ gọi interface.
- (C15) Group `invoice` = tên trong annotation = khóa trong `spring.http.serviceclient.invoice.*`.
- (C15) Có gateway trong cùng service thì timeout phải toàn cục.
- (C16) Muốn chỉnh client của `@HttpExchange` mà không đụng gateway: dùng `RestClientHttpServiceGroupConfigurer`, không dùng `RestClientCustomizer`.
- (C16) Interceptor bọc lời gọi thật: thấy URL cuối, status, thời gian; ném lại `IOException`, không nuốt.

## Exercises

Gợi ý và đáp án (bạn không cần tự làm, chỉ để hiểu):

1. Bỏ `("id")` ở `@PathVariable` trong `InvoiceClient`, chạy `bff`, gọi `/api/invoices/42`. Lỗi gì, ở đâu? (Dự đoán: lỗi lúc gọi vì không resolve được tên tham số; thử để xác nhận.)
2. Đổi `INVOICE_URL=http://localhost:9999` rồi gọi lại. Log `bff` ghi exception gì?
3. So hai lệnh: `curl http://localhost:8080/api/invoices/42` và `curl http://localhost:8080/api/invoice/invoices/42`. `processId` và `data` khác/giống ra sao, vì sao?
4. (C15) Chạy `bff` với `INVOICE_URL=http://10.255.255.1:8081`, đo `time curl ...`. Mất bao lâu, log exception gì? Đổi `connect-timeout` thành `500ms` trong `einvoice-http.yaml` và thử lại. (C16) Dòng `HTTP CLIENT >> ... failed in N ms` ghi N xấp xỉ bao nhiêu?
5. (C15) Thêm `spring.http.serviceclient.invoice.read-timeout: 1ms` vào `application.yaml` của `bff`. Timeout có hiệu lực không? (Dự đoán từ pitfall: không. Thử để xác nhận.)
