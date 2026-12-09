# Gradle và multi-module

> Commit 02 viết phần lý thuyết và bài tập. Commit 03 (init), 04 (build-logic), 05 (Spotless + git hook) và 06 (hook commit-msg) bổ sung code thật của repo.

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
- **(commit 04) Included build:** 1 build Gradle riêng nằm trong repo (ở đây `build-logic/`), build chính "mượn" plugin từ nó qua `pluginManagement { includeBuild("build-logic") }`. Giống 1 package nội bộ chứa config ESLint/tsconfig dùng chung trong monorepo.
- **(commit 04) Precompiled script plugin:** file `<tên>.gradle.kts` trong `build-logic/src/main/kotlin/`. Gradle biên dịch nó thành plugin, tên file thành id: `spring-service.gradle.kts` → `id("spring-service")`.
- **(commit 04) `kotlin-dsl`:** plugin của Gradle dùng trong `build-logic/build.gradle.kts` để biên dịch các file `.gradle.kts` ở trên. Không ghi version, Gradle tự chọn bản đi kèm.
- **(commit 04) `java-library`:** plugin `java` cộng thêm configuration `api`. Dùng cho lib chung (xem [Dependency configuration](#dependency-configuration)).
- **(commit 04) Project dependency:** `implementation(project(":libs:common-web"))`: module này dùng module kia trong cùng build, không qua Maven Central. Giống `"@common/web": "workspace:*"` trong pnpm.
- **(commit 05) Formatter:** công cụ sắp lại khoảng trắng, xuống dòng, thứ tự import cho đúng 1 kiểu chung. Không đổi logic. Giống Prettier.
- **(commit 05) Spotless:** plugin Gradle (`com.diffplug.spotless`) gọi formatter. Nó thêm 2 task: `spotlessCheck` (chỉ kiểm tra, sai thì fail) và `spotlessApply` (sửa file). Giống `prettier --check` và `prettier --write`.
- **(commit 05) palantir-java-format:** 1 kiểu format Java (thụt lề 4 cách, dòng tối đa 120 ký tự), dựa trên google-java-format. Spotless tải nó lúc chạy, không cần khai báo dependency.
- **(commit 05) Step (của Spotless):** 1 bước xử lý file trong khối `java { }`, ví dụ `palantirJavaFormat()`, `removeUnusedImports()`. Các bước chạy lần lượt.
- **(commit 05) Git hook:** script git tự chạy ở 1 thời điểm, ví dụ `pre-commit` chạy trước khi tạo commit. Script trả về mã khác 0 thì commit bị huỷ. Giống husky bên Node.
- **(commit 05) `core.hooksPath`:** cấu hình git cho biết thư mục chứa hook. Mặc định là `.git/hooks` (không được commit). Đặt thành `.githooks` (thư mục có trong repo) thì mọi người dùng chung 1 bộ hook. Mỗi bản clone phải đặt 1 lần.
- **(commit 05) Staged / unstaged:** `git add` đưa thay đổi vào **staging area** (khu "chờ commit"). Thay đổi đã `git add` là staged, chưa `git add` là unstaged. 1 file có thể vừa có phần staged vừa có phần unstaged (stage một phần).
- **(commit 05) Exec bit:** cờ "file này chạy được" trên Linux/macOS. Hook thiếu cờ này thì git bỏ qua. Windows không kiểm tra cờ này.
- **(commit 06) Hook `commit-msg`:** hook git chạy sau khi bạn viết xong message, trước khi tạo commit. Git truyền vào `$1` = đường dẫn file tạm chứa message (`.git/COMMIT_EDITMSG`). Hook trả mã khác 0 thì commit bị huỷ, message vẫn còn trong file đó. Giống người soát vé: vé sai thì không cho lên tàu.
- **(commit 06) Header / body / footer:** 3 phần của commit message. Header = dòng đầu (`chore/setup: ...`), là thứ `git log --oneline` hiện. Body = đoạn giải thích sau 1 dòng trống. Footer = các dòng "trailer" ở cuối như `Co-Authored-By: ...`. Giống tiêu đề, nội dung và chữ ký của 1 lá thư.
- **(commit 06) Comment và dòng scissors:** khi commit bằng editor, git thêm các dòng bắt đầu bằng `#` (hướng dẫn). Với `git commit -v`, git thêm dòng `# ------------------------ >8 ------------------------` ("kéo cắt") và dán diff bên dưới. Git chỉ xoá các dòng này **sau** khi hook chạy, nên hook phải tự bỏ.
- **(commit 06) `--no-verify` (`-n`):** cờ của `git commit` để bỏ qua `pre-commit` và `commit-msg`. Là lối thoát khẩn cấp, nên hook chỉ là tiện ích, không phải bảo đảm tuyệt đối.
- **(commit 06) Wrapper:** script nhỏ chỉ làm 1 việc là gọi script thật (ở đây `sh` gọi Python). Git chỉ chạy được file hook có tên đúng (`commit-msg`), nên tên này dành cho wrapper.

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
| (commit 05) Prettier + ESLint, `lint-staged` | Spotless (`spotlessApply`), hook `.githooks/pre-commit` |
| (commit 05) husky (`.husky/`)             | `git config core.hooksPath .githooks`                    |
| (commit 06) commitlint (`.husky/commit-msg`, `commitlint.config.js`) | `.githooks/commit-msg` + `.githooks/check-commit-msg.py` |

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

### Q: Trong `implementation(libs.spring.cloud.gateway.server.webmvc)`, chữ `libs` ở đâu ra, vì sao cần? (câu hỏi của bạn trong buổi học)

(commit 10)

- `libs` là **tên của version catalog**. Gradle tự nạp file `gradle/libs.versions.toml` và lấy tên catalog từ phần trước `.versions.toml`: file tên `libs.versions.toml` thì catalog tên `libs`. Không phải khai báo gì trong `settings.gradle.kts`.
- `libs` là điểm vào của catalog trong `build.gradle.kts`:
  - `libs.<alias>` → 1 library ở `[libraries]`. Alias `spring-cloud-gateway-server-webmvc` gọi thành `libs.spring.cloud.gateway.server.webmvc` (dấu `-` thành `.`).
  - `libs.versions.<tên>` → 1 version ở `[versions]`. Build của `bff` đọc `libs.versions.spring.cloud.get()` = `"2026.0.0"` để ghép toạ độ BOM.
- Vì sao cần: thay chuỗi `"org.springframework.cloud:spring-cloud-starter-gateway-server-webmvc"` gõ tay. Có gợi ý trong IDE; gõ sai tên thì build báo lỗi ngay, không phải đợi tới lúc tải dependency. Version chỉ ghi ở 1 file.
- Library gateway **không có version** trong catalog: BOM `spring-cloud-dependencies` (import trong `services/bff/build.gradle.kts`) quyết định version, giống cách BOM Boot quyết định version starter của Boot.
- Lưu ý: trong precompiled script plugin của `build-logic/` không có `libs` dạng type-safe (xem [commit 04](#implementation-commit-04)).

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

## Implementation (commit 04)

Commit 04 gom cấu hình lặp lại vào `build-logic/` (3 convention plugin) và tạo lib chung đầu tiên `libs/common-web` (rỗng).

```text
settings.gradle.kts ── pluginManagement { includeBuild("build-logic") }
build-logic/ (build riêng, đọc ../gradle/libs.versions.toml)
  java-conventions ── toolchain Java 25, JUnit Platform, junit-platform-launcher
  spring-service   ── java-conventions + org.springframework.boot + io.spring.dependency-management
  spring-library   ── java-conventions + java-library + dependency-management + BOM Boot (không có plugin Boot)
services/invoice ── id("spring-service") ──implementation──► libs/common-web ── id("spring-library")
```

So với bản NestJS (`D:\workspace\einvoice`, commit `da10011 generate common libraries`):

| NestJS / Nx                                        | Repo này                                                    |
| -------------------------------------------------- | ----------------------------------------------------------- |
| `libs/constants/project.json`, `tsconfig.lib.json` | `libs/common-web/build.gradle.kts` (`id("spring-library")`) |
| `nx.json` targetDefaults                           | `build-logic/src/main/kotlin/*.gradle.kts`                  |
| `tsconfig.base.json` paths `@common/...`           | `implementation(project(":libs:common-web"))`               |
| bản NestJS sau này có 14 lib                       | chỉ tạo lib khi ≥ 2 service dùng; commit 04 tạo 1 lib       |

### settings.gradle.kts

```kotlin
pluginManagement {
    includeBuild("build-logic")   // phải là khối đầu tiên trong file
}

rootProject.name = "einvoice-spring-boot"
// ... dependencyResolutionManagement như commit 03
include("services:invoice")
include("libs:common-web")
```

### build-logic/

```kotlin
// build-logic/settings.gradle.kts
dependencyResolutionManagement {
    repositories { gradlePluginPortal() }
    versionCatalogs {
        create("libs") { from(files("../gradle/libs.versions.toml")) }   // dùng chung catalog với build chính
    }
}
rootProject.name = "build-logic"

// build-logic/build.gradle.kts
plugins { `kotlin-dsl` }

dependencies {
    implementation(libs.spring.boot.gradle.plugin)            // jar chứa code plugin org.springframework.boot
    implementation(libs.spring.dependency.management.plugin)  // jar chứa code plugin io.spring.dependency-management
}
```

Vì sao cần 2 dòng `implementation`: trong convention plugin chỉ gọi `id("org.springframework.boot")`, **không** ghi version (precompiled plugin không cho ghi `version`). Gradle tìm code plugin trên classpath của `build-logic`, nên jar plugin phải là dependency của `build-logic`.

Catalog đổi `[plugins]` thành `[libraries]` vì giờ cần **jar** của plugin, không cần id:

```toml
[libraries]
spring-boot-gradle-plugin = { module = "org.springframework.boot:spring-boot-gradle-plugin", version.ref = "spring-boot" }
spring-dependency-management-plugin = { module = "io.spring.gradle:dependency-management-plugin", version.ref = "spring-dependency-management" }
```

### 3 convention plugin

```kotlin
// java-conventions.gradle.kts
plugins { java }
java { toolchain { languageVersion = JavaLanguageVersion.of(25) } }
tasks.withType<Test>().configureEach { useJUnitPlatform() }
dependencies {
    // Version comes from the Boot BOM, which the spring-* plugins add. Apply this plugin only through them.
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// spring-service.gradle.kts
plugins {
    id("java-conventions")
    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

// spring-library.gradle.kts
import org.springframework.boot.gradle.plugin.SpringBootPlugin

plugins {
    id("java-conventions")
    `java-library`
    id("io.spring.dependency-management")
}
dependencyManagement {
    imports { mavenBom(SpringBootPlugin.BOM_COORDINATES) }   // BOM Boot, không cần plugin Boot
}
```

- `spring-library` **không** áp plugin Boot: plugin Boot tạo task `bootJar` (jar chạy được), lib không cần, và Boot 4.2 không tự tắt nó. Chỉ lấy BOM qua dependency-management.
- Trong precompiled plugin **không** có biến `libs` type-safe (khối `plugins {}` không đọc được catalog). `libs.` chỉ dùng được ở `build-logic/build.gradle.kts` và `build.gradle.kts` của module.

### services/invoice và libs/common-web

```kotlin
// services/invoice/build.gradle.kts
plugins { id("spring-service") }

dependencies {
    implementation(project(":libs:common-web"))
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    developmentOnly("org.springframework.boot:spring-boot-devtools")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
}

// libs/common-web/build.gradle.kts
plugins { id("spring-library") }
```

Toolchain, `useJUnitPlatform`, `junit-platform-launcher` đã chuyển vào `java-conventions`, nên file của invoice chỉ còn plugin + dependency. Không có `group`/`version` (không publish jar).

### Q: Dùng common-web thì phải build gì? (câu hỏi của bạn trong buổi học)

**Không cần build `common-web` riêng.**

- `invoice` khai `implementation(project(":libs:common-web"))`. Khi build hoặc `bootRun` invoice, Gradle tự chạy task `:libs:common-web:jar` trước (đồ thị task, xem [3 pha của 1 lần build](#3-pha-của-1-lần-build)).
- Không cần publish, không cần cài gì vào `~/.m2`, không sửa gì khác.
- Hiện lib rỗng: không có `src/`, nên `:libs:common-web:compileJava` báo `NO-SOURCE`. Code vào từ commit 11 (filter), 12, 13. Khi đó trong invoice chỉ cần `import` class của lib.
- Lib tự thêm dependency thì chọn:
  - `api(...)`: kiểu của thư viện đó lộ ra trong hàm/class public của lib, module gọi cũng cần thấy nó;
  - `implementation(...)`: chỉ dùng bên trong lib. Mặc định chọn cái này.

#### Lệnh thường dùng

PowerShell: thay `./gradlew` bằng `.\gradlew`.

| Lệnh                                                                                                     | Làm gì                                                               |
| -------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------- |
| `./gradlew projects`                                                                                     | liệt kê module: phải thấy `:libs:common-web` và `:services:invoice`  |
| `./gradlew build`                                                                                        | biên dịch + test mọi module (build-logic tự biên dịch trước)         |
| `./gradlew :libs:common-web:build`                                                                       | chỉ build lib (thường không cần, xem trên)                           |
| `./gradlew :services:invoice:bootRun`                                                                    | chạy invoice; Gradle tự build `common-web` trước                     |
| `./gradlew :services:invoice:test`                                                                       | chạy test của invoice                                                |
| `./gradlew :services:invoice:dependencies --configuration runtimeClasspath`                              | cây thư viện lúc chạy; thấy dòng `project :libs:common-web`          |
| `./gradlew :services:invoice:dependencyInsight --dependency common-web --configuration runtimeClasspath` | giải thích vì sao `common-web` có trong classpath của invoice        |
| `./gradlew :services:invoice:buildEnvironment`                                                           | classpath của build script; thấy plugin đến từ build-logic           |
| `./gradlew --stop`                                                                                       | dừng Gradle daemon (khi build-logic đổi mà IDE/daemon còn cache cũ)  |
| `./gradlew build --console=plain`                                                                        | log dạng chữ thường, in từng task (dễ đọc/copy hơn thanh tiến trình) |

#### Công thức thêm module mới

Service mới:

1. Tạo `services/<name>/build.gradle.kts` với `plugins { id("spring-service") }` + khối `dependencies`.
2. Thêm `include("services:<name>")` vào `settings.gradle.kts`.

Lib mới (tên bắt đầu bằng `common-`, tránh trùng tên với service):

1. Tạo `libs/<name>/build.gradle.kts` với `plugins { id("spring-library") }`.
2. Thêm `include("libs:<name>")` vào `settings.gradle.kts`.
3. Module dùng lib thêm `implementation(project(":libs:<name>"))`.

Chỉ sửa đúng các file trên. Không cần sửa `build-logic/` hay catalog.

## Implementation (commit 05)

Commit 05 thêm format code bằng Spotless vào `java-conventions` và 1 git hook `pre-commit` có trong repo.

```text
gradle/libs.versions.toml ── spotless = "8.12.0", library spotless-gradle-plugin
build-logic/build.gradle.kts ── implementation(libs.spotless.gradle.plugin)
java-conventions ── id("com.diffplug.spotless") + spotless { java { ... } }
   └─ áp qua spring-service / spring-library ─► mọi module có spotlessCheck, spotlessApply
check ──dependsOn──► spotlessCheck     (nên ./gradlew build kiểm format)
git commit ─► .githooks/pre-commit ─► spotlessApply (chặn khi lỗi) ─► graphify, memorygraph (chỉ cảnh báo)
```

So với bản NestJS (`D:\workspace\einvoice`, commit `b694648 add lint-staged and husky`):

| NestJS                                                                 | Repo này                                                         |
| ---------------------------------------------------------------------- | ---------------------------------------------------------------- |
| `.prettierrc`, `eslint.config.mjs`                                     | khối `spotless { java { ... } }` trong `java-conventions.gradle.kts` |
| `package.json` `"lint-staged": { "*.{ts,js}": ["eslint --fix", "prettier --write"] }` | phần đầu `.githooks/pre-commit`: `spotlessApply` + `git add` file đã stage |
| `.husky/pre-commit`: `pnpx lint-staged`                                | `.githooks/pre-commit` + `core.hooksPath`                          |
| hook sau này: `graphify update .`, `memorygraph export` + lọc bằng `node -e`, lỗi thì **huỷ commit**, `git add graphify-out/ memorygraph-out/` | `timeout` + chỉ cảnh báo, lọc bằng `.githooks/filter-memories.py`, **không** `git add` (2 thư mục bị git-ignore) |

### Catalog và build-logic

```toml
[versions]
spotless = "8.12.0"

[libraries]
spotless-gradle-plugin = { module = "com.diffplug.spotless:spotless-plugin-gradle", version.ref = "spotless" }
```

```kotlin
// build-logic/build.gradle.kts
dependencies {
    implementation(libs.spring.boot.gradle.plugin)
    implementation(libs.spring.dependency.management.plugin)
    implementation(libs.spotless.gradle.plugin)   // jar chứa code plugin com.diffplug.spotless
}
```

Cùng lý do với commit 04: khối `plugins {}` trong precompiled plugin không ghi được version, nên jar plugin phải là dependency của `build-logic`.

### java-conventions.gradle.kts

```kotlin
plugins {
    java
    id("com.diffplug.spotless")
}

// Format only hand-written Java under src. Build output and generated code (protobuf, gRPC, OpenAPI) stay untouched.
spotless {
    java {
        target("src/*/java/**/*.java")
        targetExclude("**/build/**", "**/generated/**", "**/generated-sources/**")
        palantirJavaFormat()
        removeUnusedImports()
        formatAnnotations()
    }
}
```

- `target(...)`: chỉ file Java trong `src/main/java`, `src/test/java`... của module.
- `targetExclude(...)`: bỏ output build và code sinh ra. Code sinh ra (gRPC từ commit 40, OpenAPI) bị ghi đè mỗi lần generate, nên format nó chỉ tạo diff vô ích.
- `palantirJavaFormat()` không ghi version: Spotless 8.12.0 dùng palantir 2.103.0. Đổi version Spotless trong catalog là đổi luôn palantir.
- `removeUnusedImports()`: xoá import không dùng. `formatAnnotations()`: đặt type annotation (ví dụ `@Nullable String`) đúng chỗ.
- Không có `importOrder()`: palantir đã tự sắp import.
- Không khai `enforceCheck`. Mặc định là `true`, nên task `check` phụ thuộc `spotlessCheck`. `./gradlew build` (= `assemble` + `check`) vì vậy fail khi format sai.
- Spotless tự chọn tên task theo khối: khối `java` sinh `spotlessJava`, `spotlessJavaCheck`, `spotlessJavaApply`. Task gộp là `spotlessCheck` / `spotlessApply`.

Lỗi khi format sai (đã thử ở buổi học):

```text
> Task :services:invoice:spotlessJavaCheck FAILED
```

Sửa bằng `./gradlew spotlessApply` rồi build lại.

### .githooks/pre-commit

```sh
staged=$(git diff --cached --name-only --diff-filter=ACMR -- '*.java')

if [ -n "$staged" ]; then
    partial=$(for f in $staged; do git diff --name-only -- "$f"; done)
    if [ -n "$partial" ]; then
        echo "pre-commit: these staged Java files also have unstaged changes:" >&2
        ...
        exit 1
    fi
    ./gradlew spotlessApply -q || {
        echo "pre-commit: spotlessApply failed, commit blocked." >&2
        exit 1
    }
    git add -- $staged
fi

if [ -x .venv/Scripts/graphify ]; then
    timeout 120 .venv/Scripts/graphify update . >/dev/null 2>&1 \
        || echo "pre-commit: warning, graphify update failed or timed out (not blocking)." >&2
...
if command -v memorygraph >/dev/null 2>&1; then
    { timeout 30 memorygraph export --format json --output memorygraph-out/memories.json >/dev/null 2>&1 \
        && .venv/Scripts/python.exe .githooks/filter-memories.py memorygraph-out/memories.json; } \
        || echo "pre-commit: warning, memorygraph export failed or timed out (not blocking)." >&2
...
exit 0
```

- `--diff-filter=ACMR`: chỉ file Added/Copied/Modified/Renamed. File bị xoá không cần format.
- **Chặn khi file stage một phần.** `spotlessApply` format cả file trên đĩa. `git add` sau đó sẽ stage luôn phần bạn cố ý chưa stage.
- **Chỉ `git add` đúng file đã stage.** `spotlessApply` chạy trên cả project; file khác bị format (nếu có) vẫn nằm ở dạng unstaged để bạn tự xem.
- Không có file Java stage thì bỏ qua Gradle. Đã đo: `spotlessApply` khi daemon đã chạy mất khoảng 2.6s, còn bước kiểm tra danh sách file gần 0s. Lần đầu tải plugin mất khoảng 1 phút 53 giây.
- `timeout` (GNU coreutils, có sẵn trong Git Bash): hết giờ thì dừng lệnh, mã thoát 124 → in cảnh báo.
- Hook luôn kết thúc bằng `exit 0`. Chỉ lỗi format (hoặc file stage một phần) mới chặn commit.

### .githooks/filter-memories.py

memorygraph lưu DB **chung** cho mọi project (`~/.memorygraph`). Script lọc bản export chỉ còn memory của repo này:

```python
PROJECT_TAG = "einvoice-spring"

def filter_export(export: Json) -> Json:
    memories = [m for m in export.get("memories", []) if PROJECT_TAG in m.get("tags", [])]
    kept_ids = {m["id"] for m in memories}
    relationships = [r for r in export.get("relationships", [])
                     if r["from_memory_id"] in kept_ids and r["to_memory_id"] in kept_ids]
    filtered = {k: v for k, v in export.items() if k != "export_date"}   # bỏ field đổi mỗi lần export
    ...
```

Đọc/ghi bằng `encoding="utf-8"` (memory có tiếng Việt; Windows mặc định không phải UTF-8).

### Q: Có format cả code sinh ra không? (câu hỏi của bạn trong buổi học)

**Không.** Chỉ format Java viết tay trong `src/`.

- `target("src/*/java/**/*.java")` giới hạn trong source của module.
- `targetExclude("**/build/**", "**/generated/**", "**/generated-sources/**")` bỏ output build và code do tool sinh ra (protobuf/gRPC ở commit 40, client OpenAPI nếu có).
- Lý do: code sinh ra bị ghi đè mỗi lần generate. Format nó tốn thời gian, tạo diff vô ích, và `spotlessCheck` sẽ fail vì lỗi không phải của bạn.
- Đã thử: đặt file format sai dưới `build/` và `src/main/java/generated/`, Spotless không động tới.

## Implementation (commit 06)

Commit 06 thêm hook `commit-msg`: kiểm tra commit message theo format `<type>/<scope>: <subject>`, cùng luật với commitlint của bản NestJS, viết bằng Python stdlib.

```text
git commit ─► (editor / -m) ─► .git/COMMIT_EDITMSG
           ─► .githooks/pre-commit (commit 05)
           ─► .githooks/commit-msg "$1" ─► .venv python? ─ không ─► cảnh báo, exit 0
                                                         └ có ──► check-commit-msg.py "$1" ─► exit 0 / 1
```

So với bản NestJS (`D:\workspace\einvoice`):

| NestJS | Repo này |
| --- | --- |
| `.husky/commit-msg`: `pnpm dlx commitlint --edit $1` (commit `a149e73`) | `.githooks/commit-msg`: wrapper `sh` gọi `.venv/Scripts/python.exe` |
| `commitlint.config.js` (luật thật từ `2de44d6`): `headerPattern`, `type-enum`, `header-min/max-length`, `body-max-line-length` | hằng số đầu `.githooks/check-commit-msg.py`: `TYPES`, `HEADER_PATTERN`, `HEADER_MIN`, `HEADER_MAX`, `BODY_MAX` |
| `@commitlint/config-conventional`: thêm `subject-full-stop`, `scope-case`, `body-leading-blank` (cảnh báo)... | chỉ lấy "dòng trống sau header" (và là lỗi, không phải cảnh báo) |
| commitlint mặc định bỏ qua merge/revert/fixup | `IGNORED_PREFIXES` |
| `@commitlint/cli` trong `package.json` + `pnpm-lock.yaml` | không dependency mới |

### .githooks/commit-msg

```sh
cd "$(git rev-parse --show-toplevel)" || exit 1

py=.venv/Scripts/python.exe
if [ ! -x "$py" ]; then
    echo "commit-msg: WARNING, $py not found, commit message NOT checked." >&2
    echo "Create the venv: see docs/setup/windows-dev-environment.md" >&2
    exit 0
fi

exec "$py" .githooks/check-commit-msg.py "$1"
```

- `$1`: đường dẫn file message do git truyền vào.
- `exec`: thay tiến trình `sh` bằng Python, nên mã thoát của Python chính là mã thoát của hook.
- Thiếu venv thì chỉ cảnh báo (bạn chọn): người khác có thể không dùng venv, hook không được chặn họ.

### .githooks/check-commit-msg.py

```python
TYPES = ("feat", "fix", "docs", "style", "refactor", "test", "chore", "revert")
HEADER_PATTERN = re.compile(r"^(\w+)/([\w-]+): (.+)$", re.ASCII)
HEADER_MIN = 10
HEADER_MAX = 160
BODY_MAX = 120
IGNORED_PREFIXES = ("Merge ", 'Revert "', "fixup! ", "squash! ", "amend! ")
SCISSORS = "# ------------------------ >8 ------------------------"


def clean(text: str) -> list[str]:
    lines = text.replace("\r", "").split("\n")
    if SCISSORS in lines:
        lines = lines[: lines.index(SCISSORS)]
    lines = [line for line in lines if not line.startswith("#")]
    while lines and not lines[-1].strip():
        lines.pop()
    return lines
```

`validate(lines)` kiểm tra theo thứ tự và **gom mọi lỗi**:

1. Không còn dòng nào: `Commit message is empty.`
2. Header bắt đầu bằng 1 trong `IGNORED_PREFIXES`: bỏ qua, không lỗi.
3. Header không khớp regex: báo lỗi kèm ví dụ đúng. Khớp nhưng type lạ: chỉ báo `Unknown type 'feet'` (không báo thêm lỗi regex).
4. Header ngoài 10–160 ký tự: báo độ dài (có thể đi kèm lỗi ở bước 3).
5. Dòng 2 không trống: `Leave a blank line between the header and the body.`
6. Mỗi dòng từ dòng 2 dài hơn 120 ký tự: báo số dòng và độ dài.

Ghi chú:

- `re.ASCII`: `\w` của Python mặc định khớp cả chữ Unicode (`hóa-đơn`), còn `\w` của JS chỉ ASCII. Cờ này làm 2 bên giống nhau.
- Kiểm tra regex rồi mới kiểm tra type: lỗi rõ hơn (`Unknown type 'feet'` thay vì "sai format").
- `len(str)` đếm ký tự, nên subject tiếng Việt không bị tính dài gấp 2–3 lần như khi đếm byte.
- `main` đọc bằng `encoding="utf-8-sig"`: bỏ BOM nếu editor thêm vào.

Lỗi khi message sai (ví dụ `git commit -m "feet/x: something"`):

```text
commit-msg: Unknown type 'feet'. Valid types: feat, fix, docs, style, refactor, test, chore, revert.
```

### .githooks/test_check_commit_msg.py

Tên file có `-` (`check-commit-msg.py`) nên không `import` thường được. Test nạp module bằng `importlib`:

```python
_spec = importlib.util.spec_from_file_location("check_commit_msg", Path(__file__).with_name("check-commit-msg.py"))
check = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(check)
```

Chạy: `.venv/Scripts/python.exe -m unittest discover -s .githooks -p "test_*.py"` (25 test). Test này **không** nằm trong `./gradlew build`.

### Vì sao không dùng shell thuần, Node hay Gradle

| Cách | Vì sao không chọn |
| --- | --- |
| `sh` + `grep -E` / `awk` | Đếm byte khi hook không có locale UTF-8, chữ tiếng Việt bị tính 2–3 lần |
| commitlint (Node) | Repo Java không có Node; thêm `package.json`, `node_modules` chỉ để kiểm 1 dòng chữ |
| Task Gradle | JVM khởi động ≥ ~2.6s mỗi lần commit; script Python chạy 0.297s |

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
./gradlew spotlessCheck                              # (commit 05) kiểm format, sai thì fail
./gradlew spotlessApply                              # (commit 05) sửa format
.venv/Scripts/python.exe -m unittest discover -s .githooks -p "test_*.py"  # (commit 06) test hook commit-msg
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
- (commit 04) Đặt `pluginManagement { includeBuild(...) }` sau khối khác trong `settings.gradle.kts`: Gradle báo lỗi, khối này phải đứng đầu.
- (commit 04) Ghi `version` hoặc dùng `libs.plugins...` trong khối `plugins {}` của precompiled plugin: không được. Version lấy từ dependency của `build-logic/build.gradle.kts`.
- (commit 04) Áp plugin Boot cho lib: lib sinh thêm `bootJar` không cần thiết. Lib chỉ lấy BOM.
- (commit 04) Áp `java-conventions` một mình: `junit-platform-launcher` không có version (BOM do plugin spring-\* thêm). Luôn dùng `spring-service` hoặc `spring-library`.
- (commit 05) Quên chạy `git config core.hooksPath .githooks` sau khi clone: hook không bao giờ chạy, không báo lỗi gì.
- (commit 05) Dùng `graphify hook install`: nó ghi vào `.git/hooks`, mà git bỏ qua thư mục này khi đã đặt `core.hooksPath`.
- (commit 05) Gọi `python` không kèm file script trong hook: Python đọc stdin và treo commit.
- (commit 05) Đọc JSON có tiếng Việt trên Windows mà không ghi `encoding="utf-8"`: lỗi decode hoặc hỏng chữ.
- (commit 05) Format code bằng IDE (Eclipse formatter của `redhat.java`) rồi commit: kiểu khác palantir. Chạy `./gradlew spotlessApply`.
- (commit 06) Hook `commit-msg` không bỏ dòng `#` và phần sau dòng scissors: commit bằng `git commit -v` bị báo dòng quá 120 ký tự (là dòng diff).
- (commit 06) Đếm độ dài bằng byte (`${#line}`, `awk length` khi không có locale UTF-8): subject tiếng Việt bị báo quá dài.
- (commit 06) Quên bỏ qua `Merge ` / `Revert "`: `git merge` và `git revert` bị chặn, vì git cũng chạy `commit-msg` cho chúng.

## Interview questions

- `implementation` khác `api` thế nào? Vì sao nó ảnh hưởng tốc độ build?
- 3 pha của Gradle build là gì? Code ở pha nào chạy mỗi lần build?
- Vì sao nên commit Gradle wrapper vào repo?
- BOM giải quyết vấn đề gì?
- (commit 05) `spotlessCheck` khác `spotlessApply` thế nào? Vì sao `./gradlew build` fail khi format sai?
- (commit 05) Vì sao hook dùng `core.hooksPath` thay cho `.git/hooks`?
- (commit 06) `pre-commit` và `commit-msg` khác nhau ở đâu? Hook nào thấy được message?
- (commit 06) Vì sao kiểm commit message ở hook chưa đủ? (gợi ý: `--no-verify`, kiểm lại ở CI)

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

     |                                                    | `implementation("tools.jackson.core:jackson-databind")` | `api("tools.jackson.core:jackson-databind")`          |
     | -------------------------------------------------- | ------------------------------------------------------- | ----------------------------------------------------- |
     | `invoice` gõ `import tools.jackson...` được không? | không, Jackson giấu trong `common-web`                  | được, Jackson lộ ra cho `invoice`                     |
     | Lúc chạy app có Jackson không?                     | có                                                      | có                                                    |
     | Nâng bản Jackson                                   | chỉ `common-web` biên dịch lại                          | `common-web` **và** mọi service dùng nó biên dịch lại |

     So với JS: `api` giống package re-export thư viện (`export * from 'jackson'`), `implementation` chỉ dùng bên trong. Đổi sang `api` → nhiều module phụ thuộc hơn → build chậm hơn. Quy tắc: mặc định `implementation`; chỉ dùng `api` khi kiểu của thư viện xuất hiện trong hàm public của lib (ví dụ hàm public nhận `ObjectMapper`). Có ý nghĩa từ commit 04, khi có `libs/`.
