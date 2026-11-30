package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.IstDateUtils
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

private val entityJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

@Serializable
data class MonthProgressRecord(
    val month: String,
    val status: String = STATUS_NOT_STARTED, // NOT_STARTED, IN_PROGRESS, COMPLETED, SKIPPED
    val skipReason: String = "",
    val tradingDaysReviewed: Int = 0,
    val observations: String = "",
    val lessonsLearned: String = ""
) {
    companion object {
        const val STATUS_NOT_STARTED = "NOT_STARTED"
        const val STATUS_IN_PROGRESS = "IN_PROGRESS"
        const val STATUS_COMPLETED = "COMPLETED"
        const val STATUS_SKIPPED = "SKIPPED"
    }
}

@Serializable
data class ConfluenceRecord(
    val name: String,
    val state: String = STATE_NA, // PRESENT, ABSENT, NA
    val notes: String = ""
) {
    companion object {
        const val STATE_PRESENT = "PRESENT"
        const val STATE_ABSENT = "ABSENT"
        const val STATE_NA = "NA"
    }
}

@Serializable
data class ScreenshotAnnotation(
    val path: String,
    val stage: String = "Post-trade", // Before Entry, Entry Confirmation, During Trade, Exit, Post-trade
    val caption: String = ""
)

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val goalCycles: Int = 20,
    val goalDeadlineIso: String = "2026-12-15",
    val goalCreatedDateIso: String = IstDateUtils.todayIstIso(),
    val milestoneCycleNumber: Int = 1,
    val milestoneDateIso: String = "2026-12-01",
    val monthsJson: String = JsonListCodec.encodeStringList(DEFAULT_MONTHS),
    val instrumentsJson: String = JsonListCodec.encodeStringList(DEFAULT_INSTRUMENTS),
    val strategiesJson: String = JsonListCodec.encodeStringList(DEFAULT_STRATEGIES),
    val setupsJson: String = JsonListCodec.encodeStringList(DEFAULT_SETUPS),
    val mistakeTagsJson: String = JsonListCodec.encodeStringList(DEFAULT_MISTAKE_TAGS),
    val reviewPromptsJson: String = JsonListCodec.encodeStringList(DEFAULT_REVIEW_PROMPTS),
    val maxTradesPerDay: Int = 1,
    val stopAfterFirstLoss: Boolean = true,
    val minPlannedRr: Double = 2.0,
    val lastInstrument: String = "NIFTY",
    val lastSetup: String = "ORB Breakout",
    val lastQuantity: Long = 50L,
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderHour: Int = 20,
    val dailyReminderMinute: Int = 0,
    // v2 expanded settings
    val themeMode: String = THEME_DARK, // DARK, LIGHT
    val currencyCode: String = "INR",
    val timezoneId: String = "Asia/Kolkata",
    val defaultTimeframe: String = "1m",
    val defaultLotSize: Long = 1L,
    val killSwitchMaxLosses: Int = 1,
    val confluenceFieldsJson: String = JsonListCodec.encodeStringList(DEFAULT_CONFLUENCE_FIELDS),
    val biometricLockEnabled: Boolean = false,
    val appLockTimeoutMinutes: Int = 5,
    val screenshotProtectionEnabled: Boolean = false,
    val celebrationAnimationsEnabled: Boolean = true,
    val pendingDailyReviewReminderEnabled: Boolean = false,
    val weeklyReviewReminderEnabled: Boolean = false,
    val milestoneReminderEnabled: Boolean = true,
    val paceWarningEnabled: Boolean = true,
    val todayTargetCycles: Int = 1,
    val todayTargetMinutes: Int = 60,
    val currentObjectiveText: String = "Wait for confirmation & respect stop-loss",
    val motivationalNote: String = ""
) {
    val months: List<String> get() = JsonListCodec.decodeStringList(monthsJson).ifEmpty { DEFAULT_MONTHS }
    val instruments: List<String> get() = JsonListCodec.decodeStringList(instrumentsJson).ifEmpty { DEFAULT_INSTRUMENTS }
    val strategies: List<String> get() = JsonListCodec.decodeStringList(strategiesJson).ifEmpty { DEFAULT_STRATEGIES }
    val setups: List<String> get() = JsonListCodec.decodeStringList(setupsJson).ifEmpty { DEFAULT_SETUPS }
    val mistakeTags: List<String> get() = JsonListCodec.decodeStringList(mistakeTagsJson).ifEmpty { DEFAULT_MISTAKE_TAGS }
    val reviewPrompts: List<String> get() = JsonListCodec.decodeStringList(reviewPromptsJson).ifEmpty { DEFAULT_REVIEW_PROMPTS }
    val confluenceFields: List<String> get() = JsonListCodec.decodeStringList(confluenceFieldsJson).ifEmpty { DEFAULT_CONFLUENCE_FIELDS }

    companion object {
        const val THEME_DARK = "DARK"
        const val THEME_LIGHT = "LIGHT"

        val DEFAULT_MONTHS = listOf("May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov")
        val DEFAULT_INSTRUMENTS = listOf("NIFTY", "BANKNIFTY", "FINNIFTY", "RELIANCE", "HDFCBANK")
        val DEFAULT_STRATEGIES = listOf("Order Flow & Price Action", "Breakout", "Pullback", "Mean Reversion")
        val DEFAULT_SETUPS = listOf("ORB Breakout", "VWAP Pullback", "Failed Auction Reversal", "Liquidity Sweep")
        val DEFAULT_MISTAKE_TAGS = listOf(
            "Revenge Trading",
            "Overtrading",
            "FOMO Entry",
            "Early Entry",
            "Late Entry",
            "Premature Exit",
            "Ignored Stop-loss",
            "Moved Stop-loss",
            "Incorrect Position Sizing",
            "Poor Risk Management",
            "Ignored Confirmation",
            "Misread Order Flow",
            "Incorrect Market Bias",
            "Chased Price",
            "Countertrend Entry",
            "Low-quality Setup",
            "Kill-switch Violation",
            "Insufficient Patience",
            "Emotional Decision",
            "Hesitation",
            "Lack of Focus",
            "Missed Valid Setup",
            "Broke Trading Rules"
        )
        val DEFAULT_REVIEW_PROMPTS = listOf(
            "What did I learn today?",
            "Did I follow my system?",
            "What was my biggest mistake?",
            "Was the mistake technical or psychological?",
            "Did I take only high-quality setups?",
            "What did I execute well?",
            "What should I eliminate tomorrow?",
            "What is my next training objective?"
        )
        val DEFAULT_CONFLUENCE_FIELDS = listOf(
            "Murrey Math Levels",
            "0/8 and 8/8 Levels",
            "3/8 and 5/8 Levels",
            "Overextension Levels",
            "ATR Conditions",
            "Market Opening Range",
            "Volume Profile",
            "Point of Control (POC)",
            "High Volume Nodes (HVN)",
            "Low Volume Nodes (LVN)",
            "Delta Divergence",
            "Cumulative Volume Delta (CVD)",
            "Absorption",
            "Exhaustion",
            "Bid/Ask Imbalance",
            "Stacked Imbalances",
            "Failed Auction",
            "V-Shaped Reclaim",
            "Liquidity Sweep",
            "Gamma Regime",
            "Open Interest Confirmation",
            "Trend Direction",
            "Price Consolidation",
            "Three-Bar Reversal",
            "Support & Resistance"
        )
    }
}

