# Commit 04 — build-logic convention plugins + lib common-web

- **Commit:** (chờ commit)
- **Kiến thức:** [Implementation (commit 04)](../spring/02-gradle-multi-module.md#implementation-commit-04) · [Q: Dùng common-web thì phải build gì?](../spring/02-gradle-multi-module.md#q-dùng-common-web-thì-phải-build-gì-câu-hỏi-của-bạn-trong-buổi-học) · [Convention plugin](../spring/02-gradle-multi-module.md#convention-plugin)

## Mục tiêu

Gom cấu hình build lặp lại (Java 25, JUnit, plugin Spring) vào `build-logic/` để mỗi module chỉ cần 1 dòng `plugins { id("spring-service") }` hoặc `id("spring-library")`. Tạo lib chung đầu tiên `libs/common-web` (rỗng) và nối `invoice` vào nó.

## Đã làm

- `build-logic/` là 1 **included build** riêng:
  - `build-logic/settings.gradle.kts`: repo `gradlePluginPortal()`, đọc chung catalog `../gradle/libs.versions.toml`.
  - `build-logic/build.gradle.kts`: plugin `kotlin-dsl` + 2 jar plugin Spring (`libs.spring.boot.gradle.plugin`, `libs.spring.dependency.management.plugin`).
  - `src/main/kotlin/java-conventions.gradle.kts`: toolchain Java 25, `useJUnitPlatform()`, `junit-platform-launcher`.
  - `src/main/kotlin/spring-service.gradle.kts`: `java-conventions` + `org.springframework.boot` + `io.spring.dependency-management`.
  - `src/main/kotlin/spring-library.gradle.kts`: `java-conventions` + `java-library` + dependency-management + `mavenBom(SpringBootPlugin.BOM_COORDINATES)`, không áp plugin Boot.
- `settings.gradle.kts`: `pluginManagement { includeBuild("build-logic") }` đứng đầu file, thêm `include("libs:common-web")`.
- `gradle/libs.versions.toml`: `[plugins]` đổi thành `[libraries]` (`spring-boot-gradle-plugin`, `spring-dependency-management-plugin`), vẫn dùng chung `version.ref`.
- `libs/common-web/build.gradle.kts`: chỉ `plugins { id("spring-library") }`, chưa có `src/`.
- `services/invoice/build.gradle.kts`: `id("spring-service")`, bỏ toolchain / `withType<Test>` / launcher (đã vào convention plugin), thêm `implementation(project(":libs:common-web"))`.

So với NestJS (`D:\workspace\einvoice`, `da10011 generate common libraries`): commit đó tạo `libs/constants` (`project.json`, `tsconfig.lib.json`) và `apps/bff`, sửa `tsconfig.base.json` paths và `nx.json`. Ở đây `bff` để commit 08.

## Quyết định

- **Included build `build-logic/`**, không dùng `subprojects {}` / `allprojects {}` ở root: không ghép mọi module với nhau, không chặn configuration cache (commit 57).
- **Jar plugin Spring nằm trong `[libraries]`** của catalog: khối `plugins {}` trong precompiled plugin không đọc được catalog và không cho ghi `version`, nên jar plugin phải là dependency của `build-logic`. Không dùng cách ghép chuỗi marker `id:id.gradle.plugin:version` (đúng nhưng khó đọc).
- **`spring-library` không áp plugin Boot**: lib không cần `bootJar`, Boot 4.2 không tự tắt nó. Chỉ lấy BOM.
- **Chỉ tạo 1 lib `common-web`** (bạn chọn): lib chỉ có khi ≥ 2 service dùng. Không tạo trước `common-http` (15), `common-security` (31)...
- **`invoice` dùng `common-web` ngay** (bạn chọn): chứng minh đường nối hoạt động. Code thật vào lib từ commit 11.
- **Không `group`/`version`**: không publish jar (giữ quyết định commit 03).
- Tên commit theo diff: `chore/setup: add build-logic convention plugins and common-web lib` (hẹp hơn tên tạm "generate common libraries": chỉ 1 lib rỗng).

## Pitfall

- `pluginManagement {}` phải là khối đầu tiên trong `settings.gradle.kts`.
- `junit-platform-launcher` trong `java-conventions` không ghi version, lấy từ BOM Boot do plugin `spring-*` thêm. Áp `java-conventions` một mình sẽ thiếu version.
- Trong file `.gradle.kts` của `build-logic/src/main/kotlin` không có biến `libs` type-safe.

## Test

- Không thêm test Java (commit không có code).
- `InvoiceApplicationTests.contextLoads` vẫn pass qua convention plugin: chứng minh toolchain, JUnit Platform, BOM đã chuyển đúng.
- `./gradlew build`: `BUILD SUCCESSFUL`; các task của `:libs:common-web` báo `NO-SOURCE` (lib chưa có code).
- `kotlin-dsl` biên dịch được trên JDK 25 với Gradle 9.9.3.

## Quan sát

```bash
./gradlew projects                     # thấy :libs:common-web và :services:invoice
./gradlew build
./gradlew :services:invoice:dependencies --configuration runtimeClasspath   # có dòng project :libs:common-web
./gradlew :services:invoice:bootRun    # log [invoice], Tomcat port 8080
```

(PowerShell: `.\gradlew`.) Lệnh `./gradlew :services:invoice:buildEnvironment` dùng để xem jar plugin từ build-logic; output của nó chưa được kiểm trong buổi này.

Dọn dẹp: thư mục rỗng `invoice/` ở gốc repo còn sót từ commit 03 (git không theo dõi). Bạn tự xoá: `Remove-Item invoice` (PowerShell).

## Câu hỏi trong buổi

- Dùng `common-web` thì có phải build riêng không? Không, Gradle tự build project dependency → [Q trong doc 02](../spring/02-gradle-multi-module.md#q-dùng-common-web-thì-phải-build-gì-câu-hỏi-của-bạn-trong-buổi-học).
