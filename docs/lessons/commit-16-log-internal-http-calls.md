# Commit 16 — Log lời gọi HTTP nội bộ (`ClientHttpRequestInterceptor` trong `libs/common-http`)

- **Commit:** (chờ commit)
- **Kiến thức:** [05 — HTTP Interface client, Implementation (commit 16)](../spring/05-http-interface-client.md#implementation-commit-16)

## Mục tiêu

Mỗi lời gọi đi ra từ một client `@HttpExchange` (hiện là group `invoice` của `bff`) ghi đúng 1 dòng log: method, URL, status, thời gian. Code viết 1 lần trong `libs/common-http`, tự áp cho mọi group HTTP; service dùng lib không phải viết gì. Traffic proxy của gateway (`/api/invoice/**`) không bị log bởi interceptor này. Chưa truyền `processId` sang service đích (commit 17).

Tên tạm: `chore/setup: log internal HTTP calls`. Diff khớp (3 file mới, không sửa file cũ).

Đối chiếu NestJS `a329eb4`: `TcpLoggingInterceptor` log ở phía **server** (service nhận message TCP: "Start process / End process after Nms" kèm JSON tham số). Bản Spring log ở phía **client** (bên gọi). Phía server đã có `HandlerLoggingInterceptor` (commit 13); phần mới là góc nhìn của bên gọi: gồm cả thời gian mạng và thấy được lỗi kết nối.

## Đã làm

Ba file mới trong `libs/common-http`, không đổi `build.gradle.kts` (starter restclient đã có sẵn spring-web, autoconfigure, slf4j), không đổi `bff`/`invoice`:

- `src/main/java/com/einvoice/common/http/HttpClientLoggingInterceptor.java`: `ClientHttpRequestInterceptor`.
  - Thành công: DEBUG `HTTP CLIENT >> GET http://localhost:8081/invoices/1 -> 200 in 12 ms`.
  - `IOException` (connect refused, timeout): WARN `HTTP CLIENT >> GET <uri> failed in N ms: <ex.toString()>`, rồi ném lại nguyên exception (không nuốt, không stack trace).
  - Không đọc body, không in header.
- `src/main/java/com/einvoice/common/http/CommonHttpAutoConfiguration.java`: `@AutoConfiguration` với 1 `@Bean` kiểu `RestClientHttpServiceGroupConfigurer`; `groups.forEachClient((group, builder) -> builder.requestInterceptor(interceptor))`.
- `src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`: 1 dòng trỏ tới `CommonHttpAutoConfiguration` (cùng mẫu với `CommonWebAutoConfiguration` ở commit 11/13).

`./gradlew spotlessApply build` xanh (5s, báo cáo coder). Reviewer PASS, không finding. Chưa chạy `bootRun`: bạn tự chạy các lệnh ở mục Quan sát.

## Quyết định

- **Interceptor, không log ở controller.** Interceptor bọc đúng lời gọi thật nên thấy URL cuối (base URL + path), status và thời gian thật. Không chọn: log trong `InvoiceController` của `bff` (lặp ở mọi chỗ gọi); `ClientHttpRequestInitializer` (chỉ chạy trước lời gọi, không có status/thời gian); Micrometer observation (thuộc commit observability).
- **Đăng ký bằng `RestClientHttpServiceGroupConfigurer`, không phải `RestClientCustomizer`.** Đây là quyết định quan trọng nhất, xem Pitfall.
- **Không đặt `@Order`.** Mặc định `LOWEST_PRECEDENCE`, chạy sau configurer của Boot. Interceptor nằm ở danh sách riêng với request factory, nên bean gateway thay request factory (pitfall commit 15) không làm mất interceptor.
- **Auto-configuration trong lib**, không `@Bean` trong `bff` (mỗi service sau lại phải chép) và không `@Component` (service không quét package của lib).
- **Mức log (bạn duyệt):** thành công DEBUG như `HandlerLoggingInterceptor`; profile `dev` đã bật `com.einvoice: debug` (`einvoice-common-dev.yaml`), prod im lặng. Response 4xx/5xx vẫn DEBUG vì đó là response chứ không phải exception, status đã nằm trong dòng; lỗi sẽ được `GlobalExceptionHandler` log. NestJS dùng `Logger.log` (INFO): không chọn vì ồn ở prod.
- **Log URI đầy đủ có query string (bạn duyệt).** Hiện chưa có query nhạy cảm; nếu sau này có token trong query thì phải xem lại.
- **Không log body và header:** body chứa dữ liệu hóa đơn/khách, header sau này chứa token Keycloak. NestJS log `JSON.stringify(param)`: không theo.
- **Một instance interceptor dùng chung**: không có state, chỉ logger tĩnh.

## Pitfall

- **`RestClientCustomizer` sẽ làm hỏng gateway.** Boot áp mọi bean `RestClientCustomizer` cho mọi group HTTP **và** cho bean `RestClient.Builder` của Boot. `restClientProxyExchange(RestClient.Builder ...)` của Spring Cloud Gateway 5.1.0 dựng client proxy từ chính bean builder đó. Hậu quả nếu dùng customizer: (1) mọi request đi qua gateway bị log, (2) tệ hơn, `InterceptingClientHttpRequest` kế thừa `AbstractBufferingClientHttpRequest` nên giữ **toàn bộ body request trong RAM**, proxy mất tính streaming (hại khi sau này upload file qua gateway). `RestClientHttpServiceGroupConfigurer` chỉ chạm builder của từng group nên tránh được cả hai. (Từ đọc mã nguồn Spring Framework 7.1.0 / Boot 4.2.0 / Gateway 5.1.0, chưa chạy thử.)
- **Interceptor ≠ request factory.** Khác với timeout (pitfall commit 15, nằm ở request factory nên bị gateway ghi đè), interceptor là danh sách riêng nên sống sót.
- **Chỉ bắt `IOException`.** Exception không phải I/O (ví dụ lỗi mapping) không qua nhánh WARN; chúng nổi lên chỗ khác.
- **`processId` trong dòng log** đến miễn phí qua MDC (`%X{processId}`) vì `RestClient` blocking chạy trên thread của request. Id này là id của `bff`; `invoice` vẫn ghi id khác tới commit 17.

## Test (skip until commit 53)

Không có test (quyết định hoãn test tới commit 53–54).

## Quan sát (how to see it running)

Các lệnh dưới đây chưa được chạy trong phiên viết docs (chỉ có build xanh); bạn tự chạy. Chạy `invoice` (8081) và `bff` (8080) với profile `dev`.

1. `curl -s http://localhost:8080/api/invoices/1`: log `bff` có `DEBUG [<processId>] ... HttpClientLoggingInterceptor : HTTP CLIENT >> GET http://localhost:8081/invoices/1 -> 200 in N ms`; `processId` trùng với phong bì response.
2. `curl -s http://localhost:8080/api/invoice/invoices/1` (đường gateway): **không** có dòng `HTTP CLIENT`.
3. Dừng `invoice`, gọi lại `/api/invoices/1`: `WARN ... HTTP CLIENT >> GET http://localhost:8081/invoices/1 failed in N ms: ...ConnectException...`, sau đó là dòng log 5xx của `GlobalExceptionHandler`.

## Câu hỏi trong buổi

Không có câu hỏi kiến thức; bạn duyệt toàn bộ đề xuất của planner (DEBUG cho thành công, 5xx vẫn DEBUG, log URI đầy đủ có query).
