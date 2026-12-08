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

| NestJS / Nx (`D:\workspace\einvoice`)      | Gradle (repo này)                                          |
| ------------------------------------------ | ---------------------------------------------------------- |
| `pnpm-workspace.yaml`                      | `settings.gradle.kts` (`include(...)`)                     |
| `package.json` của app                     | `services/<svc>/build.gradle.kts`                          |
| `dependencies` / `devDependencies`         | `implementation` / `testImplementation`, `developmentOnly` |
| `pnpm-lock.yaml`                           | không bắt buộc; có thể bật dependency locking              |
| `nx.json` targetDefaults, `project.json`   | convention plugins trong `build-logic/`                    |
| `tsconfig.base.json` paths (`@common/...`) | `implementation(project(":libs:common-web"))`              |
| `nx run invoice:build`                     | `./gradlew :services:invoice:build`                        |
| `nx affected` + Nx cache                   | up-to-date check + build cache                             |
| `.nvmrc`                                   | Java toolchain + Gradle wrapper                            |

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

| Configuration                          | Có lúc compile? | Có lúc chạy?  | Lộ ra cho module dùng mình? | Ví dụ                                   |
| -------------------------------------- | --------------- | ------------- | --------------------------- | --------------------------------------- |
| `implementation`                       | có              | có            | không                       | `spring-boot-starter-web`               |
| `api` (cần plugin `java-library`)      | có              | có            | có                          | lib chung trả về kiểu của thư viện khác |
| `compileOnly`                          | có              | không         | không                       | annotation processor API                |
| `runtimeOnly`                          | không           | có            | không                       | JDBC driver PostgreSQL                  |
| `testImplementation`                   | chỉ test        | chỉ test      | không                       | JUnit, Testcontainers                   |
| `developmentOnly` (plugin Spring Boot) | không           | chỉ `bootRun` | không                       | `spring-boot-devtools`                  |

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

**Commit 03 chọn plugin `io.spring.dependency-management` 1.1.7.** Lý do:

- Initializr sinh đúng cách này, ví dụ trên mạng cũng dùng cách này.
- Đổi 1 version chỉ cần 1 dòng: `extra["slf4j.version"] = "..."`.
- Ít bẫy hơn. Với `platform(...)`, BOM chỉ áp cho configuration khai báo nó và các configuration kế thừa nó. `developmentOnly` và `annotationProcessor` **không** kế thừa `implementation`, nên mỗi chỗ phải thêm `platform(...)` riêng. Quên thì Gradle báo thiếu version.

Đánh đổi: docs Boot 4.2 nói `platform` "likely faster builds". Có thể đổi ở commit 57 (optimize build).

## Tạo project Gradle mới (khi chưa có `gradlew`)

`gradlew` (Gradle wrapper) là script đi kèm repo. Nó tự tải đúng bản Gradle ghi trong `gradle/wrapper/gradle-wrapper.properties` rồi chạy. Nhưng để **tạo ra** wrapper lần đầu thì cần một bản Gradle hoặc một công cụ sinh sẵn. Repo này không cài Gradle global (xem CLAUDE.md), nên có 3 cách:

| Cách                                            | Làm gì                                                                                    | Cần cài Gradle?                                      |
| ----------------------------------------------- | ----------------------------------------------------------------------------------------- | ---------------------------------------------------- |
| A. Spring Initializr (khuyên dùng)              | tải project mẫu từ start.spring.io, đã có sẵn `gradlew`, `gradlew.bat`, `gradle/wrapper/` | không                                                |
| B. IntelliJ / VS Code "New Spring Boot project" | IDE gọi chính Spring Initializr ở trên                                                    | không                                                |
| C. `gradle init` hoặc `gradle wrapper`          | lệnh của Gradle tự sinh wrapper                                                           | có (tải zip Gradle về dùng tạm, không thêm vào PATH) |

### Cách A: Spring Initializr

Web: mở https://start.spring.io, chọn:

- Project: **Gradle - Kotlin** (build script viết bằng `.kts`)
- Language: Java, Spring Boot: bản mới nhất **không** có chữ SNAPSHOT/M/RC
- Group: `com.einvoice`, Artifact: tên service (ví dụ `invoice`)
- Java: 25
- Dependencies: Spring Web, Spring Boot DevTools

Bấm Generate, giải nén. Hoặc gọi bằng lệnh:

```bash
# Git Bash
curl https://start.spring.io/starter.zip \
  -d type=gradle-project-kotlin -d language=java -d javaVersion=25 \
  -d groupId=com.einvoice -d artifactId=invoice -d packageName=com.einvoice.invoice \
  -d dependencies=web,devtools \
  -o invoice.zip
```

- Không truyền `bootVersion` thì Initializr dùng bản Boot mặc định (bản ổn định mới nhất). Mở `build.gradle.kts` xem bản thật, đừng đoán.
- PowerShell: gõ `curl.exe`, không gõ `curl` (trong Windows PowerShell 5, `curl` là alias của `Invoke-WebRequest`, cú pháp `-d` không chạy).
- Xem mọi tham số: `curl https://start.spring.io` (trả về bảng hướng dẫn dạng chữ).

