# Commit 08 — service `bff` và cấu hình chung trong `common-web`

- **Commit:** (chờ commit)
- **Kiến thức:** [Thuật ngữ](../spring/03-configuration.md#thuật-ngữ-đọc-trước) · [So sánh NestJS](../spring/03-configuration.md#commit-08-cấu-hình-dùng-chung-giữa-các-service) · [Implementation (commit 08)](../spring/03-configuration.md#implementation-commit-08) · [Common mistakes](../spring/03-configuration.md#common-mistakes)

## Mục tiêu

- Thêm service thứ 2, `bff` (cửa vào duy nhất của client), với prefix công khai `/api`.
- Đưa cấu hình mà mọi service lặp lại (nạp `.env`, profile `dev` mặc định, log debug khi dev) vào 1 file YAML trong `libs/common-web`.
- Mỗi service 1 port, để `bff` và `invoice` chạy cùng lúc.
- Bản NestJS tương ứng: `d7e7816 chore/setup: update skills and create base configurations across services` (`libs/configuration/src/lib/base.config.ts`).

## Đã làm

- `settings.gradle.kts`: `include("services:bff")`.
- `libs/common-web/src/main/resources/einvoice-common.yaml` (mới): `spring.config.import: optional:file:.env[.properties]`, `spring.profiles.default: dev`.
- `libs/common-web/src/main/resources/einvoice-common-dev.yaml` (mới): `logging.level.com.einvoice: debug`.
- `services/bff/` (mới):
  - `build.gradle.kts`: `spring-service`, `common-web`, `spring-boot-starter-webmvc`, devtools, `spring-boot-starter-webmvc-test`.
  - `BffApplication.java` (`com.einvoice.bff`).
  - `application.yaml`: name `bff`, import `classpath:einvoice-common.yaml`, `server.port: ${PORT:8080}`, `server.servlet.context-path: /api`.
  - `.env.example`: `PORT=8080`.
  - `BffApplicationTests` (4 test).
- `services/invoice/src/main/resources/application.yaml`: import `classpath:einvoice-common.yaml` thay cho import `.env` + `profiles.default`; port `${PORT:8081}`.
- `services/invoice/src/main/resources/application-dev.yaml`: xoá (đã chuyển vào file chung).
- `services/invoice/.env.example`: `PORT=8081`.
- Không thêm dependency.

## Quyết định

- **Chỉ thêm `bff`.** Service khác đến cùng tính năng của nó: product 22, user-access 26, authorizer 27, pdf-generator 45/46, media 47, mail 51. Không tạo 8 module rỗng. NestJS `d7e7816` cũng chỉ có `bff` và `api`.
- **Port 808x:** `bff` 8080 (công khai, giống NestJS `BFF_PORT`), `invoice` 8081; giữ chỗ product 8082, user-access 8083, authorizer 8084, pdf-generator 8085, media 8086, mail 8087. Không dùng 3001–3006 của NestJS.
- **File YAML chung trong `libs/common-web`**, import bằng `classpath:`. Không chọn: copy vào từng service (trùng lặp), đặt tên `application.yaml` trong lib (bị `application.yaml` của service che), `EnvironmentPostProcessor` (code Java + "phép thuật" cho 3 key), lib mới `libs/common-config` (1 module chỉ để chứa 2 file).
- **`/api` = `server.servlet.context-path` trong YAML của `bff`.** Không chọn: `PathMatchConfigurer.addPathPrefix` (chỉ áp controller, cần class Java), `spring.mvc.servlet.path` (chỉ đổi mapping của DispatcherServlet), biến môi trường `GLOBAL_PREFIX` như NestJS (giá trị không đổi).
- **Spring Cloud Gateway để commit 10** (bạn chọn): chưa có route nào để chuyển tiếp. Đã tra sẵn: Spring Cloud 2026.0.0 (hợp Boot 4.2.x), starter `spring-cloud-starter-gateway-server-webmvc`, route ở `spring.cloud.gateway.server.webmvc.routes`, filter `StripContextPath` đặt đầu tiên.
- **`bff` không có `@ConfigurationProperties`:** chưa có key riêng. `AppProperties` vẫn ở `invoice`.

## Pitfall

- **File import thắng file gọi nó.** Key có ở cả `einvoice-common.yaml` và `application.yaml` của service thì giá trị file chung thắng. File chung chỉ giữ key mà service không bao giờ đặt (port, name ở lại service).
- **`.env` cũ:** `services/invoice/.env` còn `PORT=8080` thì đè mặc định 8081, đụng port với `bff`. Sửa thành `PORT=8081`.
- **Không có `.env`:** `invoice` dừng với "einvoice.app.name ... must not be blank" (đúng thiết kế). Copy `.env.example` thành `.env` cho từng service.
- **`einvoice-common-dev.yaml` không được chứa `spring.profiles.*`** (file theo profile).

## Test

- `BffApplicationTests` (`@SpringBootTest`, inject `Environment`):
  - `contextLoads`.
  - `servesUnderApiContextPath`: `server.servlet.context-path` = `/api`.
  - `usesDevProfileByDefault`: `getDefaultProfiles()` có `dev`. Chứng minh `spring.profiles.default` đặt trong file import từ classpath vẫn có tác dụng.
  - `loadsSharedDevLogging`: `logging.level.com.einvoice` = `debug`. Chứng minh biến thể `-dev` của file import được nạp.
- `invoice`: `InvoiceApplicationTests`, `AppPropertiesTest` vẫn xanh.
- `./gradlew spotlessApply build` xanh (~47s).

## Quan sát

```bash
cp services/bff/.env.example services/bff/.env
cp services/invoice/.env.example services/invoice/.env   # hoặc sửa PORT=8081 trong .env cũ
./gradlew :services:bff:bootRun       # log: falling back to 1 default profile: "dev"
                                      #      Tomcat started on port 8080 (http) with context path '/api'
./gradlew :services:invoice:bootRun   # terminal khác: port 8081, context path '/', profile dev
./gradlew projects                    # có :services:bff
```

## Câu hỏi trong buổi

- Không có câu hỏi kiến thức trong buổi này.
