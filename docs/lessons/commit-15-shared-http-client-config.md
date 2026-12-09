# Commit 15 — Cấu hình HTTP client dùng chung (`@ImportHttpServices` + `libs/common-http`)

- **Commit:** (chờ commit)
- **Kiến thức:** [05 — HTTP Interface client, Implementation (commit 15)](../spring/05-http-interface-client.md#implementation-commit-15)

## Mục tiêu

Bỏ proxy dựng tay của commit 14. Dùng `@ImportHttpServices` để Spring Boot tự dựng proxy `InvoiceClient`, đọc base URL từ property, và áp timeout kết nối/đọc dùng chung từ lib mới `libs/common-http`. `GET /api/invoices/{id}` của `bff` chạy như cũ; điểm mới: gọi tới `invoice` đang tắt hoặc chậm sẽ lỗi sau thời gian giới hạn thay vì treo.

Tên tạm: `feat/config: shared HTTP service client config`. Diff khớp.

Đối chiếu NestJS `9b8e9ce`: `libs/configuration/src/lib/tcp.config.ts` (enum `TCP_SERVICES` + hàm `TcpProvider(name)` đọc `<NAME>_HOST/_PORT` từ env). Tên group `invoice` đóng vai `TCP_SERVICES.INVOICE_SERVICE`, cơ chế bind property của Boot đóng vai `TcpProvider`; bản Spring không phải viết factory. NestJS không có timeout.

## Đã làm

- Lib mới `libs/common-http` (`include("libs:common-http")` trong `settings.gradle.kts`):
  - `build.gradle.kts`: `api("org.springframework.boot:spring-boot-starter-restclient")`.
  - `src/main/resources/einvoice-http.yaml`: `spring.http.clients.connect-timeout: 2s`, `read-timeout: 5s`.
  - Chưa có class Java (commit 16 thêm interceptor log, commit 17 thêm header `processId`).
- `services/bff`:
  - `InvoiceClientConfig`: còn 1 annotation `@ImportHttpServices(group = "invoice", types = InvoiceClient.class)`, thân rỗng.
  - Xóa `InvoiceClientProperties`; bỏ `@ConfigurationPropertiesScan` khỏi `BffApplication`.
  - `application.yaml`: `spring.config.import` thành danh sách (`einvoice-common.yaml`, `einvoice-http.yaml`); thêm `spring.http.serviceclient.invoice.base-url: ${INVOICE_URL:http://localhost:8081}`; xóa khối `einvoice.clients.invoice`.
  - `build.gradle.kts`: thêm `project(":libs:common-http")`; bỏ `spring-boot-starter-restclient` (đến từ `common-http`) và `spring-boot-starter-validation` (chỉ để phục vụ `InvoiceClientProperties`).
- `./gradlew spotlessApply build` xanh (9s, báo cáo coder). Reviewer PASS, không finding. Chưa chạy `bootRun`.

## Quyết định

- **`@ImportHttpServices` đặt ở `bff`**, không phải auto-configuration trong `libs/invoice-api`: `invoice` cũng phụ thuộc `invoice-api` (lấy `InvoiceDto`), nên `invoice` sẽ có client gọi chính mình. Bên dùng khai báo client nào mình cần.
- **`types = InvoiceClient.class` tường minh**, không quét `basePackageClasses`: interface mới thêm sau không bị đăng ký ngầm.
- **Base URL qua `spring.http.serviceclient.invoice.base-url`**, dùng lại biến `INVOICE_URL` của route gateway nên `.env` không đổi. Đổi lại ta mất `@NotNull` fail-fast của commit 14 (xem Pitfall).
- **Timeout toàn cục (`spring.http.clients.*`), không theo group** (xem Pitfall). Hệ quả: route gateway `/api/invoice/**` cũng chịu timeout 2s/5s.
- **Giá trị 2s/5s** (bạn duyệt): gọi nội bộ trong localhost/Docker, connect quá 2s coi như service chết; 5s đọc chừa chỗ cho bước PDF sau này. Không đặt timeout thì `HttpClient` của JDK chờ vô hạn khi đọc, `invoice` treo sẽ giữ 1 thread của `bff`.
- **Lib `common-http` tạo ngay** (bạn duyệt), dù mới có YAML: spec commit, `.claude/rules/coding.md` và `libs/configuration` của NestJS đều đặt cấu hình client ở lib dùng chung. Tên `einvoice-http.yaml` (không phải `application.yaml`) để không đụng file của service, cùng mẫu với commit 08.
- **Gỡ `@ConfigurationPropertiesScan` và `starter-validation`** khỏi `bff` (bạn duyệt): không còn record cấu hình, không giữ code "để sau".

## Pitfall

- **Timeout theo group bị ghi đè trong `bff`** (từ đọc mã nguồn, chưa chạy thử). Spring Cloud Gateway 5.1.0 đăng ký `RestClientCustomizer` `gatewayRestClientCustomizer`, gán `ClientHttpRequestFactory` toàn cục cho mọi builder. Boot áp mọi `RestClientCustomizer` cho mọi group (order 0) SAU khi áp property của group (order `HIGHEST_PRECEDENCE + 10`), nên `spring.http.serviceclient.invoice.read-timeout` bị ghi đè im lặng. `base-url` thì sống sót vì customizer chỉ đụng request factory. Vì vậy timeout đặt ở `spring.http.clients.*`: bean `HttpClientSettings` toàn cục dựng ra chính request factory đó.
- **Mất fail-fast.** Commit 14 có `@NotNull URI baseUrl`: thiếu URL thì app không khởi động. Giờ thiếu `base-url` chỉ lỗi lúc gọi. Chấp nhận vì yaml có giá trị mặc định.
- **File import thắng file gọi nó** (bài commit 08): `einvoice-http.yaml` chỉ chứa key mà service không đặt (timeout). Biến môi trường OS vẫn thắng, ví dụ `SPRING_HTTP_CLIENTS_READ_TIMEOUT=1ms`.

## Test (skip until commit 53)

Không có test (quyết định hoãn test tới commit 53–54).

## Quan sát (how to see it running)

Các lệnh dưới đây chưa được chạy trong phiên viết docs (chỉ có build xanh); bạn tự chạy.

1. `./gradlew :services:invoice:bootRun` và `./gradlew :services:bff:bootRun`; `curl -s http://localhost:8080/api/invoices/42` trả phong bì như commit 14 (proxy giờ do `@ImportHttpServices` dựng).
2. Connect timeout: dừng `bff`, chạy lại với `INVOICE_URL=http://10.255.255.1:8081` (IP không định tuyến); `time curl -s http://localhost:8080/api/invoices/42` trả 500 `ProblemDetail` sau khoảng 2s, log có `ResourceAccessException` do `HttpConnectTimeoutException`.
3. Read timeout: chạy `bff` với `SPRING_HTTP_CLIENTS_READ_TIMEOUT=1ms`; lời gọi lỗi `ResourceAccessException` / `HttpTimeoutException` (chứng tỏ biến OS thắng yaml được import).
4. Tùy chọn: `./gradlew -q :services:bff:dependencies --configuration runtimeClasspath` rồi tìm `restclient`: starter đến qua `:libs:common-http`.

## Câu hỏi trong buổi

Không có câu hỏi kiến thức; bạn duyệt các đề xuất của planner (tạo lib ngay, timeout 2s/5s toàn cục, gỡ validation).
