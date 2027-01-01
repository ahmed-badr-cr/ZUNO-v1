# AGENTS.md — ZUNO

> Shared operating rules for all AI coding agents (Am Chat / remote GitHub coding agents, Gemini / Cloud Agents) working on `Ahmed-badr-cr/ZUNO-v1`. Follow every rule strictly.

## 1. Operating Rules (Remote GitHub, Quota & Safety)
- **NO LOCAL BUILDS, EMULATORS, OR ADB:** NEVER run or fake local `gradle`, `./gradlew`, `assembleDebug`, `assembleRelease`, `test`, or `adb` commands (remote GitHub-only environment with no local emulator). Rely exclusively on GitHub Actions PR CI for compilation, JVM tests, Android test compilation, lint, and Release builds.
- **STATIC VERIFICATION ONLY:** Before every commit, statically verify all imports, types, nullability, Compose syntax, resource references, and symbol bindings across modified files.
- **PR VERIFICATION HONESTY:** Never fabricate test or build results. Include these exact two lines in every PR description:
  - `Local Gradle verification: skipped (remote GitHub-only environment; relying on PR CI)`
  - `Instrumentation tests: skipped (emulator disabled by default)`
- **READ-ONLY LOCK:** On any Read-Only Discovery or CI Failure Inspection turn, NEVER edit files, create branches, commit, push, or open PRs. Return exact verbatim lines with line numbers, imports, and ALL verbatim CI error lines/stack traces, and explicitly confirm `0 files changed`.
- **GIT, WAVE & COMMIT DISCIPLINE:**
  - NEVER commit or push directly to `main`. Always work on the specified feature/fix branch.
  - Sequential single-file commits on the active feature branch are allowed and preferred (do not stall trying to bundle multiple files into one atomic commit).
  - Append `[skip ci]` to EVERY intermediate commit message; omit `[skip ci]` ONLY on the very last commit of the final Wave (or a CI fixup commit).
  - On Waves 2+ of a multi-wave PR, inspect the current files on the active feature branch (NOT `main`) before editing so imports and signatures match prior Waves verbatim.
  - NEVER open a PR on non-final Waves, and NEVER merge any PR (the owner performs Squash and merge and deletes the branch).
- **MONOLITHIC FILE DISCIPLINE:** Large UI/coordinator files (`ChatScreenUi.kt`, `SettingsScreen.kt`, `MyAiApp.kt`, and any file >800–1,000 lines) MUST be edited in strictly contiguous, surgical sub-waves (~250–450 lines of scope per commit). Never rewrite scattered non-contiguous regions across an entire large file in one commit; preserve untouched code byte-for-byte.
- **SCOPE LOCK:** Touch ONLY the exact files listed in the prompt/Wave. NEVER upgrade SDK, AGP, Kotlin, Compose, or dependency versions unless explicitly requested.
- **CONCISE ARABIC CHAT REPLIES:** Never dump full files or long code blocks in chat unless explicitly requested in a Read-Only Discovery / CI Inspection turn. Reply concisely in clear Egyptian Arabic with: active branch name, a compact commit table (Commit SHA, file, message, `[skip ci]` status), total changed files count, and the PR link (on the final Wave).

## 2. Project Identity & CI Expectations
- **Repo:** `Ahmed-badr-cr/ZUNO-v1` (base branch: `main`)
- **Compatibility Invariant:** Strictly preserve `minSdk = 23` compatibility (no unguarded API > 23 calls) and DEX safety across all edits.
- **PR CI Verification Targets:** GitHub Actions PR CI validates compilation and quality gates (such as `:app:compileDebugKotlin`, `:app:processDebugResources`, `:app:testDebugUnitTest`, `:app:compileDebugAndroidTestKotlin`, `:app:lintDebug`, and `:app:assembleRelease`). Always add or update pure-JVM unit tests when modifying core logic.
- **Stack Verification:** Before referencing dependency versions, package names, or build flags, read `app/build.gradle.kts` directly on the active branch rather than assuming.

## 3. Red-Line Protected Areas (DO NOT Touch Unless Explicitly Targeted)
- `ApiKeyVault.kt` (API key storage, encryption, and pool security)
- `MyAiDatabase.kt` (Room database schema, entities, and migrations)
- Live Voice / Transcription audio pipelines
- `AndroidManifest.xml`
- GitHub Actions CI workflows (`.github/workflows/*`)

## 4. Audit Rules (When Auditing Is Requested)
- Cap findings at **15 actionable items max**, sorted by real user impact:
  - **P1 (Critical):** Crash, data/DB corruption, API key or security leak, broken audio/voice pipeline, `minSdk = 23` / DEX crash.
  - **P2 (Major):** Broken UX/lifecycle, wrong state wiring, main-thread blocking I/O, CI/lint/R8 breakage.
  - **P3 (Minor):** Meaningful performance improvement or safe surgical cleanup.
- Skip theoretical edge cases and style nitpicks.