Kiểm tra wrapper chạy được:

```bash
./gradlew --version      # lần đầu tải Gradle về ~/.gradle/wrapper/dists, in bản Gradle + JVM
./gradlew build
```

### Từ 1 project sang multi-module (việc của commit 03)

Initializr sinh **1 project đơn**. Repo này là multi-module, nên commit 03 chỉ lấy từ project mẫu:

- `gradlew`, `gradlew.bat`, `gradle/wrapper/` → đặt ở **gốc repo** (1 wrapper cho cả repo).
- `settings.gradle.kts` ở gốc: `include("services:invoice")`.
- `build.gradle.kts` + `src/` → chuyển vào `services/invoice/`.
- Version → `gradle/libs.versions.toml`.

### Đổi bản Gradle sau này

```bash
./gradlew wrapper --gradle-version <bản mới>   # sửa gradle-wrapper.properties, chạy 2 lần để cập nhật cả script
```

Commit cả `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar` và `gradle-wrapper.properties` (`.gitignore` đã giữ lại file jar này).

## Implementation (commit 03)

Project mẫu Initializr (`invoice/`, 1 project đơn) được tách thành multi-module:

```text
einvoice-spring-boot/
├── settings.gradle.kts              # tên build, repository chung, include module
├── gradle/
│   ├── libs.versions.toml           # version Boot + plugin
│   └── wrapper/                     # Gradle 9.9.3
├── gradlew, gradlew.bat
└── services/invoice/
    ├── build.gradle.kts
    └── src/main/java/com/einvoice/invoice/InvoiceApplication.java
```

Không có `build.gradle.kts` ở gốc. Root project chỉ là "khung", không có code. Khi nhiều module cùng dùng 1 plugin, convention plugin (commit 04) sẽ gom cấu hình lại.

### settings.gradle.kts

```kotlin
rootProject.name = "einvoice-spring-boot"

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

include("services:invoice")
```

- `include("services:invoice")`: dấu `:` thay cho `/`. Gradle tạo 2 project: `:services` (thư mục cha, rỗng) và `:services:invoice`. Xem bằng `./gradlew projects`.
- `dependencyResolutionManagement`: khai báo `mavenCentral()` 1 lần cho mọi module, thay vì khối `repositories { }` trong từng `build.gradle.kts`.

### gradle/libs.versions.toml

```toml
[versions]
spring-boot = "4.2.0"
spring-dependency-management = "1.1.7"

[plugins]
spring-boot = { id = "org.springframework.boot", version.ref = "spring-boot" }
spring-dependency-management = { id = "io.spring.dependency-management", version.ref = "spring-dependency-management" }
```

Chưa có `[libraries]`: các starter Spring lấy version từ BOM, nên ghi thẳng `"org.springframework.boot:spring-boot-starter-webmvc"` là đủ. Catalog **không** dùng được trong `settings.gradle.kts`, chỉ trong `build.gradle.kts`.

### services/invoice/build.gradle.kts

```kotlin
plugins {
    java
    alias(libs.plugins.spring.boot)                       // "-" trong toml thành "."
    alias(libs.plugins.spring.dependency.management)
}
```

So với file Initializr: `id("org.springframework.boot") version "4.2.0"` đổi thành `alias(...)`, khối `repositories` chuyển lên settings, `group`/`version` bỏ (service không publish jar lên đâu).

### Kiểm tra version (2026-12-08)

- start.spring.io mặc định Boot 4.2.0.
- Boot 4.2 chạy với Gradle 8.14+ hoặc 9.x, Java 17–27.
- Boot 4 dùng `spring-boot-starter-webmvc` / `spring-boot-starter-webmvc-test`. `spring-boot-starter-web` đã deprecated.

## Lệnh hay dùng

