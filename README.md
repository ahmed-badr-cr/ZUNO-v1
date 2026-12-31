# ZUNO

**A local-first, AMOLED Material 3 Android AI workspace built with Kotlin and Jetpack Compose.**

ZUNO connects directly from your phone to Google's Gemini APIs with **no application backend**—combining a full-featured **Chat World** and a multi-agent **Agent Swarm World** alongside multimodal document/image understanding, full-duplex Live Voice, live & recorded audio transcription, text-to-speech, rolling context compaction, and client-side multi-account scheduling. All conversations, memories, checkpoints, custom squads, and run traces stay on your device.

> **Current Build:** Version **0.4.1** (`versionCode = 32`) · **Kotlin 2.2.21** · **Jetpack Compose BOM 2026.04.01** · `minSdk 23` (Android 6.0) → `compileSdk / targetSdk 36` (Android 16) · **96** Kotlin source files (~31.7K LOC), **67** JVM unit test suites (~10.3K LOC), **4** Android instrumentation test suites.

---

## Architecture at a Glance

ZUNO splits its workspace into two coordinated worlds sharing one local-first storage and scheduling layer:

- **Chat World:** Streaming single-model chat with multimodal attachments (images, PDF, Office/OpenDocument, text/code), capability-gated web tools (`url_context`, YouTube URLs, and `google_search` where supported), live four-segment context accounting, rolling compaction checkpoints, conversation branching, and audio/voice tools.
- **Agent Swarm World:** Local multi-agent orchestration (**Deep Analysis**, **War Room**, **Best-of-N**, **Custom Squads**, and **Parallel Map-Reduce**) powered by Fair-Share multi-key leasing, adaptive concurrency (`1–6` lanes), optional Pre-Flight Plan Approval, Adaptive Turbo Hedge, live lane radar, and opt-in Android 14–16 foreground execution—running strictly **without** web search or URL tools.
- **Local-First Persistence:** Room/SQLite (`my_ai_local.db`, schema **v3** with `MIGRATION_1_2` and `MIGRATION_2_3`) for conversations, messages, memories, account metadata, and model settings; atomic JSON/SharedPreferences sidecars for rolling checkpoints, custom squads, and Swarm traces; and **Android Keystore AES-256-GCM** (`ApiKeyVault.kt`) in `noBackupFilesDir` for encrypted API keys.

---

## Key Features

### 1. Chat World & Rich Rendering
- **Streaming & Turn Control:** Real-time SSE streaming via `streamGenerateContent`, response regeneration, editing any prior user turn to regenerate from that point, and explicit saving of interrupted partial responses (never silently discarded or falsely marked complete).
- **Zero-Dependency Markdown, Code & Math Engine:**
  - Parses headings, nested ordered/unordered lists, blockquotes, horizontal rules, and pipe tables, with adaptive streaming render throttling (`0 ms` / `60 ms` / `110 ms`) and optional folding for user messages over 8 lines.
  - Pure-Kotlin O(N) syntax highlighter (`ChatCodeHighlighter.kt`) covering Kotlin/Java, Python, JS/TS, JSON, SQL, Bash, XML/HTML, and generic C-family profiles with Unicode **RLI/PDI BiDi isolation** for Arabic inside LTR code blocks.
  - Pure-Kotlin LaTeX-to-Unicode math formatter (`ChatMathFormatter.kt`) with currency-safe inline detection and **LRI/PDI BiDi isolation** for mixed Arabic/English math.
