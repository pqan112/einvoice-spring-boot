# Commit 07 — cấu hình có kiểu, profile và file `.env`

- **Commit:** (chờ commit)
- **Kiến thức:** [Thuật ngữ](../spring/03-configuration.md#thuật-ngữ-đọc-trước) · [So sánh NestJS](../spring/03-configuration.md#so-sánh-với-bản-nestjs) · [Implementation (commit 07)](../spring/03-configuration.md#implementation-commit-07) · [Common mistakes](../spring/03-configuration.md#common-mistakes)

## Mục tiêu

- Cấu hình của `invoice` có kiểu (record Java) và được kiểm tra lúc khởi động: thiếu giá trị bắt buộc thì app **không chạy**, in lỗi dễ đọc.
- Giá trị lấy từ file `.env` của service (không commit), mẫu ở `.env.example`.
- Có profile `dev` bật mặc định.
- Bản NestJS tương ứng: `78a59f8 chore/setup: setup global configuration`.

## Đã làm

- `services/invoice/src/main/java/com/einvoice/invoice/config/AppProperties.java` (mới): `record AppProperties(@NotBlank String name)`, `@Validated`, `@ConfigurationProperties("einvoice.app")`.
- `InvoiceApplication.java`: thêm `@ConfigurationPropertiesScan`.
- `application.yaml`: `spring.config.import: optional:file:.env[.properties]`, `spring.profiles.default: dev`, `server.port: ${PORT:8080}`, `einvoice.app.name: ${APP_NAME:}`.
- `application-dev.yaml` (mới): `logging.level.com.einvoice: debug`.
- `services/invoice/.env.example` (mới): `PORT=8080`, `APP_NAME=invoice`. File `.env` thật đã bị `.gitignore` bỏ qua.
- `build.gradle.kts`: thêm `spring-boot-starter-validation` và `annotationProcessor("...:spring-boot-configuration-processor")`.
- Test: `AppPropertiesTest` (mới, 3 ca), `InvoiceApplicationTests` truyền `einvoice.app.name=invoice`.

## Quyết định

- **Không có docker-compose ở commit này** (bạn chọn). NestJS `78a59f8` cũng không có. Mỗi container thêm ở commit dùng nó: Mongo 19, Postgres 21, Keycloak 27, Redis 35, Kafka 50.
- **Mỗi service 1 file `.env`** (`services/invoice/.env`), không đặt ở gốc repo. `bootRun` chạy trong thư mục module, nên không phải sửa Gradle.
- **Service nội bộ không có prefix `/api`.** Prefix công khai thuộc về BFF (commit 08). Vì vậy không có `WebConfig`/`addPathPrefix`.
- **Field `name` chỉ để học.** Nó sẽ được thay hoặc mở rộng khi có cấu hình thật (mail, Stripe, Cloudinary).
- **Port dùng key có sẵn của Spring** (`server.port`), không copy vào record.
- **`optional:`** khi import `.env`: trong Docker (commit 60+) giá trị đến từ biến môi trường, không có file. Thiếu key vẫn bị `@NotBlank` bắt.
- **Dependency ghi dạng chuỗi** trong `build.gradle.kts` cho giống code hiện có. Chuyển vào `libs.versions.toml` ở commit 57.

## Pitfall

- `${APP_NAME:}` có dấu `:` = mặc định chuỗi rỗng. Nhờ vậy `@NotBlank` báo lỗi rõ (`Property: einvoice.app.name`). Viết `${APP_NAME}` (không `:`) thì lỗi là "Could not resolve placeholder", khó đọc hơn.
- Relaxed binding kiểu biến môi trường (`EINVOICE_APP_NAME` → `einvoice.app.name`) **không** áp cho key trong file `.env` được import. Phải đọc qua placeholder như trên.
- Biến môi trường của hệ điều hành **thắng** `.env`. Máy có sẵn biến `PORT` thì `.env` bị lờ.
- Boot 4 tách module: `ValidationAutoConfiguration` ở `org.springframework.boot.validation.autoconfigure` (jar `spring-boot-validation`), không còn ở `org.springframework.boot.autoconfigure.validation`.

## Test

- `AppPropertiesTest` (`ApplicationContextRunner`, không khởi động cả app): có `name` → bean có giá trị `invoice`; thiếu `name` → lỗi gốc `BindValidationException`; `name` toàn khoảng trắng → `BindValidationException`.
- `InvoiceApplicationTests.contextLoads` vẫn chạy (CI không có `.env`, nên test tự truyền property).
- `./gradlew build` xanh.

## Quan sát

```bash
./gradlew :services:invoice:bootRun          # chưa có .env -> APPLICATION FAILED TO START
                                             #   Property: einvoice.app.name ... must not be blank
cp services/invoice/.env.example services/invoice/.env
./gradlew :services:invoice:bootRun          # log: profile "dev" mặc định, Tomcat 8080
# sửa PORT=8081 trong .env -> chạy lại -> Tomcat 8081
# services/invoice/build/classes/java/main/META-INF/spring-configuration-metadata.json có einvoice.app.name
```

## Câu hỏi trong buổi

- Không có câu hỏi kiến thức trong buổi này.
