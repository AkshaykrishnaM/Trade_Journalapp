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

val workspaceEntityJson = Json {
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
    val stage: String = "Post-trade",
    val caption: String = ""
)

@Serializable
data class PartialFillRecord(
    val quantity: Long,
    val pricePaise: Long,
    val timestampText: String = "",
    val note: String = ""
)

@Serializable
data class RuleEvaluationRecord(
    val ruleId: Long = 0L,
    val ruleTitle: String,
    val status: String = STATUS_NOT_ASSESSED, // PASS, FAIL, NOT_APPLICABLE, NOT_ASSESSED
    val weight: Double = 1.0,
    val isCritical: Boolean = false,
    val note: String = ""
) {
    companion object {
        const val STATUS_PASS = "PASS"
        const val STATUS_FAIL = "FAIL"
        const val STATUS_NOT_APPLICABLE = "NOT_APPLICABLE"
        const val STATUS_NOT_ASSESSED = "NOT_ASSESSED"
    }
}

@Serializable
data class ChecklistItemRecord(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val checked: Boolean = false
)

@Serializable
data class AttachmentRecord(
    val path: String,
    val displayName: String,
    val mimeType: String = "application/pdf",
    val sizeBytes: Long = 0L
)

@Serializable
data class AnnotationPoint(
    val x: Float, // normalized 0f..1f relative to original image width
    val y: Float  // normalized 0f..1f relative to original image height
)

@Serializable
data class AnnotationStroke(
    val id: String = UUID.randomUUID().toString(),
    val tool: String, // LINE, ARROW, RECT, FREEHAND, TEXT
    val colorHex: String = "#8B5CF6",
    val strokeWidth: Float = 4f,
    val points: List<AnnotationPoint> = emptyList(),
    val text: String = ""
)

@Serializable
data class PersonalPrincipleRecord(
    val id: String = UUID.randomUUID().toString(),
    val text: String
)

