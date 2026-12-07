# Commit 02 — Gradle cơ bản (bài học)

- **Commit:** (chờ commit)
- **Kiến thức:** [Gradle và multi-module](../spring/02-gradle-multi-module.md)

## Mục tiêu

Hiểu Gradle trước khi init repo Spring Boot (commit 03), để đọc được mọi file build sau này.

## Đã làm

- Topic doc `docs/spring/02-gradle-multi-module.md`: thuật ngữ, bảng so sánh với Nx/pnpm, 3 pha build, dependency configuration, version catalog, convention plugin, BOM, lệnh hay dùng, bài tập.
- Chèn bài này vào roadmap thành commit 02 (roadmap thành 62 commit).
- Đổi quy tắc commit message: lấy theo nội dung diff thật, bảng specs chỉ là tên tạm.

## Quyết định

- Không dùng `subprojects { }` / `allprojects { }`, dùng convention plugin trong `build-logic/`.
- Chọn cách áp BOM Spring Boot ở commit 03, sau khi kiểm tra docs bản Boot thật.

## Test

Không có code. Bài tập chạy sau khi cài JDK 25 và có wrapper.

## Câu hỏi trong buổi

- (chưa có)
