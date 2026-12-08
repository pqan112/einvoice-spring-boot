# Commit 05 — Spotless format + git hook pre-commit

- **Commit:** (chờ commit)
- **Kiến thức:** [Implementation (commit 05)](../spring/02-gradle-multi-module.md#implementation-commit-05) · [Thuật ngữ commit 05](../spring/02-gradle-multi-module.md#thuật-ngữ-đọc-trước) · [Cài hook (setup)](../setup/windows-dev-environment.md#5-git-hook-từ-commit-05)

## Mục tiêu

- Code Java luôn cùng 1 kiểu format.
- `./gradlew build` **fail** khi có file format sai.
- Mỗi lần commit, hook tự format file Java đang stage. Hook cũng làm mới graphify và bản export memorygraph, nhưng 2 việc này không bao giờ chặn commit.

## Đã làm

- `gradle/libs.versions.toml`:
  - `[versions] spotless = "8.12.0"`
  - `[libraries] spotless-gradle-plugin` (`com.diffplug.spotless:spotless-plugin-gradle`)
- `build-logic/build.gradle.kts`: thêm `implementation(libs.spotless.gradle.plugin)`. Đây là jar plugin, giống cách làm với 2 plugin Spring ở commit 04.
- `build-logic/src/main/kotlin/java-conventions.gradle.kts`:
  - thêm `id("com.diffplug.spotless")`;
  - thêm khối `spotless { java { ... } }`: `target("src/*/java/**/*.java")`, `targetExclude(build, generated, generated-sources)`, `palantirJavaFormat()`, `removeUnusedImports()`, `formatAnnotations()`.
- `.githooks/pre-commit` (mới, `sh`). Hook chạy theo thứ tự:
  1. Lấy danh sách file `*.java` đang stage. Có file nào còn thay đổi chưa stage thì dừng commit.
  2. Chạy `./gradlew spotlessApply -q`, rồi `git add` lại đúng các file đó. Bước này lỗi thì commit bị chặn.
  3. `timeout 120 .venv/Scripts/graphify update .`: lỗi chỉ in cảnh báo.
  4. `timeout 30 memorygraph export ...`, rồi lọc bằng `filter-memories.py`: lỗi chỉ in cảnh báo.
  5. Luôn `exit 0`.
- `.githooks/filter-memories.py` (mới, chỉ dùng stdlib). Script làm 4 việc:
  - giữ memory có tag `einvoice-spring`;
  - bỏ relationship có 1 đầu đã bị lọc;
  - bỏ `export_date`;
  - đếm lại 2 trường count.
- Code Java có sẵn (`InvoiceApplication`, test) đã đúng format: `spotlessApply` không đổi file nào.

So với NestJS (`D:\workspace\einvoice`, `b694648 add lint-staged and husky`):
- Bản NestJS: `.husky/pre-commit` gọi `pnpx lint-staged`, và `package.json` khai `eslint --fix` + `prettier --write` cho file stage.
- Hook NestJS sau này thêm graphify + memorygraph, và **chặn** commit khi 2 bước này lỗi.

## Quyết định

- **Spotless + palantir-java-format, đặt trong `java-conventions`.**
  - Mọi module dùng `spring-service` / `spring-library` đều có format.
  - Palantir thụt lề 4 cách, giống `.editorconfig`.
  - Không chọn google-java-format: thụt lề 2 cách.
- **Không ghi version palantir** (bạn chọn).
  - Spotless 8.12.0 tự dùng palantir 2.103.0, nên version Spotless trong catalog quyết định version palantir.
  - Không chọn đọc version qua `VersionCatalogsExtension`: thêm code khó đọc.
- **Chỉ format Java viết tay trong `src/`** (bạn yêu cầu thêm).
  - `targetExclude` bỏ `build/`, `generated/`, `generated-sources/`.
  - Code sinh ra từ protobuf/gRPC (commit 40), OpenAPI không bị format. Nếu format code sinh ra, lần generate sau sẽ ghi đè và tạo diff vô ích.
- **Giữ `enforceCheck` mặc định (true):** `check` phụ thuộc `spotlessCheck`, nên `./gradlew build` kiểm format.
- **Chưa format file `.kts`** (bạn chọn): để commit 57.
- **Cài hook bằng tay:** chạy `git config core.hooksPath .githooks` 1 lần (bạn chọn).
  - Không thêm task `installGitHooks`, không thêm `build.gradle.kts` ở gốc.
  - Không dùng plugin hook của Gradle: `org.danilopianini...` viết nội dung hook bằng Kotlin DSL, `com.star-zero...` không còn bảo trì từ 2020.
- **Lỗi format chặn commit. graphify/memorygraph lỗi thì không chặn** (bạn chọn).
  - Format là mục đích chính của hook.
  - graphify và memorygraph chỉ là tool phụ trợ cho Claude, và output của chúng đã bị git-ignore. Vì vậy hook **không** `git add` 2 thư mục này (khác bản NestJS).
- **Bỏ qua Gradle khi không có file Java stage:** đã đo theo rule trong CLAUDE.md.
  - `spotlessApply` khi daemon đã chạy: khoảng 2.6s. Kiểm tra danh sách file: gần 0s.
  - Lần đầu (tải plugin): khoảng 1 phút 53 giây.
- **Không kiểm tra mtime cho memorygraph** (bản NestJS có): export đủ nhanh. Hook chạy khi không stage file nào mất khoảng 5.3s, gồm graphify và memorygraph.

## Pitfall

- Gọi `python` trần (không có tên file script) thì Python đọc stdin và treo. Hook gọi `.venv/Scripts/python.exe .githooks/filter-memories.py <file>`.
- JSON của memorygraph có chữ tiếng Việt. Trên Windows phải đọc và ghi với `encoding="utf-8"`, nếu không sẽ lỗi hoặc hỏng chữ.
- `graphify hook install` ghi hook vào `.git/hooks`. Khi đã đặt `core.hooksPath`, git **bỏ qua** `.git/hooks`, nên không dùng lệnh đó.
- File stage một phần (một phần thay đổi chưa stage): `spotlessApply` format cả file, rồi `git add` sẽ stage luôn phần bạn cố ý để lại. Vì vậy hook dừng commit trong trường hợp này.
- Không có exec bit thì hook bị bỏ qua trên Linux/macOS/WSL. Windows không kiểm tra bit này. Chạy `git add --chmod=+x .githooks/pre-commit`.
- Commit từ IDE mà IDE không thấy `JAVA_HOME` thì `./gradlew` trong hook lỗi và commit bị chặn.
- Auto mode chặn `rmdir`, nên thư mục rỗng `services/invoice/src/main/java/generated/` (dùng khi thử `targetExclude`) còn sót. Bạn tự xoá.

## Test

Không có test JUnit mới: đây là tooling.

- Thụt lề sai 1 dòng trong `InvoiceApplication.java`: `./gradlew build` **FAIL** ở `:services:invoice:spotlessJavaCheck`. Sau `./gradlew spotlessApply`, build xanh.
- File format sai đặt tạm dưới `build/` và `src/main/java/generated/`: Spotless không động tới.
- `filter-memories.py` trên bản export thật cho kết quả 8 memory, 1 relationship, không còn `export_date`.
- Hook không tìm thấy `memorygraph`, hoặc graphify chạy với `timeout 1`: hook in cảnh báo và `exit 0`.
- Hook chạy khi không stage file nào: `exit 0`, khoảng 5.3s.
- **Chưa chạy:** nhánh có file Java stage (coder không được `git add`). Bạn kiểm tra nhánh này khi commit chính commit 05.
- **Chưa thử:** palantir trên record/sealed/pattern `switch` của Java 25 (repo chưa có code này).

## Quan sát

```bash
git config core.hooksPath .githooks              # 1 lần cho mỗi bản clone
git add --chmod=+x .githooks/pre-commit          # trước khi commit
./gradlew :services:invoice:tasks --all | grep spotless   # thấy spotlessApply, spotlessCheck
./gradlew spotlessCheck                          # kiểm format
./gradlew spotlessApply                          # sửa format
git commit ...                                   # thấy cảnh báo/hoạt động của hook
```

(PowerShell: `.\gradlew`.)

## Câu hỏi trong buổi

- Có format cả code sinh ra không? Không, chỉ Java viết tay trong `src/` → [Implementation (commit 05)](../spring/02-gradle-multi-module.md#q-có-format-cả-code-sinh-ra-không-câu-hỏi-của-bạn-trong-buổi-học).
