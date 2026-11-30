package com.example.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object DatabaseMigrations {
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // 1. Expand settings table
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

            // 2. Expand cycles table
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

            // 3. Expand trades table & indices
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

            // 4. Expand journal_entries & voice_notes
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

            // 5. Create new normalized tables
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
}
