# Backtest Journal — Native Android

**Backtest Journal** is an offline-first native Android trading performance, historical replay training, journaling, and execution-discipline terminal built with Kotlin, Jetpack Compose, Material Design 3, Room, Hilt, and Media3.

All trading records, screenshots, voice notes, drafts, analytics, and backups are stored strictly on-device with zero login, zero remote servers, zero analytics/telemetry SDKs, and zero ads.

---

## Core Architecture & Features

- **Historical Replay Training Model**: Track repeated replays of configurable historical market datasets (default `May`–`Nov`, editable months/datasets) toward configurable cycle targets (default 20 cycles by `2026-12-15`, Cycle 1 milestone by `2026-12-01`). Historical market dates remain strictly separate from actual `Asia/Kolkata` training dates.
- **Persistent Session Timer & Foreground Service**: Cycle timers store epoch timestamps (`startedAtMs`, `activeSegmentStartMs`, `accumulatedActiveMs`, `pausedTotalMs`, `lastPausedAtMs`) in Room & DataStore so paused intervals are excluded and elapsed time survives screen lock, rotation, and process death. Includes a `FOREGROUND_SERVICE_SPECIAL_USE` notification with Pause/Resume/Stop actions.
- **Fast 7-Field + Institutional Trade Logger**: Quick entry with pre-filled defaults and saved templates, plus collapsible Segment (`FUTURES`, `EQUITY`, `CALL_OPTION`, `PUT_OPTION`, `OTHER`), underlying bias vs traded direction, option strike/expiry, lot multipliers, 25+ order-flow/price-action confluences (`PRESENT`/`ABSENT`/`NA`), 11-item rule execution checklist, live non-blocking rule-violation warnings, and multi-stage chart screenshots stored privately in app storage with pinch-to-zoom preview.
- **Trading Journal & Native Voice Recorder**: 9 journal categories, 1–5 Mood/Confidence/Energy/Focus ratings, editable Daily Review prompts, autosaved drafts, full offline search, AAC/M4A recording via `MediaRecorder` (with runtime `RECORD_AUDIO` permission only when starting), and seek/speed playback (`0.75x`–`2.0x`) via Media3 `ExoPlayer`.
- **Offline Quantitative Analytics Engine**: Exact integer minor-unit (`paise`/`cents`) P&L math, Indian digit grouping (`₹12,34,567.89`) and configurable currencies (`INR`/`USD`/`EUR`/`GBP`), R-multiples, drawdown & equity curves, 2+ cycle comparison tables, baseline progression checks, repeated market replay comparison (with explicit familiarity caveat), mistake frequency/trend analysis with corrective action plans, setup ranking with `<10` sample-size warnings, and transparent rule-based Weekly Reviews.
- **Privacy, Biometrics & Backups**: Optional Biometric / Device Credential lock (`BiometricPrompt`) with configurable timeout, optional `FLAG_SECURE` screenshot protection, ZIP v2 backup/restore via Storage Access Framework with `manifest.json` + SHA-256 checksum verification, Merge/Replace duplicate detection, automatic pre-restore safety snapshot, path-traversal/size validation, and 5 formula-injection-safe CSV exports.

> **Important Security Clarification**: Enabling biometric app lock gates UI access via AndroidX `BiometricPrompt`, and enabling screenshot protection sets `WindowManager.LayoutParams.FLAG_SECURE`. Standard Room SQLite tables and app-private media files (`filesDir/media/`) rely on Android OS app-sandbox file isolation and are **not** additionally encrypted by SQLCipher. Exported ZIP/CSV files saved via Storage Access Framework are readable by any app/user granted access to the chosen folder.

---

## Development Environment Requirements

- **Android Studio**: Ladybug Feature Drop / Meerkat (`2024.2.2+`) or newer with AGP 9.x support
- **JDK**: Java 17 (or Java 21) configured for Gradle (`compileOptions` targets Java 11 bytecode)
- **Android SDK**:
  - `compileSdk`: 36 (`minorApiLevel = 1`)
  - `targetSdk`: 36
  - `minSdk`: 26 (Android 8.0 Oreo+)

### Package & Identifiers

- **Kotlin Namespace / Source Package**: `com.example` (`app/src/main/java/com/example/...`)
- **Application ID**: `com.aistudio.backtestjournal.qrvkxm`
- **Gradle Project Name**: `Backtest Journal`

---

## Opening, Building & Installing

1. **Open & Sync**: Launch Android Studio -> **Open** -> select the project root directory -> let Gradle sync resolve dependencies from Google/Maven Central.
2. **Build Debug APK**:
   ```bash
   ./gradlew assembleDebug
   ```
   Output APK location:
   `app/build/outputs/apk/debug/app-debug.apk`
3. **Run on Emulator or Physical Device**:
   - Connect a device via USB/Wireless ADB (API 26+) or start an Android Studio AVD (API 26–36).
   - Run directly from Android Studio (`Run 'app'`) or install via ADB:
     ```bash
     adb install -r app/build/outputs/apk/debug/app-debug.apk
     ```