@Entity(tableName = "cycles")
data class CycleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val cycleNumber: Int,
    val status: String, // "ACTIVE", "PAUSED", "COMPLETED"
    val startedAtMs: Long,
    val activeSegmentStartMs: Long?,
    val accumulatedActiveMs: Long = 0L,
    val completedAtMs: Long? = null,
    val completedDateIst: String? = null,
    val monthsChecklistJson: String = "{}",
    val ruleScore: Int? = null,
    val mistakeTagsJson: String = "[]",
    val biggestLesson: String = "",
    val whatToImproveNext: String = "",
    val manualSummaryUsed: Boolean = false,
    val manualWins: Int = 0,
    val manualLosses: Int = 0,
    val manualNetPnlPaise: Long = 0L,
    val manualMaxDrawdownPaise: Long = 0L,
    // v2 expanded fields
    val uuid: String = UUID.randomUUID().toString(),
    val datasetName: String = "May–Nov Replay Dataset",
    val strategyName: String = "Order Flow & Price Action",
    val strategyVersion: String = "v1.0",
    val startingCapitalPaise: Long = 10_000_000L, // ₹1,00,000
    val trainingObjective: String = "",
    val behaviorToImprove: String = "",
    val notes: String = "",
    val pausedTotalMs: Long = 0L,
    val lastPausedAtMs: Long? = null,
    val currentReplayMonth: String = "May",
    val currentReplayDateIso: String = "2026-05-01",
    val monthProgressJson: String = "[]",
    val confidenceScore: Int? = null,
    val focusScore: Int? = null,
    val emotionalScore: Int? = null,
    val manualBreakevens: Int = 0,
    val manualGrossProfitPaise: Long = 0L,
    val manualGrossLossPaise: Long = 0L,
    val manualFeesPaise: Long = 0L,
    val manualAvgR: Double? = null,
    val bestSetup: String = "",
    val worstSetup: String = "",
    val biggestImprovement: String = "",
    val incompleteConfirmReason: String = "",
    val screenshotPathsJson: String = "[]",
    val archived: Boolean = false
) {
    val isCompleted: Boolean get() = status == STATUS_COMPLETED
    val isRunning: Boolean get() = status == STATUS_ACTIVE
    val isPaused: Boolean get() = status == STATUS_PAUSED
    val mistakeTags: List<String> get() = JsonListCodec.decodeStringList(mistakeTagsJson)
    val screenshotPaths: List<String> get() = JsonListCodec.decodeStringList(screenshotPathsJson)

    fun elapsedActiveMs(nowMs: Long = System.currentTimeMillis()): Long {
        val liveDelta = if (status == STATUS_ACTIVE && activeSegmentStartMs != null) {
            (nowMs - activeSegmentStartMs).coerceAtLeast(0L)
        } else {
            0L
        }
        return accumulatedActiveMs + liveDelta
    }

    fun currentSegmentMs(nowMs: Long = System.currentTimeMillis()): Long {
        return if (status == STATUS_ACTIVE && activeSegmentStartMs != null) {
            (nowMs - activeSegmentStartMs).coerceAtLeast(0L)
        } else {
            0L
        }
    }

    fun elapsedPausedMs(nowMs: Long = System.currentTimeMillis()): Long {
        val livePause = if (status == STATUS_PAUSED && lastPausedAtMs != null) {
            (nowMs - lastPausedAtMs).coerceAtLeast(0L)
        } else {
            0L
        }
        return pausedTotalMs + livePause
    }

    fun monthsChecklist(defaultMonths: List<String>): LinkedHashMap<String, Boolean> {
        val progress = monthProgressList(defaultMonths)
        val map = LinkedHashMap<String, Boolean>()
        progress.forEach { p ->
            map[p.month] = p.status == MonthProgressRecord.STATUS_COMPLETED
        }
        return map
    }

    fun monthProgressList(defaultMonths: List<String>): List<MonthProgressRecord> {
        val parsed = try {
            if (monthProgressJson.isNotBlank() && monthProgressJson != "[]") {
                entityJson.decodeFromString<List<MonthProgressRecord>>(monthProgressJson)
            } else emptyList()
        } catch (_: Exception) {
            emptyList()
        }
        val legacyMap = JsonListCodec.decodeBooleanMap(monthsChecklistJson, defaultMonths)
        val byMonth = parsed.associateBy { it.month }.toMutableMap()
        return defaultMonths.map { m ->
            byMonth[m] ?: MonthProgressRecord(
                month = m,
                status = if (legacyMap[m] == true) MonthProgressRecord.STATUS_COMPLETED else MonthProgressRecord.STATUS_NOT_STARTED
            )
        }
    }

    companion object {
        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_PAUSED = "PAUSED"
        const val STATUS_COMPLETED = "COMPLETED"

        fun encodeMonthProgress(list: List<MonthProgressRecord>): String = entityJson.encodeToString(list)
    }
}

