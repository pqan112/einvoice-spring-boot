# Cấu hình (configuration)

> Commit 07 tạo doc này: `@ConfigurationProperties` record, validation, profile, file `.env`. Commit 08 thêm cấu hình dùng chung giữa các service (file YAML trong `libs/common-web`), service `bff`, prefix `/api` và bảng port.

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
- **(commit 08) Classpath resource:** file nằm trong thư mục `src/main/resources` của 1 module. Khi build, file vào jar; service nào phụ thuộc module đó thì "thấy" file qua đường dẫn `classpath:tên-file`. Giống file JSON nằm trong 1 package npm mà app import được.
- **(commit 08) Import file từ classpath:** `spring.config.import: classpath:einvoice-common.yaml` nạp thêm 1 file YAML nằm trong jar của lib. Khác `file:` (tìm theo thư mục đang chạy).
- **(commit 08) Biến thể theo profile của file import:** khi import `einvoice-common.yaml` và profile `dev` đang bật, Spring tự nạp thêm `einvoice-common-dev.yaml` nếu có. Giống luật `application.yaml` / `application-dev.yaml`, áp cho cả file import.
- **(commit 08) Import lồng nhau:** file được import lại có `spring.config.import` của riêng nó. `einvoice-common.yaml` import tiếp `.env`. Mỗi file chỉ nạp 1 lần dù khai báo nhiều chỗ.
- **(commit 08) "File import thắng file gọi nó":** giá trị trong file được import **đè** giá trị trong file khai báo import. Giống dán tờ giấy mới lên trên tờ cũ: tờ `einvoice-common.yaml` nằm trên `application.yaml`.
- **(commit 08) Context path:** tiền tố chung của mọi URL trong 1 app servlet, đặt bằng `server.servlet.context-path`. `/api` → controller `/invoices` thành `/api/invoices`. Giống `app.setGlobalPrefix('api')` của NestJS.
- **(commit 08) BFF (Backend For Frontend):** service duy nhất client gọi vào; nó chuyển tiếp hoặc gom dữ liệu từ các service nội bộ. Giống quầy lễ tân: khách chỉ nói chuyện với lễ tân, lễ tân gọi các phòng ban.
- **(commit 08) Bảng port (port scheme):** quy ước mỗi service 1 port cố định trên máy dev, để chạy nhiều service cùng lúc không đụng nhau.
- **(commit 08) Spring Cloud release train:** 1 bộ version các project Spring Cloud đã test chung, có BOM `spring-cloud-dependencies`. Mỗi train hợp với 1 dải version Boot (2026.0.x ↔ Boot 4.2.x). Chưa dùng ở commit 08, ghi trước cho commit 10.

