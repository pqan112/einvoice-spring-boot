# Kiến trúc và giao tiếp giữa các service

> Commit 01 viết phần chọn monorepo, cách giao tiếp, agent. Các commit sau bổ sung phần code thật.

## Thuật ngữ (đọc trước)

- **Microservice:** chia hệ thống thành nhiều ứng dụng nhỏ, mỗi cái chạy riêng, có database riêng.
- **Monorepo:** nhiều project trong 1 repo git. **Polyrepo:** mỗi project 1 repo.
- **Multi-module (Gradle):** 1 build gồm nhiều module con, mỗi module ra 1 jar. Giống workspace của Nx/pnpm.
- **BFF (Backend for Frontend):** cổng vào duy nhất cho client, gom và chuyển request tới service bên trong.
- **Sync / async:** sync = gọi và chờ trả lời (HTTP, gRPC). Async = gửi event rồi làm việc khác (Kafka).
- **HTTP Interface (`@HttpExchange`):** khai báo 1 Java interface, Spring tự sinh code gọi HTTP. Giống viết interface rồi để framework làm client.
- **RestClient:** client HTTP có sẵn trong Spring Framework (từ 6.1). Bạn tự viết từng lời gọi theo kiểu chuỗi lệnh: `.get().uri(...).retrieve().body(...)`. Giống `axios` / `HttpService` bên NestJS.
- **OpenFeign (Spring Cloud OpenFeign):** thư viện client HTTP khai báo bằng interface (`@FeignClient`), gốc từ Netflix Feign. Nằm trong Spring Cloud, không phải Spring Framework.
- **gRPC:** gọi hàm từ xa qua HTTP/2, dữ liệu nhị phân theo file `.proto`. Nhanh và có schema chặt.
- **Saga:** chuỗi bước qua nhiều service. Bước sau lỗi thì chạy bước "bù" (compensation) để hoàn tác bước trước.
- **Virtual thread:** thread rất nhẹ của Java 21+. Code blocking bình thường mà vẫn chịu được nhiều request cùng lúc.

## So sánh với bản NestJS

| Việc                    | NestJS (`D:\workspace\einvoice`)   | Spring Boot                        |
| ----------------------- | ---------------------------------- | ---------------------------------- |
| Monorepo                | Nx + pnpm workspace                | Gradle multi-module                |
| Base config chung       | `libs/configuration`, project.json | `build-logic/` convention plugins  |
| Client → hệ thống       | `apps/bff`                         | Spring Cloud Gateway Server WebMVC |
| Gọi nội bộ              | TCP transport (`TCP_SERVICES`)     | `@HttpExchange` + `RestClient`     |
| Gọi nội bộ tần suất cao | gRPC (`GRPC_SERVICES`)             | Spring gRPC                        |
| Event                   | Kafka (`KafkaProvider`)            | spring-kafka                       |
| Saga                    | `libs/saga-orchestration`          | tự viết, state trong Mongo         |

## Core concept

### Monorepo hay polyrepo?

Chọn **monorepo Gradle multi-module**:

- Học một mình. Lib chung (response DTO, exception, security, proto) đổi cùng lúc với service trong **1 commit**.
- Gradle đã có build cache, incremental build, chạy riêng từng module (`./gradlew :services:invoice:test`). Không cần Nx.
- Polyrepo hợp khi nhiều team deploy độc lập. Cái giá: phải publish lib chung lên registry và quản lý version chéo repo.

### Giao tiếp giữa service

Quy tắc chọn:

1. Client cần trả lời ngay, logic đơn giản → **HTTP Interface**. Không dùng OpenFeign: Spring Cloud OpenFeign đang ở chế độ bảo trì, HTTP Interface là thay thế có sẵn trong Spring Framework.
   - Quy tắc của repo: mọi lời gọi nội bộ qua interface `@HttpExchange`. `RestClient` chỉ để cấu hình chung trong `libs/common-http`, không gọi `.uri(...)` trong code nghiệp vụ (xem `.claude/rules/coding.md`).
2. Gọi nội bộ rất nhiều lần (kiểm tra quyền mỗi request) → **gRPC**: nhị phân, HTTP/2, contract `.proto`.
3. Không cần chờ kết quả (gửi mail) → **Kafka**. Service gửi không bị chậm hay lỗi theo service nhận.
4. Nhiều service phải cùng thành công hoặc cùng hoàn tác → **Saga orchestration**.

Không dùng Eureka / Config Server: Docker DNS (`http://invoice:8080`) và biến môi trường đủ cho project này.

## Architecture

Xem sơ đồ trong `.claude/rules/architecture.md`.

## Interview questions

- Khi nào chọn gRPC thay REST giữa các service?
- Vì sao mỗi service phải có database riêng?
- Saga orchestration khác choreography ở đâu?

## Things I should remember

- Sync gọi nối tiếp làm độ trễ và lỗi cộng dồn. Bước nào không cần chờ thì chuyển sang event.

### Q: Nên dùng monorepo hay sao? (câu hỏi của bạn trong buổi học)

Monorepo Gradle multi-module. Lý do ở mục "Monorepo hay polyrepo?".

### Q: Dùng gì để giao tiếp giữa các service cho đúng best practice? (câu hỏi của bạn trong buổi học)