@Entity(
    tableName = "backtest_sessions",
    foreignKeys = [
        ForeignKey(
            entity = CycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("cycleId"), Index("startedAtMs")]
)
data class BacktestSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val uuid: String = UUID.randomUUID().toString(),
    val cycleId: Long,
    val startedAtMs: Long,
    val endedAtMs: Long? = null,
    val activeDurationMs: Long = 0L,
    val pausedDurationMs: Long = 0L,
    val historicalMonth: String = "May",
    val historicalDateIso: String = "2026-05-01",
    val dateLoggedIst: String = IstDateUtils.todayIstIso(),
    val notes: String = ""
)

@Entity(
    tableName = "trades",
    indices = [
        Index("cycleId"),
        Index("historicalDateIso"),
        Index("historicalMonth"),
        Index("setupName"),
        Index("instrument"),
        Index("outcome")
    ]
)
data class TradeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val cycleId: Long,
    val historicalDateIso: String,
    val historicalMonth: String,
    val loggedDateIst: String,
    val createdAtMs: Long,
    val instrument: String,
    val direction: String, // "LONG" or "SHORT"
    val entryPaise: Long,
    val stopPaise: Long,
    val exitPaise: Long,
    val quantity: Long,
    val targetPaise: Long? = null,
    val feesPaise: Long = 0L,
    val grossProfitPaise: Long,
    val grossLossPaise: Long, // positive magnitude
    val netPnlPaise: Long,
    val isManualPnlOverride: Boolean = false,
    val rMultiple: Double? = null,
    val isManualROverride: Boolean = false,
    val outcome: String, // "WIN", "LOSS", "BREAKEVEN"
    val isManualOutcomeOverride: Boolean = false,
    val setupName: String = "",
    val setupGrade: String = "", // "", "A+", "A", "B", "C"
    val timeframe: String = "1m",
    val executionType: String = "PLANNED", // "PLANNED" or "IMPULSIVE"
    val ruleFollowedPlan: Boolean = true,
    val ruleWaitedConfirmation: Boolean = true,
    val ruleRespectedStop: Boolean = true,
    val ruleWithinDailyLimit: Boolean = true,
    val mistakeTagsJson: String = "[]",
    val screenshotPathsJson: String = "[]",
    val notes: String = "",
    val ruleViolationsJson: String = "[]",
    // v2 expanded fields
    val uuid: String = UUID.randomUUID().toString(),
    val marketSegment: String = "FUTURES", // FUTURES, EQUITY, CALL_OPTION, PUT_OPTION, OTHER
    val underlyingBias: String = "BULLISH", // BULLISH, BEARISH, NEUTRAL
    val optionStrike: String = "",
    val expiryDateIso: String = "",
    val entryTimeText: String = "09:30",
    val exitTimeText: String = "09:45",
    val lotSize: Long = 1L,
    val initialRiskPaise: Long = 0L,
    val plannedRr: Double? = null,
    val strategyName: String = "Order Flow & Price Action",
    val strategyVersion: String = "v1.0",
    val entryModel: String = "",
    val marketCondition: String = "TRENDING", // TRENDING, RANGING, VOLATILE, OPENING_DRIVE
    val entryConfirmation: String = "",
    val exitReason: String = "",
    val confluenceJson: String = "[]",
    val ruleCorrectLevel: Boolean = true,
    val ruleCorrectSize: Boolean = true,
    val ruleMinRr: Boolean = true,
    val ruleAvoidedChasing: Boolean = true,
    val ruleAvoidedRevenge: Boolean = true,
    val ruleRespectedKillSwitch: Boolean = true,
    val ruleExitedOnPlan: Boolean = true,
    val secondTradeJustification: String = "",
    val screenshotAnnotationsJson: String = "[]",
    val isTemplate: Boolean = false,
    val templateName: String = ""
) {
    val mistakeTags: List<String> get() = JsonListCodec.decodeStringList(mistakeTagsJson)
    val screenshotPaths: List<String> get() = JsonListCodec.decodeStringList(screenshotPathsJson)
    val ruleViolations: List<String> get() = JsonListCodec.decodeStringList(ruleViolationsJson)

    fun confluences(): List<ConfluenceRecord> = try {
        if (confluenceJson.isNotBlank() && confluenceJson != "[]") {
            entityJson.decodeFromString(confluenceJson)
        } else emptyList()
    } catch (_: Exception) {
        emptyList()
    }

    fun annotations(): List<ScreenshotAnnotation> = try {
        if (screenshotAnnotationsJson.isNotBlank() && screenshotAnnotationsJson != "[]") {
            entityJson.decodeFromString(screenshotAnnotationsJson)
        } else screenshotPaths.map { ScreenshotAnnotation(path = it) }
    } catch (_: Exception) {
        screenshotPaths.map { ScreenshotAnnotation(path = it) }
    }

    fun ruleComplianceFraction(): Double {
        val checks = listOf(
            ruleFollowedPlan,
            ruleWaitedConfirmation,
            ruleCorrectLevel,
            ruleCorrectSize,
            ruleMinRr,
            ruleRespectedStop,
            ruleAvoidedChasing,
            ruleAvoidedRevenge,
            ruleWithinDailyLimit,
            ruleRespectedKillSwitch,
            ruleExitedOnPlan
        )
        return checks.count { it }.toDouble() / checks.size.toDouble()
    }

    companion object {
        fun encodeConfluences(list: List<ConfluenceRecord>): String = entityJson.encodeToString(list)
        fun encodeAnnotations(list: List<ScreenshotAnnotation>): String = entityJson.encodeToString(list)
    }
}