- **Context Meter, Rolling Checkpoints & Branching:**
  - Four-segment live context meter (`System & files`, `Messages`, `Free before compact`, `Compaction buffer`) with configurable practical working ceilings (**64K / 128K / 200K**, automatically clamped to strict per-minute limits such as Gemma 4's `16K TPM`).
  - Silent background rolling auto-compaction past **60%** of the working ceiling (with exponential backoff), leaving older messages untouched in history for search/export while letting you **View, Edit, or Undo** checkpoints in `ContextCheckpointSheet`.
  - **Branch & Compaction Sheet:** Fork from any turn via **Full Branch** (0 API calls) or **Compact Branch** (summarize earlier turns, optionally preserve the last 2 turns verbatim, preview live token savings, and edit the handoff summary before branching).
- **Offline Search, Escalation & Export:**
  - Instant offline global search across all conversations and message contents (SQL `LIKE` escaping + centered Arabic/English snippets) plus in-chat search with match stepping.
  - One-tap **Escalate to Agent** from any assistant reply (carrying original question, target reply, up to 4 prior turns, and an optional focus instruction into War Room, Deep Analysis, Best-of-N, or a Custom Squad).
  - **Markdown Export (`.md`):** Export a single message, full conversation, or Swarm run trace (with optional collapsible `<details>` sections for Obsidian/Notion) via SAF Save or Android Share (`FileProvider` isolated to `cacheDir/exports/`).

### 2. Agent Swarm World (Multi-Agent Engine)
- **5 Orchestration Recipes:**
  - **Deep Analysis** *(enum `DEEP_RESEARCH`)*: Multi-angle planner → parallel specialist lanes → Smart Fast-Exit gap detector → targeted verification wave (skipped when no gaps exist) → hybrid streaming Judge.
  - **War Room:** Systems Architect baseline → 3 parallel Critics (*Edge Cases*, *Logic/Math/Assumptions*, *Pragmatism & Simplicity*) → final Judge synthesis with a `Key Risks Resolved` section.
  - **Best-of-N Tournament:** Parallel independent solvers at diverse focus directives/temperatures evaluated and synthesized by an impartial Judge.
  - **Custom Squads:** Build and manage user-owned squads (**2–5 members**, custom instructions, per-member temperatures: `0.20` Focused / `0.45` Balanced / `0.75` Creative, custom Judge instruction) using **Parallel Specialists + Judge** or **Lead + Critics + Judge**, alongside **3 built-in starter templates**: *Android Code Review*, *Study & Simplifier*, and *Decision & Risk Strategy*.
  - **Parallel Map-Reduce:** Budget-aware document chunking with overlap, adaptive parallel Map lanes, and balanced hierarchical Tree Reduce synthesis.
- **Offline On-Device Document Intake (`SwarmDocumentExtractor.kt`):** Extracts text locally from **PDF** (`pdfbox-android`), **DOCX**, **PPTX**, **ODT**, **ZIP** source archives, code, and plain text with path-traversal, binary-content, scanned-PDF, entry-count, and size safeguards.
- **Execution Controls & Kitchen-vs-Dining-Room Isolation:**
  - Power presets (**Balanced**, **Turbo**, **God Mode**), optional worker/judge model overrides, adaptive thinking tiers (`Auto`, `Low`, `Medium`, `High`, `XHigh`), manual concurrency cap (`Auto` or `1–6`), call budget (`6 / 12 / 20`), and **Chat Quota Reserve (15%)** in `Soft` or `Strict` mode.
  - Workers always execute in an isolated clean room without chat system instructions; the final Judge supports **Clean Neutral**, **Custom Agent**, or **Borrow Chat Style**, plus independent **Match Chat** or **Custom Agent** safety thresholds.
  - Optional **Review Plan Before Launch** (pauses Deep Analysis after Wave 1 with 0 keys locked so you can edit, trim, or add up to 6 angles), **One-Shot Mode** (auto-returns to Chat after a run), and **Adaptive Turbo Hedge** (races slow eligible worker lanes on spare keys outside Chat Reserve; Judge calls are never hedged).
- **Live Swarm Radar, Black Box Traces & Background Service:**
  - Real-time radar card with per-lane status, **Live Peek**, **Skip Stuck Lane**, **Stop**, and **Partial Findings** recovery banners.
  - Secret-free local traces saved atomically under `filesDir/swarm-traces/` (capped at `220,000` chars) with an in-app **Inspect Swarm** viewer.
  - Opt-in Android 14–16 (`targetSdk 36`) `dataSync` **`SwarmForegroundService`** with live progress notification, actionable **Stop** button, `onTimeout` cleanup, and battery-safe `keepScreenOn` coordination.

### 3. Smart API Pool, Token Controls & Quotas
- **Smart API Pool (`SmartApiPool.kt` & `SmartApiPoolFairShare.kt`):** Client-side multi-account scheduler featuring Fair-Share leasing, RPD/RPM/TPM/LRU account ranking, Chat Reserve protection, per-account/per-model cooldown & `Retry-After` tracking, live **Pool Health** dashboard (filterable by `All / Issues / Ready` with one-tap cooldown reset), and strict HTTP 400 failover (only when `reason == API_KEY_INVALID` for `generativelanguage.googleapis.com`).
  - *Transparency note: `SmartApiPool` is strictly a local request scheduler across your own accounts—not a quota bypass.*
- **Pre-Flight Token Estimation & Verification:** Local token budget estimator plus tap-to-verify **`:countTokens`** using pool failover (zeroing key/inline buffers without incrementing generation RPD/TPM counters).

### 4. Audio, Live Voice & Text-to-Speech
- **Recorded Audio:** Upload files up to **2 GB** via the Gemini Files API for verbatim transcription (`gemini-transcribe-1`) or custom-instruction analysis (`gemini-3.5-flash-lite`, up to 2,000-char instruction).
- **Live Microphone Transcription (`gemini-transcribe-live-1`):** Real-time WebSocket transcription (`16 kHz` PCM, up to 10 min per session) with interim and finalized transcript panels.
- **Full-Duplex Live Voice (`gemini-3.8-live`):** Bidirectional WebSocket voice (`16 kHz` input / `24 kHz` output, barge-in interruption `START_OF_ACTIVITY_INTERRUPTS`, up to 9.5 min per session, mute, Bluetooth routing, Arabic/English adaptive voice prompt) with optional user-controlled **Chat-to-Live Voice context handoff** (up to **12** recent completed messages / **4,000** characters embedded in `setup.systemInstruction`).
- **Text-to-Speech (`gemini-3.8-flash-lite-tts`):** On-demand assistant playback (up to 6,000 chars) with **8 selectable voices** (`Kore`, `Puck`, `Charon`, `Fenrir`, `Aoede`, `Zephyr`, `Leda`, `Orus`) and live voice preview in Settings; temporary WAV cache files are deleted automatically when playback stops.

### 5. Local Memory, Android Integration & Offline Backup
- **Local Memory Manager:** Add, edit, pause, or clear device-local memories injected as background facts; optional AI memory suggestions run as a separate Gemini API call (not offline) and remain pending until explicitly approved.
- **Android Share Sheet (`Ask ZUNO`):** Handles `ACTION_SEND` and `ACTION_SEND_MULTIPLE` for text, images, audio, PDFs, and Office/OpenDocument files using the exact same MIME/size/capability validators as in-app pickers, paired with 3 quick prompt presets (*Summarize*, *Translate (AR)*, *Explain*) and **zero auto-send**.
- **Quick Settings Tile (`ZunoQuickSettingsTileService`):** Always-on tile (Android 7.0 / API 24+) that launches ZUNO directly and automatically restores its manifest-enabled state after app upgrades.
- **Offline ZIP Backup & Restore (`.myai-backup.zip`):** Export all chats or a single conversation (including messages, image/document attachments, and per-message generation metadata) and re-import with freshly generated IDs. API accounts, encrypted keys, and per-model settings are intentionally excluded.

---

## Supported Models

### Chat & Swarm Models (`ModelCapabilityRegistry.kt`)

| Model ID | Display Name | Group | Context / Max Out | Thinking | Attachments & Web Tools |
|---|---|---|---|---|---|
| `gemini-3.5-flash-lite` | Gemini 3.5 Flash-Lite | Fast & Recommended | 1M / 64K | Levels (`minimal`–`high`) | Image, PDF, URL Context, YouTube |
| `gemini-3.1-flash-lite` | Gemini 3.1 Flash-Lite | Fast & Recommended | 1M / 64K | Levels (`minimal`–`high`) | Image, PDF, URL Context, YouTube |
| `gemini-3.8-flash` | Gemini 3.8 Flash | Fast & Recommended | 1M / 64K | Levels (`low`–`high`) | Image, PDF, URL Context, YouTube |
| `gemini-3.6-flash` | Gemini 3.6 Flash | Fast & Recommended | 1M / 64K | Levels (`minimal`–`high`) | Image, PDF, URL Context, YouTube |
| `gemini-3-flash-preview` | Gemini 3 Flash (Preview) | Fast & Recommended | 1M / 64K | Levels (`minimal`–`high`) | Image, PDF, URL Context, YouTube |
| `gemini-4-hydrogen` | Gemini 4 Hydrogen | Advanced | 1M / 64K | Levels (`low`–`xhigh`) | Image, PDF, **Office/ODF**, URL Context, YouTube |
| `gemini-helium` | Gemini Helium | Advanced | 1M / 64K | Levels (`minimal`–`xhigh`) | Image, PDF, **Office/ODF**, URL Context, YouTube |
| `gemma-4-26b-a4b-it` | Gemma 4 26B A4B | Open Models (Gemma) | 256K / 32K | Default | Image, Text/Code *(16K TPM cap, no web/PDF/safety)* |
| `gemma-4-31b-it` | Gemma 4 31B | Open Models (Gemma) | 256K / 32K | Default | Image, Text/Code *(16K TPM cap, no web/PDF/safety)* |
| `gemini-2.5-flash-lite` | Gemini 2.5 Flash-Lite (Legacy) | Legacy | 1M / 64K | Budget (`0`–`24,576`) | Image, PDF, **Google Search**, URL Context, YouTube |

### Active Specialized Audio & Speech Clients

| Feature | Active Model ID | Notes |
|---|---|---|
| Recorded Audio Transcription | `gemini-transcribe-1` | Files API upload, up to 2 GB |
| Recorded Audio Understanding | `gemini-3.5-flash-lite` | Custom instruction (≤ 2,000 chars), 8K max output |
| Live Microphone Transcription | `gemini-transcribe-live-1` | WebSocket, 16 kHz PCM, 10 min session cap |
| Full-Duplex Live Voice | `gemini-3.8-live` | WebSocket, 16 kHz in / 24 kHz out, 9.5 min cap |
| Text-to-Speech (Read Aloud) | `gemini-3.8-flash-lite-tts` | 8 voices (`Kore` default), ≤ 6,000 chars |

---

## Limits & Safeguards

| Subsystem | Enforced Limit |
|---|---|
| Chat Images (`JPEG`, `PNG`, `WebP`, `HEIC`, `HEIF`) | Up to **4** images · **8 MB**/image · **12 MB** combined |
| Chat Documents (Text/Code, PDF, Office/OpenDocument) | Up to **2** files · **512 KB** text · **15 MB**/binary · **20 MB** combined *(> 4 MB auto-uploads via Files API + remote cleanup)* |
| Chat YouTube URLs | Up to **2** URLs per request *(latest user turn only; included in `:countTokens`)* |
| Agent Swarm Offline Documents (`PDF`, `DOCX`, `PPTX`, `ODT`, `ZIP`, code/text) | Up to **6** files · **20 MB**/file · **35 MB** combined · `1.2M` chars/doc (`1.8M` total) · `120` ZIP entries (`8 MB` uncompressed) |
| Live Voice Chat Context Handoff | Up to **12** recent completed messages · **4,000** chars total (`800` chars/message) |
| Swarm Black Box Trace | `220,000` chars per trace in `filesDir/swarm-traces/` |
| Offline Backup Archive (`.myai-backup.zip`) | **64 MB** archive · **56 MB** combined attachments · `10,000` chats / `100,000` messages |

---

## What ZUNO Intentionally Does Not Do

- **No ZUNO cloud backend, accounts, or telemetry:** Everything stays on your device except direct requests you trigger to Google's Gemini APIs.
- **No web tools inside Agent Swarm:** All Swarm recipes run with `googleSearchEnabled = false` and `urlContextEnabled = false`.
- **No raw video file upload:** Video files are not uploaded; YouTube URL understanding is supported on capable Gemini models.
- **No quota bypassing:** `SmartApiPool` schedules requests across your configured accounts with cooldowns and Fair-Share leasing.
- **No automatic backup of secrets:** `android:allowBackup="false"`, and `.myai-backup.zip` exports exclude API accounts, keys, and per-model settings.

---

## Privacy & Security

- **Hardware-Backed Key Vault (`ApiKeyVault.kt`):** API keys are encrypted with **AES-256-GCM** using non-exportable keys stored in **Android Keystore**, persisted atomically via `AtomicFile` inside `noBackupFilesDir`, bound with AAD (`accountId`), and zeroed in memory (`fill(0)`) after every request. Keys are never stored in Room, logs, backups, or Swarm traces.
- **Safe URL & Export Boundaries:** Grounding and URL Context sources are restricted to `http`/`https`; Markdown share exports are confined to `cacheDir/exports/` via `FileProvider`.
- **Permissions (`AndroidManifest.xml`):** `INTERNET`, `RECORD_AUDIO`, `MODIFY_AUDIO_SETTINGS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, and `POST_NOTIFICATIONS`.
- **Explicit User Disclosures:** Displays privacy notices before image upload, audio upload, live sessions, or TTS playback (with an opt-out preference restorable in Settings).
- **Live Voice Auth Note:** Live Voice authenticates directly with your personal API key for single-user use; production multi-user apps should use Google's ephemeral-token architecture instead.

---

## Tech Stack

| Layer | Choice |
|---|---|
| Language & Runtime | Kotlin `2.2.21`, Java 17 target, Kotlin Coroutines & `StateFlow` |
| UI | Jetpack Compose (BOM `2026.04.01`), Material 3 (AMOLED Dark), `activity-compose 1.13.0` |
| Persistence | Room `2.8.5` (SQLite schema v3, KSP `2.3.15`) + atomic JSON / `SharedPreferences` sidecars |
| Networking | OkHttp `4.12.0` (WebSockets for Live API) & `HttpURLConnection` HTTPS REST/SSE |
| Offline Document Parsing | `pdfbox-android 2.0.27.0` + pure-Kotlin DOCX / PPTX / ODT / ZIP / text extractors |
| Security | Android Keystore, AES-256-GCM, `AtomicFile` |
| Build & Testing | Gradle `8.13`, AGP `8.13.2`, Kotlin DSL, JUnit 4 (`4.13.2`), AndroidX Test |

---

## Project Structure

~~~text
.
├── app/
│   ├── src/main/
│   │   ├── java/com/ahmedbadr/myai/
│   │   │   ├── data/         # Room v3 DB/migrations, DAOs, repositories, offline search, ZIP backup
│   │   │   ├── gemini/       # REST/SSE & Live WebSocket clients, Files API, grounding, pool, audio/TTS
│   │   │   ├── security/     # Android Keystore AES-256-GCM ApiKeyVault
│   │   │   ├── swarm/        # ZunoSwarmEngine, Map-Reduce, Custom Squads, offline doc extractor, FGS
│   │   │   ├── ui/           # AMOLED theme, shared Zuno components, MemoryManagerPanel
│   │   │   └── *.kt          # Dual-world Chat/Agent UI, Context Meter, Markdown/Code/Math, ViewModel
│   │   ├── res/              # AMOLED splash/window themes, zuno_robot & tile drawables, file_paths.xml
│   │   └── AndroidManifest.xml
│   ├── src/test/             # 67 JVM unit test files (~10.3K LOC)
│   ├── src/androidTest/      # 4 Room migration, pool recovery & Keystore instrumentation test files
│   └── schemas/              # Exported Room database schema (v3)
├── docs/
│   └── BACKLOG.md            # Active, concise backlog items
├── scripts/
│   └── run-room-tests.sh     # Bounded ADB boot & instrumentation test runner
├── .github/workflows/
│   ├── android-build.yml     # PR-triggered JVM tests, APK build & opt-in manual instrumentation
│   └── zuno-source-export.yml # Manual source bundle export with secret scanning
└── AGENTS.md                 # Repository architecture invariants & AI coding agent rules
~~~

---

## Requirements & Local Build

### Prerequisites
- **JDK 17**
- **Android SDK** Platform `36` & Build Tools `36.0.0`
- **Gradle `8.13`** *(no Gradle wrapper is committed; invoke `gradle` directly)*
- **Git with SHA-256 object format support** (`GIT_DEFAULT_HASH=sha256`)
- Android device or emulator running **API 23+** and at least one **Google Gemini API key**

### Build & Test Commands

~~~bash
# Run all 67 JVM unit test suites
gradle --no-daemon :app:testDebugUnitTest

# Compile Android instrumentation tests without launching an emulator
gradle --no-daemon :app:compileDebugAndroidTestKotlin

# Build a debug APK (applicationId: com.ahmedbadr.myai.debug)
gradle --no-daemon :app:assembleDebug

# Build a signed release APK (applicationId: com.ahmedbadr.myai)
gradle --no-daemon :app:assembleRelease
~~~

### Release Signing
Release builds use a PKCS12 keystore (same password for store and key) configured via environment variables:
- `ANDROID_KEYSTORE_PATH` — path to your `.p12` keystore
- `ANDROID_KEYSTORE_PASSWORD` — keystore password
- `ANDROID_KEY_ALIAS` — release key alias

For GitHub Actions CI, provide `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, and `ANDROID_KEY_ALIAS` as repository secrets. Never commit keystores, passwords, or API keys. Output path:

~~~text
app/build/outputs/apk/release/app-release.apk
~~~

---

## Continuous Integration

- **Android APK (`.github/workflows/android-build.yml`):**
  - Triggers automatically on **pull requests targeting `main`** (code/build paths only; docs excluded, `cancel-in-progress: true`, no automatic `push` trigger) and via opt-in **`workflow_dispatch`**.
  - Runs `:app:testDebugUnitTest`, `:app:compileDebugAndroidTestKotlin`, uploads Room schemas, and builds a **signed Release APK** for same-repo PRs/manual runs (or an **unsigned Debug APK** without signing secrets for fork PRs).
  - **Emulator instrumentation tests are OFF by default.** Run them explicitly via **Actions → Android APK → Run workflow** with `run_instrumentation = true` (provisions KVM and executes `bash scripts/run-room-tests.sh` on API 35).
- **ZUNO Source Export (`.github/workflows/zuno-source-export.yml`):** Manual `workflow_dispatch` workflow exporting repository source files into text bundles after secret scanning.

---

## Compatibility & License

- **Application ID:** `com.ahmedbadr.myai` *(must remain unchanged to preserve install/update continuity)*
- **Room Database:** `my_ai_local.db`, schema **v3** (`MIGRATION_1_2`, `MIGRATION_2_3`)
- **Minification:** `isMinifyEnabled = false`
- **License:** No license file is currently present in this repository. Unless a license is added, do not assume permission for unrestricted reuse or redistribution.
