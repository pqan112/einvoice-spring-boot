# Gradle và multi-module

> Commit 02 viết phần lý thuyết và bài tập. Commit 03 (init) và 04 (build-logic) bổ sung code thật của repo.

## Thuật ngữ (đọc trước)

- **Build tool:** chương trình biên dịch code, tải thư viện, chạy test, đóng gói. Với Node: pnpm + tsc + Nx gộp lại.
- **Gradle:** build tool cho Java/Kotlin. Script build viết bằng code (Kotlin DSL, file `.gradle.kts`), không phải XML như Maven.
- **Kotlin DSL:** viết cấu hình Gradle bằng Kotlin. IDE gợi ý code và báo lỗi khi gõ sai.
- **Project / module:** 1 thư mục có `build.gradle.kts`, build ra 1 jar. Giống 1 package trong pnpm workspace.
- **Task:** 1 việc Gradle làm (`compileJava`, `test`, `bootRun`). Giống 1 script trong `package.json`, nhưng có input/output nên Gradle biết khi nào bỏ qua.
- **Plugin:** gói task + cấu hình có sẵn. Plugin `java` thêm `compileJava`, `test`, `jar`. Plugin Spring Boot thêm `bootRun`, `bootJar`.
- **Dependency configuration:** "ngăn" chứa thư viện, cho biết thư viện dùng lúc nào: `implementation`, `api`, `compileOnly`, `runtimeOnly`, `testImplementation`, `developmentOnly`.
- **Artifact / coordinates:** 1 thư viện trên Maven Central, viết `group:name:version` (ví dụ `org.mapstruct:mapstruct:1.6.3`). Giống tên package npm + version.
- **BOM (Bill of Materials):** danh sách version đã kiểm tra là chạy được với nhau. Spring Boot có BOM, nên thường không cần ghi version cho thư viện Spring.
- **Version catalog:** file `gradle/libs.versions.toml` khai báo version 1 chỗ cho mọi module.
- **Convention plugin:** plugin tự viết trong `build-logic/` để gom cấu hình lặp lại (Java 25, test JUnit, format). Mỗi module chỉ cần `plugins { id("spring-service") }`.
- **Wrapper:** `gradlew` / `gradlew.bat` + `gradle/wrapper/`. Tự tải đúng bản Gradle ghi trong `gradle-wrapper.properties`. Không cần cài Gradle.
- **Daemon:** tiến trình Gradle chạy nền, giữ JVM ấm để lần build sau nhanh hơn.
- **Toolchain:** khai báo "biên dịch bằng Java 25". Gradle tìm JDK 25 trên máy, không phụ thuộc JDK đang chạy Gradle.
- **Build cache / configuration cache:** lưu kết quả task và kết quả bước cấu hình để không làm lại. Giống cache của Nx.

## What I learned

Gradle xây 1 **đồ thị task** (task graph) rồi chỉ chạy task có input thay đổi. Multi-module là nhiều project trong 1 build, khai báo trong `settings.gradle.kts`.

## So sánh với bản NestJS

| NestJS / Nx (`D:\workspace\einvoice`) | Gradle (repo này) |
| ------------------------------------- | ----------------- |
| `pnpm-workspace.yaml` | `settings.gradle.kts` (`include(...)`) |
| `package.json` của app | `services/<svc>/build.gradle.kts` |
| `dependencies` / `devDependencies` | `implementation` / `testImplementation`, `developmentOnly` |
| `pnpm-lock.yaml` | không bắt buộc; có thể bật dependency locking |
| `nx.json` targetDefaults, `project.json` | convention plugins trong `build-logic/` |
| `tsconfig.base.json` paths (`@common/...`) | `implementation(project(":libs:common-web"))` |
| `nx run invoice:build` | `./gradlew :services:invoice:build` |
| `nx affected` + Nx cache | up-to-date check + build cache |
| `.nvmrc` | Java toolchain + Gradle wrapper |

## Core concept

### 3 pha của 1 lần build

1. **Initialization:** đọc `settings.gradle.kts`, biết build có những project nào.
2. **Configuration:** chạy mọi `build.gradle.kts`, tạo task và đồ thị phụ thuộc giữa task.
3. **Execution:** chạy task được yêu cầu và các task nó phụ thuộc. Task có input/output không đổi thì báo `UP-TO-DATE`, bỏ qua.

Hệ quả: code đặt thẳng trong `build.gradle.kts` (ngoài task) chạy ở **mọi** lần build, kể cả `./gradlew help`. Việc nặng phải nằm trong task.

### Cấu trúc file

```text
einvoice-spring-boot/
├── settings.gradle.kts         # tên build + include các module + includeBuild("build-logic")
├── gradle.properties           # cờ: org.gradle.caching=true, org.gradle.configuration-cache=true
├── gradle/
│   ├── libs.versions.toml      # version catalog
│   └── wrapper/                # gradle-wrapper.jar + .properties (bản Gradle)
├── gradlew, gradlew.bat
├── build-logic/                # convention plugins (1 build riêng)
│   └── src/main/kotlin/
│       ├── java-conventions.gradle.kts
│       ├── spring-library.gradle.kts
│       └── spring-service.gradle.kts
├── libs/common-web/build.gradle.kts
└── services/invoice/build.gradle.kts
```

