# Commit 06 — hook commit-msg kiểm tra format commit message

- **Commit:** (chờ commit)
- **Kiến thức:** [Implementation (commit 06)](../spring/02-gradle-multi-module.md#implementation-commit-06) · [Thuật ngữ commit 06](../spring/02-gradle-multi-module.md#thuật-ngữ-đọc-trước) · [Cài hook (setup)](../setup/windows-dev-environment.md#5-git-hook-từ-commit-05)

## Mục tiêu

- `git commit` từ chối message sai format `<type>/<scope>: <subject>`.
- Luật giống `commitlint.config.js` của bản NestJS, nhưng không cần Node.

## Đã làm

- `.githooks/commit-msg` (mới, `sh`): wrapper mỏng.
  - `cd` về gốc repo.
  - Không có `.venv/Scripts/python.exe` thì in **cảnh báo** và `exit 0`: message không được kiểm tra, commit vẫn đi qua.
  - Có venv thì `exec` sang `check-commit-msg.py "$1"` (`$1` = file chứa message, thường là `.git/COMMIT_EDITMSG`).
- `.githooks/check-commit-msg.py` (mới, chỉ dùng stdlib):
  - `clean(text)`: bỏ `\r`, cắt từ dòng scissors trở đi, bỏ dòng bắt đầu bằng `#`, bỏ dòng trống ở cuối.
  - `validate(lines)`: trả về **danh sách lỗi**, in hết 1 lần.
  - `main(path)`: đọc file với `encoding="utf-8-sig"` (chịu được BOM), in lỗi ra stderr, trả 1 nếu có lỗi.
- `.githooks/test_check_commit_msg.py` (mới, `unittest`): 25 test (đúng, sai, bỏ qua).

So với NestJS (`D:\workspace\einvoice`):
- `a149e73` chỉ thêm `.husky/commit-msg` (`pnpm dlx commitlint --edit $1`), `commitlint.config.js` (`extends: ['@commitlint/config-conventional']`) và 2 gói `@commitlint/*` trong `package.json`.
- Luật thật (`headerPattern`, `type-enum`, độ dài) nằm ở commit sau: `2de44d6 chore/setup: update commitlint and lint-staged`. Repo này port luật của `2de44d6`.

## Quyết định

- **Python stdlib trong `.venv`, gọi qua wrapper `sh`** (cùng kiểu `filter-memories.py` ở commit 05).
  - Không chọn `sh` + `grep`/`awk` thuần: `${#line}` và `awk length` đếm **byte** khi hook không có locale UTF-8. Chữ tiếng Việt 2–3 byte, nên dòng 70 ký tự có thể bị báo quá 120.
  - Không chọn commitlint của Node: repo Java không có Node, phải thêm `package.json` + `node_modules`.
  - Không chọn task Gradle: JVM khởi động tốn ít nhất ~2.6s mỗi lần commit.
- **Luật port từ `2de44d6`:** regex `^(\w+)/([\w-]+): (.+)$` (Python có `re.ASCII` để `\w` giống JS), type thuộc `feat, fix, docs, style, refactor, test, chore, revert`, header 10–160 ký tự, mỗi dòng sau header ≤ 120 ký tự.
- **Thêm đúng 1 luật: phải có dòng trống sau header** (bạn chọn). Không thêm luật cấm dấu `.` cuối subject, không ép scope chữ thường.
- **120 ký tự áp cho mọi dòng sau header** (body và footer). commitlint giới hạn footer 100; dùng 1 con số cho đơn giản.
- **Đếm ký tự, không đếm byte** (`len(str)`), giống commitlint.
- **Bỏ qua** message bắt đầu bằng `Merge `, `Revert "`, `fixup! `, `squash! `, `amend! `. Đây là message git tự sinh; commitlint cũng bỏ qua mặc định.
- **Thiếu `.venv` chỉ cảnh báo, không chặn** (bạn chọn): người khác trong team có thể dùng tool khác, hook không được phụ thuộc vào venv.
- **Commit message theo diff:** `chore/setup: add commit-msg hook to check message format`. Tên tạm "setup commitlint" không đúng, vì diff không có commitlint thật.

## Pitfall

- Git gọi `commit-msg` **trước** khi xoá dòng comment. Khi commit bằng editor, file còn dòng `#`; với `git commit -v` còn dòng scissors và cả diff phía sau. Script phải tự bỏ, nếu không dòng diff dài sẽ bị báo quá 120.
- `core.autocrlf=true` + editor Windows có thể ghi CRLF; Notepad có thể thêm BOM. Script bỏ `\r` và đọc bằng `utf-8-sig`.
- `git merge` cũng chạy `commit-msg` (git 2.24+). Không bỏ qua `Merge ` thì merge bị chặn.
- `git commit --no-verify` (`-n`) bỏ qua cả `pre-commit` lẫn `commit-msg`. Hook là tiện ích, không phải bảo đảm.
- Dòng scissors chỉ nhận khi **khớp đúng cả dòng**. Không hỗ trợ `core.commentChar` khác `#`.
- **Hiện tại `core.hooksPath` chưa được đặt trong repo này**: hook của commit 05 và 06 đều chưa chạy cho tới khi bạn chạy lệnh ở mục Quan sát.

## Test

- `.venv/Scripts/python.exe -m unittest discover -s .githooks -p "test_*.py"`: 25 test OK.
  - Đúng: message thường, scope có `-`, subject tiếng Việt, header đúng 10 và đúng 160 ký tự, dòng body đúng 120 ký tự, có trailer `Co-Authored-By:`, CRLF, BOM, dòng comment dài, scissors + diff dài.
  - Sai: `chore(setup): x`, `Feat/x: ...`, `feet/x: ...` (chỉ 1 lỗi, có tên type), scope rỗng, thiếu dấu cách sau `:`, subject rỗng, header 9 và 161 ký tự, dòng body 121 ký tự, thiếu dòng trống sau header, message rỗng, chỉ có comment, nhiều lỗi được gom đủ.
  - Bỏ qua: `Merge`, `Revert "`, `fixup!`, `squash!`, `amend!`.
- Chạy wrapper trực tiếp với file message: 0.297s. Giả lập thiếu venv: in cảnh báo, `exit 0`.
- `./gradlew build` xanh (không đổi gì ở Gradle).
- **Chưa chạy:** `git commit` thật qua hook (coder không được commit). Bạn chạy ở mục Quan sát.

## Quan sát

```bash
git config core.hooksPath .githooks                  # 1 lần cho mỗi bản clone (repo này chưa đặt)
git add .githooks && git add --chmod=+x .githooks/commit-msg
git ls-files -s .githooks/commit-msg                 # cột đầu phải là 100755
git commit --allow-empty -m "bad"                    # bị từ chối, in lỗi "commit-msg: ..."
git commit --allow-empty -m "test/hook: check commit-msg hook"   # qua
git reset HEAD~1                                     # bỏ commit thử (soft, giữ thay đổi)
```

## Câu hỏi trong buổi

- Không có câu hỏi kiến thức trong buổi này.