@Entity(
    tableName = "journal_entries",
    indices = [Index("dateIso"), Index("category"), Index("linkedCycleId"), Index("linkedTradeId")]
)
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateIso: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val title: String,
    val mood: Int, // 1..5
    val body: String,
    val tagsJson: String = "[]",
    val linkedCycleId: Long? = null,
    val linkedTradeId: Long? = null,
    val photoPathsJson: String = "[]",
    val isDailyReview: Boolean = false,
    // v2 expanded fields
    val uuid: String = UUID.randomUUID().toString(),
    val category: String = "General Notes",
    val confidence: Int = 3,
    val energy: Int = 3,
    val focus: Int = 3,
    val emotionalState: String = "Calm",
    val linkedStrategy: String = "",
    val voiceNoteIdsJson: String = "[]"
) {
    val tags: List<String> get() = JsonListCodec.decodeStringList(tagsJson)
    val photoPaths: List<String> get() = JsonListCodec.decodeStringList(photoPathsJson)
    val linkedVoiceNoteIds: List<Long>
        get() = JsonListCodec.decodeStringList(voiceNoteIdsJson).mapNotNull { it.toLongOrNull() }

    companion object {
        val CATEGORIES = listOf(
            "Pre-session Plan",
            "Market Observation",
            "Trading Psychology",
            "Post-trade Analysis",
            "Daily Review",
            "Strategy Research",
            "Weekly Review",
            "Cycle Review",
            "General Notes"
        )
    }
}