@Serializable
data class DashboardWidgetConfig(
    val key: String,
    val enabled: Boolean = true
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
    val instrumentsJson: String = "[]",
    val strategiesJson: String = "[]",
    val setupsJson: String = "[]",
    val mistakeTagsJson: String = JsonListCodec.encodeStringList(DEFAULT_MISTAKE_TAGS),
    val reviewPromptsJson: String = JsonListCodec.encodeStringList(DEFAULT_REVIEW_PROMPTS),
    val maxTradesPerDay: Int = 1,
    val stopAfterFirstLoss: Boolean = true,
    val minPlannedRr: Double = 2.0,
    val lastInstrument: String = "",
    val lastSetup: String = "",
    val lastQuantity: Long = 0L,
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderHour: Int = 20,
    val dailyReminderMinute: Int = 0,
    // v2 fields
    val themeMode: String = THEME_DARK,
    val currencyCode: String = "INR",
    val timezoneId: String = "Asia/Kolkata",
    val defaultTimeframe: String = "5m",
    val defaultLotSize: Long = 1L,
    val killSwitchMaxLosses: Int = 1,
    val confluenceFieldsJson: String = "[]",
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
    val currentObjectiveText: String = "",
    val motivationalNote: String = "",
    // v3 workspace fields
    val defaultLandingTab: String = "HOME", // HOME, TRADES, PLAYBOOK, JOURNAL, TOOLS
    val dashboardScope: String = TradeEntity.MODE_LIVE, // LIVE, PAPER, BACKTEST
    val dashboardWidgetsJson: String = workspaceEntityJson.encodeToString(DEFAULT_WIDGETS),
    val openingDisciplineMode: String = DISCIPLINE_EVERY_SESSION, // EVERY_SESSION, ONCE_PER_DAY, DISABLED
    val practicalReminderText: String = DEFAULT_PRACTICAL_REMINDER,
    val personalPrinciplesJson: String = "[]",
    val lastCaptureMode: String = TradeEntity.ENTRY_R_ONLY, // R_ONLY, POINTS, DETAILED
    val defaultTradeMode: String = TradeEntity.MODE_BACKTEST,
    val preferredTradeView: String = VIEW_GALLERY, // GALLERY, LIST, CALENDAR, BOARD
    val useCompactDensity: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val defaultRiskBudgetPaise: Long = 0L,
    val defaultRiskPct: Double = 1.0
) {
    val months: List<String> get() = JsonListCodec.decodeStringList(monthsJson).ifEmpty { DEFAULT_MONTHS }
    val instruments: List<String> get() = JsonListCodec.decodeStringList(instrumentsJson)
    val strategies: List<String> get() = JsonListCodec.decodeStringList(strategiesJson)
    val setups: List<String> get() = JsonListCodec.decodeStringList(setupsJson)
    val mistakeTags: List<String> get() = JsonListCodec.decodeStringList(mistakeTagsJson).ifEmpty { DEFAULT_MISTAKE_TAGS }
    val reviewPrompts: List<String> get() = JsonListCodec.decodeStringList(reviewPromptsJson).ifEmpty { DEFAULT_REVIEW_PROMPTS }
    val confluenceFields: List<String> get() = JsonListCodec.decodeStringList(confluenceFieldsJson)

    fun dashboardWidgets(): List<DashboardWidgetConfig> = try {
        if (dashboardWidgetsJson.isNotBlank() && dashboardWidgetsJson != "[]") {
            workspaceEntityJson.decodeFromString<List<DashboardWidgetConfig>>(dashboardWidgetsJson)
                .ifEmpty { DEFAULT_WIDGETS }
        } else DEFAULT_WIDGETS
    } catch (_: Exception) {
        DEFAULT_WIDGETS
    }

    fun personalPrinciples(): List<PersonalPrincipleRecord> = try {
        if (personalPrinciplesJson.isNotBlank() && personalPrinciplesJson != "[]") {
            workspaceEntityJson.decodeFromString(personalPrinciplesJson)
        } else emptyList()
    } catch (_: Exception) {
        emptyList()
    }

    companion object {
        const val THEME_DARK = "DARK"
        const val THEME_LIGHT = "LIGHT"

        const val DISCIPLINE_EVERY_SESSION = "EVERY_SESSION"
        const val DISCIPLINE_ONCE_PER_DAY = "ONCE_PER_DAY"
        const val DISCIPLINE_DISABLED = "DISABLED"

        const val VIEW_GALLERY = "GALLERY"
        const val VIEW_LIST = "LIST"
        const val VIEW_CALENDAR = "CALENDAR"
        const val VIEW_BOARD = "BOARD"

        const val QUOTE_ONE =
            "One distinction: Winning isn't inevitable. Progress becomes more likely, but outcomes are never guaranteed. Discipline makes you consistent; intelligent practice, adaptability, and execution make you competitive."
        const val QUOTE_TWO =
            "The strongest form of ambition is the one that no longer depends on motivation."
        const val DEFAULT_PRACTICAL_REMINDER =
            "Trade the setup, not the emotion. Wait for valid context and confirmation. Define invalidation and risk before entry. Respect your trade limit, minimum planned reward-to-risk and kill switch. If the setup is absent, no trade is a valid decision. Judge execution by adherence to your process, not by the outcome of one trade."

        val DEFAULT_MONTHS = listOf("May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov")
        val DEFAULT_MISTAKE_TAGS = listOf(
            "Revenge Trading",
            "Overtrading",
            "FOMO Entry",
            "Early Entry",
            "Late Entry",
            "Premature Exit",
            "Moved Stop-loss",
            "Ignored Confirmation",
            "Chased Price",
            "Broke Trading Rules",
            "Wrong Sizing",
            "Hesitation"
        )
        val DEFAULT_REVIEW_PROMPTS = listOf(
            "What did I learn today?",
            "Did I follow my system?",
            "What was my biggest mistake?",
            "What should I eliminate tomorrow?"
        )
        val DEFAULT_WIDGETS = listOf(
            DashboardWidgetConfig("QUICK_ACTIONS", true),
            DashboardWidgetConfig("PERFORMANCE_SNAPSHOT", true),
            DashboardWidgetConfig("DAILY_PLAN", true),
            DashboardWidgetConfig("PENDING_REVIEWS", true),
            DashboardWidgetConfig("RISK_SHORTCUTS", true),
            DashboardWidgetConfig("PINNED_PLAYBOOK", true),
            DashboardWidgetConfig("RECENT_JOURNAL", true),
            DashboardWidgetConfig("TRAINING_PROGRESS", true)
        )
    }
}

