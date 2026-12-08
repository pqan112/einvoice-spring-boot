# Cài môi trường Java / Spring Boot trên Windows

## Thuật ngữ (đọc trước)

- **JDK (Java Development Kit):** bộ công cụ để biên dịch và chạy Java (`javac`, `java`). Giống Node.js + TypeScript compiler gộp lại.
- **Temurin:** bản JDK miễn phí, mã nguồn mở của Eclipse Adoptium. Một trong nhiều "nhà phân phối" OpenJDK.
- **LTS (Long-Term Support):** bản được hỗ trợ lâu năm. Java 25 là LTS mới nhất.
- **JAVA_HOME:** biến môi trường trỏ tới thư mục JDK. Gradle, IDE và nhiều tool đọc biến này để tìm Java.
- **Gradle wrapper (`gradlew`):** script trong repo tự tải đúng bản Gradle. Không cần cài Gradle lên máy.
- **Classpath:** danh sách thư mục/jar mà JVM đọc class từ đó. Giống `node_modules` + `dist` khi chạy.
- **Hot reload / hot swap:** thấy code mới mà không phải build và chạy lại thủ công.

## 1. Cài JDK 25 (Temurin)

Repo này dùng **Java 25 LTS**. Chọn 1 trong 3 cách.

### Cách A: ZIP, không cần quyền admin (khuyên dùng)

Chạy trong PowerShell:

```powershell
$dir = "$env:USERPROFILE\.jdks"
New-Item -ItemType Directory -Force $dir | Out-Null
Invoke-WebRequest "https://api.adoptium.net/v3/binary/latest/25/ga/windows/x64/jdk/hotspot/normal/eclipse" -OutFile "$dir\jdk25.zip"
Get-FileHash "$dir\jdk25.zip" -Algorithm SHA256   # so với checksum trên https://adoptium.net/temurin/releases/
Expand-Archive "$dir\jdk25.zip" -DestinationPath $dir
Get-ChildItem $dir -Directory                      # ví dụ: jdk-25.0.5.1+2
```

Đặt `JAVA_HOME` và thêm `bin` vào PATH (chỉ cho user hiện tại, không cần admin). Thay tên thư mục cho đúng:

```powershell
$jh = "$env:USERPROFILE\.jdks\jdk-25.0.5.1+2"
[Environment]::SetEnvironmentVariable('JAVA_HOME', $jh, 'User')
$p = [Environment]::GetEnvironmentVariable('Path', 'User')
[Environment]::SetEnvironmentVariable('Path', "$jh\bin;$p", 'User')
```

Không dùng `setx PATH ...`: `setx` cắt chuỗi ở 1024 ký tự và có thể làm mất PATH cũ.

### Cách B: MSI có tự đặt JAVA_HOME

Tải file `.msi` từ https://adoptium.net/temurin/releases/ (Windows x64, JDK 25). Khi cài, bật mục **Set JAVA_HOME variable** (mặc định đang tắt). Cần quyền admin.

### Cách C: winget

```powershell
winget install --id EclipseAdoptium.Temurin.25.JDK -e
```

winget không tự đặt `JAVA_HOME`; làm thêm bước đặt biến ở cách A.
Nếu gặp lỗi `0x8a15000f : Data required by the source is missing`, mở PowerShell **Run as administrator** và chạy `winget source reset --force`.

### Kiểm tra

Mở terminal **mới** (terminal cũ không thấy biến mới):

```powershell
java -version        # openjdk version "25..."
echo $env:JAVA_HOME
```

Git Bash: `echo $JAVA_HOME`.

## 2. Tool nên có

