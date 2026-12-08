# Commit 03 — Init Gradle multi-module với Spring Boot

- **Commit:** (chờ commit)
- **Kiến thức:** [BOM của Spring Boot](../spring/02-gradle-multi-module.md#bom-của-spring-boot) · [Implementation (commit 03)](../spring/02-gradle-multi-module.md#implementation-commit-03)

## Mục tiêu

Biến project mẫu Initializr (1 project đơn ở `invoice/`) thành khung multi-module: 1 wrapper ở gốc, version 1 chỗ, service đầu tiên `:services:invoice` chạy được.

## Đã làm

- `gradlew`, `gradlew.bat`, `gradle/wrapper/` (Gradle 9.9.3) chuyển lên gốc repo.
- `settings.gradle.kts`: `rootProject.name`, `mavenCentral()` chung, `include("services:invoice")`.
- `gradle/libs.versions.toml`: Spring Boot 4.2.0, `io.spring.dependency-management` 1.1.7.
- `services/invoice/build.gradle.kts`: plugin qua `alias(libs.plugins...)`, toolchain Java 25, `webmvc`, `devtools` (developmentOnly), `webmvc-test`.
- `services/invoice/src`: `InvoiceApplication`, test `contextLoads`, `application.yaml` sửa sang cú pháp YAML.
- Bỏ `HELP.md`, `settings.gradle.kts`, `.gitignore`, `.gitattributes` riêng của project mẫu (gốc repo đã có).

## Quyết định

- BOM qua plugin `io.spring.dependency-management`, không dùng `platform(...)`: giống Initializr, đổi version bằng 1 property, không phải thêm `platform` cho `developmentOnly`. Xem lại ở commit 57.
- Không tạo `build.gradle.kts` gốc, không `apply false`, không `gradle.properties`: mới 1 module. Convention plugin ở commit 04, cache ở commit 57.
- Chưa có controller: commit này chỉ dựng khung.
- Bỏ `group`/`version` của project mẫu: service không publish jar, jar thành `invoice.jar`. Nếu cần sẽ đặt 1 lần trong convention plugin (commit 04).

## Pitfall

- `application.yaml` do Initializr sinh chứa `spring.application.name=invoice` (cú pháp properties). YAML không báo lỗi, chỉ bỏ qua. Sửa thành key lồng nhau.

## Test

- `InvoiceApplicationTests.contextLoads()` (`@SpringBootTest`): khởi động toàn bộ Spring context; bean nào lỗi thì test fail.
- `./gradlew build`: `BUILD SUCCESSFUL`, 8 task.

## Quan sát

```bash
./gradlew projects                     # Root project 'einvoice-spring-boot' → :services → :services:invoice
./gradlew :services:invoice:bootRun    # PowerShell: .\gradlew :services:invoice:bootRun
```

Log cần thấy:

```text
INFO 16220 --- [invoice] [  restartedMain] o.s.boot.tomcat.TomcatWebServer : Tomcat started on port 8080 (http) with context path '/'
INFO 16220 --- [invoice] [  restartedMain] c.einvoice.invoice.InvoiceApplication : Started InvoiceApplication in 2.376 seconds
```

- `[invoice]`: tên app đọc từ `application.yaml` (chứng minh YAML đã sửa đúng).
- `restartedMain`: thread của devtools, nghĩa là hot reload đang bật.

`curl -i localhost:8080` trả `404` JSON (`NoResourceFoundException`): đúng, vì chưa có controller. JSON có `trace` vì devtools bật in stack trace khi chạy dev.

## Câu hỏi trong buổi

- Extension cần cài cho Devin (format, check Java/Gradle): câu hỏi về công cụ, ghi ở [setup](../setup/windows-dev-environment.md).