@Entity(tableName = "cycles")
data class CycleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val cycleNumber: Int,
    val status: String, // ACTIVE, PAUSED, COMPLETED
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
    // v2 fields
    val uuid: String = UUID.randomUUID().toString(),
    val datasetName: String = "Default Replay Dataset",
    val strategyName: String = "",
    val strategyVersion: String = "v1.0",
    val startingCapitalPaise: Long = 0L,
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
        } else 0L
        return accumulatedActiveMs + liveDelta
    }

    fun currentSegmentMs(nowMs: Long = System.currentTimeMillis()): Long {
        return if (status == STATUS_ACTIVE && activeSegmentStartMs != null) {
            (nowMs - activeSegmentStartMs).coerceAtLeast(0L)
        } else 0L
    }

    fun elapsedPausedMs(nowMs: Long = System.currentTimeMillis()): Long {
        val livePause = if (status == STATUS_PAUSED && lastPausedAtMs != null) {
            (nowMs - lastPausedAtMs).coerceAtLeast(0L)
        } else 0L
        return pausedTotalMs + livePause
    }

    fun monthsChecklist(defaultMonths: List<String>): LinkedHashMap<String, Boolean> {
        val progress = monthProgressList(defaultMonths)
        val map = LinkedHashMap<String, Boolean>()
        progress.forEach { p -> map[p.month] = p.status == MonthProgressRecord.STATUS_COMPLETED }
        return map
    }

    fun monthProgressList(defaultMonths: List<String>): List<MonthProgressRecord> {
        val parsed = try {
            if (monthProgressJson.isNotBlank() && monthProgressJson != "[]") {
                workspaceEntityJson.decodeFromString<List<MonthProgressRecord>>(monthProgressJson)
            } else emptyList()
        } catch (_: Exception) {
            emptyList()
        }
        val legacyMap = JsonListCodec.decodeBooleanMap(monthsChecklistJson, defaultMonths)
        val byMonth = parsed.associateBy { it.month }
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
        fun encodeMonthProgress(list: List<MonthProgressRecord>): String = workspaceEntityJson.encodeToString(list)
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
    foreignKeys = [
        ForeignKey(
            entity = CycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("cycleId"),
        Index("tradeMode"),
        Index("reviewStatus"),
        Index("historicalDateIso"),
        Index("historicalMonth"),
        Index("loggedDateIst"),
        Index("setupId"),
        Index("setupName"),
        Index("instrument"),
        Index("outcome")
    ]
)
data class TradeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val uuid: String = UUID.randomUUID().toString(),
    val tradeMode: String = MODE_BACKTEST, // LIVE, PAPER, BACKTEST
    val entryMode: String = ENTRY_R_ONLY, // R_ONLY, POINTS, DETAILED
    val cycleId: Long? = null,
    val historicalDateIso: String,
    val historicalMonth: String,
    val loggedDateIst: String,
    val createdAtMs: Long,
    val actualCaptureTimestampMs: Long = createdAtMs,
    val instrument: String = "",
    val direction: String = "LONG", // LONG or SHORT
    val entryPaise: Long? = null,
    val stopPaise: Long? = null,
    val exitPaise: Long? = null,
    val quantity: Long? = null,
    val targetPaise: Long? = null,
    val feesPaise: Long? = null,
    val grossProfitPaise: Long? = null,
    val grossLossPaise: Long? = null,
    val netPnlPaise: Long? = null,
    val initialRiskPaise: Long? = null,
    val isManualPnlOverride: Boolean = false,
    val rMultiple: Double? = null,
    val isManualROverride: Boolean = false,
    val plannedRr: Double? = null,
    val outcome: String = OUTCOME_OPEN, // WIN, LOSS, BREAKEVEN, OPEN, UNCLASSIFIED
    val outcomeProvenance: String = PROVENANCE_USER_R,
    val isManualOutcomeOverride: Boolean = false,
    val pointsNet: Double? = null,
    val stopPoints: Double? = null,
    val pointValueMultiplier: Double? = null,
    val partialFillsJson: String = "[]",
    val maeR: Double? = null,
    val mfeR: Double? = null,
    val setupId: Long? = null,
    val setupVersion: Int? = null,
    val setupName: String = "",
    val setupGrade: String = "",
    val datasetName: String = "",
    val timeframe: String = "",
    val executionType: String = "PLANNED", // PLANNED or IMPULSIVE
    val reviewStatus: String = REVIEW_READY, // DRAFT, READY, IN_REVIEW, REVIEWED
    val ruleFollowedPlan: Boolean = true,
    val ruleWaitedConfirmation: Boolean = true,
    val ruleRespectedStop: Boolean = true,
    val ruleWithinDailyLimit: Boolean = true,
    val ruleCorrectLevel: Boolean = true,
    val ruleCorrectSize: Boolean = true,
    val ruleMinRr: Boolean = true,
    val ruleAvoidedChasing: Boolean = true,
    val ruleAvoidedRevenge: Boolean = true,
    val ruleRespectedKillSwitch: Boolean = true,
    val ruleExitedOnPlan: Boolean = true,
    val ruleEvaluationsJson: String = "[]",
    val mistakeTagsJson: String = "[]",
    val screenshotPathsJson: String = "[]",
    val screenshotAnnotationsJson: String = "[]",
    val linkedReferenceIdsJson: String = "[]",
    val notes: String = "",
    val lesson: String = "",
    val ruleViolationsJson: String = "[]",
    val marketSegment: String = "FUTURES",
    val underlyingBias: String = "NEUTRAL",
    val optionStrike: String = "",
    val expiryDateIso: String = "",
    val entryTimeText: String = "",
    val exitTimeText: String = "",
    val lotSize: Long = 1L,
    val strategyName: String = "",
    val strategyVersion: String = "",
    val entryModel: String = "",
    val marketCondition: String = "",
    val entryConfirmation: String = "",
    val exitReason: String = "",
    val confluenceJson: String = "[]",
    val secondTradeJustification: String = "",
    val isTemplate: Boolean = false,
    val templateName: String = ""
) {
    val mistakeTags: List<String> get() = JsonListCodec.decodeStringList(mistakeTagsJson)
    val screenshotPaths: List<String> get() = JsonListCodec.decodeStringList(screenshotPathsJson)
    val ruleViolations: List<String> get() = JsonListCodec.decodeStringList(ruleViolationsJson)
    val linkedReferenceIds: List<Long>
        get() = JsonListCodec.decodeStringList(linkedReferenceIdsJson).mapNotNull { it.toLongOrNull() }

    val isClosed: Boolean
        get() = outcome == OUTCOME_WIN || outcome == OUTCOME_LOSS || outcome == OUTCOME_BREAKEVEN

    fun confluences(): List<ConfluenceRecord> = try {
        if (confluenceJson.isNotBlank() && confluenceJson != "[]") {
            workspaceEntityJson.decodeFromString(confluenceJson)
        } else emptyList()
    } catch (_: Exception) {
        emptyList()
    }

    fun annotations(): List<ScreenshotAnnotation> = try {
        if (screenshotAnnotationsJson.isNotBlank() && screenshotAnnotationsJson != "[]") {
            workspaceEntityJson.decodeFromString(screenshotAnnotationsJson)
        } else screenshotPaths.map { ScreenshotAnnotation(path = it) }
    } catch (_: Exception) {
        screenshotPaths.map { ScreenshotAnnotation(path = it) }
    }

    fun partialFills(): List<PartialFillRecord> = try {
        if (partialFillsJson.isNotBlank() && partialFillsJson != "[]") {
            workspaceEntityJson.decodeFromString(partialFillsJson)
        } else emptyList()
    } catch (_: Exception) {
        emptyList()
    }

    fun ruleEvaluations(): List<RuleEvaluationRecord> = try {
        if (ruleEvaluationsJson.isNotBlank() && ruleEvaluationsJson != "[]") {
            workspaceEntityJson.decodeFromString(ruleEvaluationsJson)
        } else emptyList()
    } catch (_: Exception) {
        emptyList()
    }

    /**
     * Weighted compliance fraction when custom RuleEvaluationRecord entries exist,
     * falling back cleanly to the 11 execution checklist checks.
     * Returns null when rule evaluations exist and none are assessed.
     */
    fun weightedComplianceScoreOrNull(): Pair<Double?, Double> {
        val evals = ruleEvaluations()
        if (evals.isEmpty()) {
            return ruleComplianceFraction() to 100.0
        }
        val applicable = evals.filter { it.status != RuleEvaluationRecord.STATUS_NOT_APPLICABLE }
        if (applicable.isEmpty()) return null to 0.0
        val assessed = applicable.filter {
            it.status == RuleEvaluationRecord.STATUS_PASS || it.status == RuleEvaluationRecord.STATUS_FAIL
        }
        val coverage = (assessed.size.toDouble() / applicable.size.toDouble()) * 100.0
        if (assessed.isEmpty()) return null to 0.0
        val totalWeight = assessed.sumOf { it.weight.coerceAtLeast(0.1) }
        val passedWeight = assessed.filter { it.status == RuleEvaluationRecord.STATUS_PASS }
            .sumOf { it.weight.coerceAtLeast(0.1) }
        return if (totalWeight > 0.0) (passedWeight / totalWeight) to coverage else null to coverage
    }

    fun ruleComplianceFraction(): Double {
        val evals = ruleEvaluations()
        if (evals.isNotEmpty()) {
            val assessed = evals.filter {
                it.status == RuleEvaluationRecord.STATUS_PASS || it.status == RuleEvaluationRecord.STATUS_FAIL
            }
            if (assessed.isNotEmpty()) {
                val totalW = assessed.sumOf { it.weight.coerceAtLeast(0.1) }
                val passW = assessed.filter { it.status == RuleEvaluationRecord.STATUS_PASS }
                    .sumOf { it.weight.coerceAtLeast(0.1) }
                return if (totalW > 0.0) passW / totalW else 1.0
            }
        }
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

    fun hasCriticalViolation(): Boolean {
        return ruleEvaluations().any { it.isCritical && it.status == RuleEvaluationRecord.STATUS_FAIL } ||
            !ruleRespectedKillSwitch || !ruleRespectedStop
    }

    companion object {
        const val MODE_LIVE = "LIVE"
        const val MODE_PAPER = "PAPER"
        const val MODE_BACKTEST = "BACKTEST"

        const val ENTRY_R_ONLY = "R_ONLY"
        const val ENTRY_POINTS = "POINTS"
        const val ENTRY_DETAILED = "DETAILED"

        const val OUTCOME_WIN = "WIN"
        const val OUTCOME_LOSS = "LOSS"
        const val OUTCOME_BREAKEVEN = "BREAKEVEN"
        const val OUTCOME_OPEN = "OPEN"
        const val OUTCOME_UNCLASSIFIED = "UNCLASSIFIED"

        const val PROVENANCE_USER_R = "USER_R"
        const val PROVENANCE_DERIVED_FROM_R = "DERIVED_FROM_R"
        const val PROVENANCE_POINTS = "COMPUTED_FROM_POINTS"
        const val PROVENANCE_PRICES = "COMPUTED_FROM_PRICES"
        const val PROVENANCE_MANUAL = "MANUAL_OVERRIDE"
        const val PROVENANCE_UNSPECIFIED = "UNSPECIFIED"

        const val REVIEW_DRAFT = "DRAFT"
        const val REVIEW_READY = "READY"
        const val REVIEW_IN_REVIEW = "IN_REVIEW"
        const val REVIEW_REVIEWED = "REVIEWED"

        fun encodeConfluences(list: List<ConfluenceRecord>): String = workspaceEntityJson.encodeToString(list)
        fun encodeAnnotations(list: List<ScreenshotAnnotation>): String = workspaceEntityJson.encodeToString(list)
        fun encodePartialFills(list: List<PartialFillRecord>): String = workspaceEntityJson.encodeToString(list)
        fun encodeRuleEvaluations(list: List<RuleEvaluationRecord>): String = workspaceEntityJson.encodeToString(list)
    }
}

@Entity(
    tableName = "journal_entries",
    indices = [Index("dateIso"), Index("category"), Index("folder"), Index("linkedCycleId"), Index("linkedTradeId")]
)
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateIso: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val title: String,
    val mood: Int,
    val body: String,
    val tagsJson: String = "[]",
    val linkedCycleId: Long? = null,
    val linkedTradeId: Long? = null,
    val photoPathsJson: String = "[]",
    val isDailyReview: Boolean = false,
    // v2
    val uuid: String = UUID.randomUUID().toString(),
    val category: String = "General Notes",
    val confidence: Int = 3,
    val energy: Int = 3,
    val focus: Int = 3,
    val emotionalState: String = "Calm",
    val linkedStrategy: String = "",
    val voiceNoteIdsJson: String = "[]",
    // v3
    val folder: String = "General",
    val isPinned: Boolean = false,
    val isQuickIdea: Boolean = false,
    val checklistJson: String = "[]",
    val attachmentPathsJson: String = "[]",
    val linkedSetupIdsJson: String = "[]",
    val linkedReferenceIdsJson: String = "[]"
) {
    val tags: List<String> get() = JsonListCodec.decodeStringList(tagsJson)
    val photoPaths: List<String> get() = JsonListCodec.decodeStringList(photoPathsJson)
    val linkedVoiceNoteIds: List<Long>
        get() = JsonListCodec.decodeStringList(voiceNoteIdsJson).mapNotNull { it.toLongOrNull() }
    val linkedSetupIds: List<Long>
        get() = JsonListCodec.decodeStringList(linkedSetupIdsJson).mapNotNull { it.toLongOrNull() }
    val linkedReferenceIds: List<Long>
        get() = JsonListCodec.decodeStringList(linkedReferenceIdsJson).mapNotNull { it.toLongOrNull() }

    fun checklist(): List<ChecklistItemRecord> = try {
        if (checklistJson.isNotBlank() && checklistJson != "[]") {
            workspaceEntityJson.decodeFromString(checklistJson)
        } else emptyList()
    } catch (_: Exception) {
        emptyList()
    }

    fun attachments(): List<AttachmentRecord> = try {
        if (attachmentPathsJson.isNotBlank() && attachmentPathsJson != "[]") {
            workspaceEntityJson.decodeFromString(attachmentPathsJson)
        } else emptyList()
    } catch (_: Exception) {
        emptyList()
    }

    companion object {
        val CATEGORIES = listOf(
            "Pre-market Plan",
            "Post-market Review",
            "Daily Journal",
            "Market Observation",
            "Trading Psychology",
            "Post-trade Analysis",
            "Daily Review",
            "Research",
            "Lessons",
            "Idea Inbox",
            "General Notes"
        )
        fun encodeChecklist(list: List<ChecklistItemRecord>): String = workspaceEntityJson.encodeToString(list)
        fun encodeAttachments(list: List<AttachmentRecord>): String = workspaceEntityJson.encodeToString(list)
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
    val defaultInstrument: String = ""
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
    val category: String = "DISCIPLINE",
    val severity: String = "MEDIUM",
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

// --- NEW v3 WORKSPACE TABLES ---

@Entity(
    tableName = "setup_models",
    indices = [Index("status"), Index("isPinned"), Index("isFavourite")]
)
data class SetupModelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val uuid: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val marketContext: String = "",
    val instrumentsJson: String = "[]",
    val timeframesJson: String = "[]",
    val requiredConditionsJson: String = "[]",
    val optionalConfirmationsJson: String = "[]",
    val avoidConditionsJson: String = "[]",
    val entryLogic: String = "",
    val invalidationLogic: String = "",
    val riskTargetLogic: String = "",
    val checklistJson: String = "[]",
    val notes: String = "",
    val idealExamplePathsJson: String = "[]",
    val failedExamplePathsJson: String = "[]",
    val linkedReferenceIdsJson: String = "[]",
    val tagsJson: String = "[]",
    val status: String = STATUS_RESEARCH, // RESEARCH, TESTING, ACTIVE, ARCHIVED or custom
    val currentVersion: Int = 1,
    val isPinned: Boolean = false,
    val isFavourite: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val instruments: List<String> get() = JsonListCodec.decodeStringList(instrumentsJson)
    val timeframes: List<String> get() = JsonListCodec.decodeStringList(timeframesJson)
    val requiredConditions: List<String> get() = JsonListCodec.decodeStringList(requiredConditionsJson)
    val optionalConfirmations: List<String> get() = JsonListCodec.decodeStringList(optionalConfirmationsJson)
    val avoidConditions: List<String> get() = JsonListCodec.decodeStringList(avoidConditionsJson)
    val checklistItems: List<String> get() = JsonListCodec.decodeStringList(checklistJson)
    val idealExamplePaths: List<String> get() = JsonListCodec.decodeStringList(idealExamplePathsJson)
    val failedExamplePaths: List<String> get() = JsonListCodec.decodeStringList(failedExamplePathsJson)
    val tags: List<String> get() = JsonListCodec.decodeStringList(tagsJson)
    val linkedReferenceIds: List<Long>
        get() = JsonListCodec.decodeStringList(linkedReferenceIdsJson).mapNotNull { it.toLongOrNull() }

    companion object {
        const val STATUS_RESEARCH = "Research"
        const val STATUS_TESTING = "Testing"
        const val STATUS_ACTIVE = "Active"
        const val STATUS_ARCHIVED = "Archived"
    }
}

@Entity(
    tableName = "setup_versions",
    foreignKeys = [
        ForeignKey(
            entity = SetupModelEntity::class,
            parentColumns = ["id"],
            childColumns = ["setupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("setupId"), Index("versionNumber")]
)
data class SetupVersionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val setupId: Long,
    val versionNumber: Int,
    val title: String,
    val snapshotJson: String,
    val changeSummary: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "references",
    indices = [Index("folder"), Index("type"), Index("isPinned"), Index("isFavourite")]
)
data class ReferenceItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val uuid: String = UUID.randomUUID().toString(),
    val folder: String = "Inbox",
    val title: String,
    val type: String, // IMAGE, PDF, URL, VIDEO_LINK, NOTE, CONCEPT
    val uriOrPath: String = "",
    val mimeType: String = "",
    val fileSizeBytes: Long = 0L,
    val originalFileName: String = "",
    val caption: String = "",
    val notes: String = "",
    val tagsJson: String = "[]",
    val isPinned: Boolean = false,
    val isFavourite: Boolean = false,
    val linkedSetupIdsJson: String = "[]",
    val linkedTradeIdsJson: String = "[]",
    val linkedJournalIdsJson: String = "[]",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val tags: List<String> get() = JsonListCodec.decodeStringList(tagsJson)
    val linkedSetupIds: List<Long>
        get() = JsonListCodec.decodeStringList(linkedSetupIdsJson).mapNotNull { it.toLongOrNull() }
    val linkedTradeIds: List<Long>
        get() = JsonListCodec.decodeStringList(linkedTradeIdsJson).mapNotNull { it.toLongOrNull() }
    val linkedJournalIds: List<Long>
        get() = JsonListCodec.decodeStringList(linkedJournalIdsJson).mapNotNull { it.toLongOrNull() }

    companion object {
        const val TYPE_IMAGE = "IMAGE"
        const val TYPE_PDF = "PDF"
        const val TYPE_URL = "URL"
        const val TYPE_VIDEO = "VIDEO_LINK"
        const val TYPE_NOTE = "NOTE"
        const val TYPE_CONCEPT = "CONCEPT"
    }
}

@Entity(
    tableName = "research_experiments",
    indices = [Index("status"), Index("setupId")]
)
data class ResearchExperimentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val uuid: String = UUID.randomUUID().toString(),
    val title: String,
    val hypothesis: String,
    val dateIso: String,
    val datasetName: String = "",
    val setupId: Long? = null,
    val setupVersion: Int? = null,
    val observations: String = "",
    val evidenceSummary: String = "",
    val conclusion: String = "",
    val status: String = "OPEN", // OPEN, TESTING, VALIDATED, REJECTED
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "trade_opportunities",
    indices = [Index("tradeMode"), Index("historicalDateIso"), Index("classification"), Index("linkedTradeId"), Index("linkedCycleId")]
)
data class OpportunityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val uuid: String = UUID.randomUUID().toString(),
    val tradeMode: String = TradeEntity.MODE_BACKTEST,
    val historicalDateIso: String,
    val actualTimestampMs: Long = System.currentTimeMillis(),
    val datasetName: String = "",
    val instrument: String = "",
    val direction: String = "LONG",
    val setupId: Long? = null,
    val setupName: String = "",
    val classification: String = CLASS_MISSED,
    val hypotheticalR: Double? = null,
    val screenshotPathsJson: String = "[]",
    val reasoning: String = "",
    val linkedTradeId: Long? = null,
    val linkedCycleId: Long? = null,
    val userConfirmedGroupKey: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
) {
    val screenshotPaths: List<String> get() = JsonListCodec.decodeStringList(screenshotPathsJson)

    companion object {
        const val CLASS_EXECUTED = "EXECUTED"
        const val CLASS_MISSED = "MISSED"
        const val CLASS_HESITATED = "HESITATED"
        const val CLASS_CORRECTLY_REJECTED = "CORRECTLY_REJECTED"
        const val CLASS_INCORRECTLY_REJECTED = "INCORRECTLY_REJECTED"
        const val CLASS_INVALID = "INVALID"
        const val CLASS_UNCLASSIFIED = "UNCLASSIFIED"
        val ALL_CLASSES = listOf(
            CLASS_EXECUTED,
            CLASS_MISSED,
            CLASS_HESITATED,
            CLASS_CORRECTLY_REJECTED,
            CLASS_INCORRECTLY_REJECTED,
            CLASS_INVALID,
            CLASS_UNCLASSIFIED
        )
    }
}