| Tool                         | Dùng để                                                | Bắt buộc?       |
| ---------------------------- | ------------------------------------------------------ | --------------- |
| JDK 25                       | biên dịch, chạy                                        | có              |
| Docker Desktop               | Mongo, Postgres, Kafka, Redis, Keycloak, Grafana       | có              |
| Git                          |                                                        | có              |
| IntelliJ IDEA                | IDE mạnh nhất cho Spring (gợi ý bean, cấu hình, debug) | khuyên dùng     |
| VS Code + extension bên dưới | nhẹ hơn, đủ dùng                                       | thay IntelliJ   |
| Python 3.13 + uv             | chỉ cho graphify (`.venv`)                             | cho Claude Code |
| Bruno hoặc Postman           | gọi API                                                | nên có          |
| grpcurl                      | gọi thử gRPC (từ commit 40)                            | nên có          |
| MongoDB Compass              | xem collection invoice                                 | nên có          |
| DBeaver                      | xem PostgreSQL                                         | nên có          |

Gradle không cần cài: dùng `./gradlew` (Git Bash) hoặc `.\gradlew.bat` (PowerShell).

### Extension VS Code

| Extension                                                                      | ID                                |
| ------------------------------------------------------------------------------ | --------------------------------- |
| Extension Pack for Java (language server, debugger, test runner, Maven/Gradle) | `vscjava.vscode-java-pack`        |
| Spring Boot Extension Pack (Spring Boot Tools, Dashboard, Initializr)          | `vmware.vscode-boot-dev-pack`     |
| Gradle for Java                                                                | `vscjava.vscode-gradle`           |
| Container Tools (Docker)                                                       | `ms-azuretools.vscode-containers` |
| EditorConfig                                                                   | `editorconfig.editorconfig`       |
| YAML (`application.yaml`, docker-compose)                                      | `redhat.vscode-yaml`              |
| Even Better TOML (`gradle/libs.versions.toml`)                                 | `tamasfe.even-better-toml`        |
| vscode-proto3 (file `.proto`, từ commit 40)                                    | `zxh404.vscode-proto3`            |

Cài nhanh: `code --install-extension vscjava.vscode-java-pack` (lặp lại cho từng ID).

- **Devin / editor fork của VS Code:** cùng ID, cài từ Open VSX. Không thấy thì tìm trên open-vsx.org.
- **Format Java:** `redhat.java` format theo kiểu Eclipse, khác palantir-java-format. Từ commit 05, chuẩn là `./gradlew spotlessApply`, không phải format của IDE.
- **`.gradle.kts`:** extension VS Code chỉ check Kotlin DSL một phần. Lỗi thật xem ở `./gradlew build`.

### Plugin IntelliJ IDEA

- Spring và Gradle có sẵn.
- Thêm: **Protocol Buffers** (có sẵn ở bản mới), **EditorConfig** (có sẵn), **Docker** (có sẵn).
- Cài đặt JDK: File → Project Structure → SDK → chọn `%USERPROFILE%\.jdks\jdk-25...`.

## 3. Hot reload: không phải build lại mỗi lần sửa code

Spring Boot có 3 mức, từ đơn giản tới phức tạp.

### Mức 1: spring-boot-devtools (mặc định của repo, thêm ở commit 03)

```kotlin
// services/<svc>/build.gradle.kts
developmentOnly("org.springframework.boot:spring-boot-devtools")
```

Cách hoạt động: devtools chia class làm 2 classloader. Thư viện (jar) nằm ở classloader "base", không đổi. Code của bạn nằm ở classloader "restart". Khi file `.class` trong output thay đổi, devtools bỏ classloader "restart" và tạo lại. Ứng dụng khởi động lại trong khoảng 1–2 giây thay vì chạy lại cả JVM.

Điểm quan trọng: devtools theo dõi **file .class đã biên dịch**, không theo dõi file `.java`. Phải có thứ gì đó biên dịch khi bạn lưu file:

