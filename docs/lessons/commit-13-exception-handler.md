# Commit 13 — Exception handler toàn cục (ProblemDetail + processId) + interceptor log controller method

- **Commit:** (chờ commit)
- **Kiến thức:** [04 — Web layer, Implementation (commit 13)](../spring/04-web-layer.md#implementation-commit-13)

## Mục tiêu

Mọi lỗi của service servlet (`invoice`, `bff`) ra thành 1 body `ProblemDetail` (RFC 9457, `application/problem+json`) có kèm `processId` của request; lỗi được log đúng 1 lần cùng `processId`. Thêm 1 `HandlerInterceptor` log "controller method nào xử lý request". Tất cả nằm trong `libs/common-web`, nạp bằng `CommonWebAutoConfiguration`; service không sửa dòng nào.

Tên tạm: `chore/setup: setup exception handler and logging interceptor`. Diff khớp tên tạm; gợi ý message rõ hơn: `feat/web: add global exception handler with ProblemDetail and handler logging interceptor`.

Phạm vi so với NestJS: commit `78e85b1` "setup interceptor and filter" (phần filter bắt lỗi `all-exceptions.filter.ts`; phần interceptor bọc success đã kéo lên commit 12).

Ngoài phạm vi: exception nghiệp vụ (commit 20), map lỗi service phía sau sang 502/503 (commit 24), truyền `processId` sang `invoice` (commit 17), cấu hình validation.

## Đã làm

- `libs/common-web/.../GlobalExceptionHandler.java` (mới): `@RestControllerAdvice`, `extends ResponseEntityExceptionHandler`. Thêm `@ExceptionHandler(Exception.class)` -> 500 không `detail`; override `handleExceptionInternal` (log) và `createResponseEntity` (gắn `processId`).
- `libs/common-web/.../HandlerLoggingInterceptor.java` (mới): `HandlerInterceptor`, log DEBUG `HANDLER >> Bean#method in N ms`, chỉ với `HandlerMethod`.
- `CommonWebAutoConfiguration`: thêm `@Bean GlobalExceptionHandler` và `@Bean WebMvcConfigurer` đăng ký interceptor.
- `ResponseDtoAdvice`: chỉ sửa Javadoc (trỏ tới `GlobalExceptionHandler`), không đổi logic.
- Không đổi `build.gradle.kts`, không đổi YAML, không thêm dependency.

## Quyết định

- **Body lỗi = `ProblemDetail` + property `processId` ở cấp trên cùng**, không bọc `ResponseDto` như NestJS (`all-exceptions.filter.ts`). Lý do: chuẩn RFC; Spring MVC đã tự dựng `ProblemDetail` cho lỗi của nó; `.claude/rules/coding.md` đã yêu cầu; `ResponseDtoAdvice` (commit 12) đã chừa sẵn.
- **Kế thừa `ResponseEntityExceptionHandler`:** lớp cha đã map ~20 exception của Spring MVC (404, 405, 415, 400...). Mình chỉ thêm 1 handler `Exception` làm lưới đỡ cuối. Spring chọn handler theo kiểu exception gần nhất nên các lỗi cụ thể vẫn thắng.
- **Advice toàn cục, KHÔNG `basePackages`** (khác `ResponseDtoAdvice`): URL không có handler (404) và route gateway của `bff` có handler type `null`; `HandlerTypePredicate` trả `false` với `null` khi có `basePackages`, lỗi sẽ rơi về `/error` của Boot.
- **500 không lộ chi tiết:** body chỉ có `type/title/status/instance/processId`; tên class, message, stack chỉ nằm trong log.
- **Log ở 1 chỗ** (`handleExceptionInternal`): 5xx = ERROR kèm stack, 4xx = WARN 1 dòng (status, tên exception, message), không in URI (dòng `HTTP >> end` của filter đã có URI + cùng `processId`).
- **Interceptor ở DEBUG, chỉ `HandlerMethod`:** bổ sung đúng thứ filter không biết (tên controller method); prod vẫn 1 dòng INFO mỗi request. Route gateway và static resource không có tên method đáng log.
- **Đăng ký bằng `@Bean` trong `CommonWebAutoConfiguration`** (`@Component` trong lib không được quét). Interceptor đăng ký qua `WebMvcConfigurer` ẩn danh.
- **Không bật `spring.mvc.problemdetails.enabled`:** handler của Boot tự lùi khi đã có `ResponseEntityExceptionHandler` của mình.
- **Không có route ném lỗi tạm** để quan sát (bạn duyệt: xem bằng `curl`).
- **Giữ field `instance`** (đường dẫn request) Spring tự điền.
- Không chọn: body kiểu `ResponseDto` cho lỗi; advice thường tự viết handler cho từng exception; log trong từng handler; interceptor ở INFO; đọc `BEST_MATCHING_HANDLER_ATTRIBUTE` trong filter; `basePackages` cho advice này.

## Pitfall

- `@RestControllerAdvice(basePackages = ...)` không áp cho handler có type `null` (static resource 404, `HandlerFunction` của gateway): lỗi rơi về JSON mặc định của Boot (`/error`), không có `processId`.
- Property của `ProblemDetail` ra JSON **cấp trên cùng** (`"processId": "..."`) nhờ mixin Jackson của Boot (`ProblemDetailJacksonMixin`), không nằm trong `properties`. `detail` null thì bị bỏ.
- `ResponseDtoAdvice` (`basePackages = "com.einvoice"`) cũng áp cho package của `GlobalExceptionHandler`, nhưng trả `ProblemDetail` nguyên vẹn nên không bọc đôi.
- `ResponseEntityExceptionHandler` có field `logger` kiểu commons-logging (protected); class này dùng logger SLF4J riêng (`log`) để khỏi lẫn.
- Handler `Exception.class` + lớp cha: không bị "mơ hồ" vì Spring chọn exception gần nhất, nhưng lớp cha có `handleException` là `final`; mình không override nó mà override `handleExceptionInternal`.
- `afterCompletion` của interceptor nhận `ex = null` khi advice đã xử lý exception, nên interceptor không log lỗi (advice làm việc đó).

## Test (hoãn tới commit 53)

hoãn tới commit 53.

## Quan sát (how to see it running)

**Chưa ai chạy.** `bootRun` chưa được chạy trong phiên này; chỉ có `./gradlew build` xanh (báo cáo của coder). Các lệnh dưới đây là kiểm tra bạn tự làm; kết quả mong đợi suy ra từ đọc mã nguồn, chưa quan sát thật. Kiểm tra 5 (đường 500) là **dự đoán**: jar gateway không có source nên chưa xác minh gateway có tự trả lỗi hay ném exception lên.

Chạy 2 service: `./gradlew :services:invoice:bootRun` (8081) và `./gradlew :services:bff:bootRun` (8080).

1. `curl -i http://localhost:8081/xyz` -> mong đợi `404`, `Content-Type: application/problem+json`, body kiểu `{"type":"about:blank","title":"Not Found","status":404,"detail":"No static resource xyz.","instance":"/xyz","processId":"<uuid>"}`. Log `invoice`: dòng WARN cùng `[uuid]` + dòng `HTTP >> end GET /xyz -> 404`.
2. `curl -i http://localhost:8080/api/invoice/xyz` -> cùng body, proxy từ `invoice` (`processId` là của `invoice`; log `bff` có uuid khác, nối id là commit 17).
3. `curl -i http://localhost:8080/api/xyz` -> 404 `ProblemDetail` do chính `bff` tạo (chứng minh advice toàn cục).
4. `curl -i -X DELETE http://localhost:8081/v3/api-docs` -> `405` `ProblemDetail` (exception Spring MVC khác, qua lớp cha).
5. Tắt `invoice`, `curl -i http://localhost:8080/api/invoice/v3/api-docs` -> dự đoán `500`, body chỉ `type/title/status/instance/processId` (không có "Connection refused"), log `bff` ERROR kèm stack. Nếu thấy khác, ghi lại điều thấy, **không** thêm route ném lỗi.
6. Mở `http://localhost:8080/api/swagger-ui.html` (profile `dev`) -> dòng DEBUG `HANDLER >> OpenApiWebMvcResource#openapiJson in N ms`.

Response thành công không đổi (JSON của springdoc vẫn không bị bọc).

Trạng thái review: reviewer PASS vòng đầu, không có finding. Ghi chú nhỏ của reviewer: dòng WARN 4xx log `ex.getMessage()`; với lỗi parse JSON message có thể chứa 1 phần nội dung request (plan chọn có chủ ý, xem lại nếu nội dung nhạy cảm).

## Câu hỏi trong buổi

Không có câu hỏi kiến thức; bạn duyệt toàn bộ mặc định của planner (không route ném lỗi tạm, 4xx = WARN, interceptor DEBUG, giữ `instance`).
