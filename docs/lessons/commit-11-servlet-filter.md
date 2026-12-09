# Commit 11 — Servlet filter: processId (MDC) + log request, nạp tự động từ common-web

- **Commit:** (chờ commit)
- **Kiến thức:** [Thuật ngữ](../spring/04-web-layer.md#thuật-ngữ-đọc-trước) · [So sánh NestJS](../spring/04-web-layer.md#so-sánh-với-bản-nestjs) · [Implementation (commit 11)](../spring/04-web-layer.md#implementation-commit-11) · [Important code](../spring/04-web-layer.md#important-code) · [Common mistakes](../spring/04-web-layer.md#common-mistakes) · [Q: Spring có UUID v7 không?](../spring/04-web-layer.md#q-spring-có-uuid-v7-không-câu-hỏi-của-bạn-trong-buổi-học)

## Mục tiêu

- Mỗi request vào 1 service có `processId` riêng (UUID) trong MDC; mọi dòng log của request mang `[processId]`.
- Log đầu và cuối request: `HTTP >> start ...` (DEBUG), `HTTP >> end METHOD URI -> STATUS in N ms` (INFO).
- Code nằm 1 chỗ ở `libs/common-web`, mọi service servlet nhận tự động, không sửa service.
- Tên tạm `setup servlet filter` giữ nguyên; diff đúng là 1 servlet filter + auto-configuration. NestJS tương ứng: `803368e` "setup middleware".

## Đã làm

- `libs/common-web/src/main/java/com/einvoice/common/web/ProcessIdLoggingFilter.java`: `OncePerRequestFilter`; `UUID.randomUUID()` vào MDC key `processId`; log start/end; nhánh exception log ERROR `failed` rồi ném lại; `finally` xoá MDC.
- `libs/common-web/src/main/java/com/einvoice/common/web/CommonWebAutoConfiguration.java`: `@AutoConfiguration` + `@ConditionalOnWebApplication(SERVLET)`, bean `FilterRegistrationBean` order `HIGHEST_PRECEDENCE + 10`.
- `libs/common-web/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`: bật auto-configuration.
- `libs/common-web/src/main/resources/einvoice-common.yaml`: `logging.pattern.level: "%5p [%X{processId:-}]"`.
- `libs/common-web/build.gradle.kts`: `spring-boot-autoconfigure`, `spring-web`, `slf4j-api`, `compileOnly` `jakarta.servlet-api`; test: `spring-boot-starter-webmvc`, `spring-boot-starter-webmvc-test`. Không thư viện ngoài.
- Test mới: `ProcessIdLoggingFilterTest`, `CommonWebAutoConfigurationTest` (common-web), `RequestLoggingTest` (invoice).

## Quyết định

- **Auto-configuration trong lib**, không `@Component` (service không quét package lib), không `@Import` từng service, không copy filter, không bean `Filter` trần (không có thứ tự rõ).
- **Order `HIGHEST_PRECEDENCE + 10`:** sau CharacterEncoding/Forwarded, trước RequestContext (-105) và Security (-100), để request bị 401 ở commit 31 vẫn có id và được log.
- **UUID v4, không v7:** JDK 25 và Spring chỉ cho v4; v7 cần thư viện hoặc ~15 dòng; id log không cần sắp theo thời gian ([Q](../spring/04-web-layer.md#q-spring-có-uuid-v7-không-câu-hỏi-của-bạn-trong-buổi-học)).
- **Không có header `X-Process-Id` trong response:** commit 12 đưa id vào body như NestJS; gateway có thể nhân đôi header.
- **Start ở DEBUG, end ở INFO:** INFO cả hai thì log prod gấp đôi.
- **Mỗi service id riêng, không tin `X-Process-Id` client gửi** (`bff` công khai); truyền id giữa service ở commit 17.
- **Không log body, không log query string** (dữ liệu cá nhân, token).
- **Loại:** `HandlerInterceptor` (bỏ sót request bị Security từ chối), `CommonsRequestLoggingFilter` (không id/duration), `logging.pattern.correlation` (của tracing), request attribute như NestJS (không ai đọc).
- **Nhánh lỗi log ERROR** (plan chưa ghi level).

## Pitfall

- `@Component` trong lib không được service quét: filter im lặng không chạy.
- Phải `MDC.remove` trong `finally`: Tomcat dùng lại thread, không xoá thì request sau mang id cũ.
- In MDC dùng `logging.pattern.level`, không phải `logging.pattern.correlation`.
- Reviewer lần đầu FAIL: `RequestLoggingTest` chỉ kiểm message, không kiểm `[uuid]`; đã sửa bằng regex `\[[0-9a-f-]{36}\].*HTTP >> end GET /v3/api-docs -> 200`.

## Test

- `ProcessIdLoggingFilterTest`: UUID hợp lệ trong MDC khi chain chạy, sạch sau đó; 2 request 2 id khác nhau; log end có status; chain ném exception thì log `failed`, ném lại, MDC sạch.
- `CommonWebAutoConfigurationTest`: app servlet có `FilterRegistrationBean` order `MIN + 10`; app không web thì không có.
- `RequestLoggingTest` (`invoice`): `@SpringBootTest` + `MockMvcTester` + `OutputCaptureExtension`, kiểm có `[uuid]` và dòng end.
- `./gradlew build` xanh; reviewer PASS sau 1 vòng sửa. Chưa chạy `bootRun` trong phiên này.

## Quan sát

```bash
./gradlew :services:invoice:bootRun     # terminal 1
./gradlew :services:bff:bootRun         # terminal 2
curl http://localhost:8080/api/invoice/v3/api-docs
# mỗi service log dòng có [uuid] riêng, ví dụ:
# DEBUG [uuid] ... HTTP >> start GET /v3/api-docs   (chỉ ở profile dev)
#  INFO [uuid] ... HTTP >> end GET /v3/api-docs -> 200 in N ms
```

Dòng `start` chỉ hiện ở `dev` (`com.einvoice` = debug). `bff` và `invoice` ghi 2 uuid khác nhau cho cùng 1 lời gọi (đúng thiết kế tới commit 17).

## Câu hỏi trong buổi

- Spring có UUID v7 không? [trả lời](../spring/04-web-layer.md#q-spring-có-uuid-v7-không-câu-hỏi-của-bạn-trong-buổi-học) (chưa kiểm mã nguồn Spring 7)
