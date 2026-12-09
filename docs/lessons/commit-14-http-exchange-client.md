# Commit 14 — Gọi invoice từ bff bằng `@HttpExchange`

- **Commit:** (chờ commit)
- **Kiến thức:** [05 — HTTP Interface client, Implementation (commit 14)](../spring/05-http-interface-client.md#implementation-commit-14)

## Mục tiêu

`bff` có lời gọi nội bộ thật đầu tiên: `GET /api/invoices/{id}` ở `bff` gọi `GET /invoices/{id}` ở `invoice` qua interface `@HttpExchange` chạy trên `RestClient`. Proxy được dựng bằng tay (`HttpServiceProxyFactory`) để thấy cách nó hoạt động; commit 15 đổi sang `@ImportHttpServices`.

Tên tạm: `feat/http-client: call invoice service from bff with HttpExchange`. Diff khớp.

Đối chiếu NestJS `ef3130c`: `ClientProxy.send('get_invoice', 1)` qua TCP (`apps/bff`) tới `@MessagePattern('get_invoice')` (`apps/api`). Spring không có transport TCP kiểu đó, nên dùng HTTP.

## Đã làm

- Lib mới `libs/invoice-api` (`include("libs:invoice-api")`): interface `InvoiceClient` (`@HttpExchange("/invoices")`, `@GetExchange("/{id}")`) và record `InvoiceDto(String id, String data)`.
- `services/invoice`: `InvoiceController` (`GET /invoices/{id}`, trả `InvoiceDto`, `data = "Invoice data: " + id`); dependency `libs:invoice-api`.
- `services/bff`:
  - `InvoiceClientConfig`: `RestClient.Builder` -> `RestClientAdapter` -> `HttpServiceProxyFactory` -> bean `InvoiceClient`.
  - `InvoiceClientProperties` (record, `einvoice.clients.invoice.base-url`), `@ConfigurationPropertiesScan` trên `BffApplication`, key mới trong `application.yaml`.
  - `InvoiceController` (`GET /api/invoices/{id}`, trả `invoiceClient.getInvoice(id).data()`).
  - Dependency: `libs:invoice-api`, `spring-boot-starter-restclient`, `spring-boot-starter-validation`.
- Không test, không thêm vào `.env.example` (`INVOICE_URL` đã có), không đổi route gateway.
- `./gradlew spotlessApply build` xanh (16s, báo cáo coder). Reviewer PASS vòng 2.

## Quyết định

- **HTTP + `@HttpExchange`**, không OpenFeign, không `RestClient` trong code nghiệp vụ, không gRPC.
- **Hợp đồng trong lib `libs/invoice-api`** (bạn duyệt, kể cả tên lib): 2 service dùng chung DTO nên đúng luật "lib khi ≥ 2 service dùng". Không copy record, không để controller `implements` interface.
- **Proxy dựng tay** ở commit 14; `@ImportHttpServices` + `spring.http.serviceclient.*` ở commit 15.
- **Inject `RestClient.Builder` của Boot**, không `RestClient.create()`.
- **`InvoiceClientProperties` là tạm** (commit 15 xóa); không `@Value`.
- **Mỗi hop 1 phong bì:** client trả `ResponseDto<InvoiceDto>`; `bff` bóc `.data()` và để advice của `bff` bọc lại bằng `processId` của `bff`. Không trả `String` như NestJS, không chuyển nguyên phong bì `invoice`.
- **Path `GET /api/invoices/{id}`** (bạn duyệt), khác route gateway `/api/invoice/**`. Hai đường tới `invoice`: gateway (byte, phong bì `invoice`) và `HttpExchange` (phong bì `bff`).
- **Khai tường minh** `spring-boot-starter-restclient` và `spring-boot-starter-validation` ở `bff` dù đã đến gián tiếp qua gateway.
- Không làm: map lỗi (24), timeout (15), log lời gọi (16), truyền `processId`/chuẩn phong bì (17). Hai `processId` khác nhau tới commit 17.
- Không chọn: OpenFeign, gRPC, `RestClient.create()`, `@Value`, `@ImportHttpServices` ngay, interface + DTO trong `bff`.

## Pitfall

- **Lib `spring-library` không có `-parameters`:** interface ở `libs/` phải ghi `@PathVariable("id")`. Không ghi thì proxy không biết tên tham số. Reviewer bắt ở vòng 1; controller ở `services/` không bị.
- **`RestClient.Builder` là prototype bean:** inject và sửa bản của mình, không giữ builder dùng chung.
- `invoice` tắt -> `ResourceAccessException` -> `bff` trả 500 `ProblemDetail` (chưa 502/503, commit 24).

## Quan sát (how to see it running)

**Chưa ai chạy `curl`.** Chỉ có build xanh (báo cáo coder). Các lệnh dưới đây bạn tự chạy; kết quả là mong đợi, không phải đã quan sát.

Chạy 2 service: `./gradlew :services:invoice:bootRun` (8081) và `./gradlew :services:bff:bootRun` (8080).

1. `curl http://localhost:8080/api/invoices/42` -> `{"statusCode":200,"message":"OK","processId":"<id của bff>","data":{"id":"42","data":"Invoice data: 42"}}`.
2. `curl http://localhost:8080/api/invoice/invoices/42` (gateway) -> cùng `data`, nhưng `processId` là của `invoice`.
3. Log `invoice`: `HTTP >> end GET /invoices/42 -> 200` với `[processId]` khác `bff` (nối id ở commit 17).
4. Tắt `invoice`, gọi lại (1) -> 500 `ProblemDetail`, log `bff` ERROR có `ResourceAccessException` (connection refused).
5. Swagger `http://localhost:8080/api/swagger-ui.html`: spec `bff` và spec `invoice` đều liệt kê `GET /invoices/{id}`.

## Câu hỏi trong buổi

Không có câu hỏi kiến thức; bạn duyệt toàn bộ đề xuất của planner (lib `invoice-api`, path `/api/invoices/{id}`, tên lib). Phần giải thích nằm trong [doc 05](../spring/05-http-interface-client.md).
