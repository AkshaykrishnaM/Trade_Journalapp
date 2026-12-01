# EdgePrinter — Native Android Trading Workspace

**EdgePrinter** (*Discipline • Precision • Execution*) is a private, offline-first native Android trading journal, backtest training terminal, playbook workspace, and quantitative risk-planning suite built with Kotlin, Jetpack Compose, Material Design 3, Room, Hilt, and Media3.

All trading records, chart annotations, playbook definitions, research experiments, voice notes, backups, and analytics remain strictly on-device with zero login, zero external servers, zero telemetry SDKs, and zero seeded sample data.

---

## Core Modules & Capabilities

- **Customizable Home Command Center**: Unified workspace overview with `ALL` / `LIVE` / `PAPER` / `BACKTEST` isolation, today/7D/30D/cycle date presets, R-first performance & expectancy snapshot, daily plan checklist, pending trade review queue, risk calculator shortcuts, pinned setups, recent journal reflections, and goal milestone countdowns.
- **Trades Log, R-First Capture & Studies**: Supports rapid **R-Only**, **Points**, and **Detailed** entry modes alongside partial fills, MAE/MFE, execution quality grades (`A+`–`C`), weighted rulebook compliance scoring, chart photo attachments with vector annotations, saved filter presets, bulk actions, List/Gallery/Calendar/Review-Board views, and non-executed Market Studies / Missed Opportunities.
- **Playbook & Versioned Setups**: Version-tracked setup models with entry/exit rules, invalidations, preconditions, time/price targets, setup-linked statistics (`<10` low-sample warnings), and interactive pre-trade checklists that pre-fill new trades.
- **Training Cycles & Session Timer**: Configurable historical replay cycles (`May`–`Nov` or custom datasets) tracked by persistent epoch timestamps (`ACTIVE`, `PAUSED`, `COMPLETED`) with a foreground timer service, manual summary fallback strictly when 0 trades are linked, and post-cycle behavioral reviews.
- **Quantitative Tools Suite (`BigDecimal`)**: Precision Position Size & Risk Calculator (fixed amount or % risk, equity/options/futures margin caps, reverse stop-points mode), Points & Pre-Trade Tick-Rounded Target Planner, Breakeven/Partial-Exit/Expectancy/Drawdown-Recovery/Compounding Calculators, and Custom Safe-Formula Presets.
- **References, Research Lab & Chart Annotator**: Organize reference chart screenshots and local PDF/Markdown/text files into folders, run structured research hypotheses, compare charts side-by-side, and draw persistent Arrow/Line/Box/Freehand/Text vector layers with PNG export.
- **Trading Journal, Voice Notes & Rulebook**: Categorized Markdown journal entries, autosaved drafts, daily pre/post-session plans, weighted Rulebook guardrails, AAC/M4A voice recording (`MediaRecorder`), and seek/speed playback (`0.75x`–`2.0x`) via Media3 `ExoPlayer`.
- **Analytics & Offline Simulation**: Equity & R-multiple curves, R distribution histogram, seeded Monte Carlo bootstrap (strictly gated at >= 15 closed R observations), cross-cycle comparisons, repeated market replay comparison, mistake trends, and rule-based Weekly Reviews.
- **Opening Execution Check, Biometrics & ZIP v3 Backups**: Once-per-foreground-session discipline modal (after biometric unlock when enabled), optional `BiometricPrompt` lock & `FLAG_SECURE`, ZIP v3 full backup/restore with SHA-256 verification and automatic pre-restore snapshot, and 5 formula-injection-safe CSV exports.

> **Security Clarification**: Biometric App Lock gates UI access via AndroidX `BiometricPrompt`, and Screenshot Protection sets `WindowManager.LayoutParams.FLAG_SECURE`. Room SQLite tables and app-private media rely on Android OS app-sandbox file isolation and are not additionally encrypted by SQLCipher.

---

## Environment & Build

- **Kotlin Namespace / Source Package**: `com.example` (`app/src/main/java/com/example/...`)
- **Application ID**: `com.aistudio.backtestjournal.qrvkxm`
- **Gradle Project Name**: `EdgePrinter`
- **SDK**: `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`, Java 11 bytecode target

```bash
# Build Debug APK
gradle assembleDebug --no-configuration-cache --max-workers=2

# Run Local JVM + Robolectric Unit Tests
gradle :app:testDebugUnitTest --no-configuration-cache --max-workers=2
```

---

## Database & Migration Architecture (`BacktestDatabase`, Room v3)

SQLite database `backtest_journal.db` with non-destructive `MIGRATION_1_2` and `MIGRATION_2_3`.

Tables include:
- Core: `settings`, `cycles`, `backtest_sessions`, `trades`, `journal_entries`, `voice_notes`, `drafts`, `milestones`, `datasets`, `strategies`, `mistake_tags`, `weekly_reviews`
- v3 Workspace: `setup_models`, `setup_versions`, `reference_items`, `research_experiments`, `opportunities`, `media_annotations`, `instrument_presets`, `calculator_presets`, `trading_rules`, `daily_plans`, `saved_filters`

Backup ZIP v3 archives contain `manifest.json` (`schemaVersion = 3`, SHA-256 payload digest + per-media digests), `backup.json`, and `media/{images,audio,docs}/*`, restoring safely with path-traversal rejection, size bounds, and Merge/Replace transaction atomicity.