@Entity(
    tableName = "media_annotations",
    indices = [Index(value = ["mediaPath"], unique = true)]
)
data class MediaAnnotationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val mediaPath: String,
    val layersJson: String = "[]",
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    fun strokes(): List<AnnotationStroke> = try {
        if (layersJson.isNotBlank() && layersJson != "[]") {
            workspaceEntityJson.decodeFromString(layersJson)
        } else emptyList()
    } catch (_: Exception) {
        emptyList()
    }

    companion object {
        fun encodeStrokes(strokes: List<AnnotationStroke>): String = workspaceEntityJson.encodeToString(strokes)
    }
}

@Entity(
    tableName = "instrument_presets",
    indices = [Index(value = ["symbol"], unique = true)]
)
data class InstrumentPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val uuid: String = UUID.randomUUID().toString(),
    val symbol: String,
    val lotSize: Double = 1.0,
    val tickSize: Double = 0.05,
    val pointMultiplier: Double = 1.0,
    val currencyCode: String = "INR",
    val notes: String = ""
)

@Entity(tableName = "calculator_presets")
data class CalculatorPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val uuid: String = UUID.randomUUID().toString(),
    val name: String,
    val toolType: String = "CUSTOM_FORMULA", // POSITION_SIZE, POINTS_PLANNER, CUSTOM_FORMULA
    val inputsJson: String = "{}",
    val formulaExpression: String = "",
    val notes: String = "",
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "trading_rules",
    indices = [Index("applicability"), Index("isActive")]
)
data class TradingRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val uuid: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val ruleType: String = TYPE_CUSTOM, // MAX_TRADES_DAY, KILL_SWITCH_LOSSES, MIN_PLANNED_RR, CUSTOM
    val numericValue: Double? = null,
    val applicability: String = "ALL", // ALL, LIVE, PAPER, BACKTEST
    val weight: Double = 1.0,
    val isCritical: Boolean = false,
    val version: Int = 1,
    val isActive: Boolean = true,
    val createdAtMs: Long = System.currentTimeMillis()
) {
    companion object {
        const val TYPE_MAX_TRADES_DAY = "MAX_TRADES_DAY"
        const val TYPE_KILL_SWITCH_LOSSES = "KILL_SWITCH_LOSSES"
        const val TYPE_MIN_PLANNED_RR = "MIN_PLANNED_RR"
        const val TYPE_CUSTOM = "CUSTOM"
    }
}