### Dependency configuration

| Configuration | Có lúc compile? | Có lúc chạy? | Lộ ra cho module dùng mình? | Ví dụ |
| ------------- | --------------- | ------------ | --------------------------- | ----- |
| `implementation` | có | có | không | `spring-boot-starter-web` |
| `api` (cần plugin `java-library`) | có | có | có | lib chung trả về kiểu của thư viện khác |
| `compileOnly` | có | không | không | annotation processor API |
| `runtimeOnly` | không | có | không | JDBC driver PostgreSQL |
| `testImplementation` | chỉ test | chỉ test | không | JUnit, Testcontainers |
| `developmentOnly` (plugin Spring Boot) | không | chỉ `bootRun` | không | `spring-boot-devtools` |

Dùng `implementation` mặc định. Chỉ dùng `api` khi kiểu của thư viện đó xuất hiện trong public method của lib.

### Version catalog

```toml
# gradle/libs.versions.toml
[versions]
spring-boot = "<kiểm tra trên start.spring.io ở commit 03>"

[libraries]
spring-boot-starter-web = { module = "org.springframework.boot:spring-boot-starter-web" }  # version lấy từ BOM

[plugins]
spring-boot = { id = "org.springframework.boot", version.ref = "spring-boot" }
```

Dùng trong module: `implementation(libs.spring.boot.starter.web)` (dấu `-` thành `.`), `alias(libs.plugins.spring.boot)`.

### Convention plugin

```kotlin
// build-logic/src/main/kotlin/java-conventions.gradle.kts
plugins { java }

java { toolchain { languageVersion = JavaLanguageVersion.of(25) } }

tasks.withType<Test>().configureEach { useJUnitPlatform() }
```

```kotlin
// services/invoice/build.gradle.kts
plugins { id("spring-service") }

dependencies {
    implementation(project(":libs:common-web"))
    implementation(libs.spring.boot.starter.web)
}
```

Không dùng khối `subprojects { }` / `allprojects { }` ở root: nó ghép mọi module với nhau và chặn configuration cache. Convention plugin là cách Gradle khuyên dùng.

### BOM của Spring Boot

2 cách để thư viện Spring không cần ghi version:

- plugin `io.spring.dependency-management` (cách cũ, phổ biến trong ví dụ trên mạng);
- `implementation(platform(SpringBootPlugin.BOM_COORDINATES))` (dùng tính năng platform có sẵn của Gradle).

Repo này chọn ở commit 03 sau khi kiểm tra docs bản Boot đang dùng.

## Lệnh hay dùng

```bash
./gradlew projects                                   # liệt kê module
./gradlew tasks                                      # task chạy được
./gradlew :services:invoice:bootRun                  # chạy 1 service
./gradlew :services:invoice:test --tests '*Invoice*' # chạy test theo tên
./gradlew build                                      # build + test mọi module
./gradlew :services:invoice:dependencies --configuration runtimeClasspath  # cây thư viện
./gradlew build --dry-run                            # xem task sẽ chạy, không chạy
./gradlew --stop                                     # tắt daemon
```

PowerShell dùng `.\gradlew.bat` thay `./gradlew`.

## Common mistakes

- Cài Gradle global rồi chạy `gradle build`: lệch version với repo. Luôn dùng wrapper.
- Ghi version cho thư viện Spring đã có trong BOM: dễ lệch version giữa các module.
- Dùng `api` khắp nơi: module nào cũng thấy mọi thư viện, build lại nhiều hơn.
- Làm việc nặng ở pha configuration (đọc file, gọi mạng ngoài task).
- Copy cấu hình giống nhau vào từng `build.gradle.kts` thay vì convention plugin.

## Interview questions

- `implementation` khác `api` thế nào? Vì sao nó ảnh hưởng tốc độ build?
- 3 pha của Gradle build là gì? Code ở pha nào chạy mỗi lần build?
- Vì sao nên commit Gradle wrapper vào repo?
- BOM giải quyết vấn đề gì?

## Things I should remember

- Wrapper quyết định bản Gradle; toolchain quyết định bản Java biên dịch code.
- `UP-TO-DATE` / `FROM-CACHE` trong log = Gradle bỏ qua task vì input không đổi.

## Exercises

Làm sau khi cài JDK 25 và có wrapper (commit 03):

1. Chạy `./gradlew build` 2 lần liên tiếp. Lần 2 có bao nhiêu task `UP-TO-DATE`?
2. Chạy `./gradlew :services:invoice:dependencies --configuration runtimeClasspath`. Tìm `spring-core`: version của nó lấy từ đâu?
3. Thêm 1 dòng `println("hello")` vào ngoài task trong `build.gradle.kts` rồi chạy `./gradlew help`. Dòng đó có in ra không? Vì sao? Xong thì xóa.
4. Đổi 1 dependency từ `implementation` sang `api` trong lib chung, xem module nào phải biên dịch lại.