- **IntelliJ:** Settings → Build, Execution, Deployment → Compiler → bật **Build project automatically**. Rồi Settings → Advanced Settings → bật **Allow auto-make to start even if developed application is currently running**. Hoặc bấm `Ctrl+F9` (Build) sau khi sửa.
- **VS Code:** Java extension tự build khi lưu (`java.autobuild.enabled`, mặc định bật). Chạy app bằng Spring Boot Dashboard.
- **Chỉ dùng terminal:** mở 2 terminal:

  ```bash
  ./gradlew :services:invoice:bootRun     # terminal 1: chạy app
  ./gradlew :services:invoice:classes -t  # terminal 2: -t = continuous, tự biên dịch khi file đổi
  ```

Devtools tự tắt khi chạy file jar đóng gói (`java -jar`) và không nằm trong jar production (`developmentOnly`).
File trong `src/main/resources/templates` (Thymeleaf) và `static` không cần restart: devtools tắt cache template khi chạy dev.

### Mức 2: HotSwap của JVM (khi debug)

Chạy app ở chế độ Debug. Sửa **thân method** rồi build: IDE đẩy class mới vào JVM đang chạy, không restart, giữ nguyên state.
Giới hạn của JDK chuẩn: chỉ đổi được thân method. Thêm method, field, đổi chữ ký thì không được; khi đó devtools sẽ restart.

### Mức 3 (tùy chọn): JetBrains Runtime + HotswapAgent

Cho phép thêm method/field mà không restart. Cần chạy app bằng JetBrains Runtime với `-XX:+AllowEnhancedClassRedefinition` và thêm HotswapAgent. Cài đặt phức tạp hơn và dễ lệch với JDK thật. Repo này **không** dùng mặc định; mức 1 + 2 là đủ để học.

### So với NestJS

| NestJS (`D:\workspace\einvoice`)         | Spring Boot (repo này)                                 |
| ---------------------------------------- | ------------------------------------------------------ |
| `nx serve` + webpack watch, restart Node | devtools restart classloader                           |
| Sửa TS → transpile → restart process     | Sửa Java → IDE biên dịch .class → restart trong JVM cũ |
| Không có hot swap thật                   | HotSwap khi debug (thân method)                        |

## 4. Kiểm tra xong môi trường

```powershell
java -version
docker version
git --version
.venv\Scripts\graphify --version
```

Từ commit 03: `.\gradlew.bat --version` in ra Gradle và JVM 25.

Từ commit 05: `git config core.hooksPath` in ra `.githooks` (xem mục 5).

## 5. Git hook (từ commit 05)

Repo có 2 hook:

- `.githooks/pre-commit` (commit 05): format file Java đang stage bằng Spotless, rồi làm mới graphify và memorygraph. Xem [Implementation (commit 05)](../spring/02-gradle-multi-module.md#implementation-commit-05).
- `.githooks/commit-msg` (commit 06): kiểm tra commit message `<type>/<scope>: <subject>`. Xem [Implementation (commit 06)](../spring/02-gradle-multi-module.md#implementation-commit-06).

Mỗi bản clone chạy **1 lần** (Git Bash hoặc PowerShell, tại gốc repo):

```bash
git config core.hooksPath .githooks
git config core.hooksPath                  # kiểm tra: in ra .githooks
```

Đặt exec bit cho hook (cần cho Linux/macOS/WSL; Windows không kiểm tra bit này). Chạy trước khi commit hook lần đầu:

```bash
git add --chmod=+x .githooks/pre-commit .githooks/commit-msg
git ls-files -s .githooks                  # cột đầu của 2 hook phải là 100755
```

- Hook chạy cả khi commit từ IntelliJ / VS Code, vì IDE gọi `git.exe`. IDE phải thấy `JAVA_HOME`; nếu không, `./gradlew` trong hook lỗi và commit bị chặn.
- Không có `.venv` hoặc lệnh `memorygraph` thì hook chỉ in cảnh báo, không chặn commit. Với `commit-msg`: không có `.venv` thì message **không được kiểm tra** (chỉ cảnh báo).
- Không chạy `graphify hook install`: lệnh đó ghi vào `.git/hooks`, mà git bỏ qua thư mục này khi đã đặt `core.hooksPath`.
