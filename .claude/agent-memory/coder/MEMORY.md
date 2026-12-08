# coder memory

Durable lessons for coding in this repo. Short lines.

## Repo conventions

- Java: 4 spaces (.editorconfig). Package `com.einvoice.<service>.<feature>`.
- Versions only in `gradle/libs.versions.toml`; Spring starters take versions from the BOM.

## Pitfalls hit

## What plans usually miss

## Lessons (commit 05)
- Never run bare `python -` / `python` in a shell chain: it reads stdin and hangs. Use `.venv/Scripts/python.exe - <<EOF`.
- Python reading memorygraph JSON needs `encoding="utf-8"` on Windows (cp1252 default fails).
- Cold `./gradlew` after a build-logic change takes ~2 min (plugin download); run it in background-safe way.
- `rmdir`/`rm -rf` are denied by auto mode: delete temp files with plain `rm`, empty dirs may remain.
- Spotless: `spotlessApply` warm ~2.5s; plugin 8.12.0 + palantirJavaFormat default works on Java 25 sources.