@Entity(
    tableName = "daily_plans",
    indices = [Index(value = ["dateIso", "tradeMode"], unique = true)]
)
data class DailyPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val uuid: String = UUID.randomUUID().toString(),
    val dateIso: String,
    val tradeMode: String = TradeEntity.MODE_LIVE, // LIVE, PAPER, BACKTEST
    val marketBias: String = "",
    val keyLevels: String = "",
    val maxRiskPaise: Long? = null,
    val maxRiskR: Double? = null,
    val preSessionChecklistJson: String = "[]",
    val postSessionChecklistJson: String = "[]",
    val focusSetupIdsJson: String = "[]",
    val notes: String = "",
    val dailyReflection: String = "",
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    fun preChecklist(): List<ChecklistItemRecord> = try {
        if (preSessionChecklistJson.isNotBlank() && preSessionChecklistJson != "[]") {
            workspaceEntityJson.decodeFromString(preSessionChecklistJson)
        } else emptyList()
    } catch (_: Exception) {
        emptyList()
    }

    fun postChecklist(): List<ChecklistItemRecord> = try {
        if (postSessionChecklistJson.isNotBlank() && postSessionChecklistJson != "[]") {
            workspaceEntityJson.decodeFromString(postSessionChecklistJson)
        } else emptyList()
    } catch (_: Exception) {
        emptyList()
    }
}

@Entity(tableName = "saved_filters")
data class SavedFilterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val scope: String = "TRADES", // TRADES, ANALYTICS
    val filterJson: String,
    val createdAtMs: Long = System.currentTimeMillis()
)
