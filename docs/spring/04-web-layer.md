# Web layer (tầng web)

> Commit 09 tạo doc này: tài liệu OpenAPI với springdoc, Swagger UI, test web bằng `MockMvcTester`. Commit 10 thêm gateway (Spring Cloud Gateway Server WebMVC), header forwarded, danh sách spec ở Swagger UI của `bff`. Commit 11 thêm servlet filter gắn `processId` (MDC) và log request, nạp tự động từ `libs/common-web`. Commit 12 thêm response chung `ResponseDto` + advice tự bọc body JSON. Commit 13 thêm xử lý lỗi toàn cục (`GlobalExceptionHandler`, `ProblemDetail` + `processId`) và `HandlerInterceptor` log controller method.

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
- **(commit 11) Servlet filter:** đoạn code chạy **trước và sau** mọi request, nằm ngoài Spring MVC (trước `DispatcherServlet`). Giống bảo vệ ở cổng toà nhà: ghi giờ vào, cho đi tiếp, ghi giờ ra. Là chuẩn Jakarta Servlet (`jakarta.servlet.Filter`), không riêng Spring.
- **(commit 11) `OncePerRequestFilter`:** lớp cha của Spring cho filter, đảm bảo chạy đúng 1 lần mỗi request (request bị forward nội bộ không chạy lại). Mình chỉ viết method `doFilterInternal`.
- **(commit 11) Filter chain / `chain.doFilter(request, response)`:** các filter xếp thành dây chuyền. Gọi `chain.doFilter` nghĩa là "cho request đi tiếp tới filter kế, cuối cùng tới controller". Code trước dòng này chạy lúc request đi vào, code sau dòng này chạy lúc response đi ra. Không gọi thì request dừng tại filter.
- **(commit 11) MDC (Mapped Diagnostic Context):** 1 "bảng ghi chú" của SLF4J gắn với **thread hiện tại**: `MDC.put("processId", ...)`. Mẫu log (pattern) đọc được giá trị đó bằng `%X{processId}`, nên mọi dòng log trong cùng request tự mang id, không cần truyền id qua tham số. Giống dán nhãn lên khay của khách: mọi món trên khay đều biết của ai.
- **(commit 11) Thread pool của Tomcat:** Tomcat không tạo thread mới mỗi request mà tái dùng thread cũ. Vì MDC gắn với thread, quên xoá thì request sau thừa hưởng `processId` cũ. Vì vậy phải `MDC.remove` trong `finally`.
- **(commit 11) Auto-configuration + file `.imports`:** class `@AutoConfiguration` mà Spring Boot tự nạp khi app khởi động, nếu tên class có trong file `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` của một jar trên classpath. Đây là cơ chế starter dùng (xem [01](01-architecture-and-communication.md)). Cần vì service chỉ quét package của chính nó (`com.einvoice.invoice`), không thấy `@Component` nằm trong lib `com.einvoice.common.web`.
- **(commit 11) `@ConditionalOnWebApplication(type = SERVLET)`:** điều kiện: chỉ nạp config này khi app là web servlet. App không phải web (ví dụ service chỉ chạy Kafka) thì bỏ qua.
- **(commit 11) `FilterRegistrationBean`:** bean "hồ sơ đăng ký" của 1 filter với Tomcat: cho phép đặt **thứ tự** (`setOrder`), URL áp dụng... Khai báo bean `Filter` trần cũng chạy, nhưng không đặt được thứ tự rõ ràng.
- **(commit 11) Filter order (thứ tự filter):** số nhỏ chạy trước. `Ordered.HIGHEST_PRECEDENCE` = `Integer.MIN_VALUE` = chạy đầu tiên. Filter chạy sớm thấy mọi thứ phía sau, kể cả request bị Spring Security từ chối.
- **(commit 11) `UUID` v4 / v7:** mã định danh 128 bit. v4 hoàn toàn ngẫu nhiên; v7 bắt đầu bằng thời gian nên sắp xếp được theo thời gian. JDK `UUID.randomUUID()` chỉ cho v4.
- **(commit 11) `OutputCaptureExtension` / `CapturedOutput`:** extension JUnit của Spring Boot bắt mọi thứ in ra console (log) trong test để kiểm bằng AssertJ.
- **(commit 12) Envelope (phong bì):** khung JSON bọc quanh dữ liệu thật, mọi response có cùng dạng: `{"statusCode":200,"message":"OK","processId":"...","data":{...}}`. Giống thư gửi bưu điện: nội dung thay đổi, phong bì (người gửi, mã vận đơn) luôn cùng dạng.
- **(commit 12) `ResponseBodyAdvice`:** interface của Spring MVC cho phép chặn **giá trị controller trả về** sau khi controller chạy xong và **trước khi** nó được ghi ra JSON; có thể thay giá trị đó bằng cái khác (ở đây: bọc vào `ResponseDto`). Giống nhân viên đóng gói ở cuối dây chuyền: món đã làm xong, trước khi giao thì bỏ vào hộp chuẩn. Tương đương `NestInterceptor` (`map(...)` trên response) của NestJS.
- **(commit 12) `@RestControllerAdvice` + `basePackages`:** class "áp dụng chung cho nhiều controller" (advice = lời khuyên áp lên nhiều chỗ). `basePackages = "com.einvoice"` giới hạn chỉ controller nằm trong package đó; controller của Boot (`/error`) và springdoc nằm ngoài nên không bị đụng.
- **(commit 12) `HttpMessageConverter`:** thành phần biến object Java thành byte của response (và ngược lại). Spring MVC giữ 1 danh sách và chọn converter đầu tiên hợp kiểu dữ liệu + `Accept`. Ba loại cần biết: `StringHttpMessageConverter` (ghi `String` nguyên văn), `ByteArrayHttpMessageConverter` (ghi `byte[]`), converter Jackson (object → JSON).
- **(commit 12) `JacksonJsonHttpMessageConverter`:** converter JSON của Spring Framework 7, dùng **Jackson 3** (package `tools.jackson`, không còn `com.fasterxml.jackson` ở lõi). Thay cho `MappingJackson2HttpMessageConverter` cũ. Nằm ở `org.springframework.http.converter.json`.
- **(commit 12) `MethodParameter`:** đối tượng Spring mô tả 1 tham số hoặc **kiểu trả về** của 1 method (kèm annotation của nó). Advice nhận nó trong `supports(returnType, ...)` để biết controller method nào đang trả về.
- **(commit 13) `ProblemDetail` / RFC 9457:** chuẩn JSON cho body lỗi HTTP, class `org.springframework.http.ProblemDetail`. Các field: `type` (mã loại lỗi, mặc định `about:blank`), `title` (tên ngắn, vd `Not Found`), `status`, `detail` (mô tả), `instance` (đường dẫn request) và property tự thêm (ở đây `processId`). Content-Type `application/problem+json`. Giống phiếu báo lỗi in sẵn mẫu: ai nhận cũng biết đọc ở đâu.
- **(commit 13) `@ExceptionHandler`:** annotation đặt lên 1 method: "khi exception kiểu này bay ra từ controller, gọi method này để tạo response". Giống khối `catch` nhưng viết ở ngoài controller. Trong `@RestControllerAdvice` thì áp cho mọi controller. Tương đương `@Catch()` của `ExceptionFilter` trong NestJS.
- **(commit 13) `ResponseEntityExceptionHandler`:** lớp cha có sẵn của Spring: đã biết map khoảng 20 exception của Spring MVC (không tìm thấy URL, sai method, sai Content-Type, body JSON hỏng, validation...) sang đúng status + `ProblemDetail`. Mình kế thừa để không phải tự viết lại bảng đó, chỉ thêm phần còn thiếu. Giống bộ đồ nghề có sẵn: chỉ bổ sung món còn thiếu.
- **(commit 13) `HandlerInterceptor`:** đoạn code chạy **sau khi Spring MVC đã chọn xong controller method**: `preHandle` (trước), `postHandle` (sau controller, trước ghi body), `afterCompletion` (cuối cùng, kể cả khi lỗi). Khác servlet filter (commit 11): filter đứng ngoài, chưa biết controller nào sẽ chạy; interceptor biết. Giống nhân viên đứng trong bếp, đã thấy tờ phiếu đang giao cho đầu bếp nào.
- **(commit 13) `HandlerMethod`:** đối tượng Spring mô tả "controller method sẽ xử lý request": bean (`getBeanType()`) + method Java (`getMethod()`). Handler không phải controller (static resource, route gateway) thì không phải `HandlerMethod`, nên interceptor kiểm `instanceof` trước khi dùng.
- **(commit 13) `WebMvcConfigurer`:** interface "móc cắm" cấu hình Spring MVC: mình override `addInterceptors`, `addCorsMappings`... Spring thu thập mọi bean loại này rồi áp. Dùng khi muốn thêm interceptor mà không viết `@Configuration` kế thừa `WebMvcConfigurationSupport`.
- **(commit 13) Handler type `null`:** với vài loại handler (static resource, `HandlerFunction` của gateway) Spring không có "controller class" để tra advice, nên tra với type `null`. Advice có `basePackages` thì loại `null` ra (không biết nó thuộc package nào).
- Đã giải thích ở trên: MDC, auto-configuration + `.imports`, `FilterRegistrationBean` (commit 11); `@RestControllerAdvice`, `ResponseBodyAdvice`, `HttpMessageConverter` (commit 12).
- Bean, auto-configuration, BOM, classpath: xem [01](01-architecture-and-communication.md), [02](02-gradle-multi-module.md#thuật-ngữ-đọc-trước). Profile, file import, context path: xem [03](03-configuration.md#thuật-ngữ-đọc-trước).

## What I learned

(commit 09) Thêm starter springdoc là mỗi service có spec `/v3/api-docs` và trang `/swagger-ui.html`, không cần code setup. Code chỉ cần khi muốn đổi phần đầu spec (title, version): khai báo 1 bean `OpenAPI`. Tắt theo môi trường bằng property, đặt trong file YAML theo profile.

(commit 11) Mỗi request vào service được gán 1 `processId` (UUID) bởi `ProcessIdLoggingFilter`, đặt vào MDC; mọi dòng log của request đó có `[processId]` nhờ `logging.pattern.level`. Filter log "start" (DEBUG) và "end ... -> status in N ms" (INFO). Filter nằm trong lib `common-web`, bật cho mọi service qua auto-configuration, service không phải làm gì.

(commit 12) Controller chỉ `return` dữ liệu thật (record, list...). `ResponseDtoAdvice` (đăng ký qua auto-configuration của `common-web`) tự bọc thành `{statusCode, message, processId, data}`. `processId` là cùng uuid với dòng log của request (đọc từ MDC của commit 11). Body `String`, `byte[]`, `ProblemDetail` và `ResponseDto` có sẵn không bị bọc.

(commit 13) Mọi lỗi của service servlet đi qua `GlobalExceptionHandler` và ra 1 body `ProblemDetail` có `processId` (cùng uuid với dòng log). Lỗi 4xx của Spring MVC do lớp cha `ResponseEntityExceptionHandler` map; exception không lường trước thành 500 **không lộ chi tiết** (message và stack chỉ ở log). Lỗi log đúng 1 lần ở 1 chỗ (WARN cho 4xx, ERROR + stack cho 5xx). Thêm `HandlerLoggingInterceptor` (DEBUG) cho biết controller method nào đã chạy.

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


(commit 11) NestJS commit `803368e` "setup middleware".

| NestJS (`D:\workspace\einvoice`, commit `803368e`) | Repo này (commit 11) |
| --- | --- |
| `libs/middlewares/src/lib/logger.middleware.ts`: `LoggerMiddleware implements NestMiddleware` | `libs/common-web/src/main/java/com/einvoice/common/web/ProcessIdLoggingFilter.java`: `extends OncePerRequestFilter` |
| `apps/bff/src/app/app.module.ts`: `configure(consumer) { consumer.apply(LoggerMiddleware).forRoutes('*') }` (mỗi app tự đăng ký) | `CommonWebAutoConfiguration` + file `.imports` trong lib: mọi service servlet tự nhận filter, không sửa code service |
| `libs/utils/src/lib/string.util.ts`: `getProcessId()` trả `v7()` (UUID v7, theo thời gian) | `UUID.randomUUID()` (v4): JDK 25 và Spring chỉ có v4; v7 cần thư viện ngoài hoặc ~15 dòng, mà id log không cần sắp theo thời gian |
| `libs/constants/src/lib/common.constant.ts`: `MetadataKeys.PROCESS_ID = 'processId'`, `START_TIME`; gán vào `req[...]` | hằng `ProcessIdLoggingFilter.MDC_KEY = "processId"`; id nằm trong MDC (thread), không gắn vào request vì chưa ai đọc |
| log `HTTP >> Start process '<id>' >> path ... >> input: <body>` | `HTTP >> start GET /uri` (DEBUG), **không** log body (dữ liệu cá nhân, phải bọc request để đọc lại) và **không** log query string (có thể chứa token) |
| log `HTTP >> End process ... duration: N ms` bằng cách bọc `res.send` | `HTTP >> end GET /uri -> 200 in N ms` (INFO) sau `chain.doFilter`, có thêm status |
| id lấy từ `req.id` của pino-http nếu có, không thì `getProcessId()` | luôn sinh id mới; bỏ qua header `X-Process-Id` client gửi (`bff` là cửa công khai) |
| id đi vào log nhờ pino-http (`createLoggerModule`) | id đi vào log nhờ `logging.pattern.level: "%5p [%X{processId:-}]"` trong `einvoice-common.yaml` |

Điểm khác về cơ chế (commit 11): NestJS middleware gắn vào route (`forRoutes('*')`) bên trong app Nest; servlet filter đứng **ngoài** Spring MVC, chạy cả với request không có controller (404) và request sau này bị Spring Security chặn.

(commit 12) NestJS commit `8ea24ab` "setup common response dto" (DTO) + `78e85b1` (tự bọc bằng interceptor, được kéo lên sớm).

| NestJS (`D:\workspace\einvoice`) | Repo này (commit 12) |
| --- | --- |
| `libs/interface/src/lib/response.model.ts` (Zod): `message`, `data?`, `processID?`, `statusCode`, `duration?`; `response.dto.ts` | `libs/common-web/src/main/java/com/einvoice/common/web/ResponseDto.java`: `record ResponseDto<T>(int statusCode, String message, String processId, T data)`. HEAD NestJS đã đổi tên field thành `processId` (`libs/interfaces/src/lib/gateway/response.dto.ts`), repo này dùng luôn tên đó |
| `apps/.../app.controller.ts` (`8ea24ab`): controller dựng tay `return { message: 'OK', statusCode: 200, data }` | không dựng tay: controller trả `data`, advice bọc |
| `libs/interceptors/src/lib/exception.interceptor.ts` (`78e85b1`): interceptor `map` bọc + thêm `processID`, `duration` | `ResponseDtoAdvice.java` (`ResponseBodyAdvice`): bọc + `processId` từ MDC; **không** có `duration` (log end đã có ms) |
| `libs/constants/.../http-message.enum.ts`: enum message (`OK`, `UPDATED`, `DELETED`...) | `message` = `HttpStatus.name()` (`OK`, `CREATED`); chưa có enum (`UPDATED`/`DELETED` không phải HTTP status; chờ controller thật, commit 20/22) |
| interceptor bọc cả lỗi (cùng file) | bỏ qua `ProblemDetail`; lỗi là commit 13 |

Khác về cơ chế: interceptor NestJS bọc luồng `Observable` của handler; advice Spring chạy **sau** khi converter đã được chọn, nên phải kiểm converter (xem Common mistakes).

(commit 13) NestJS commit `78e85b1` "setup interceptor and filter" (phần filter bắt lỗi; đường dẫn lấy từ plan, đã đối chiếu với repo `D:\workspace\einvoice`).

| NestJS (`D:\workspace\einvoice`, commit `78e85b1`) | Repo này (commit 13) |
| --- | --- |
| `libs/filters/src/lib/all-exceptions.filter.ts`: `@Catch()` bắt mọi exception | `libs/common-web/src/main/java/com/einvoice/common/web/GlobalExceptionHandler.java`: `@RestControllerAdvice` + `@ExceptionHandler(Exception.class)` làm lưới đỡ cuối |
| tự viết `parse()` để đổi `HttpException` thành status + message | không viết: lớp cha `ResponseEntityExceptionHandler` đã map ~20 exception của Spring MVC |
| nhánh không phải `HttpException`: 500 và giấu message | cùng ý: 500, `ProblemDetail` không có `detail`; message, tên class, stack chỉ vào log |
| body lỗi dạng `ResponseDto`: `{statusCode, message, data, duration, processID}` | body `ProblemDetail` (RFC 9457) + `processId` cấp trên cùng; lỗi và thành công khác dạng, phân biệt bằng status code + `Content-Type` |
| log `error` (5xx) / `warn` (4xx) | cùng: `log.error` + stack cho 5xx, `log.warn` 1 dòng cho 4xx |
| `libs/interceptors/src/lib/exception.interceptor.ts`: interceptor bọc body thành công + `duration` | không thuộc commit này: bọc thành công là `ResponseDtoAdvice` (commit 12), thời gian là log của filter (commit 11) |
| không có interceptor log tên handler | `HandlerLoggingInterceptor.java` (`HandlerInterceptor`): DEBUG `HANDLER >> Bean#method in N ms` |
| `apps/bff/src/app/app.module.ts`: provider `APP_FILTER`, `APP_INTERCEPTOR` (mỗi app tự đăng ký) | `CommonWebAutoConfiguration`: `@Bean GlobalExceptionHandler` + `@Bean WebMvcConfigurer` (mọi service servlet tự nhận) |

Khác về cơ chế: filter NestJS `@Catch()` bắt **mọi** exception kể cả HTTP exception tự ném; Spring chọn handler theo kiểu exception **gần nhất**, nên exception cụ thể của Spring MVC (404, 405...) đi vào handler của lớp cha, chỉ phần còn lại vào handler `Exception`.

## Core concept

(commit 12)

- Thứ tự trong Spring MVC: controller trả giá trị → chọn `HttpMessageConverter` → **`ResponseBodyAdvice.beforeBodyWrite`** → converter ghi byte. Advice thấy giá trị trước khi ghi, nên thay được bằng `ResponseDto`.
- `supports(returnType, converterType)` trả `true` thì `beforeBodyWrite` mới chạy. Ở đây chỉ `true` khi converter là Jackson: body `String` (đã chọn `StringHttpMessageConverter`) và `byte[]` (springdoc) không bao giờ vào `beforeBodyWrite`.
- Status lấy từ response thật (`ServletServerHttpResponse.getServletResponse().getStatus()`), nên đúng với `@ResponseStatus` và `ResponseEntity.status(...)`. Đọc annotation từ `returnType` sẽ sót `ResponseEntity`.
- Gateway proxy của `bff` không bị bọc: route là `RouterFunction` copy byte từ service đích, không qua converter nào nên advice không chạy.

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


(commit 11)

- `doFilterInternal`: lấy giờ bắt đầu, `MDC.put`, log start, `chain.doFilter`, log end. Nếu chain ném exception: log ERROR `failed ... <TênException>` rồi **ném lại** (filter không nuốt lỗi). `finally` luôn `MDC.remove`.
- Log "end" nằm **sau** `chain.doFilter`, nên `response.getStatus()` đã là status cuối cùng.
- Vì sao lib không dùng `@Component`: service chạy `@SpringBootApplication` trong `com.einvoice.invoice`, chỉ quét package đó. Class ở `com.einvoice.common.web` không được thấy. Lib phải tự khai báo qua `AutoConfiguration.imports`.
- Thứ tự `HIGHEST_PRECEDENCE + 10`: sau các filter hệ thống chạy trước tiên (CharacterEncoding, Forwarded: `HIGHEST_PRECEDENCE`), trước `RequestContextFilter` (-105) và Spring Security (-100). Nhờ vậy khi commit 31 thêm Security, request bị 401/403 vẫn có `processId` và được log.
- Pattern `%5p [%X{processId:-}]`: `%5p` là level canh 5 ký tự, `%X{processId:-}` đọc MDC, `:-` = rỗng nếu không có (log lúc khởi động, ngoài request). Dùng `logging.pattern.level`, không phải `logging.pattern.correlation` (cái đó dành cho tracing/Micrometer).

(commit 13)

- Khi controller (hoặc chính Spring MVC) ném exception, `DispatcherServlet` hỏi `ExceptionHandlerExceptionResolver`; resolver tìm method `@ExceptionHandler` trong các `@RestControllerAdvice` áp được cho handler hiện tại, chọn method có kiểu exception **gần nhất**. `NoResourceFoundException` thắng `Exception`.
- Mọi đường lỗi trong `GlobalExceptionHandler` đều đi qua `handleExceptionInternal(ex, body, headers, status, request)`. Vì vậy **log nằm ở 1 chỗ** (override method này) và handler `Exception` của mình cũng gọi nó, không tự log.
- `createResponseEntity(...)` là bước cuối dựng `ResponseEntity`; override để `problem.setProperty("processId", MDC.get(...))`. Lỗi xảy ra trong request nên MDC của filter (commit 11) còn nguyên lúc này.
- `ProblemDetail.setProperty` ra JSON cấp trên cùng nhờ mixin Jackson của Boot; `detail` null bị bỏ khỏi JSON. Vì thế 500 chỉ có `type/title/status/instance/processId`.
- Advice **không** có `basePackages` (xem Thuật ngữ "handler type `null`"). `ResponseDtoAdvice` có `basePackages` vẫn ổn vì nó chỉ cần bọc response của controller thật.
- `ResponseDtoAdvice` cũng chạy với giá trị trả về của `@ExceptionHandler` nhưng bỏ qua `ProblemDetail` (commit 12), nên lỗi không bị bọc `data: {...}`.
- Interceptor: `preHandle` ghi `System.nanoTime()` vào request attribute, `afterCompletion` tính ms. Chỉ log khi `handler instanceof HandlerMethod`. Spring áp interceptor cả cho route gateway (`RouterFunctionMapping`), nhưng chúng không phải `HandlerMethod` nên im lặng.
- Gateway `bff`: lỗi của `invoice` được proxy nguyên byte (advice không chạy, như commit 12). Lỗi do chính `bff` sinh ra (URL lạ `/api/xyz`, gọi `invoice` thất bại) đi qua `GlobalExceptionHandler` của `bff`. Hiện `invoice` tắt có thể ra 500 (dự đoán, chưa quan sát); đúng nghĩa là 502/503, làm ở commit 24.

### Q: Spring có UUID v7 không? (câu hỏi của bạn trong buổi học)

Theo hiểu biết của mình: không. `UUID.randomUUID()` của JDK 25 chỉ sinh v4 (ngẫu nhiên). Các `IdGenerator` của Spring (`JdkIdGenerator`, `AlternativeJdkIdGenerator`, `SimpleIdGenerator`) cũng chỉ sinh UUID ngẫu nhiên v4 (hoặc đếm tuần tự cho test). **Chưa kiểm với mã nguồn Spring Framework 7**, nên coi là chưa xác minh. Muốn v7 thì thêm thư viện `java-uuid-generator` hoặc tự viết ~15 dòng (48 bit mili giây + bit ngẫu nhiên). Repo này chọn v4 vì id chỉ để gom log của 1 request, không cần sắp theo thời gian; NestJS dùng v7 vì thư viện `uuid` có sẵn.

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


(commit 11)

```text
Client ─► bff :8080
            │ filter chain (Tomcat)
            │  CharacterEncoding / Forwarded   (HIGHEST_PRECEDENCE)
            │  ProcessIdLoggingFilter          (HIGHEST_PRECEDENCE + 10)  ◄─ MDC processId = uuid A
            │  RequestContextFilter (-105), Spring Security (-100, commit 31)
            │  DispatcherServlet ─► gateway route
            ▼
          invoice :8081
            │  ProcessIdLoggingFilter  ◄─ MDC processId = uuid B  (id riêng, khác A tới commit 17)
            │  DispatcherServlet ─► controller

lib common-web ── AutoConfiguration.imports ─► CommonWebAutoConfiguration ─► FilterRegistrationBean
```

- Mỗi service có `processId` **riêng**; bff và invoice hiện ghi 2 uuid khác nhau cho cùng 1 lời gọi. Nối chúng lại (truyền header giữa service) thuộc commit 17.

(commit 12)

```text
controller method ─► giá trị trả về (record / ResponseEntity / String / byte[] / ProblemDetail)
        │
        ▼ chọn HttpMessageConverter
   ┌────┴──────────────────────────────┐
   │ Jackson ─► supports()=true ─► beforeBodyWrite ─► ResponseDto{statusCode,message,processId,data} ─► JSON
   │ String / byte[] ─► supports()=false ─► ghi nguyên văn
   └───────────────────────────────────┘
bff gateway route ─► copy byte từ invoice ─► không qua converter ─► không bọc
```

(commit 13)

```text
request ─► ProcessIdLoggingFilter (MDC processId, log end)
        ─► DispatcherServlet ─► chọn handler
              │
              ├─ HandlerLoggingInterceptor.preHandle (nanoTime)
              ├─ controller method ─► OK ─► ResponseDtoAdvice ─► ResponseDto JSON
              │                    └ ném exception
              │                        ▼
              │              GlobalExceptionHandler (advice toàn cục)
              │                 ├ exception Spring MVC ─► handler của lớp cha (404/405/400...)
              │                 └ exception khác ─► handleUnexpected ─► 500 không detail
              │                        ▼
              │              handleExceptionInternal: log (WARN 4xx / ERROR 5xx + stack)
              │              createResponseEntity: thêm processId ─► ProblemDetail JSON
              └─ HandlerLoggingInterceptor.afterCompletion: DEBUG HANDLER >> Bean#method in N ms
bff gateway route ─► copy byte từ invoice (không qua advice); lỗi do bff tự sinh ─► GlobalExceptionHandler của bff
```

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

## Implementation (commit 11)

Mới (đều trong `libs/common-web`, trừ test cuối):

- `src/main/java/com/einvoice/common/web/ProcessIdLoggingFilter.java`
- `src/main/java/com/einvoice/common/web/CommonWebAutoConfiguration.java`
- `src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` (1 dòng: tên đầy đủ của `CommonWebAutoConfiguration`)
- `src/test/java/com/einvoice/common/web/ProcessIdLoggingFilterTest.java`, `CommonWebAutoConfigurationTest.java`
- `services/invoice/src/test/java/com/einvoice/invoice/RequestLoggingTest.java`

Sửa:

- `libs/common-web/build.gradle.kts`: `implementation` `spring-boot-autoconfigure`, `spring-web`, `slf4j-api`; `compileOnly` `jakarta.servlet-api` (Tomcat của service đã có servlet API lúc chạy); test: `spring-boot-starter-webmvc`, `spring-boot-starter-webmvc-test`. Không thêm thư viện ngoài hệ sinh thái Spring.
- `libs/common-web/src/main/resources/einvoice-common.yaml`: `logging.pattern.level`.

Service (`bff`, `invoice`) **không sửa dòng nào**: đã phụ thuộc `common-web` từ commit 04.

Quyết định:

- **Auto-configuration, không `@Component`/`@Import`/copy filter vào từng service:** `@Component` không được quét; `@Import` buộc mỗi service tự nhớ; copy lặp code. Bean `Filter` trần cũng không đặt được thứ tự rõ ràng, nên dùng `FilterRegistrationBean`.
- **Thứ tự `HIGHEST_PRECEDENCE + 10`** (lý do ở Core concept).
- **UUID v4**, không v7 (xem Q ở trên).
- **Không có header `X-Process-Id` trong response:** commit 12 đưa id vào body như NestJS; gateway còn có thể nhân đôi header (bff + invoice cùng gửi).
- **Start log ở DEBUG**, end log ở INFO: INFO cả hai thì log production gấp đôi. Profile `dev` bật `com.einvoice` = debug nên thấy cả hai.
- **Không log body, không log query string** (dữ liệu cá nhân, token).
- **Không tin `X-Process-Id` client gửi:** `bff` là cửa công khai; truyền id giữa service là commit 17.
- **Không dùng `HandlerInterceptor`:** chỉ chạy sau `DispatcherServlet`, bỏ sót request bị Security từ chối (commit 13 dùng interceptor cho việc khác). Không dùng `CommonsRequestLoggingFilter` (không có id, không có thời gian). Không dùng `logging.pattern.correlation` (thuộc tracing). Không gắn id vào request attribute như NestJS (không ai đọc).
- **Nhánh lỗi log ERROR** (plan không ghi level): request ném exception là sự cố thật.

## Implementation (commit 12)

Mới (trong `libs/common-web`, trừ test cuối):

- `src/main/java/com/einvoice/common/web/ResponseDto.java`
- `src/main/java/com/einvoice/common/web/ResponseDtoAdvice.java`
- `src/test/java/com/einvoice/common/web/ResponseDtoAdviceTest.java`
- `services/invoice/src/test/java/com/einvoice/invoice/ResponseEnvelopeTest.java`

Sửa:

- `CommonWebAutoConfiguration.java`: thêm `@Bean ResponseDtoAdvice responseDtoAdvice()`.
- `libs/common-web/build.gradle.kts`: `implementation("org.springframework:spring-webmvc")` (cần cho `ResponseBodyAdvice`, `@RestControllerAdvice`; version từ BOM, không thêm thư viện ngoài; Jackson 3 đã có sẵn trên classpath service).
- `CommonWebAutoConfigurationTest.java`: kiểm bean có/không có.
- `services/bff/src/test/java/com/einvoice/bff/gateway/InvoiceRouteTest.java`: body qua gateway đúng `{}`.

Service (`bff`, `invoice`) không sửa code. `OpenApiDocsTest` (commit 09) là hồi quy: nếu advice bọc nhầm `byte[]` của springdoc thì test này đỏ.

Quyết định (chi tiết trong [lesson 12](../lessons/commit-12-response-dto.md#quyết-định)):

- **Record bất biến**, không class có setter; field `processId` (theo HEAD NestJS).
- **Không có `duration`**; `message` = tên `HttpStatus`, chưa có enum.
- **`processId` từ MDC** (`ProcessIdLoggingFilter.MDC_KEY`); `null` nếu không có filter. Không dùng request attribute (2 nguồn sự thật).
- **Bean trong auto-configuration**, kiểu trả về là class cụ thể để Spring thấy `@RestControllerAdvice` trên kiểu của bean. `@Component` trong lib không được quét (xem commit 11).
- **`basePackages = "com.einvoice"`** loại `/error` của Boot và controller springdoc.
- **`Object` trong `ResponseBodyAdvice<Object>`** là kiểu thật (mọi controller return), có comment.

## Implementation (commit 13)

Mới (trong `libs/common-web`, package `com.einvoice.common.web`):

- `src/main/java/com/einvoice/common/web/GlobalExceptionHandler.java`
- `src/main/java/com/einvoice/common/web/HandlerLoggingInterceptor.java`

Sửa:

- `CommonWebAutoConfiguration.java`: thêm `@Bean GlobalExceptionHandler globalExceptionHandler()` và `@Bean WebMvcConfigurer handlerLoggingConfigurer()`.
- `ResponseDtoAdvice.java`: chỉ Javadoc.

Không đổi `build.gradle.kts` (spring-web, spring-webmvc, slf4j, servlet API đã có), không đổi YAML, không có test (hoãn tới commit 53). Service không sửa code.

Quyết định (chi tiết ở [lesson 13](../lessons/commit-13-exception-handler.md#quyết-định)):

- **`ProblemDetail` + `processId` cấp trên cùng**, không bọc `ResponseDto`.
- **Kế thừa `ResponseEntityExceptionHandler`** + 1 handler `Exception` -> 500 không `detail`.
- **Advice toàn cục không `basePackages`** (handler type `null`).
- **Log ở `handleExceptionInternal`**: 5xx ERROR + stack, 4xx WARN 1 dòng, không in URI.
- **Interceptor DEBUG, chỉ `HandlerMethod`**; đăng ký qua `WebMvcConfigurer` trong auto-configuration.
- **Không bật `spring.mvc.problemdetails.enabled`**: handler của Boot lùi khi đã có `ResponseEntityExceptionHandler`.

## Important code

(commit 13) Handler lỗi toàn cục:

```java
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(Exception.class)
    @Nullable ResponseEntity<Object> handleUnexpected(Exception ex, WebRequest request) {
        return handleExceptionInternal(ex, ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR),
                new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);   // không detail
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleExceptionInternal(
            Exception ex, @Nullable Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        if (statusCode.is5xxServerError()) {
            log.error("Request failed with {}", statusCode.value(), ex);          // kèm stack
        } else {
            log.warn("Request rejected with {}: {} {}", statusCode.value(),
                    ex.getClass().getSimpleName(), ex.getMessage());              // 1 dòng
        }
        return super.handleExceptionInternal(ex, body, headers, statusCode, request);
    }

    @Override
    protected ResponseEntity<Object> createResponseEntity(
            @Nullable Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        if (body instanceof ProblemDetail problem) {
            problem.setProperty("processId", MDC.get(ProcessIdLoggingFilter.MDC_KEY));
        }
        return super.createResponseEntity(body, headers, statusCode, request);
    }
}
```

Interceptor:

```java
public class HandlerLoggingInterceptor implements HandlerInterceptor {

    private static final String START_ATTRIBUTE = HandlerLoggingInterceptor.class.getName() + ".start";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(START_ATTRIBUTE, System.nanoTime());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
            Object handler, @Nullable Exception ex) {
        if (handler instanceof HandlerMethod method && request.getAttribute(START_ATTRIBUTE) instanceof Long start) {
            log.debug("HANDLER >> {}#{} in {} ms", method.getBeanType().getSimpleName(),
                    method.getMethod().getName(), TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start));
        }
    }
}
```

Đăng ký trong `CommonWebAutoConfiguration`:

```java
@Bean
GlobalExceptionHandler globalExceptionHandler() {
    return new GlobalExceptionHandler();
}

@Bean
WebMvcConfigurer handlerLoggingConfigurer() {
    return new WebMvcConfigurer() {
        @Override
        public void addInterceptors(InterceptorRegistry registry) {
            registry.addInterceptor(new HandlerLoggingInterceptor());
        }
    };
}
```

Body lỗi mong đợi cho `GET /xyz` (từ đọc mã nguồn, **chưa chạy**):

```json
{"type":"about:blank","title":"Not Found","status":404,"detail":"No static resource xyz.","instance":"/xyz","processId":"<uuid>"}
```

(commit 12) Phong bì và advice:

```java
public record ResponseDto<T>(int statusCode, String message, String processId, T data) {}
```

```java
@RestControllerAdvice(basePackages = "com.einvoice")
public class ResponseDtoAdvice implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return JacksonJsonHttpMessageConverter.class.isAssignableFrom(converterType);
    }

    @Override
    public @Nullable Object beforeBodyWrite(@Nullable Object body, MethodParameter returnType,
            MediaType selectedContentType, Class<? extends HttpMessageConverter<?>> selectedConverterType,
            ServerHttpRequest request, ServerHttpResponse response) {
        if (body instanceof ResponseDto || body instanceof ProblemDetail) {
            return body;                                   // không bọc đôi, lỗi để commit 13
        }
        int status = response instanceof ServletServerHttpResponse servletResponse
                ? servletResponse.getServletResponse().getStatus()
                : HttpStatus.OK.value();
        HttpStatus resolved = HttpStatus.resolve(status);
        String message = resolved != null ? resolved.name() : String.valueOf(status);
        return new ResponseDto<>(status, message, MDC.get(ProcessIdLoggingFilter.MDC_KEY), body);
    }
}
```

Đăng ký (cùng file auto-configuration với filter của commit 11):

```java
@Bean
ResponseDtoAdvice responseDtoAdvice() {
    return new ResponseDtoAdvice();
}
```

Test lõi (`ResponseDtoAdviceTest`, MockMvc standalone, đủ 2 converter + filter):

```java
MockMvcTester.create(MockMvcBuilders.standaloneSetup(new TestController())
        .setControllerAdvice(new ResponseDtoAdvice())
        .setMessageConverters(new StringHttpMessageConverter(), new JacksonJsonHttpMessageConverter())
        .addFilters(new ProcessIdLoggingFilter())
        .build());
```

Test tích hợp (`ResponseEnvelopeTest`, `invoice`): `processId` trong body phải bằng `[uuid]` bắt từ log (cùng nguồn MDC):

```java
body.extractingPath("$.processId").isEqualTo(logged.group(1));
```

Body mong đợi (từ test, chưa chạy `bootRun`):

```json
{"statusCode":200,"message":"OK","processId":"<uuid>","data":{"text":"hi"}}
```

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


(commit 11) Filter:

```java
public class ProcessIdLoggingFilter extends OncePerRequestFilter {

    public static final String MDC_KEY = "processId";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long startNanos = System.nanoTime();
        MDC.put(MDC_KEY, UUID.randomUUID().toString());
        String method = request.getMethod();
        String uri = request.getRequestURI();          // không có query string
        log.debug("HTTP >> start {} {}", method, uri);
        try {
            chain.doFilter(request, response);         // request đi tiếp
            log.info("HTTP >> end {} {} -> {} in {} ms", method, uri, response.getStatus(), elapsedMillis(startNanos));
        } catch (IOException | ServletException | RuntimeException e) {
            log.error("HTTP >> failed {} {} {} in {} ms", method, uri,
                    e.getClass().getSimpleName(), elapsedMillis(startNanos));
            throw e;                                   // không nuốt lỗi
        } finally {
            MDC.remove(MDC_KEY);                       // Tomcat dùng lại thread
        }
    }
}
```

Auto-configuration + file `.imports`:

```java
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class CommonWebAutoConfiguration {

    @Bean
    FilterRegistrationBean<ProcessIdLoggingFilter> processIdLoggingFilter() {
        var registration = new FilterRegistrationBean<>(new ProcessIdLoggingFilter());
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return registration;
    }
}
```

```text
# libs/common-web/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports
com.einvoice.common.web.CommonWebAutoConfiguration
```

```yaml
# libs/common-web/src/main/resources/einvoice-common.yaml
logging:
  pattern:
    level: "%5p [%X{processId:-}]"
```

Test:

- `ProcessIdLoggingFilterTest` (không cần Spring context; `MockHttpServletRequest/Response` + lambda làm `FilterChain`): UUID hợp lệ trong MDC khi chain chạy và `null` sau đó; 2 request ra 2 id khác nhau; log end có `-> 200`; chain ném `IllegalStateException` thì log `failed`, exception được ném lại, MDC sạch.
- `CommonWebAutoConfigurationTest`: `WebApplicationContextRunner` thấy đúng 1 `FilterRegistrationBean` với order `MIN + 10`; `ApplicationContextRunner` (không web) thì không có bean.
- `RequestLoggingTest` (`invoice`, `@SpringBootTest` + `MockMvcTester` + `OutputCaptureExtension`): chứng minh filter được **auto-config thật** nạp vào service:

```java
assertThat(output.getOut())
        .containsPattern("\\[[0-9a-f-]{36}\\].*HTTP >> end GET /v3/api-docs -> 200");
```

Regex bắt cả `[uuid]` lẫn nội dung message. Bản đầu chỉ kiểm message nên reviewer báo FAIL (test vẫn xanh dù `logging.pattern.level` hỏng).

Log mong đợi (do bạn chạy, chưa chạy `bootRun` trong phiên này):

```text
DEBUG [3f1c...-uuid] ... HTTP >> start GET /v3/api-docs
 INFO [3f1c...-uuid] ... HTTP >> end GET /v3/api-docs -> 200 in 12 ms
```

## Common mistakes

(commit 13)

- **Đặt `basePackages` cho advice lỗi:** 404 (URL lạ) và route gateway có handler type `null`, advice bị bỏ qua, lỗi rơi về JSON `/error` của Boot, không có `processId`. Im lặng, không báo lỗi.
- **Trả `e.getMessage()` hoặc tên class trong body 500:** lộ nội bộ (đường dẫn, SQL, địa chỉ). Chi tiết chỉ vào log.
- **Dùng field `logger` của lớp cha:** `ResponseEntityExceptionHandler.logger` là commons-logging, protected. Dùng SLF4J `log` riêng của class.
- **Log lỗi ở nhiều chỗ:** mỗi handler tự log thì 1 lỗi ra nhiều dòng. Override `handleExceptionInternal` để log 1 chỗ.
- **`@Component` cho advice/`HandlerInterceptor` trong lib:** không được quét (như commit 11, 12). Dùng `@Bean` trong auto-configuration; interceptor thì đăng ký qua `WebMvcConfigurer`.
- **Tự bật `spring.mvc.problemdetails.enabled=true` thêm:** không cần; handler của Boot lùi khi đã có `ResponseEntityExceptionHandler`.
- **Dùng interceptor để log lỗi:** `afterCompletion` nhận `ex = null` khi advice đã xử lý, nên không thấy lỗi.
- **Interceptor không thấy request bị Security chặn / URL lạ:** nó chỉ chạy khi có handler; dòng `HTTP >> end` của filter (commit 11) mới thấy mọi request.
- **Log 4xx ở WARN có thể ồn:** bot dò URL, trình duyệt gọi `/favicon.ico` sinh nhiều dòng WARN. Để sau.
- **`ex.getMessage()` trong dòng WARN 4xx** có thể lặp lại 1 phần nội dung request (lỗi parse JSON). Xem lại nếu nội dung nhạy cảm.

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


(commit 11)

- **Đặt filter bằng `@Component` trong lib:** service không quét package của lib, filter không chạy, không báo lỗi. Dùng `AutoConfiguration.imports`.
- **Quên `MDC.remove` trong `finally`:** Tomcat tái dùng thread, request sau mang `processId` cũ (log sai id, khó điều tra). Phải xoá cả khi có exception.
- **Dùng `logging.pattern.correlation` để in MDC:** thuộc về tracing (Micrometer, commit 59). Với MDC tự đặt, dùng `logging.pattern.level`.
- **Tên file `.imports` sai chính tả:** Boot bỏ qua im lặng. Tên đúng: `org.springframework.boot.autoconfigure.AutoConfiguration.imports`.
- **Chạy 2 service, thấy 2 uuid khác nhau cho 1 lời gọi:** không phải lỗi; id nối giữa service là commit 17.
- **Không thấy dòng `start`:** nó ở DEBUG, chỉ hiện ở profile `dev` (`com.einvoice` = debug). Ở `prod` chỉ có dòng `end`.
- **Log query string / body:** có thể lộ token, dữ liệu cá nhân. Filter chủ ý không log.

(commit 12)

- **Bọc body `String`:** controller trả `String` được ghi bởi `StringHttpMessageConverter`; trả `ResponseDto` vào đó gây `ClassCastException`. Cùng lỗi với `byte[]` của springdoc (`/v3/api-docs`, `ByteArrayHttpMessageConverter`). Vì vậy `supports()` chỉ nhận converter Jackson.
- **Quên bỏ qua `ProblemDetail`:** advice cũng chạy với giá trị trả về của `@ExceptionHandler`, nên lỗi sẽ bị bọc `data: {...problem}`. Commit 13 dựa vào việc này.
- **Dùng tên cũ `MappingJackson2HttpMessageConverter`:** Spring 7 + Jackson 3 gọi là `JacksonJsonHttpMessageConverter`; `supports()` sai tên thì không bao giờ bọc, và không báo lỗi.
- **`@Component` cho advice trong lib:** không được quét, advice không chạy. Dùng `@Bean` trong auto-configuration.
- **`@Bean` trả kiểu interface/`Object`:** Spring không thấy `@RestControllerAdvice` trên kiểu khai báo; để kiểu trả về là class cụ thể.
- **Đổi package gốc khỏi `com.einvoice`:** `basePackages` không khớp, advice ngừng chạy im lặng.
- **`processId` là `null` trong body:** không có `ProcessIdLoggingFilter` (test slice không có filter, app không servlet). Test tích hợp cần filter.
- **Swagger hiện `data` thô:** springdoc đọc kiểu trả về `T` của controller, không biết phong bì. Chưa sửa (để sau).
- Import `@Nullable` từ `org.jspecify.annotations`, không phải `org.springframework.lang`.

## Interview questions

(commit 13)

- `@ExceptionHandler` chọn method theo quy tắc nào khi có nhiều handler (exception gần nhất)?
- Vì sao kế thừa `ResponseEntityExceptionHandler` thay vì tự viết handler cho từng exception?
- Vì sao advice lỗi không được đặt `basePackages`? Handler type `null` là gì?
- `HandlerInterceptor` khác servlet filter ở điểm nào? Khi nào interceptor không chạy?
- Vì sao body 500 không có `detail`? Chi tiết đi đâu?
- `ProblemDetail` khác `ResponseDto` thế nào? Vì sao không bọc lỗi trong `ResponseDto`?

(commit 12)

- `ResponseBodyAdvice` chạy ở đâu trong vòng đời request? Khác interceptor NestJS ở điểm nào?
- Vì sao `supports()` phải kiểm converter? Chuyện gì xảy ra nếu bọc body `String`?
- Vì sao advice cũng chạy với `@ExceptionHandler`, và `ProblemDetail` xử lý thế nào?
- Vì sao bean advice nằm trong auto-configuration chứ không phải `@Component`?
- Vì sao gateway proxy của `bff` không bị bọc?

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


(commit 11)

- Servlet filter khác `HandlerInterceptor` ở đâu? Vì sao log request đặt ở filter?
- MDC là gì? Vì sao phải xoá trong `finally`?
- Vì sao `@Component` trong lib không chạy ở service? `AutoConfiguration.imports` giải quyết thế nào?
- `FilterRegistrationBean` cho thêm gì so với bean `Filter` trần?
- Vì sao filter của mình phải chạy trước Spring Security?

## Things I should remember

(commit 13)

- Lỗi = `ProblemDetail` (`application/problem+json`) + `processId` cấp trên cùng; lỗi và thành công khác dạng.
- `GlobalExceptionHandler` toàn cục (không `basePackages`), kế thừa `ResponseEntityExceptionHandler`; 500 không lộ chi tiết.
- Log lỗi ở `handleExceptionInternal`: 5xx ERROR + stack, 4xx WARN 1 dòng.
- `HandlerLoggingInterceptor`: DEBUG `HANDLER >> Bean#method in N ms`, chỉ `HandlerMethod`.
- Cả 2 bean đăng ký trong `CommonWebAutoConfiguration`.
- Chưa quan sát bằng `bootRun`; `invoice` tắt hiện ra 500 là dự đoán (đúng nghĩa 502/503 ở commit 24).

(commit 12)

- Phong bì `ResponseDto{statusCode, message, processId, data}` do `ResponseDtoAdvice` bọc; controller chỉ trả `data`.
- Chỉ bọc khi converter là Jackson; không bọc `String`, `byte[]`, `ProblemDetail`, `ResponseDto`.
- `message` = tên `HttpStatus`; không có `duration`; `processId` từ MDC.
- Advice là `@Bean` trong `CommonWebAutoConfiguration`; phạm vi `basePackages = "com.einvoice"`.
- Spring 7: `JacksonJsonHttpMessageConverter` (Jackson 3, `tools.jackson`).
- Chưa có endpoint thật hiện phong bì tới commit 14/20.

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


(commit 11)

- Filter trong `libs/common-web` được bật cho mọi service servlet nhờ `AutoConfiguration.imports`; order `HIGHEST_PRECEDENCE + 10`.
- `processId` = UUID v4 trong MDC, mẫu log `%5p [%X{processId:-}]`; start = DEBUG, end = INFO, lỗi = ERROR + ném lại.
- Luôn `MDC.remove` trong `finally`.
- Mỗi service id riêng tới commit 17; không có header `X-Process-Id`; không log body/query.

## Exercises

(commit 13)

1. Chạy `invoice`, `curl -i http://localhost:8081/xyz`: đọc body, so `processId` với `[uuid]` trên dòng WARN trong log.
2. `curl -i -X DELETE http://localhost:8081/v3/api-docs`: status là gì, exception nào (xem dòng WARN)?
3. Thêm `basePackages = "com.einvoice"` vào `@RestControllerAdvice` của `GlobalExceptionHandler`, chạy lại bài 1: body khác thế nào? Trả lại như cũ.
4. Mở Swagger UI ở `bff` (profile `dev`), bấm 1 endpoint: tìm dòng `HANDLER >> ...` trong log.
5. Tắt `invoice`, gọi `curl -i http://localhost:8080/api/invoice/v3/api-docs`: status và body có đúng dự đoán 500 không? Ghi lại điều thấy.

(commit 12)

1. Trong `ResponseDtoAdvice.supports`, đổi thành `return true`, chạy `./gradlew test`: test nào đỏ, lỗi gì (`ClassCastException`)?
2. Bỏ nhánh `body instanceof ProblemDetail`, chạy `ResponseDtoAdviceTest`: test nào đỏ?
3. Đổi `basePackages` thành `"com.other"`, chạy `ResponseEnvelopeTest`: body có còn phong bì không?
4. Thêm controller trả `ResponseEntity.status(404).body(...)`: `message` là gì? Status lạ (ví dụ 299) thì sao? (nhánh này chưa có test)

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

(commit 11)

1. Chạy `bff` + `invoice`, gọi `curl http://localhost:8080/api/invoice/v3/api-docs`: mỗi service log `[uuid]` nào? Có giống nhau không?
2. Tạm xoá dòng trong file `.imports`, chạy `RequestLoggingTest`: lỗi gì? Trả lại như cũ.
3. Tạm bỏ `finally { MDC.remove }`, chạy `ProcessIdLoggingFilterTest`: test nào đỏ?
4. Đổi order thành `Ordered.LOWEST_PRECEDENCE`: `processId` còn nằm trong log của filter nào chạy trước?
