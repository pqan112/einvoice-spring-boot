# Commit 12 — Response chung `ResponseDto` + advice tự bọc body

- **Commit:** (chờ commit)
- **Kiến thức:** [04 — Web layer, Implementation (commit 12)](../spring/04-web-layer.md#implementation-commit-12)

## Mục tiêu

Mọi response JSON của controller có chung 1 "phong bì" (envelope): `statusCode`, `message`, `processId`, `data`. Controller chỉ `return` dữ liệu thật, phong bì do 1 class trong lib `common-web` tự bọc. Tên commit tạm: `chore/setup: setup common response dto`. Tên thật theo diff: `feat/web: add common JSON envelope ResponseDto with auto-wrapping advice` (gợi ý).

Phạm vi so với NestJS: commit này = DTO của `8ea24ab` "setup common response dto" + phần tự bọc của `78e85b1` (interceptor). Roadmap kéo phần tự bọc lên sớm.

## Đã làm

- `libs/common-web/.../ResponseDto.java`: `record ResponseDto<T>(int statusCode, String message, String processId, T data)`.
- `libs/common-web/.../ResponseDtoAdvice.java`: `ResponseBodyAdvice<Object>` gắn `@RestControllerAdvice(basePackages = "com.einvoice")`; bọc body của controller vào `ResponseDto`.
- `CommonWebAutoConfiguration`: thêm `@Bean ResponseDtoAdvice` (mọi service servlet tự nhận, không sửa code service).
- `libs/common-web/build.gradle.kts`: thêm `implementation("org.springframework:spring-webmvc")` (BOM quản version).
- Test: `ResponseDtoAdviceTest` (mới), `CommonWebAutoConfigurationTest` (thêm kiểm bean), `invoice/.../ResponseEnvelopeTest` (mới), `bff/.../InvoiceRouteTest` (thêm kiểm body đúng `{}`).

## Quyết định

- **Không có `duration`** trong body: dòng log `HTTP >> end ... in N ms` đã có thời gian.
- **`message` = tên `HttpStatus`** (`OK`, `CREATED`); không làm enum `HttpMessage` như NestJS vì `UPDATED`/`DELETED` không phải HTTP status. Chờ controller thật cần (commit 20/22).
- **`processId` lấy từ MDC** (cùng nguồn với log), `null` nếu không có filter; không thêm annotation Jackson để ẩn.
- **Swagger vẫn hiện kiểu `T` thô**, chưa hiện phong bì (làm sau).
- **Bỏ qua** body `String`, `byte[]` (springdoc), `ResponseDto` (không bọc đôi), `ProblemDetail` (lỗi là commit 13).
- **Status** đọc từ `ServletServerHttpResponse` nên đúng cả với `@ResponseStatus` lẫn `ResponseEntity.status(...)`.
- **Bean khai trong auto-configuration**, kiểu trả về là class cụ thể có `@RestControllerAdvice` (`@Component` trong lib không được quét).
- **`Object`** trong `ResponseBodyAdvice<Object>` là kiểu thật (advice thấy mọi kiểu trả về); có comment giải thích.
- Không chọn: module `libs/common-dto` mới (1 consumer), class có setter, đọc `@ResponseStatus` từ `returnType` (sót `ResponseEntity`), request attribute cho `processId` (2 nguồn sự thật), bọc body `String`, advice toàn cục + kiểm `ErrorController`, 2 auto-config class, `OperationCustomizer` của springdoc (ngoài phạm vi).
- Gateway `bff` không bọc: route proxy copy byte, không qua message converter nên advice không chạy.

## Pitfall

- `ResponseBodyAdvice` chạy **sau khi chọn converter**. Body `String` đi qua `StringHttpMessageConverter`, `byte[]` (springdoc `/v3/api-docs`) đi qua `ByteArrayHttpMessageConverter`: nếu trả `ResponseDto` cho converter đó thì `ClassCastException`. Vì vậy `supports()` chỉ nhận converter Jackson.
- Advice cũng chạy với giá trị trả về của `@ExceptionHandler`, nên phải bỏ qua `ProblemDetail`.
- Tên converter Jackson trong Spring 7: `JacksonJsonHttpMessageConverter` (package `org.springframework.http.converter.json`, Jackson 3 = `tools.jackson`), không còn `MappingJackson2HttpMessageConverter`.
- `@Nullable` lấy từ `org.jspecify.annotations`.
- Phạm vi `basePackages = "com.einvoice"` loại controller của Boot (`/error`) và springdoc; đổi tên package gốc là advice ngừng chạy, không báo lỗi.

## Test

- `ResponseDtoAdviceTest` (MockMvc standalone + `ProcessIdLoggingFilter`): record được bọc, `processId` dài 36 ký tự; `ResponseEntity` 201 → `CREATED`; `String` giữ nguyên; `ProblemDetail` giữ nguyên (không có `data`); không bọc đôi (`doesNotHavePath("$.data.data")`).
- `CommonWebAutoConfigurationTest`: có bean `ResponseDtoAdvice` trong app servlet, không có ở app không web.
- `ResponseEnvelopeTest` (`invoice`, `@SpringBootTest`): controller echo trong `@TestConfiguration`; `processId` trong body bằng `[uuid]` trong log.
- `InvoiceRouteTest` (`bff`): body qua gateway đúng `{}` (không bọc). `OpenApiDocsTest` có sẵn là hồi quy: springdoc không bị bọc.
- Reviewer PASS ngay vòng đầu. Nhánh "status lạ" (`HttpStatus.resolve` trả `null` → message là số) chưa có test.

## Quan sát (how to see it running)

Chưa chạy `bootRun`. `invoice` chưa có controller nên chưa endpoint thật nào hiện phong bì (đến commit 14/20). Xem qua báo cáo test:

```text
./gradlew :libs:common-web:test :services:invoice:test
```

Mong đợi body của `GET /test/echo` trong `ResponseEnvelopeTest`:

```json
{"statusCode":200,"message":"OK","processId":"<uuid>","data":{"text":"hi"}}
```

(Đây là mô tả từ test, không phải output chạy thật.)

## Câu hỏi trong buổi

Không có câu hỏi kiến thức; bạn duyệt các mặc định (không `duration`, message theo `HttpStatus`, `processId` null khi không có MDC, Swagger để sau).