@Entity(
    tableName = "voice_notes",
    indices = [Index("createdAtMs"), Index("linkedCycleId"), Index("linkedTradeId")]
)
data class VoiceNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val dateIso: String,
    val createdAtMs: Long,
    val durationMs: Long,
    val filePath: String,
    val linkedCycleId: Long? = null,
    val linkedTradeId: Long? = null,
    // v2
    val uuid: String = UUID.randomUUID().toString(),
    val linkedJournalId: Long? = null
)

@Entity(tableName = "drafts")
data class DraftEntity(
    @PrimaryKey val key: String,
    val payloadJson: String,
    val updatedAtMs: Long
) {
    companion object {
        const val KEY_JOURNAL_DRAFT = "journal_draft"
        const val KEY_TRADE_DRAFT = "trade_draft"
    }
}

@Entity(tableName = "milestones", indices = [Index("targetDateIso")])
data class MilestoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val uuid: String = UUID.randomUUID().toString(),
    val title: String,
    val targetCycleNumber: Int,
    val targetDateIso: String,
    val completedAtMs: Long? = null,
    val notes: String = "",
    val isDefault: Boolean = false
)

@Entity(tableName = "datasets")
data class DatasetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val uuid: String = UUID.randomUUID().toString(),
    val name: String,
    val startDateIso: String,
    val endDateIso: String,
    val monthsJson: String,
    val defaultInstrument: String = "NIFTY"
) {
    val months: List<String> get() = JsonListCodec.decodeStringList(monthsJson)
}

@Entity(tableName = "strategies")
data class StrategyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val uuid: String = UUID.randomUUID().toString(),
    val name: String,
    val version: String = "v1.0",
    val description: String = ""
)

@Entity(tableName = "mistake_tags", indices = [Index(value = ["name"], unique = true)])
data class MistakeTagMetaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val category: String = "DISCIPLINE", // DISCIPLINE, TECHNICAL, RISK, PSYCHOLOGY
    val severity: String = "MEDIUM", // LOW, MEDIUM, HIGH, CRITICAL
    val colorHex: String = "#F59E0B",
    val actionPlan: String = "",
    val isDefault: Boolean = false
)

@Entity(tableName = "weekly_reviews", indices = [Index("weekStartIso")])
data class WeeklyReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val weekStartIso: String,
    val weekEndIso: String,
    val generatedAtMs: Long,
    val cyclesCompleted: Int,
    val trainingMs: Long,
    val tradesCount: Int,
    val avgRuleScore: Double?,
    val topMistake: String,
    val bestSetup: String,
    val summaryText: String,
    val nextWeekFocus: String
)