- Bean, auto-configuration, BOM: xem [01](01-architecture-and-communication.md) và [02](02-gradle-multi-module.md#thuật-ngữ-đọc-trước).

## What I learned

(commit 07) Cấu hình Spring đi theo đường: các property source → `Environment` → binding vào record → validation → bean. Sai ở bước validation thì app không khởi động.

(commit 08) Spring Boot ghép cấu hình từ nhiều file theo thứ tự cố định. Phần cấu hình chung của nhiều service được đặt trong 1 file YAML ở lib; mỗi service import file đó. Vì file import thắng file gọi nó, file chung chỉ chứa key mà service không bao giờ tự đặt.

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

### (commit 08) Cấu hình dùng chung giữa các service

| NestJS (`D:\workspace\einvoice`, commit `d7e7816`) | Repo này (commit 08) |
| --- | --- |
| `libs/configuration/src/lib/base.config.ts`: `envFile` theo `NODE_ENV`, kiểm tra có `.env` | `libs/common-web/src/main/resources/einvoice-common.yaml`: `optional:file:.env[.properties]`, `spring.profiles.default: dev` |
| `base.config.ts`: `baseEnvSchema` (`NODE_ENV`, `GLOBAL_PREFIX`) | `NODE_ENV` → profile (có sẵn của Spring); `GLOBAL_PREFIX` → chỉ `bff`, ghi thẳng `/api` |
| `base.config.ts`: `defineEnv(schema)` sinh `validateEnv`/`getEnv` cho từng app | không cần: mỗi service tự có record `@ConfigurationProperties` khi cần (`bff` chưa có) |
| `IS_DEV` dẫn xuất từ `NODE_ENV` | `einvoice-common-dev.yaml` chỉ nạp khi profile `dev` bật (log debug) |
| `apps/bff/src/configuration/env.config.ts`: `baseEnvSchema.extend({ PORT })` | `services/bff/src/main/resources/application.yaml`: `server.port: ${PORT:8080}` |
| `apps/bff/src/main.ts`: `app.setGlobalPrefix(globalPrefix)` | `server.servlet.context-path: /api` trong YAML của `bff` |
| `apps/api/src/main.ts` cũng `setGlobalPrefix` (mọi app có prefix) | service nội bộ (`invoice`) **không** có prefix, context path `/` |
| port: `BFF_PORT` 8080, `INVOICE_PORT` 3001, product 3002, user-access 3003, authorizer 3004, pdf 3005, media 3006 | 808x: bff 8080, invoice 8081, giữ chỗ product 8082, user-access 8083, authorizer 8084, pdf-generator 8085, media 8086, mail 8087 |

Ở `d7e7816`, NestJS chỉ có app `bff` và `api`. Các app khác thêm theo tính năng (`8949d7c` product, `9ae5bfb` authorizer, ...). Repo này cũng vậy: commit 08 chỉ thêm `bff`.

## Core concept

(commit 07)

- 1 tiền tố = 1 record. Code chỉ inject record, không đọc `Environment` hay `@Value` rải rác.
- Key có sẵn của Spring (`server.port`, `logging.level.*`) thì dùng thẳng, không copy vào record.
- Giá trị bí mật/thay đổi theo máy: đặt placeholder trong YAML, giá trị thật trong `.env` hoặc biến môi trường.

(commit 08)

- File chung đặt trong lib mà ≥ 2 service dùng (`bff`, `invoice`), không copy vào từng service.
- File chung **không** được tên `application.yaml`: service cũng có `application.yaml` ở classpath, chỉ 1 file được nạp.
- Key riêng của service (`spring.application.name`, `server.port`, `einvoice.app.*`) ở lại `application.yaml` của service. File chung không chứa các key đó.
- Prefix công khai chỉ ở BFF. Service nội bộ giữ path gốc.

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

(commit 08)

```text
services/bff/src/main/resources/application.yaml      (name bff, port, context-path /api)
services/invoice/src/main/resources/application.yaml  (name invoice, port, einvoice.app.name)
        │ spring.config.import: classpath:einvoice-common.yaml
        ▼
libs/common-web/.../einvoice-common.yaml   ──import──► services/<svc>/.env   (optional)
        │ profile dev bật
        ▼
libs/common-web/.../einvoice-common-dev.yaml   (log debug)
        │ biến môi trường OS đè tất cả
        ▼
   Environment của từng service

client ──► bff :8080 /api/...      invoice :8081 /...   (chưa có route nối 2 service)
```

Đã kiểm bằng docs + test: file import thắng file gọi nó; biến thể `-dev` của file import được nạp; `spring.profiles.default` đặt trong file import vẫn có tác dụng; biến môi trường OS thắng mọi file. Thứ tự chính xác giữa `.env`, `einvoice-common-dev.yaml` và `application-<profile>.yaml` của service mới suy ra từ docs, chưa test.

## Implementation (commit 07)

- `services/invoice/src/main/java/com/einvoice/invoice/config/AppProperties.java`
- `services/invoice/src/main/java/com/einvoice/invoice/InvoiceApplication.java` (`@ConfigurationPropertiesScan`)
- `services/invoice/src/main/resources/application.yaml`, `application-dev.yaml` (`application-dev.yaml` bị xoá ở commit 08, nội dung chuyển vào `einvoice-common-dev.yaml`)
- `services/invoice/.env.example` (copy thành `.env`, không commit)
- `services/invoice/build.gradle.kts`
- `services/invoice/src/test/java/com/einvoice/invoice/config/AppPropertiesTest.java`

## Implementation (commit 08)

- `settings.gradle.kts`: thêm `include("services:bff")`.
- `libs/common-web/src/main/resources/einvoice-common.yaml` (mới), `einvoice-common-dev.yaml` (mới). Lib chưa có code Java, chỉ có resource.
- `services/bff/` (mới): `build.gradle.kts`, `src/main/java/com/einvoice/bff/BffApplication.java`, `src/main/resources/application.yaml`, `.env.example` (`PORT=8080`), `src/test/java/com/einvoice/bff/BffApplicationTests.java`.
- `services/invoice/src/main/resources/application.yaml`: bỏ import `.env` và `profiles.default` (đã vào file chung), import `classpath:einvoice-common.yaml`, port `${PORT:8081}`.
- `services/invoice/src/main/resources/application-dev.yaml`: **xoá** (log debug chuyển vào `einvoice-common-dev.yaml`).
- `services/invoice/.env.example`: `PORT=8081`.
- Không thêm dependency. Spring Cloud Gateway để commit 10.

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

(commit 08) File chung trong lib:

```yaml
# libs/common-web/src/main/resources/einvoice-common.yaml
spring:
  config:
    import: optional:file:.env[.properties]
  profiles:
    default: dev
```

```yaml
# libs/common-web/src/main/resources/einvoice-common-dev.yaml
logging:
  level:
    com.einvoice: debug
```

`file:.env` tính theo thư mục đang chạy (`services/<svc>/` khi `bootRun`), không theo vị trí jar của lib. Vì vậy mỗi service vẫn đọc `.env` của chính nó.

`bff`:

```yaml
# services/bff/src/main/resources/application.yaml
spring:
  application:
    name: bff
  config:
    import: classpath:einvoice-common.yaml

server:
  port: ${PORT:8080}
  servlet:
    context-path: /api
```

`services/bff/build.gradle.kts` giống `invoice` nhưng không có validation/configuration-processor (`bff` chưa có record cấu hình):

```kotlin
dependencies {
    implementation(project(":libs:common-web"))
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    developmentOnly("org.springframework.boot:spring-boot-devtools")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
}
```

Test chứng minh file chung được nạp (`bff` không tự đặt 2 key này):

```java
@Test
void usesDevProfileByDefault() {
    assertThat(env.getDefaultProfiles()).contains("dev");
}

@Test
void loadsSharedDevLogging() {
    assertThat(env.getProperty("logging.level.com.einvoice")).isEqualTo("debug");
}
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

(commit 08)

- **Đặt cùng 1 key ở `einvoice-common.yaml` và `application.yaml` của service:** giá trị trong file chung thắng, không có cảnh báo. File chung chỉ chứa key mà service không đặt; muốn đổi theo service thì dùng `application-<profile>.yaml`, `.env` hoặc biến môi trường.
- **Đặt tên file chung là `application.yaml`:** service cũng có `application.yaml` nên chỉ 1 file được nạp, file của lib bị che.
- **Đặt `spring.profiles.*` trong `einvoice-common-dev.yaml`:** không hợp lệ; file theo profile không được chứa `spring.profiles.active/default/include/group`.
- **`.env` cũ còn `PORT=8080` trong `services/invoice/`:** `.env` đè mặc định `8081`, `invoice` đụng port với `bff`. Sửa `.env` thành `PORT=8081`.
- **Không có `services/invoice/.env`:** `invoice` dừng với "einvoice.app.name ... must not be blank" (đúng như thiết kế commit 07). `bff` vẫn chạy vì không có key bắt buộc.
- **Gọi `http://localhost:8080/invoices` trên `bff`:** 404, vì mọi URL của `bff` bắt đầu bằng `/api`.
- **(commit 10, ghi trước) Gateway + context path:** predicate `Path=` của Gateway WebMVC so khớp path **không có** `/api`, nhưng URL gửi xuống service vẫn còn `/api`. Phải đặt filter `StripContextPath` đầu tiên.

## Interview questions

(commit 07)

- `@ConfigurationProperties` khác `@Value` thế nào? Khi nào chọn cái nào?
- Record cần `@ConstructorBinding` không?
- Thứ tự ưu tiên giữa tham số dòng lệnh, biến môi trường và `application.yaml`?
- `application-dev.yaml` được nạp khi nào? `spring.profiles.default` khác `spring.profiles.active` thế nào?
- Làm sao để app không khởi động khi thiếu cấu hình?

(commit 08)

- Vì sao file chung trong lib không đặt tên `application.yaml`?
- File import và file gọi import có cùng key: bên nào thắng?
- `server.servlet.context-path` khác `PathMatchConfigurer.addPathPrefix` thế nào?
- Vì sao prefix `/api` chỉ đặt ở BFF?
- Vì sao chưa tạo đủ 8 service ngay?

## Things I should remember

(commit 07)

- Record + `@Validated` + `@ConfigurationPropertiesScan` = cấu hình có kiểu, kiểm tra lúc khởi động.
- Placeholder rỗng `${KEY:}` để validation báo lỗi.
- `.env` nằm cạnh `build.gradle.kts` của service, copy từ `.env.example`.
- Biến môi trường OS > `.env` > `application-<profile>.yaml` > `application.yaml`.

(commit 08)

- File chung: `classpath:einvoice-common.yaml` trong `libs/common-web`, kèm `einvoice-common-dev.yaml`.
- File import thắng file gọi nó: file chung không chứa key service tự đặt.
- `bff` 8080 + `/api`; `invoice` 8081, không prefix; 8082–8087 giữ chỗ.
- Mỗi service 1 `.env` (`cp services/<svc>/.env.example services/<svc>/.env`).
- Gateway WebMVC đến ở commit 10: Spring Cloud 2026.0.0, `spring-cloud-starter-gateway-server-webmvc`, `StripContextPath` đầu tiên.

## Exercises

(commit 07)

1. Bỏ `@Validated`, xoá `.env`, chạy `bootRun`: app có chạy không? Trả lại như cũ.
2. Chạy với `SPRING_PROFILES_ACTIVE=prod`: log còn dòng debug của `com.einvoice` không? Vì sao?
3. Thêm field `@Min(1) int maxItems` vào record, chạy test và xem lỗi khi thiếu; rồi bỏ đi.

(commit 08)

4. Thêm `server.port: 9999` vào `einvoice-common.yaml`, chạy `bff` không có `.env` và không có biến `PORT`: port nào? Vì sao? Trả lại như cũ.
5. Chạy `bff` với `SPRING_PROFILES_ACTIVE=prod`: log còn dòng debug `com.einvoice` không?
6. Chạy `bff` và `invoice` cùng lúc, mở `http://localhost:8080/api` và `http://localhost:8080/`: mỗi URL trả gì?