HTTP Interface cho sync đơn giản, Spring gRPC cho gọi nội bộ tần suất cao, spring-kafka cho event, saga cho luồng nhiều bước. Chi tiết ở mục "Giao tiếp giữa service".

### Q: OpenFeign là gì, khác HTTP Interface ở đâu? Khi nào dùng RestClient, `@HttpExchange`, OpenFeign? (câu hỏi của bạn trong buổi học)

Cả ba đều để một service gọi HTTP sang service khác. Khác nhau ở **cách viết** và **thư viện nằm ở đâu**.

**RestClient: tự viết từng lời gọi (imperative).**

```java
InvoiceDto invoice = restClient.get()
        .uri("/invoices/{id}", id)
        .retrieve()
        .body(InvoiceDto.class);
```

**HTTP Interface (`@HttpExchange`): khai báo interface, Spring sinh code gọi.**

```java
@HttpExchange("/invoices")
interface InvoiceClient {
    @GetExchange("/{id}")
    InvoiceDto findById(@PathVariable String id);
}
```

Spring tạo một proxy (object giả đứng thay interface) cho `InvoiceClient`. Khi gọi `findById`, proxy đọc annotation rồi gọi `RestClient` bên dưới. Vậy HTTP Interface **không thay RestClient**, nó là lớp khai báo nằm trên RestClient. Cấu hình base URL, timeout, header, interceptor vẫn làm trên RestClient.

**OpenFeign: cũng khai báo interface, nhưng là thư viện khác.**

```java
@FeignClient(name = "invoice", url = "${invoice.url}")
interface InvoiceClient {
    @GetMapping("/invoices/{id}")
    InvoiceDto findById(@PathVariable String id);
}
```

Nhìn giống HTTP Interface, nhưng khác ở gốc:

| | HTTP Interface | OpenFeign |
| --- | --- | --- |
| Nằm ở | Spring Framework (có sẵn với `spring-boot-starter-web`) | Spring Cloud, thêm dependency và BOM Spring Cloud |
| Chạy trên | `RestClient` (hoặc `WebClient`) của Spring | client riêng của Feign, có encoder/decoder riêng |
| Annotation | `@HttpExchange`, `@GetExchange`... | `@FeignClient` + annotation của Spring MVC (`@GetMapping`) |
| Trạng thái | đang phát triển; Spring Framework 7 thêm `@ImportHttpServices` để đăng ký nhóm client gọn hơn | chế độ bảo trì: chỉ sửa lỗi, không thêm tính năng; chính Spring Cloud khuyên chuyển sang HTTP Interface |

**Chọn cái nào:**

- **`@HttpExchange`**: API nội bộ có hợp đồng cố định (bff gọi invoice, product, user-access). Đây là lựa chọn mặc định của repo (commit 14–17).
- **`RestClient` trực tiếp**: lời gọi một lần hoặc động, khó viết thành interface. Ví dụ: URL ghép lúc chạy, cần đọc status/header thô bằng `exchange()`, tải file lớn dạng stream. Cũng dùng khi gọi API bên ngoài có SDK riêng chưa đủ.
- **OpenFeign**: chỉ khi project cũ đã dùng sẵn và chưa đáng công chuyển. Project mới như repo này không chọn.

**So với NestJS:** bản NestJS gọi nội bộ bằng TCP transport (`ClientProxy.send`), gần với RestClient hơn: tự gọi từng lần bằng tên pattern. HTTP Interface giống việc bạn tự bọc `ClientProxy` trong một service có hàm `findById`, nhưng Spring sinh sẵn phần bọc đó.

### Q: Vì sao OpenFeign không được khuyến khích? (câu hỏi của bạn trong buổi học)

1. **Spring Cloud tự tuyên bố dừng phát triển.** Docs của Spring Cloud OpenFeign ghi project đã "feature-complete": chỉ sửa lỗi, không thêm tính năng, và khuyên chuyển sang HTTP Interface.
2. **Trùng chức năng.** Từ Spring Framework 6, client khai báo bằng interface đã có sẵn trong Spring. Thêm OpenFeign là giữ hai cách làm cùng một việc.
3. **Thêm dependency và rủi ro version.** Phải kéo BOM Spring Cloud và chọn đúng release train hợp với bản Spring Boot. Nâng Boot (ví dụ lên 4.x) có thể phải chờ Spring Cloud ra bản tương thích.
4. **Hai bộ máy song song.** Feign có encoder/decoder, retryer, logger, interceptor riêng. Spring phải viết lớp cầu nối sang message converter của Spring. Cấu hình, log, tracing chia làm hai kiểu so với `RestClient`.
5. **Không có tính năng mới.** Tính năng mới của Spring Framework 7 cho HTTP client (nhóm client `@ImportHttpServices`, cấu hình tập trung theo nhóm, API versioning) chỉ có cho HTTP Interface. OpenFeign chỉ blocking, chưa từng hỗ trợ reactive.

Kết luận: OpenFeign vẫn chạy tốt trong project cũ. Project mới chọn HTTP Interface vì ít dependency hơn, một bộ cấu hình (`RestClient`) và còn được phát triển tiếp.