4. **Build Signed Release APK / AAB**:
   Provide your keystore environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` for alias `upload`) and run:
   ```bash
   ./gradlew assembleRelease
   ```
   Release APK output: `app/build/outputs/apk/release/app-release.apk`

---

## Running Automated Tests & Lint

```bash
# Local JVM Unit Tests + Robolectric tests (requires cached Robolectric android-all JAR for API 36)
./gradlew :app:testDebugUnitTest

# Android Lint checks
./gradlew :app:lintDebug
```

---

## Database Architecture (`BacktestDatabase`, Room v2)

Room SQLite file: `backtest_journal.db` with non-destructive `MIGRATION_1_2`.

Core normalized tables:
- `settings`: Goal, milestone, theme (`DARK`/`LIGHT`), currency, timezone, default rules, checklist definitions, security & reminder preferences.
- `cycles`: Cycle lifecycle (`ACTIVE`, `PAUSED`, `COMPLETED`), timestamped active/paused accumulators, per-month progress JSON (`NOT_STARTED`/`IN_PROGRESS`/`COMPLETED`/`SKIPPED`), manual summary fallback (used strictly when 0 linked trades exist), review scores, archive flag.
- `backtest_sessions`: Individual training sessions linked to `cycles(id)` via `ForeignKey.CASCADE`.
- `trades`: Historical date/month separate from `loggedDateIst`, segment/options metadata, minor-unit prices/P&L/fees, 11 execution rule booleans, confluence records JSON, template flag, indexed by `cycleId`, `historicalDateIso`, `historicalMonth`, `setupName`, `instrument`, `outcome`.
- `journal_entries`, `voice_notes`, `drafts`: Categorized psychological & post-trade journal entries, AAC M4A recordings, autosaved JSON drafts.
- `milestones`, `datasets`, `strategies`, `mistake_tags`, `weekly_reviews`: Custom milestones, datasets, strategy versions, mistake severity/action plans, and weekly statistical reports.

---

## Backup & Restore Format (ZIP v2)

1. `manifest.json`: App name, `schemaVersion = 2`, IST timestamp, `payloadChecksumSha256`, per-media SHA-256 checksum map, and entity counts.
2. `backup.json`: Complete serialized JSON payload of settings, cycles, sessions, trades/templates, journal entries, voice notes, milestones, datasets, strategies, mistake tags, and weekly reviews.
3. `media/images/*` & `media/audio/*`: All referenced screenshots, photos, and M4A recordings.

**Restore Safeguards**:
- Rejects `..`, leading `/`, backslashes, and paths escaping the staging directory (ZIP path-traversal protection).
- Enforces 50 MB per-entry and 250 MB total uncompressed size limits.
- Verifies SHA-256 payload checksum before touching live data.
- Creates an automatic pre-restore safety ZIP snapshot in `filesDir/safety_backups/`.
- Executes Merge (UUID duplicate detection + cycle-ID remapping) or Replace inside a Room `withTransaction`.

---

## Permissions & Notifications

- `RECORD_AUDIO`: Requested only at runtime when the user initiates voice recording.
- `POST_NOTIFICATIONS` (Android 13+): Requested only when notifications or active session controls are enabled.
- `FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_SPECIAL_USE`: Used solely for user-started active backtest timer sessions with persistent notification controls.
- `USE_BIOMETRIC`: Optional app lock authentication.
- `RECEIVE_BOOT_COMPLETED`: Reschedules WorkManager reminders and restores paused/interrupted session state notice after device reboot (does not silently fabricate background active time across reboots).
- Photo selection uses the zero-permission Android Photo Picker (`PickVisualMedia`); camera capture uses `TakePicture` with `FileProvider`.
- **Notifications Note**: Daily, pending-review, milestone, and pace reminders use `WorkManager` periodic/inexact scheduling (without requiring `SCHEDULE_EXACT_ALARM`) and respect Android Doze/battery optimization.

---

## Known Limitations & Troubleshooting

- **Timer Across Forced Kill / Reboot**: Active session timestamps are saved immediately on Start/Pause/Resume; if Android force-stops the process or the device reboots while running, `BootCompletedReceiver` pauses the session cleanly at recovery rather than claiming uninterrupted foreground execution while powered off.
- **Cloud / Emulator Builds**: In offline CI environments lacking internet access, Robolectric tests targeting API 36 require `org.robolectric:android-all-instrumented:16-...` to be pre-cached in `~/.m2` or Gradle cache.
- **Build Heap Issues**: `app/build.gradle.kts` compiles Kotlin + KSP (Room & Hilt) + Compose; ensure Gradle daemon has sufficient heap (`-Xmx2g` to `-Xmx4g` in `gradle.properties`). If `compile` hits daemon heap limits on constrained machines, run with `--no-configuration-cache --max-workers=2`.
