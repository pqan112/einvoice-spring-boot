# Cấu hình (configuration)

> Commit 07 tạo doc này: `@ConfigurationProperties` record, validation, profile, file `.env`. Commit 08 sẽ thêm phần cấu hình dùng chung giữa các service.

## Thuật ngữ (đọc trước)

- **(commit 07) Property:** 1 cặp key–giá trị cấu hình, ví dụ `server.port=8080`. Key viết bằng dấu chấm, giống đường dẫn trong object JSON.
- **(commit 07) Property source:** 1 nơi chứa property: `application.yaml`, file `.env`, biến môi trường, tham số dòng lệnh. Spring gộp tất cả thành 1 `Environment`. Giống `process.env` sau khi `ConfigModule` đã nạp file `.env`.
- **(commit 07) Thứ tự ưu tiên (precedence):** khi 2 nguồn có cùng key, nguồn ưu tiên cao thắng. Tham số dòng lệnh > biến môi trường hệ điều hành > file cấu hình (kể cả `.env` import). Giống luật "giấy dán sau đè giấy dán trước".
- **(commit 07) Binding:** Spring đọc các property có cùng tiền tố (`einvoice.app.*`) rồi đổ vào 1 object Java. Giống `registerAs('app', ...)` trả về object `AppConfig`.
- **(commit 07) `@ConfigurationProperties`:** đánh dấu 1 class/record để binding theo tiền tố. Kết quả là 1 bean, inject vào chỗ cần qua constructor.
- **(commit 07) Record:** class Java bất biến, viết 1 dòng: `record AppProperties(String name) {}`. Java tự sinh constructor, getter `name()`, `equals`. Giống `interface` + object readonly của TypeScript.
- **(commit 07) Constructor binding:** Spring tạo record bằng cách gọi constructor với giá trị đã đọc. Record chỉ có 1 constructor thì không cần `@ConstructorBinding`.
- **(commit 07) `@ConfigurationPropertiesScan`:** quét package của class main, tìm mọi class có `@ConfigurationProperties` và đăng ký thành bean. Cách khác: `@EnableConfigurationProperties(X.class)` liệt kê từng class.
- **(commit 07) Bean Validation (Jakarta Validation):** chuẩn kiểm tra dữ liệu bằng annotation như `@NotBlank`, `@Min`. Hibernate Validator là bản cài đặt, đến từ `spring-boot-starter-validation`. Giống schema zod.
- **(commit 07) `@Validated`:** bảo Spring chạy Bean Validation lên object sau khi binding. Thiếu annotation này thì `@NotBlank` bị bỏ qua.
- **(commit 07) Fail fast:** sai cấu hình thì dừng ngay lúc khởi động, không đợi tới request đầu tiên mới lỗi. Giống `process.exit(1)` trong `env.config.ts`.
- **(commit 07) FailureAnalyzer:** phần của Spring Boot biến exception lúc khởi động thành thông báo dễ đọc ("APPLICATION FAILED TO START", `Property`, `Reason`, `Action`). Với lỗi validation là `BindValidationFailureAnalyzer`.
- **(commit 07) Placeholder `${KEY:default}`:** trong YAML, thay bằng giá trị của `KEY` lấy từ các property source; không có thì dùng `default`. `${KEY:}` = mặc định chuỗi rỗng.
- **(commit 07) `spring.config.import`:** nạp thêm 1 file cấu hình. `optional:` = không có file thì bỏ qua. `[.properties]` = đọc file như `.properties` dù tên file là `.env`.
- **(commit 07) Profile:** tên 1 "chế độ chạy" (`dev`, `prod`). Khi profile `dev` bật, Spring nạp thêm `application-dev.yaml`, đè lên `application.yaml`. Giống chọn `.env.dev` hay `.env.prod` theo `NODE_ENV`.
- **(commit 07) `spring.profiles.default`:** profile dùng khi không ai bật profile nào. Bật profile khác: biến môi trường `SPRING_PROFILES_ACTIVE=prod` hoặc `--args='--spring.profiles.active=prod'`.
- **(commit 07) Relaxed binding:** Spring chấp nhận nhiều cách viết cùng 1 key: `einvoice.app.name`, `EINVOICE_APP_NAME` (biến môi trường). Kiểu viết biến môi trường chỉ được nhận từ biến môi trường thật, không từ file `.env` import.
- **(commit 07) Working directory:** thư mục mà chương trình "đứng" khi chạy; đường dẫn tương đối như `.env` tính từ đây. `./gradlew :services:invoice:bootRun` chạy trong `services/invoice/`.
- **(commit 07) Annotation processor:** chương trình chạy cùng `javac`, đọc annotation và sinh file. `spring-boot-configuration-processor` sinh `META-INF/spring-configuration-metadata.json` để IDE gợi ý key `einvoice.*`.
- **(commit 07) `ApplicationContextRunner`:** công cụ test tạo 1 Spring context nhỏ với đúng các cấu hình bạn đưa vào, chạy nhanh hơn `@SpringBootTest`. Context không khởi động được thì đọc lỗi qua `context.getStartupFailure()`.
- Bean, auto-configuration, BOM: xem [01](01-architecture-and-communication.md) và [02](02-gradle-multi-module.md#thuật-ngữ-đọc-trước).

## What I learned

(commit 07) Cấu hình Spring đi theo đường: các property source → `Environment` → binding vào record → validation → bean. Sai ở bước validation thì app không khởi động.

## So sánh với bản NestJS

(commit 07) NestJS `78a59f8` làm trong `apps/bff`; repo này làm trong `services/invoice` vì `bff` có từ commit 08.

| NestJS (`D:\workspace\einvoice`, commit `78a59f8`) | Repo này (commit 07) |
| --- | --- |
| `apps/bff/src/configuration/env.config.ts`: schema zod (`PORT` mặc định 8080, `GLOBAL_PREFIX` bắt buộc), `validateEnv` | `AppProperties` record + `@Validated` + `@NotBlank` (`spring-boot-starter-validation`) |
| `env.config.ts`: `envFile` chọn `.env.dev`/`.env.prod` theo `NODE_ENV` | profile: `spring.profiles.default: dev` + `application-dev.yaml` |
| `env.config.ts`: không có `.env` thì `process.exit(1)` | `optional:file:.env[.properties]`: không có file vẫn chạy; thiếu giá trị thì validation chặn |
| `apps/bff/src/configuration/app/app.config.ts`: `registerAs('app', ...)` → `AppConfig {port, globalPrefix}` | `@ConfigurationProperties("einvoice.app")` → `AppProperties(name)`; port dùng `server.port` của Spring |
| `apps/bff/src/configuration/configuration.ts`: `allConfigs = [appConfig]` | `@ConfigurationPropertiesScan` trên `InvoiceApplication` |
| `apps/bff/src/app/app.module.ts`: `ConfigModule.forRoot({isGlobal, cache, validate, envFilePath, load})` | auto-configuration của Spring Boot, không cần khai báo module |
| `apps/bff/src/main.ts`: `config.getOrThrow<AppConfig>(APP_CONFIG)`, `app.setGlobalPrefix` | inject `AppProperties` qua constructor; **không** có prefix (để BFF commit 08) |
| `package.json`: `zod`, `@nestjs/config` | `build.gradle.kts`: `spring-boot-starter-validation`, `spring-boot-configuration-processor` |
| `.gitignore`: `.env`, `.env.*.local` | `.gitignore` có sẵn từ commit 01: `.env`, `.env.*`, `!.env.example` |

Không có docker-compose trong `78a59f8`. NestJS thêm `docker-compose.provider.yml` dần theo tính năng: `dee9029` (mongo), `8949d7c` (postgres), `9ae5bfb` (keycloak), `8101140` (redis), `6656abf` (kafka). Repo này làm giống vậy.

## Core concept

(commit 07)

- 1 tiền tố = 1 record. Code chỉ inject record, không đọc `Environment` hay `@Value` rải rác.
- Key có sẵn của Spring (`server.port`, `logging.level.*`) thì dùng thẳng, không copy vào record.
- Giá trị bí mật/thay đổi theo máy: đặt placeholder trong YAML, giá trị thật trong `.env` hoặc biến môi trường.

## Architecture

(commit 07)

```text
biến môi trường OS ─┐ (ưu tiên cao hơn)
services/invoice/.env ─┤  spring.config.import
application-dev.yaml ──┤  (profile dev)
application.yaml ──────┘
          │  Environment
          ▼
  binding einvoice.app.* ──► AppProperties(name) ──► @Validated ──► bean
                                                     │ lỗi
                                                     ▼
                                       APPLICATION FAILED TO START
```

## Implementation (commit 07)

- `services/invoice/src/main/java/com/einvoice/invoice/config/AppProperties.java`
- `services/invoice/src/main/java/com/einvoice/invoice/InvoiceApplication.java` (`@ConfigurationPropertiesScan`)
- `services/invoice/src/main/resources/application.yaml`, `application-dev.yaml`
- `services/invoice/.env.example` (copy thành `.env`, không commit)
- `services/invoice/build.gradle.kts`
- `services/invoice/src/test/java/com/einvoice/invoice/config/AppPropertiesTest.java`

## Important code

(commit 07) Record cấu hình:

```java
/**
 * Typed settings bound from the {@code einvoice.app} prefix.
 *
 * @param name application name, must not be blank
 */
@Validated
@ConfigurationProperties("einvoice.app")
public record AppProperties(@NotBlank String name) {}
```

Javadoc `@param` thành mô tả của key trong file metadata (IDE hiện khi gõ `einvoice.app.name`).

`application.yaml`:

```yaml
spring:
  application:
    name: invoice
  config:
    import: optional:file:.env[.properties]
  profiles:
    default: dev

server:
  port: ${PORT:8080}

einvoice:
  app:
    name: ${APP_NAME:}
```

Test validation không cần khởi động cả app:

```java
private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class))
        .withUserConfiguration(TestConfig.class);

@Test
void failsWhenNameMissing() {
    contextRunner.run(context ->
            assertThat(context.getStartupFailure()).hasRootCauseInstanceOf(BindValidationException.class));
}
```

Dependency (version lấy từ BOM):

```kotlin
implementation("org.springframework.boot:spring-boot-starter-validation")
annotationProcessor("org.springframework.boot:spring-boot-configuration-processor")
```

## Common mistakes

(commit 07)

- **Quên `@Validated`** hoặc quên `spring-boot-starter-validation`: `@NotBlank` không chạy, app khởi động với giá trị `null`.
- **`${APP_NAME}` không có `:`**: thiếu biến thì lỗi "Could not resolve placeholder" thay vì lỗi validation rõ ràng. Dùng `${APP_NAME:}`.
- **Ghi `EINVOICE_APP_NAME=...` trong `.env`**: không binding được, vì relaxed binding kiểu biến môi trường chỉ áp cho biến môi trường thật. Trong `.env` ghi đúng tên placeholder (`APP_NAME`).
- **`.env` có `export KEY=...` hoặc dấu nháy**: file được đọc theo luật `.properties`, nháy thành 1 phần giá trị. Chỉ ghi `KEY=value`.
- **Đặt `.env` ở gốc repo**: `bootRun` chạy trong `services/invoice/`, nên không thấy file.
- **Biến môi trường OS trùng tên** (`PORT`) thắng `.env`: sửa `.env` mà port không đổi.
- **Import sai package ở Boot 4**: `ValidationAutoConfiguration` giờ ở `org.springframework.boot.validation.autoconfigure`; `AutoConfigurations` ở `org.springframework.boot.autoconfigure`.
- **Đặt `spring.profiles.active` trong `application-dev.yaml`**: không hợp lệ; key này chỉ đặt trong file không theo profile.

## Interview questions

(commit 07)

- `@ConfigurationProperties` khác `@Value` thế nào? Khi nào chọn cái nào?
- Record cần `@ConstructorBinding` không?
- Thứ tự ưu tiên giữa tham số dòng lệnh, biến môi trường và `application.yaml`?
- `application-dev.yaml` được nạp khi nào? `spring.profiles.default` khác `spring.profiles.active` thế nào?
- Làm sao để app không khởi động khi thiếu cấu hình?

## Things I should remember

(commit 07)

- Record + `@Validated` + `@ConfigurationPropertiesScan` = cấu hình có kiểu, kiểm tra lúc khởi động.
- Placeholder rỗng `${KEY:}` để validation báo lỗi.
- `.env` nằm cạnh `build.gradle.kts` của service, copy từ `.env.example`.
- Biến môi trường OS > `.env` > `application-<profile>.yaml` > `application.yaml`.

## Exercises

(commit 07)

1. Bỏ `@Validated`, xoá `.env`, chạy `bootRun`: app có chạy không? Trả lại như cũ.
2. Chạy với `SPRING_PROFILES_ACTIVE=prod`: log còn dòng debug của `com.einvoice` không? Vì sao?
3. Thêm field `@Min(1) int maxItems` vào record, chạy test và xem lỗi khi thiếu; rồi bỏ đi.
