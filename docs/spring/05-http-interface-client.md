# 05 — HTTP Interface client (`@HttpExchange`)

Doc này được mở rộng qua nhiều commit. Phần nào do commit nào thêm thì ghi rõ ở tiêu đề.

- Commit 14: gọi `invoice` từ `bff` bằng `@HttpExchange`, tự dựng proxy bằng tay.
- Commit 15 (chưa làm): đổi sang `@ImportHttpServices` + `spring.http.serviceclient.*`, thêm timeout.
- Commit 16, 17 (chưa làm): log lời gọi nội bộ, chuẩn hóa request/response, truyền `processId`.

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
- **`-parameters`:** cờ của trình biên dịch Java giữ lại tên tham số (`id`) trong file `.class`. Thiếu cờ này Spring không biết tham số tên gì nếu bạn không ghi tên trong annotation. Xem pitfall bên dưới.

## What I learned

- (C14) Nối 3 lớp bằng tay: `RestClient.Builder` → `RestClientAdapter` → `HttpServiceProxyFactory` → proxy của `InvoiceClient`. Hiểu phần này rồi thì `@ImportHttpServices` ở commit 15 chỉ là Boot làm hộ.
- (C14) Interface đặt trong lib, DTO là `record`: bên phục vụ trả `InvoiceDto`, bên gọi đọc `InvoiceDto`. Không có 2 bản sao.
- (C14) Mỗi hop có phong bì (`ResponseDto`) riêng. `invoice` bọc, `bff` bóc `.data()` rồi bọc lại bằng `processId` của `bff`.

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

## Important code

- `libs/invoice-api/.../InvoiceClient.java`: hợp đồng.
- `services/bff/.../InvoiceClientConfig.java`: ba lớp nối nhau.
- `services/bff/.../InvoiceController.java`: `.data()` bóc phong bì.

## Common mistakes

- **Pitfall (C14): thiếu `-parameters` trong `libs/`.** Convention plugin `spring-library` không áp plugin Boot nên không bật `-parameters` như `spring-service`. Hệ quả: `@PathVariable String id` trong interface ở `libs/` không biết tên tham số, proxy lỗi lúc chạy (không báo lúc build). Cách sửa: luôn ghi tên tường minh, `@PathVariable("id")`. Controller trong `services/` thì không cần. Reviewer bắt được lỗi này ở vòng 1.
- **Pitfall (C14): `RestClient.Builder` là prototype.** Phải inject builder rồi gọi `.baseUrl()` trên bản của mình. Nếu tự giữ 1 builder dùng chung và sửa nó, cấu hình sẽ rò sang chỗ khác. `RestClient.create()` thì bỏ qua cấu hình Boot.
- **Pitfall (C14): `ResponseDto` trong chữ ký.** `libs/invoice-api` phải `api(project(":libs:common-web"))` (không `implementation`), vì kiểu này lộ ra ngoài interface; bên gọi cần thấy nó khi compile.
- **Pitfall (C14): `invoice` trả `String`.** Sẽ không có phong bì, `ResponseDto<InvoiceDto>` ở client parse hỏng.
- `invoice` tắt: lời gọi ném `ResourceAccessException` (connection refused), rơi vào `GlobalExceptionHandler` thành `500 ProblemDetail`. 4xx/5xx từ `invoice` thành `HttpClientErrorException`/`HttpServerErrorException`, cũng 500. Map đúng mã ở commit 24.
- Hai `processId` khác nhau cho 1 lời gọi (`bff` và `invoice`) tới commit 17.

## Interview questions

- HTTP Interface khác OpenFeign ở đâu? Proxy được sinh thế nào?
- `RestClient`, `RestClientAdapter`, `HttpServiceProxyFactory` mỗi cái làm gì?
- Vì sao `RestClient.Builder` inject chứ không `RestClient.create()`?
- Vì sao interface và DTO đặt trong lib mà không copy record?
- Vì sao `@PathVariable("id")` phải ghi tên trong lib?

## Things I should remember

- Interface là hợp đồng, proxy là thứ chạy; không có class implement do mình viết.
- `-parameters` chỉ có ở module áp plugin Boot; lib phải ghi tên tường minh.
- Mỗi hop 1 phong bì: bóc `.data()` rồi để advice bọc lại.
- `RestClient` chỉ là động cơ, code nghiệp vụ gọi interface.

## Exercises

Gợi ý và đáp án (bạn không cần tự làm, chỉ để hiểu):

1. Bỏ `("id")` ở `@PathVariable` trong `InvoiceClient`, chạy `bff`, gọi `/api/invoices/42`. Lỗi gì, ở đâu? (Dự đoán: lỗi lúc gọi vì không resolve được tên tham số; thử để xác nhận.)
2. Đổi `INVOICE_URL=http://localhost:9999` rồi gọi lại. Log `bff` ghi exception gì?
3. So hai lệnh: `curl http://localhost:8080/api/invoices/42` và `curl http://localhost:8080/api/invoice/invoices/42`. `processId` và `data` khác/giống ra sao, vì sao?
