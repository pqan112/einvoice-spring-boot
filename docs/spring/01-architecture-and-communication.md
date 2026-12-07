# Kiến trúc và giao tiếp giữa các service

> Commit 01 viết phần chọn monorepo, cách giao tiếp, agent. Các commit sau bổ sung phần code thật.

## Thuật ngữ (đọc trước)

- **Microservice:** chia hệ thống thành nhiều ứng dụng nhỏ, mỗi cái chạy riêng, có database riêng.
- **Monorepo:** nhiều project trong 1 repo git. **Polyrepo:** mỗi project 1 repo.
- **Multi-module (Gradle):** 1 build gồm nhiều module con, mỗi module ra 1 jar. Giống workspace của Nx/pnpm.
- **BFF (Backend for Frontend):** cổng vào duy nhất cho client, gom và chuyển request tới service bên trong.
- **Sync / async:** sync = gọi và chờ trả lời (HTTP, gRPC). Async = gửi event rồi làm việc khác (Kafka).
- **HTTP Interface (`@HttpExchange`):** khai báo 1 Java interface, Spring tự sinh code gọi HTTP. Giống viết interface rồi để framework làm client.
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
