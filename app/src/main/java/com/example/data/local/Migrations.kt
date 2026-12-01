package com.example.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object DatabaseMigrations {
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE settings ADD COLUMN themeMode TEXT NOT NULL DEFAULT 'DARK'")
            db.execSQL("ALTER TABLE settings ADD COLUMN currencyCode TEXT NOT NULL DEFAULT 'INR'")
            db.execSQL("ALTER TABLE settings ADD COLUMN timezoneId TEXT NOT NULL DEFAULT 'Asia/Kolkata'")
            db.execSQL("ALTER TABLE settings ADD COLUMN defaultTimeframe TEXT NOT NULL DEFAULT '1m'")
            db.execSQL("ALTER TABLE settings ADD COLUMN defaultLotSize INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE settings ADD COLUMN killSwitchMaxLosses INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE settings ADD COLUMN confluenceFieldsJson TEXT NOT NULL DEFAULT '[]'")
            db.execSQL("ALTER TABLE settings ADD COLUMN biometricLockEnabled INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE settings ADD COLUMN appLockTimeoutMinutes INTEGER NOT NULL DEFAULT 5")
            db.execSQL("ALTER TABLE settings ADD COLUMN screenshotProtectionEnabled INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE settings ADD COLUMN celebrationAnimationsEnabled INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE settings ADD COLUMN pendingDailyReviewReminderEnabled INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE settings ADD COLUMN weeklyReviewReminderEnabled INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE settings ADD COLUMN milestoneReminderEnabled INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE settings ADD COLUMN paceWarningEnabled INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE settings ADD COLUMN todayTargetCycles INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE settings ADD COLUMN todayTargetMinutes INTEGER NOT NULL DEFAULT 60")
            db.execSQL("ALTER TABLE settings ADD COLUMN currentObjectiveText TEXT NOT NULL DEFAULT 'Wait for confirmation & respect stop-loss'")
            db.execSQL("ALTER TABLE settings ADD COLUMN motivationalNote TEXT NOT NULL DEFAULT ''")

            db.execSQL("ALTER TABLE cycles ADD COLUMN uuid TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE cycles ADD COLUMN datasetName TEXT NOT NULL DEFAULT 'May–Nov Replay Dataset'")
            db.execSQL("ALTER TABLE cycles ADD COLUMN strategyName TEXT NOT NULL DEFAULT 'Order Flow & Price Action'")
            db.execSQL("ALTER TABLE cycles ADD COLUMN strategyVersion TEXT NOT NULL DEFAULT 'v1.0'")
            db.execSQL("ALTER TABLE cycles ADD COLUMN startingCapitalPaise INTEGER NOT NULL DEFAULT 10000000")
            db.execSQL("ALTER TABLE cycles ADD COLUMN trainingObjective TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE cycles ADD COLUMN behaviorToImprove TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE cycles ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE cycles ADD COLUMN pausedTotalMs INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE cycles ADD COLUMN lastPausedAtMs INTEGER")
            db.execSQL("ALTER TABLE cycles ADD COLUMN currentReplayMonth TEXT NOT NULL DEFAULT 'May'")
            db.execSQL("ALTER TABLE cycles ADD COLUMN currentReplayDateIso TEXT NOT NULL DEFAULT '2026-05-01'")
            db.execSQL("ALTER TABLE cycles ADD COLUMN monthProgressJson TEXT NOT NULL DEFAULT '[]'")
            db.execSQL("ALTER TABLE cycles ADD COLUMN confidenceScore INTEGER")
            db.execSQL("ALTER TABLE cycles ADD COLUMN focusScore INTEGER")
            db.execSQL("ALTER TABLE cycles ADD COLUMN emotionalScore INTEGER")
            db.execSQL("ALTER TABLE cycles ADD COLUMN manualBreakevens INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE cycles ADD COLUMN manualGrossProfitPaise INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE cycles ADD COLUMN manualGrossLossPaise INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE cycles ADD COLUMN manualFeesPaise INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE cycles ADD COLUMN manualAvgR REAL")
            db.execSQL("ALTER TABLE cycles ADD COLUMN bestSetup TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE cycles ADD COLUMN worstSetup TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE cycles ADD COLUMN biggestImprovement TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE cycles ADD COLUMN incompleteConfirmReason TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE cycles ADD COLUMN screenshotPathsJson TEXT NOT NULL DEFAULT '[]'")
            db.execSQL("ALTER TABLE cycles ADD COLUMN archived INTEGER NOT NULL DEFAULT 0")

            db.execSQL("ALTER TABLE trades ADD COLUMN uuid TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE trades ADD COLUMN marketSegment TEXT NOT NULL DEFAULT 'FUTURES'")
            db.execSQL("ALTER TABLE trades ADD COLUMN underlyingBias TEXT NOT NULL DEFAULT 'BULLISH'")
            db.execSQL("ALTER TABLE trades ADD COLUMN optionStrike TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE trades ADD COLUMN expiryDateIso TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE trades ADD COLUMN entryTimeText TEXT NOT NULL DEFAULT '09:30'")
            db.execSQL("ALTER TABLE trades ADD COLUMN exitTimeText TEXT NOT NULL DEFAULT '09:45'")
            db.execSQL("ALTER TABLE trades ADD COLUMN lotSize INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE trades ADD COLUMN initialRiskPaise INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE trades ADD COLUMN plannedRr REAL")
            db.execSQL("ALTER TABLE trades ADD COLUMN strategyName TEXT NOT NULL DEFAULT 'Order Flow & Price Action'")
            db.execSQL("ALTER TABLE trades ADD COLUMN strategyVersion TEXT NOT NULL DEFAULT 'v1.0'")
            db.execSQL("ALTER TABLE trades ADD COLUMN entryModel TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE trades ADD COLUMN marketCondition TEXT NOT NULL DEFAULT 'TRENDING'")
            db.execSQL("ALTER TABLE trades ADD COLUMN entryConfirmation TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE trades ADD COLUMN exitReason TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE trades ADD COLUMN confluenceJson TEXT NOT NULL DEFAULT '[]'")
            db.execSQL("ALTER TABLE trades ADD COLUMN ruleCorrectLevel INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE trades ADD COLUMN ruleCorrectSize INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE trades ADD COLUMN ruleMinRr INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE trades ADD COLUMN ruleAvoidedChasing INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE trades ADD COLUMN ruleAvoidedRevenge INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE trades ADD COLUMN ruleRespectedKillSwitch INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE trades ADD COLUMN ruleExitedOnPlan INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE trades ADD COLUMN secondTradeJustification TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE trades ADD COLUMN screenshotAnnotationsJson TEXT NOT NULL DEFAULT '[]'")
            db.execSQL("ALTER TABLE trades ADD COLUMN isTemplate INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE trades ADD COLUMN templateName TEXT NOT NULL DEFAULT ''")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trades_cycleId ON trades(cycleId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trades_historicalDateIso ON trades(historicalDateIso)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trades_historicalMonth ON trades(historicalMonth)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trades_setupName ON trades(setupName)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trades_instrument ON trades(instrument)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trades_outcome ON trades(outcome)")

            db.execSQL("ALTER TABLE journal_entries ADD COLUMN uuid TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE journal_entries ADD COLUMN category TEXT NOT NULL DEFAULT 'General Notes'")
            db.execSQL("ALTER TABLE journal_entries ADD COLUMN confidence INTEGER NOT NULL DEFAULT 3")
            db.execSQL("ALTER TABLE journal_entries ADD COLUMN energy INTEGER NOT NULL DEFAULT 3")
            db.execSQL("ALTER TABLE journal_entries ADD COLUMN focus INTEGER NOT NULL DEFAULT 3")
            db.execSQL("ALTER TABLE journal_entries ADD COLUMN emotionalState TEXT NOT NULL DEFAULT 'Calm'")
            db.execSQL("ALTER TABLE journal_entries ADD COLUMN linkedStrategy TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE journal_entries ADD COLUMN voiceNoteIdsJson TEXT NOT NULL DEFAULT '[]'")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_journal_entries_dateIso ON journal_entries(dateIso)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_journal_entries_category ON journal_entries(category)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_journal_entries_linkedCycleId ON journal_entries(linkedCycleId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_journal_entries_linkedTradeId ON journal_entries(linkedTradeId)")

            db.execSQL("ALTER TABLE voice_notes ADD COLUMN uuid TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE voice_notes ADD COLUMN linkedJournalId INTEGER")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_voice_notes_createdAtMs ON voice_notes(createdAtMs)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_voice_notes_linkedCycleId ON voice_notes(linkedCycleId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_voice_notes_linkedTradeId ON voice_notes(linkedTradeId)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS backtest_sessions (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    uuid TEXT NOT NULL,
                    cycleId INTEGER NOT NULL,
                    startedAtMs INTEGER NOT NULL,
                    endedAtMs INTEGER,
                    activeDurationMs INTEGER NOT NULL,
                    pausedDurationMs INTEGER NOT NULL,
                    historicalMonth TEXT NOT NULL,
                    historicalDateIso TEXT NOT NULL,
                    dateLoggedIst TEXT NOT NULL,
                    notes TEXT NOT NULL,
                    FOREIGN KEY(cycleId) REFERENCES cycles(id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_backtest_sessions_cycleId ON backtest_sessions(cycleId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_backtest_sessions_startedAtMs ON backtest_sessions(startedAtMs)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS milestones (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    uuid TEXT NOT NULL,
                    title TEXT NOT NULL,
                    targetCycleNumber INTEGER NOT NULL,
                    targetDateIso TEXT NOT NULL,
                    completedAtMs INTEGER,
                    notes TEXT NOT NULL,
                    isDefault INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_milestones_targetDateIso ON milestones(targetDateIso)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS datasets (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    uuid TEXT NOT NULL,
                    name TEXT NOT NULL,
                    startDateIso TEXT NOT NULL,
                    endDateIso TEXT NOT NULL,
                    monthsJson TEXT NOT NULL,
                    defaultInstrument TEXT NOT NULL
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS strategies (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    uuid TEXT NOT NULL,
                    name TEXT NOT NULL,
                    version TEXT NOT NULL,
                    description TEXT NOT NULL
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS mistake_tags (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    category TEXT NOT NULL,
                    severity TEXT NOT NULL,
                    colorHex TEXT NOT NULL,
                    actionPlan TEXT NOT NULL,
                    isDefault INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_mistake_tags_name ON mistake_tags(name)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS weekly_reviews (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    weekStartIso TEXT NOT NULL,
                    weekEndIso TEXT NOT NULL,
                    generatedAtMs INTEGER NOT NULL,
                    cyclesCompleted INTEGER NOT NULL,
                    trainingMs INTEGER NOT NULL,
                    tradesCount INTEGER NOT NULL,
                    avgRuleScore REAL,
                    topMistake TEXT NOT NULL,
                    bestSetup TEXT NOT NULL,
                    summaryText TEXT NOT NULL,
                    nextWeekFocus TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_weekly_reviews_weekStartIso ON weekly_reviews(weekStartIso)")
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // 1. Expand settings for EdgePrinter workspace
            db.execSQL("ALTER TABLE settings ADD COLUMN defaultLandingTab TEXT NOT NULL DEFAULT 'HOME'")
            db.execSQL("ALTER TABLE settings ADD COLUMN dashboardScope TEXT NOT NULL DEFAULT 'LIVE'")
            db.execSQL("ALTER TABLE settings ADD COLUMN dashboardWidgetsJson TEXT NOT NULL DEFAULT '[]'")
            db.execSQL("ALTER TABLE settings ADD COLUMN openingDisciplineMode TEXT NOT NULL DEFAULT 'EVERY_SESSION'")
            db.execSQL("ALTER TABLE settings ADD COLUMN practicalReminderText TEXT NOT NULL DEFAULT 'Trade the setup, not the emotion. Wait for valid context and confirmation. Define invalidation and risk before entry. Respect your trade limit, minimum planned reward-to-risk and kill switch. If the setup is absent, no trade is a valid decision. Judge execution by adherence to your process, not by the outcome of one trade.'")
            db.execSQL("ALTER TABLE settings ADD COLUMN personalPrinciplesJson TEXT NOT NULL DEFAULT '[]'")
            db.execSQL("ALTER TABLE settings ADD COLUMN lastCaptureMode TEXT NOT NULL DEFAULT 'R_ONLY'")
            db.execSQL("ALTER TABLE settings ADD COLUMN defaultTradeMode TEXT NOT NULL DEFAULT 'BACKTEST'")
            db.execSQL("ALTER TABLE settings ADD COLUMN preferredTradeView TEXT NOT NULL DEFAULT 'LIST'")
            db.execSQL("ALTER TABLE settings ADD COLUMN useCompactDensity INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE settings ADD COLUMN hapticsEnabled INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE settings ADD COLUMN reducedMotion INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE settings ADD COLUMN defaultRiskBudgetPaise INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE settings ADD COLUMN defaultRiskPct REAL NOT NULL DEFAULT 1.0")
            // Keep existing backtest users scoped to BACKTEST initially so their existing records appear on Home immediately
            db.execSQL("UPDATE settings SET dashboardScope = 'BACKTEST' WHERE EXISTS (SELECT 1 FROM trades) OR EXISTS (SELECT 1 FROM cycles)")

            // 2. Rebuild trades table with nullable cycleId & numeric columns, R-first mode & provenance, and SET NULL FK
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS trades_new (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    uuid TEXT NOT NULL,
                    tradeMode TEXT NOT NULL,
                    entryMode TEXT NOT NULL,
                    cycleId INTEGER,
                    historicalDateIso TEXT NOT NULL,
                    historicalMonth TEXT NOT NULL,
                    loggedDateIst TEXT NOT NULL,
                    createdAtMs INTEGER NOT NULL,
                    actualCaptureTimestampMs INTEGER NOT NULL,
                    instrument TEXT NOT NULL,
                    direction TEXT NOT NULL,
                    entryPaise INTEGER,
                    stopPaise INTEGER,
                    exitPaise INTEGER,
                    quantity INTEGER,
                    targetPaise INTEGER,
                    feesPaise INTEGER,
                    grossProfitPaise INTEGER,
                    grossLossPaise INTEGER,
                    netPnlPaise INTEGER,
                    initialRiskPaise INTEGER,
                    isManualPnlOverride INTEGER NOT NULL,
                    rMultiple REAL,
                    isManualROverride INTEGER NOT NULL,
                    plannedRr REAL,
                    outcome TEXT NOT NULL,
                    outcomeProvenance TEXT NOT NULL,
                    isManualOutcomeOverride INTEGER NOT NULL,
                    pointsNet REAL,
                    stopPoints REAL,
                    pointValueMultiplier REAL,
                    partialFillsJson TEXT NOT NULL,
                    maeR REAL,
                    mfeR REAL,
                    setupId INTEGER,
                    setupVersion INTEGER,
                    setupName TEXT NOT NULL,
                    setupGrade TEXT NOT NULL,
                    datasetName TEXT NOT NULL,
                    timeframe TEXT NOT NULL,
                    executionType TEXT NOT NULL,
                    reviewStatus TEXT NOT NULL,
                    ruleFollowedPlan INTEGER NOT NULL,
                    ruleWaitedConfirmation INTEGER NOT NULL,
                    ruleRespectedStop INTEGER NOT NULL,
                    ruleWithinDailyLimit INTEGER NOT NULL,
                    ruleCorrectLevel INTEGER NOT NULL,
                    ruleCorrectSize INTEGER NOT NULL,
                    ruleMinRr INTEGER NOT NULL,
                    ruleAvoidedChasing INTEGER NOT NULL,
                    ruleAvoidedRevenge INTEGER NOT NULL,
                    ruleRespectedKillSwitch INTEGER NOT NULL,
                    ruleExitedOnPlan INTEGER NOT NULL,
                    ruleEvaluationsJson TEXT NOT NULL,
                    mistakeTagsJson TEXT NOT NULL,
                    screenshotPathsJson TEXT NOT NULL,
                    screenshotAnnotationsJson TEXT NOT NULL,
                    linkedReferenceIdsJson TEXT NOT NULL,
                    notes TEXT NOT NULL,
                    lesson TEXT NOT NULL,
                    ruleViolationsJson TEXT NOT NULL,
                    marketSegment TEXT NOT NULL,
                    underlyingBias TEXT NOT NULL,
                    optionStrike TEXT NOT NULL,
                    expiryDateIso TEXT NOT NULL,
                    entryTimeText TEXT NOT NULL,
                    exitTimeText TEXT NOT NULL,
                    lotSize INTEGER NOT NULL,
                    strategyName TEXT NOT NULL,
                    strategyVersion TEXT NOT NULL,
                    entryModel TEXT NOT NULL,
                    marketCondition TEXT NOT NULL,
                    entryConfirmation TEXT NOT NULL,
                    exitReason TEXT NOT NULL,
                    confluenceJson TEXT NOT NULL,
                    secondTradeJustification TEXT NOT NULL,
                    isTemplate INTEGER NOT NULL,
                    templateName TEXT NOT NULL,
                    FOREIGN KEY(cycleId) REFERENCES cycles(id) ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO trades_new (
                    id, uuid, tradeMode, entryMode, cycleId, historicalDateIso, historicalMonth, loggedDateIst,
                    createdAtMs, actualCaptureTimestampMs, instrument, direction, entryPaise, stopPaise, exitPaise,
                    quantity, targetPaise, feesPaise, grossProfitPaise, grossLossPaise, netPnlPaise, initialRiskPaise,
                    isManualPnlOverride, rMultiple, isManualROverride, plannedRr, outcome, outcomeProvenance,
                    isManualOutcomeOverride, pointsNet, stopPoints, pointValueMultiplier, partialFillsJson,
                    maeR, mfeR, setupId, setupVersion, setupName, setupGrade, datasetName, timeframe, executionType,
                    reviewStatus, ruleFollowedPlan, ruleWaitedConfirmation, ruleRespectedStop, ruleWithinDailyLimit,
                    ruleCorrectLevel, ruleCorrectSize, ruleMinRr, ruleAvoidedChasing, ruleAvoidedRevenge,
                    ruleRespectedKillSwitch, ruleExitedOnPlan, ruleEvaluationsJson, mistakeTagsJson, screenshotPathsJson,
                    screenshotAnnotationsJson, linkedReferenceIdsJson, notes, lesson, ruleViolationsJson, marketSegment,
                    underlyingBias, optionStrike, expiryDateIso, entryTimeText, exitTimeText, lotSize, strategyName,
                    strategyVersion, entryModel, marketCondition, entryConfirmation, exitReason, confluenceJson,
                    secondTradeJustification, isTemplate, templateName
                )
                SELECT
                    id,
                    uuid,
                    'BACKTEST',
                    'DETAILED',
                    CASE WHEN cycleId IN (SELECT id FROM cycles) THEN cycleId ELSE NULL END,
                    historicalDateIso,
                    historicalMonth,
                    loggedDateIst,
                    createdAtMs,
                    createdAtMs,
                    instrument,
                    direction,
                    entryPaise,
                    stopPaise,
                    exitPaise,
                    quantity,
                    targetPaise,
                    feesPaise,
                    grossProfitPaise,
                    grossLossPaise,
                    netPnlPaise,
                    initialRiskPaise,
                    isManualPnlOverride,
                    rMultiple,
                    isManualROverride,
                    plannedRr,
                    outcome,
                    CASE WHEN isManualOutcomeOverride = 1 OR isManualPnlOverride = 1 THEN 'MANUAL_OVERRIDE' ELSE 'COMPUTED_FROM_PRICES' END,
                    isManualOutcomeOverride,
                    NULL,
                    NULL,
                    NULL,
                    '[]',
                    NULL,
                    NULL,
                    NULL,
                    NULL,
                    setupName,
                    setupGrade,
                    '',
                    timeframe,
                    executionType,
                    'READY',
                    ruleFollowedPlan,
                    ruleWaitedConfirmation,
                    ruleRespectedStop,
                    ruleWithinDailyLimit,
                    ruleCorrectLevel,
                    ruleCorrectSize,
                    ruleMinRr,
                    ruleAvoidedChasing,
                    ruleAvoidedRevenge,
                    ruleRespectedKillSwitch,
                    ruleExitedOnPlan,
                    '[]',
                    mistakeTagsJson,
                    screenshotPathsJson,
                    screenshotAnnotationsJson,
                    '[]',
                    notes,
                    '',
                    ruleViolationsJson,
                    marketSegment,
                    underlyingBias,
                    optionStrike,
                    expiryDateIso,
                    entryTimeText,
                    exitTimeText,
                    lotSize,
                    strategyName,
                    strategyVersion,
                    entryModel,
                    marketCondition,
                    entryConfirmation,
                    exitReason,
                    confluenceJson,
                    secondTradeJustification,
                    isTemplate,
                    templateName
                FROM trades
                """.trimIndent()
            )
            db.execSQL("DROP TABLE trades")
            db.execSQL("ALTER TABLE trades_new RENAME TO trades")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trades_cycleId ON trades(cycleId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trades_tradeMode ON trades(tradeMode)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trades_reviewStatus ON trades(reviewStatus)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trades_historicalDateIso ON trades(historicalDateIso)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trades_historicalMonth ON trades(historicalMonth)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trades_loggedDateIst ON trades(loggedDateIst)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trades_setupId ON trades(setupId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trades_setupName ON trades(setupName)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trades_instrument ON trades(instrument)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trades_outcome ON trades(outcome)")

            // 3. Expand journal_entries
            db.execSQL("ALTER TABLE journal_entries ADD COLUMN folder TEXT NOT NULL DEFAULT 'General'")
            db.execSQL("ALTER TABLE journal_entries ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE journal_entries ADD COLUMN isQuickIdea INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE journal_entries ADD COLUMN checklistJson TEXT NOT NULL DEFAULT '[]'")
            db.execSQL("ALTER TABLE journal_entries ADD COLUMN attachmentPathsJson TEXT NOT NULL DEFAULT '[]'")
            db.execSQL("ALTER TABLE journal_entries ADD COLUMN linkedSetupIdsJson TEXT NOT NULL DEFAULT '[]'")
            db.execSQL("ALTER TABLE journal_entries ADD COLUMN linkedReferenceIdsJson TEXT NOT NULL DEFAULT '[]'")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_journal_entries_folder ON journal_entries(folder)")

            // 4. Create new EdgePrinter workspace tables
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS setup_models (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    uuid TEXT NOT NULL,
                    title TEXT NOT NULL,
                    description TEXT NOT NULL,
                    marketContext TEXT NOT NULL,
                    instrumentsJson TEXT NOT NULL,
                    timeframesJson TEXT NOT NULL,
                    requiredConditionsJson TEXT NOT NULL,
                    optionalConfirmationsJson TEXT NOT NULL,
                    avoidConditionsJson TEXT NOT NULL,
                    entryLogic TEXT NOT NULL,
                    invalidationLogic TEXT NOT NULL,
                    riskTargetLogic TEXT NOT NULL,
                    checklistJson TEXT NOT NULL,
                    notes TEXT NOT NULL,
                    idealExamplePathsJson TEXT NOT NULL,
                    failedExamplePathsJson TEXT NOT NULL,
                    linkedReferenceIdsJson TEXT NOT NULL,
                    tagsJson TEXT NOT NULL,
                    status TEXT NOT NULL,
                    currentVersion INTEGER NOT NULL,
                    isPinned INTEGER NOT NULL,
                    isFavourite INTEGER NOT NULL,
                    createdAtMs INTEGER NOT NULL,
                    updatedAtMs INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_setup_models_status ON setup_models(status)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_setup_models_isPinned ON setup_models(isPinned)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_setup_models_isFavourite ON setup_models(isFavourite)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS setup_versions (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    setupId INTEGER NOT NULL,
                    versionNumber INTEGER NOT NULL,
                    title TEXT NOT NULL,
                    snapshotJson TEXT NOT NULL,
                    changeSummary TEXT NOT NULL,
                    createdAtMs INTEGER NOT NULL,
                    FOREIGN KEY(setupId) REFERENCES setup_models(id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_setup_versions_setupId ON setup_versions(setupId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_setup_versions_versionNumber ON setup_versions(versionNumber)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `references` (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    uuid TEXT NOT NULL,
                    folder TEXT NOT NULL,
                    title TEXT NOT NULL,
                    type TEXT NOT NULL,
                    uriOrPath TEXT NOT NULL,
                    mimeType TEXT NOT NULL,
                    fileSizeBytes INTEGER NOT NULL,
                    originalFileName TEXT NOT NULL,
                    caption TEXT NOT NULL,
                    notes TEXT NOT NULL,
                    tagsJson TEXT NOT NULL,
                    isPinned INTEGER NOT NULL,
                    isFavourite INTEGER NOT NULL,
                    linkedSetupIdsJson TEXT NOT NULL,
                    linkedTradeIdsJson TEXT NOT NULL,
                    linkedJournalIdsJson TEXT NOT NULL,
                    createdAtMs INTEGER NOT NULL,
                    updatedAtMs INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_references_folder ON `references`(folder)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_references_type ON `references`(type)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_references_isPinned ON `references`(isPinned)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_references_isFavourite ON `references`(isFavourite)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS research_experiments (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    uuid TEXT NOT NULL,
                    title TEXT NOT NULL,
                    hypothesis TEXT NOT NULL,
                    dateIso TEXT NOT NULL,
                    datasetName TEXT NOT NULL,
                    setupId INTEGER,
                    setupVersion INTEGER,
                    observations TEXT NOT NULL,
                    evidenceSummary TEXT NOT NULL,
                    conclusion TEXT NOT NULL,
                    status TEXT NOT NULL,
                    createdAtMs INTEGER NOT NULL,
                    updatedAtMs INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_research_experiments_status ON research_experiments(status)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_research_experiments_setupId ON research_experiments(setupId)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS trade_opportunities (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    uuid TEXT NOT NULL,
                    tradeMode TEXT NOT NULL,
                    historicalDateIso TEXT NOT NULL,
                    actualTimestampMs INTEGER NOT NULL,
                    datasetName TEXT NOT NULL,
                    instrument TEXT NOT NULL,
                    direction TEXT NOT NULL,
                    setupId INTEGER,
                    setupName TEXT NOT NULL,
                    classification TEXT NOT NULL,
                    hypotheticalR REAL,
                    screenshotPathsJson TEXT NOT NULL,
                    reasoning TEXT NOT NULL,
                    linkedTradeId INTEGER,
                    linkedCycleId INTEGER,
                    userConfirmedGroupKey TEXT NOT NULL,
                    createdAtMs INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trade_opportunities_tradeMode ON trade_opportunities(tradeMode)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trade_opportunities_historicalDateIso ON trade_opportunities(historicalDateIso)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trade_opportunities_classification ON trade_opportunities(classification)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trade_opportunities_linkedTradeId ON trade_opportunities(linkedTradeId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trade_opportunities_linkedCycleId ON trade_opportunities(linkedCycleId)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS media_annotations (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    mediaPath TEXT NOT NULL,
                    layersJson TEXT NOT NULL,
                    updatedAtMs INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_media_annotations_mediaPath ON media_annotations(mediaPath)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS instrument_presets (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    uuid TEXT NOT NULL,
                    symbol TEXT NOT NULL,
                    lotSize REAL NOT NULL,
                    tickSize REAL NOT NULL,
                    pointMultiplier REAL NOT NULL,
                    currencyCode TEXT NOT NULL,
                    notes TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_instrument_presets_symbol ON instrument_presets(symbol)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS calculator_presets (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    uuid TEXT NOT NULL,
                    name TEXT NOT NULL,
                    toolType TEXT NOT NULL,
                    inputsJson TEXT NOT NULL,
                    formulaExpression TEXT NOT NULL,
                    notes TEXT NOT NULL,
                    updatedAtMs INTEGER NOT NULL
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS trading_rules (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    uuid TEXT NOT NULL,
                    title TEXT NOT NULL,
                    description TEXT NOT NULL,
                    ruleType TEXT NOT NULL,
                    numericValue REAL,
                    applicability TEXT NOT NULL,
                    weight REAL NOT NULL,
                    isCritical INTEGER NOT NULL,
                    version INTEGER NOT NULL,
                    isActive INTEGER NOT NULL,
                    createdAtMs INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trading_rules_applicability ON trading_rules(applicability)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_trading_rules_isActive ON trading_rules(isActive)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS daily_plans (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    uuid TEXT NOT NULL,
                    dateIso TEXT NOT NULL,
                    tradeMode TEXT NOT NULL,
                    marketBias TEXT NOT NULL,
                    keyLevels TEXT NOT NULL,
                    maxRiskPaise INTEGER,
                    maxRiskR REAL,
                    preSessionChecklistJson TEXT NOT NULL,
                    postSessionChecklistJson TEXT NOT NULL,
                    focusSetupIdsJson TEXT NOT NULL,
                    notes TEXT NOT NULL,
                    dailyReflection TEXT NOT NULL,
                    updatedAtMs INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_daily_plans_dateIso_tradeMode ON daily_plans(dateIso, tradeMode)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS saved_filters (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    scope TEXT NOT NULL,
                    filterJson TEXT NOT NULL,
                    createdAtMs INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }
}