```bash
./gradlew projects                                   # liệt kê module
./gradlew tasks                                      # task chạy được
./gradlew :services:invoice:bootRun                  # chạy 1 service
./gradlew :services:invoice:test --tests '*Invoice*' # chạy test theo tên
./gradlew build                                      # build + test mọi module
./gradlew build -x test                              # build, bỏ test mọi module
./gradlew build -x :services:invoice:test           # build, chỉ bỏ test của invoice
./gradlew assemble                                   # chỉ biên dịch + đóng jar, không chạy check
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
- (commit 03) Ghi cú pháp properties vào file `.yaml`: `spring.application.name=invoice` trong `application.yaml` không lỗi, nhưng YAML đọc cả dòng thành 1 chuỗi, nên tên app không được set. Initializr bản này sinh ra đúng lỗi đó. Dấu hiệu: log thiếu `[invoice]` sau PID.
- (commit 03) Để `gradlew` trong thư mục service: mỗi module 1 wrapper → lệch bản Gradle. Repo chỉ có 1 wrapper ở gốc.

## Interview questions

- `implementation` khác `api` thế nào? Vì sao nó ảnh hưởng tốc độ build?
- 3 pha của Gradle build là gì? Code ở pha nào chạy mỗi lần build?
- Vì sao nên commit Gradle wrapper vào repo?
- BOM giải quyết vấn đề gì?

## Things I should remember

- Wrapper quyết định bản Gradle; toolchain quyết định bản Java biên dịch code.
- `UP-TO-DATE` / `FROM-CACHE` trong log = Gradle bỏ qua task vì input không đổi.

### Q: Muốn bỏ task test khi build thì gõ lệnh gì? (câu hỏi của bạn trong buổi học)

```text
./gradlew build -x test                       # build mọi module, bỏ task test ở mọi module
./gradlew build -x :services:invoice:test     # chỉ bỏ test của invoice
./gradlew assemble                            # chỉ biên dịch + đóng jar, không chạy check (test, Spotless)
```

- `-x` (= `--exclude-task`) gạch task đó khỏi đồ thị task. Task chỉ phụ thuộc vào nó (ví dụ `compileTestJava`) vẫn có thể chạy nếu task khác cần.
- `build` = `assemble` + `check`. `check` gồm `test` và các task kiểm tra khác (Spotless từ commit 05). `-x test` chỉ bỏ test, vẫn chạy kiểm tra format. `assemble` bỏ hết `check`.
- PowerShell: thay `./gradlew` bằng `.\gradlew`.
- Chỉ dùng khi muốn build nhanh lúc đang sửa. Definition of done vẫn là `./gradlew build` đầy đủ.

## Exercises

Làm sau khi cài JDK 25 và có wrapper (commit 03 tạo wrapper theo mục "Tạo project Gradle mới"; bài 4 cần `libs/` từ commit 04):

1. Chạy `./gradlew build` 2 lần liên tiếp. Lần 2 có bao nhiêu task `UP-TO-DATE`?
   - **Kết quả (2026-12-08, project mẫu `invoice` từ Initializr):** `.\gradlew clean build` → `8 actionable tasks: 8 executed` (6s; 8 = `clean` + 7 task của `build`). Lần sau → `7 actionable tasks: 7 up-to-date` (1s). Lần 1 bạn đếm cũng ra 7 up-to-date vì `build\` đã có sẵn từ lần build trước: Gradle so fingerprint input/output, không đổi thì bỏ qua task.
2. Chạy `./gradlew :services:invoice:dependencies --configuration runtimeClasspath`. Tìm `spring-core`: version của nó lấy từ đâu?
   - **Kết quả (project mẫu đơn, chưa multi-module):** lệnh `:services:invoice:...` báo `project 'services' not found` vì project mẫu chỉ có root project `invoice`. Gõ `.\gradlew dependencies --configuration runtimeClasspath`. Thấy `spring-boot-devtools -> 4.2.0` (dependency khai báo không có version, mũi tên = version được điền vào) và `org.springframework:spring-core:7.1.0` (kéo theo bắc cầu qua `spring-boot` và `spring-webmvc`). `.\gradlew dependencyInsight --configuration runtimeClasspath --dependency spring-core` ghi `spring-core:7.1.0 (selected by rule)`: version do BOM `spring-boot-dependencies:4.2.0` chọn, qua plugin `io.spring.dependency-management`. Version Boot (`4.2.0` trong khối `plugins`) quyết định version Spring Framework (7.1.0).
3. Thêm 1 dòng `println("hello")` vào ngoài task trong `build.gradle.kts` rồi chạy `./gradlew help`. Dòng đó có in ra không? Vì sao? Xong thì xóa.
   - **Đáp án:** có in. Code ngoài task chạy ở pha configuration, pha này chạy với **mọi** lệnh Gradle (kể cả `help`). Code trong `doLast { }` của task chỉ chạy ở pha execution khi task đó được gọi. Hệ quả: đừng làm việc nặng ngoài task, mọi lệnh sẽ chậm theo.
4. Đổi 1 dependency từ `implementation` sang `api` trong lib chung, xem module nào phải biên dịch lại.
   - **Đáp án:** câu này hỏi lib chung có cho module bên ngoài **thấy** thư viện nó dùng hay không. Ví dụ `invoice` dùng `libs/common-web`, `common-web` dùng Jackson:

     | | `implementation("tools.jackson.core:jackson-databind")` | `api("tools.jackson.core:jackson-databind")` |
     | --- | --- | --- |
     | `invoice` gõ `import tools.jackson...` được không? | không, Jackson giấu trong `common-web` | được, Jackson lộ ra cho `invoice` |
     | Lúc chạy app có Jackson không? | có | có |
     | Nâng bản Jackson | chỉ `common-web` biên dịch lại | `common-web` **và** mọi service dùng nó biên dịch lại |

     So với JS: `api` giống package re-export thư viện (`export * from 'jackson'`), `implementation` chỉ dùng bên trong. Đổi sang `api` → nhiều module phụ thuộc hơn → build chậm hơn. Quy tắc: mặc định `implementation`; chỉ dùng `api` khi kiểu của thư viện xuất hiện trong hàm public của lib (ví dụ hàm public nhận `ObjectMapper`). Có ý nghĩa từ commit 04, khi có `libs/`.
