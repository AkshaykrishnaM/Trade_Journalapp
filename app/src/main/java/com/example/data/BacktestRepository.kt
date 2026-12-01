package com.example.data

import android.content.Context
import androidx.room.withTransaction
import com.example.data.local.BacktestDatabase
import com.example.data.local.BacktestSessionEntity
import com.example.data.local.CalculatorPresetEntity
import com.example.data.local.CycleEntity
import com.example.data.local.DailyPlanEntity
import com.example.data.local.DatasetEntity
import com.example.data.local.DraftEntity
import com.example.data.local.InstrumentPresetEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.JsonListCodec
import com.example.data.local.MediaAnnotationEntity
import com.example.data.local.MilestoneEntity
import com.example.data.local.MistakeTagMetaEntity
import com.example.data.local.MonthProgressRecord
import com.example.data.local.OpportunityEntity
import com.example.data.local.ReferenceItemEntity
import com.example.data.local.ResearchExperimentEntity
import com.example.data.local.SavedFilterEntity
import com.example.data.local.SettingsEntity
import com.example.data.local.SetupModelEntity
import com.example.data.local.SetupVersionEntity
import com.example.data.local.StrategyEntity
import com.example.data.local.TradeEntity
import com.example.data.local.TradingRuleEntity
import com.example.data.local.UserPreferencesStore
import com.example.data.local.VoiceNoteEntity
import com.example.data.local.WeeklyReviewEntity
import com.example.data.local.workspaceEntityJson
import com.example.domain.AnalyticsEngine
import com.example.domain.IstDateUtils
import com.example.media.MediaStoreHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import java.io.File
import java.util.UUID

data class LinkedDataSummary(
    val linkedTrades: Int,
    val linkedJournals: Int,
    val linkedVoiceNotes: Int
) {
    val totalLinked: Int get() = linkedTrades + linkedJournals + linkedVoiceNotes
}

data class StorageUsageInfo(
    val databaseBytes: Long,
    val imagesBytes: Long,
    val imageCount: Int,
    val audioBytes: Long,
    val audioCount: Int,
    val docsBytes: Long,
    val docsCount: Int,
    val safetyBackupBytes: Long
) {
    val totalBytes: Long get() = databaseBytes + imagesBytes + audioBytes + docsBytes + safetyBackupBytes
}

class BacktestRepository(
    private val liveDb: BacktestDatabase,
    private val mediaStoreHelper: MediaStoreHelper,
    private val prefs: UserPreferencesStore
) {
    private fun activeDb(): BacktestDatabase = liveDb

    val settingsFlow: Flow<SettingsEntity> = liveDb.settingsDao().observeSettings().map { it ?: SettingsEntity() }
    val cyclesFlow: Flow<List<CycleEntity>> = liveDb.cycleDao().observeAllCycles()
    val sessionsFlow: Flow<List<BacktestSessionEntity>> = liveDb.sessionDao().observeAllSessions()
    val tradesFlow: Flow<List<TradeEntity>> = liveDb.tradeDao().observeAllTrades()
    val tradeTemplatesFlow: Flow<List<TradeEntity>> = liveDb.tradeDao().observeTemplates()
    val journalFlow: Flow<List<JournalEntryEntity>> = liveDb.journalDao().observeAllEntries()
    val voiceNotesFlow: Flow<List<VoiceNoteEntity>> = liveDb.voiceNoteDao().observeAllVoiceNotes()
    val milestonesFlow: Flow<List<MilestoneEntity>> = liveDb.milestoneDao().observeAll()
    val datasetsFlow: Flow<List<DatasetEntity>> = liveDb.datasetDao().observeAll()
    val strategiesFlow: Flow<List<StrategyEntity>> = liveDb.strategyDao().observeAll()
    val mistakeTagMetaFlow: Flow<List<MistakeTagMetaEntity>> = liveDb.mistakeTagMetaDao().observeAll()
    val weeklyReviewsFlow: Flow<List<WeeklyReviewEntity>> = liveDb.weeklyReviewDao().observeAll()

    // v3 workspace flows
    val setupModelsFlow: Flow<List<SetupModelEntity>> = liveDb.setupModelDao().observeAll()
    val setupVersionsFlow: Flow<List<SetupVersionEntity>> = liveDb.setupVersionDao().observeAll()
    val referencesFlow: Flow<List<ReferenceItemEntity>> = liveDb.referenceItemDao().observeAll()
    val experimentsFlow: Flow<List<ResearchExperimentEntity>> = liveDb.researchExperimentDao().observeAll()
    val opportunitiesFlow: Flow<List<OpportunityEntity>> = liveDb.opportunityDao().observeAll()
    val mediaAnnotationsFlow: Flow<List<MediaAnnotationEntity>> = liveDb.mediaAnnotationDao().observeAll()
    val instrumentPresetsFlow: Flow<List<InstrumentPresetEntity>> = liveDb.instrumentPresetDao().observeAll()
    val calculatorPresetsFlow: Flow<List<CalculatorPresetEntity>> = liveDb.calculatorPresetDao().observeAll()
    val tradingRulesFlow: Flow<List<TradingRuleEntity>> = liveDb.tradingRuleDao().observeAll()
    val dailyPlansFlow: Flow<List<DailyPlanEntity>> = liveDb.dailyPlanDao().observeAll()
    val savedFiltersFlow: Flow<List<SavedFilterEntity>> = liveDb.savedFilterDao().observeAll()

    suspend fun ensureDefaultSettings() {
        val db = liveDb
        val existingSettings = db.settingsDao().getSettings()
        val settings = existingSettings ?: SettingsEntity().also { db.settingsDao().upsert(it) }

        if (db.milestoneDao().getAll().isEmpty()) {
            db.milestoneDao().insert(
                MilestoneEntity(
                    title = "Complete Cycle 1",
                    targetCycleNumber = settings.milestoneCycleNumber,
                    targetDateIso = settings.milestoneDateIso,
                    isDefault = true
                )
            )
        }
        if (db.datasetDao().getAll().isEmpty()) {
            db.datasetDao().insert(
                DatasetEntity(
                    name = "Default Replay Dataset",
                    startDateIso = "2026-05-01",
                    endDateIso = "2026-11-30",
                    monthsJson = JsonListCodec.encodeStringList(SettingsEntity.DEFAULT_MONTHS),
                    defaultInstrument = ""
                )
            )
        }
        if (db.mistakeTagMetaDao().getAll().isEmpty()) {
            SettingsEntity.DEFAULT_MISTAKE_TAGS.forEach { tag ->
                val category = when {
                    tag.contains("Revenge") || tag.contains("FOMO") || tag.contains("Emotional") ||
                        tag.contains("Patience") || tag.contains("Hesitation") || tag.contains("Focus") -> "PSYCHOLOGY"
                    tag.contains("Stop") || tag.contains("Sizing") || tag.contains("Risk") -> "RISK"
                    tag.contains("Kill-switch") || tag.contains("Rules") || tag.contains("Overtrading") -> "DISCIPLINE"
                    else -> "TECHNICAL"
                }
                val severity = when {
                    tag.contains("Kill-switch") || tag.contains("Moved Stop") ||
                        tag.contains("Ignored Stop") || tag.contains("Revenge") -> "CRITICAL"
                    tag.contains("FOMO") || tag.contains("Overtrading") || tag.contains("Broke Trading") -> "HIGH"
                    else -> "MEDIUM"
                }
                db.mistakeTagMetaDao().insertIgnore(
                    MistakeTagMetaEntity(
                        name = tag,
                        category = category,
                        severity = severity,
                        colorHex = if (severity == "CRITICAL") "#EF4444" else if (severity == "HIGH") "#F59E0B" else "#A78BFA",
                        isDefault = true
                    )
                )
            }
        }
        if (db.tradingRuleDao().getAll().isEmpty()) {
            syncDefaultRulesFromSettings(db, settings)
        }
    }

    private suspend fun syncDefaultRulesFromSettings(db: BacktestDatabase, settings: SettingsEntity) {
        val rules = db.tradingRuleDao().getAll()
        val hasMaxTrades = rules.any { it.ruleType == TradingRuleEntity.TYPE_MAX_TRADES_DAY }
        val hasKillSwitch = rules.any { it.ruleType == TradingRuleEntity.TYPE_KILL_SWITCH_LOSSES }
        val hasMinRr = rules.any { it.ruleType == TradingRuleEntity.TYPE_MIN_PLANNED_RR }

        if (!hasMaxTrades) {
            db.tradingRuleDao().upsert(
                TradingRuleEntity(
                    title = "Daily max trades limit",
                    description = "Maximum trades allowed per session/day",
                    ruleType = TradingRuleEntity.TYPE_MAX_TRADES_DAY,
                    numericValue = settings.maxTradesPerDay.toDouble(),
                    applicability = "ALL",
                    weight = 1.5,
                    isCritical = true,
                    isActive = settings.maxTradesPerDay > 0
                )
            )
        }
        if (!hasKillSwitch) {
            val maxLosses = if (settings.stopAfterFirstLoss) 1.0 else settings.killSwitchMaxLosses.coerceAtLeast(1).toDouble()
            db.tradingRuleDao().upsert(
                TradingRuleEntity(
                    title = "Kill switch on consecutive losses",
                    description = "Stop trading after reaching the daily loss threshold",
                    ruleType = TradingRuleEntity.TYPE_KILL_SWITCH_LOSSES,
                    numericValue = maxLosses,
                    applicability = "ALL",
                    weight = 2.0,
                    isCritical = true,
                    isActive = settings.stopAfterFirstLoss || settings.killSwitchMaxLosses > 0
                )
            )
        }
        if (!hasMinRr) {
            db.tradingRuleDao().upsert(
                TradingRuleEntity(
                    title = "Minimum planned R:R",
                    description = "Minimum planned reward-to-risk ratio prior to entry",
                    ruleType = TradingRuleEntity.TYPE_MIN_PLANNED_RR,
                    numericValue = settings.minPlannedRr,
                    applicability = "ALL",
                    weight = 1.5,
                    isCritical = false,
                    isActive = settings.minPlannedRr > 0.0
                )
            )
        }
    }

    suspend fun saveSettings(settings: SettingsEntity) {
        val db = activeDb()
        db.withTransaction {
            val clean = settings.copy(id = 1)
            db.settingsDao().upsert(clean)
            // Keep matching system rulebook entries synchronized with numeric rule settings
            val existingRules = db.tradingRuleDao().getAll()
            existingRules.forEach { r ->
                when (r.ruleType) {
                    TradingRuleEntity.TYPE_MAX_TRADES_DAY -> db.tradingRuleDao().upsert(
                        r.copy(numericValue = clean.maxTradesPerDay.toDouble(), isActive = clean.maxTradesPerDay > 0)
                    )
                    TradingRuleEntity.TYPE_KILL_SWITCH_LOSSES -> {
                        val k = if (clean.stopAfterFirstLoss) 1.0 else clean.killSwitchMaxLosses.coerceAtLeast(1).toDouble()
                        db.tradingRuleDao().upsert(
                            r.copy(numericValue = k, isActive = clean.stopAfterFirstLoss || clean.killSwitchMaxLosses > 0)
                        )
                    }
                    TradingRuleEntity.TYPE_MIN_PLANNED_RR -> db.tradingRuleDao().upsert(
                        r.copy(numericValue = clean.minPlannedRr, isActive = clean.minPlannedRr > 0.0)
                    )
                }
            }
        }
    }

    // --- Cycles & Sessions ---

    suspend fun startNewCycle(
        datasetName: String? = null,
        strategyName: String? = null,
        strategyVersion: String = "v1.0",
        startingCapitalPaise: Long = 0L,
        trainingObjective: String = "",
        behaviorToImprove: String = "",
        notes: String = ""
    ): CycleEntity {
        val db = activeDb()
        return db.withTransaction {
            val existingOpen = db.cycleDao().getOpenCycle()
            if (existingOpen != null) {
                return@withTransaction existingOpen
            }
            val settings = db.settingsDao().getSettings() ?: SettingsEntity().also { db.settingsDao().upsert(it) }
            val nextNumber = db.cycleDao().getMaxCycleNumber() + 1
            val now = IstDateUtils.nowMs()
            val tz = settings.timezoneId
            val checklist = LinkedHashMap<String, Boolean>().apply {
                settings.months.forEach { put(it, false) }
            }
            val monthProgress = settings.months.mapIndexed { idx, m ->
                MonthProgressRecord(
                    month = m,
                    status = if (idx == 0) MonthProgressRecord.STATUS_IN_PROGRESS else MonthProgressRecord.STATUS_NOT_STARTED
                )
            }
            val firstMonth = settings.months.firstOrNull() ?: "May"
            val resolvedDataset = datasetName?.takeIf { it.isNotBlank() }
                ?: db.datasetDao().getAll().firstOrNull()?.name
                ?: "Default Replay Dataset"
            val resolvedStrategy = strategyName?.takeIf { it.isNotBlank() }
                ?: settings.strategies.firstOrNull()
                ?: ""

            val cycle = CycleEntity(
                cycleNumber = nextNumber,
                status = CycleEntity.STATUS_ACTIVE,
                startedAtMs = now,
                activeSegmentStartMs = now,
                accumulatedActiveMs = 0L,
                monthsChecklistJson = JsonListCodec.encodeBooleanMap(checklist),
                monthProgressJson = CycleEntity.encodeMonthProgress(monthProgress),
                datasetName = resolvedDataset,
                strategyName = resolvedStrategy,
                strategyVersion = strategyVersion.ifBlank { "v1.0" },
                startingCapitalPaise = startingCapitalPaise.coerceAtLeast(0L),
                trainingObjective = trainingObjective.ifBlank { settings.currentObjectiveText },
                behaviorToImprove = behaviorToImprove.trim(),
                notes = notes.trim(),
                currentReplayMonth = firstMonth
            )
            val id = db.cycleDao().insert(cycle)
            db.sessionDao().insert(
                BacktestSessionEntity(
                    cycleId = id,
                    startedAtMs = now,
                    historicalMonth = firstMonth,
                    historicalDateIso = cycle.currentReplayDateIso,
                    dateLoggedIst = IstDateUtils.todayIstIso(now, tz)
                )
            )
            prefs.setActiveSessionRecovery(id, now)
            cycle.copy(id = id)
        }
    }

    suspend fun pauseCycle(cycleId: Long) {
        val db = activeDb()
        db.withTransaction {
            val c = db.cycleDao().getById(cycleId) ?: return@withTransaction
            if (c.status != CycleEntity.STATUS_ACTIVE) return@withTransaction
            val now = IstDateUtils.nowMs()
            val delta = c.activeSegmentStartMs?.let { (now - it).coerceAtLeast(0L) } ?: 0L
            db.cycleDao().update(
                c.copy(
                    status = CycleEntity.STATUS_PAUSED,
                    activeSegmentStartMs = null,
                    accumulatedActiveMs = c.accumulatedActiveMs + delta,
                    lastPausedAtMs = now
                )
            )
            val openSession = db.sessionDao().getOpenSession()
            if (openSession != null && openSession.cycleId == cycleId) {
                db.sessionDao().update(
                    openSession.copy(
                        endedAtMs = now,
                        activeDurationMs = openSession.activeDurationMs + delta
                    )
                )
            }
            prefs.setActiveSessionRecovery(0L, 0L)
        }
    }

    suspend fun resumeCycle(cycleId: Long) {
        val db = activeDb()
        db.withTransaction {
            val c = db.cycleDao().getById(cycleId) ?: return@withTransaction
            if (c.status != CycleEntity.STATUS_PAUSED) return@withTransaction
            val settings = db.settingsDao().getSettings() ?: SettingsEntity()
            val now = IstDateUtils.nowMs()
            val extraPause = c.lastPausedAtMs?.let { (now - it).coerceAtLeast(0L) } ?: 0L
            db.cycleDao().update(
                c.copy(
                    status = CycleEntity.STATUS_ACTIVE,
                    activeSegmentStartMs = now,
                    pausedTotalMs = c.pausedTotalMs + extraPause,
                    lastPausedAtMs = null
                )
            )
            db.sessionDao().insert(
                BacktestSessionEntity(
                    cycleId = cycleId,
                    startedAtMs = now,
                    historicalMonth = c.currentReplayMonth,
                    historicalDateIso = c.currentReplayDateIso,
                    dateLoggedIst = IstDateUtils.todayIstIso(now, settings.timezoneId)
                )
            )
            prefs.setActiveSessionRecovery(cycleId, now)
        }
    }

    suspend fun toggleCycleMonth(cycleId: Long, month: String, defaultMonths: List<String>) {
        val db = activeDb()
        db.withTransaction {
            val c = db.cycleDao().getById(cycleId) ?: return@withTransaction
            val list = c.monthProgressList(defaultMonths).map { rec ->
                if (rec.month == month) {
                    val nextStatus = if (rec.status == MonthProgressRecord.STATUS_COMPLETED) {
                        MonthProgressRecord.STATUS_NOT_STARTED
                    } else {
                        MonthProgressRecord.STATUS_COMPLETED
                    }
                    rec.copy(status = nextStatus)
                } else rec
            }
            val map = LinkedHashMap<String, Boolean>().apply {
                list.forEach { put(it.month, it.status == MonthProgressRecord.STATUS_COMPLETED) }
            }
            val activeMonth = list.firstOrNull { it.status == MonthProgressRecord.STATUS_IN_PROGRESS }?.month
                ?: list.firstOrNull { it.status == MonthProgressRecord.STATUS_NOT_STARTED }?.month
                ?: c.currentReplayMonth
            db.cycleDao().update(
                c.copy(
                    monthsChecklistJson = JsonListCodec.encodeBooleanMap(map),
                    monthProgressJson = CycleEntity.encodeMonthProgress(list),
                    currentReplayMonth = activeMonth
                )
            )
        }
    }

    suspend fun updateMonthProgress(
        cycleId: Long,
        updatedRecord: MonthProgressRecord,
        defaultMonths: List<String>
    ) {
        val db = activeDb()
        db.withTransaction {
            val c = db.cycleDao().getById(cycleId) ?: return@withTransaction
            val list = c.monthProgressList(defaultMonths).map {
                if (it.month == updatedRecord.month) updatedRecord else it
            }
            val map = LinkedHashMap<String, Boolean>().apply {
                list.forEach { put(it.month, it.status == MonthProgressRecord.STATUS_COMPLETED) }
            }
            db.cycleDao().update(
                c.copy(
                    monthsChecklistJson = JsonListCodec.encodeBooleanMap(map),
                    monthProgressJson = CycleEntity.encodeMonthProgress(list),
                    currentReplayMonth = updatedRecord.month
                )
            )
        }
    }

    suspend fun updateCycleReplayPointer(cycleId: Long, month: String, dateIso: String) {
        val db = activeDb()
        val c = db.cycleDao().getById(cycleId) ?: return
        db.cycleDao().update(c.copy(currentReplayMonth = month, currentReplayDateIso = dateIso))
    }

    suspend fun finishCycle(
        cycleId: Long,
        ruleScore: Int,
        confidenceScore: Int = ruleScore,
        focusScore: Int = ruleScore,
        emotionalScore: Int = ruleScore,
        mistakeTags: List<String>,
        bestSetup: String = "",
        worstSetup: String = "",
        biggestImprovement: String = "",
        biggestLesson: String,
        whatToImproveNext: String,
        notes: String = "",
        incompleteConfirmReason: String = "",
        screenshotPaths: List<String> = emptyList(),
        manualWins: Int = 0,
        manualLosses: Int = 0,
        manualBreakevens: Int = 0,
        manualGrossProfitPaise: Long = 0L,
        manualGrossLossPaise: Long = 0L,
        manualFeesPaise: Long = 0L,
        manualNetPnlPaise: Long = 0L,
        manualMaxDrawdownPaise: Long = 0L,
        manualAvgR: Double? = null
    ): Boolean {
        val db = activeDb()
        return db.withTransaction {
            val c = db.cycleDao().getById(cycleId) ?: return@withTransaction false
            if (c.isCompleted) return@withTransaction false

            val settings = db.settingsDao().getSettings() ?: SettingsEntity()
            val now = IstDateUtils.nowMs()
            val finalActiveMs = c.elapsedActiveMs(now)
            val loggedTradeCount = db.tradeDao().countForCycle(cycleId)
            val useManual = loggedTradeCount == 0 &&
                (manualWins > 0 || manualLosses > 0 || manualBreakevens > 0 || manualNetPnlPaise != 0L || manualAvgR != null)

            val openSession = db.sessionDao().getOpenSession()
            if (openSession != null && openSession.cycleId == cycleId) {
                val segDelta = c.currentSegmentMs(now)
                db.sessionDao().update(
                    openSession.copy(
                        endedAtMs = now,
                        activeDurationMs = openSession.activeDurationMs + segDelta
                    )
                )
            }

            val updated = c.copy(
                status = CycleEntity.STATUS_COMPLETED,
                activeSegmentStartMs = null,
                lastPausedAtMs = null,
                accumulatedActiveMs = finalActiveMs,
                completedAtMs = now,
                completedDateIst = IstDateUtils.todayIstIso(now, settings.timezoneId),
                ruleScore = ruleScore.coerceIn(1, 5),
                confidenceScore = confidenceScore.coerceIn(1, 5),
                focusScore = focusScore.coerceIn(1, 5),
                emotionalScore = emotionalScore.coerceIn(1, 5),
                mistakeTagsJson = JsonListCodec.encodeStringList(mistakeTags),
                bestSetup = bestSetup.trim(),
                worstSetup = worstSetup.trim(),
                biggestImprovement = biggestImprovement.trim(),
                biggestLesson = biggestLesson.trim(),
                whatToImproveNext = whatToImproveNext.trim(),
                notes = notes.trim().ifBlank { c.notes },
                incompleteConfirmReason = incompleteConfirmReason.trim(),
                screenshotPathsJson = JsonListCodec.encodeStringList(screenshotPaths),
                manualSummaryUsed = useManual,
                manualWins = if (useManual) manualWins.coerceAtLeast(0) else 0,
                manualLosses = if (useManual) manualLosses.coerceAtLeast(0) else 0,
                manualBreakevens = if (useManual) manualBreakevens.coerceAtLeast(0) else 0,
                manualGrossProfitPaise = if (useManual) manualGrossProfitPaise.coerceAtLeast(0L) else 0L,
                manualGrossLossPaise = if (useManual) manualGrossLossPaise.coerceAtLeast(0L) else 0L,
                manualFeesPaise = if (useManual) manualFeesPaise.coerceAtLeast(0L) else 0L,
                manualNetPnlPaise = if (useManual) manualNetPnlPaise else 0L,
                manualMaxDrawdownPaise = if (useManual) manualMaxDrawdownPaise.coerceAtLeast(0L) else 0L,
                manualAvgR = if (useManual) manualAvgR else null
            )
            db.cycleDao().update(updated)
            prefs.setActiveSessionRecovery(0L, 0L)

            val completedCount = db.cycleDao().getAllCyclesAsc().count { it.isCompleted }
            db.milestoneDao().getAll().filter { it.completedAtMs == null && completedCount >= it.targetCycleNumber }
                .forEach { m -> db.milestoneDao().update(m.copy(completedAtMs = now)) }

            true
        }
    }

    suspend fun updateCompletedCycleReview(
        cycle: CycleEntity,
        ruleScore: Int,
        confidenceScore: Int = cycle.confidenceScore ?: ruleScore,
        focusScore: Int = cycle.focusScore ?: ruleScore,
        emotionalScore: Int = cycle.emotionalScore ?: ruleScore,
        mistakeTags: List<String>,
        bestSetup: String = cycle.bestSetup,
        worstSetup: String = cycle.worstSetup,
        biggestImprovement: String = cycle.biggestImprovement,
        biggestLesson: String,
        whatToImproveNext: String,
        manualWins: Int,
        manualLosses: Int,
        manualNetPnlPaise: Long,
        manualMaxDrawdownPaise: Long
    ) {
        val db = activeDb()
        db.withTransaction {
            val loggedTradeCount = db.tradeDao().countForCycle(cycle.id)
            val useManual = loggedTradeCount == 0 &&
                (manualWins > 0 || manualLosses > 0 || manualNetPnlPaise != 0L)
            db.cycleDao().update(
                cycle.copy(
                    ruleScore = ruleScore.coerceIn(1, 5),
                    confidenceScore = confidenceScore.coerceIn(1, 5),
                    focusScore = focusScore.coerceIn(1, 5),
                    emotionalScore = emotionalScore.coerceIn(1, 5),
                    mistakeTagsJson = JsonListCodec.encodeStringList(mistakeTags),
                    bestSetup = bestSetup.trim(),
                    worstSetup = worstSetup.trim(),
                    biggestImprovement = biggestImprovement.trim(),
                    biggestLesson = biggestLesson.trim(),
                    whatToImproveNext = whatToImproveNext.trim(),
                    manualSummaryUsed = useManual,
                    manualWins = if (useManual) manualWins.coerceAtLeast(0) else 0,
                    manualLosses = if (useManual) manualLosses.coerceAtLeast(0) else 0,
                    manualNetPnlPaise = if (useManual) manualNetPnlPaise else 0L,
                    manualMaxDrawdownPaise = if (useManual) manualMaxDrawdownPaise.coerceAtLeast(0L) else 0L
                )
            )
        }
    }

    suspend fun toggleArchiveCycle(cycle: CycleEntity) {
        activeDb().cycleDao().update(cycle.copy(archived = !cycle.archived))
    }

    suspend fun getCycleLinkedData(cycleId: Long): LinkedDataSummary {
        val db = activeDb()
        return LinkedDataSummary(
            linkedTrades = db.tradeDao().countForCycle(cycleId),
            linkedJournals = db.journalDao().countLinkedToCycle(cycleId),
            linkedVoiceNotes = db.voiceNoteDao().countLinkedToCycle(cycleId)
        )
    }

    suspend fun deleteCycle(cycle: CycleEntity, deleteLinkedTradesAndMedia: Boolean = false) {
        val db = activeDb()
        val trades = db.tradeDao().getTradesForCycle(cycle.id)
        db.withTransaction {
            if (deleteLinkedTradesAndMedia) {
                val linkedJournals = db.journalDao().getAllEntriesAsc().filter { it.linkedCycleId == cycle.id }
                linkedJournals.forEach { db.journalDao().delete(it) }
                val linkedNotes = db.voiceNoteDao().getAllVoiceNotesAsc().filter { it.linkedCycleId == cycle.id }
                linkedNotes.forEach { db.voiceNoteDao().delete(it) }
                trades.forEach { t ->
                    db.journalDao().unlinkTrade(t.id)
                    db.voiceNoteDao().unlinkTrade(t.id)
                    db.opportunityDao().unlinkTrade(t.id)
                }
                db.tradeDao().deleteForCycle(cycle.id)
            } else {
                db.journalDao().unlinkCycle(cycle.id)
                db.voiceNoteDao().unlinkCycle(cycle.id)
                db.tradeDao().unlinkCycle(cycle.id)
            }
            db.opportunityDao().unlinkCycle(cycle.id)
            db.cycleDao().delete(cycle)
        }
        cleanupOrphanedMedia()
        if (prefs.getSnapshot().activeCycleRecoveryId == cycle.id) {
            prefs.setActiveSessionRecovery(0L, 0L)
        }
    }

    // --- Trades ---

    suspend fun saveTrade(trade: TradeEntity, allowDuplicate: Boolean = false): Result<Long> {
        val db = activeDb()
        return db.withTransaction {
            if (trade.id == 0L && !trade.isTemplate && !allowDuplicate) {
                val duplicate = db.tradeDao().findRecentDuplicate(
                    tradeMode = trade.tradeMode,
                    entryMode = trade.entryMode,
                    cycleId = trade.cycleId,
                    historicalDateIso = trade.historicalDateIso,
                    direction = trade.direction,
                    rMultiple = trade.rMultiple,
                    entryPaise = trade.entryPaise,
                    exitPaise = trade.exitPaise,
                    sinceMs = System.currentTimeMillis() - 60_000L
                )
                if (duplicate != null) {
                    return@withTransaction Result.failure(
                        IllegalStateException("Identical trade was just logged moments ago.")
                    )
                }
            }

            if (!trade.isTemplate && trade.cycleId != null) {
                val cycle = db.cycleDao().getById(trade.cycleId)
                if (cycle != null && cycle.manualSummaryUsed) {
                    db.cycleDao().update(
                        cycle.copy(
                            manualSummaryUsed = false,
                            manualWins = 0,
                            manualLosses = 0,
                            manualBreakevens = 0,
                            manualGrossProfitPaise = 0L,
                            manualGrossLossPaise = 0L,
                            manualFeesPaise = 0L,
                            manualNetPnlPaise = 0L,
                            manualMaxDrawdownPaise = 0L
                        )
                    )
                }
            }

            val withUuid = if (trade.uuid.isBlank()) trade.copy(uuid = UUID.randomUUID().toString()) else trade
            val id = if (withUuid.id == 0L) {
                db.tradeDao().insert(withUuid)
            } else {
                db.tradeDao().update(withUuid)
                withUuid.id
            }

            if (!withUuid.isTemplate) {
                val settings = db.settingsDao().getSettings() ?: SettingsEntity()
                db.settingsDao().upsert(
                    settings.copy(
                        lastInstrument = withUuid.instrument.ifBlank { settings.lastInstrument },
                        lastSetup = withUuid.setupName.ifBlank { settings.lastSetup },
                        lastQuantity = withUuid.quantity?.takeIf { it > 0L } ?: settings.lastQuantity,
                        lastCaptureMode = withUuid.entryMode,
                        defaultTradeMode = withUuid.tradeMode
                    )
                )
            }
            Result.success(id)
        }
    }

    suspend fun restoreTrade(trade: TradeEntity): Long {
        val db = activeDb()
        return db.tradeDao().insert(trade.copy(id = 0L))
    }

    suspend fun getTradeLinkedData(tradeId: Long): LinkedDataSummary {
        val db = activeDb()
        return LinkedDataSummary(
            linkedTrades = 0,
            linkedJournals = db.journalDao().countLinkedToTrade(tradeId),
            linkedVoiceNotes = db.voiceNoteDao().countLinkedToTrade(tradeId)
        )
    }

    suspend fun deleteTrade(trade: TradeEntity, purgeMedia: Boolean = true) {
        val db = activeDb()
        db.withTransaction {
            db.journalDao().unlinkTrade(trade.id)
            db.voiceNoteDao().unlinkTrade(trade.id)
            db.opportunityDao().unlinkTrade(trade.id)
            db.tradeDao().delete(trade)
        }
        if (purgeMedia) {
            cleanupOrphanedMedia()
        }
    }

    // --- Playbook / Setup Models & Versioning ---

    suspend fun saveSetupWithVersion(
        setup: SetupModelEntity,
        changeSummary: String = ""
    ): Long {
        val db = activeDb()
        return db.withTransaction {
            val now = System.currentTimeMillis()
            val preparedUuid = if (setup.uuid.isBlank()) setup.copy(uuid = UUID.randomUUID().toString()) else setup
            val savedId: Long
            val nextVersion: Int
            if (preparedUuid.id == 0L) {
                nextVersion = 1
                savedId = db.setupModelDao().insert(
                    preparedUuid.copy(currentVersion = 1, createdAtMs = now, updatedAtMs = now)
                )
            } else {
                val prev = db.setupModelDao().getById(preparedUuid.id)
                nextVersion = (prev?.currentVersion ?: preparedUuid.currentVersion) + 1
                savedId = preparedUuid.id
                db.setupModelDao().update(
                    preparedUuid.copy(currentVersion = nextVersion, updatedAtMs = now)
                )
            }
            val finalSetup = preparedUuid.copy(id = savedId, currentVersion = nextVersion, updatedAtMs = now)
            db.setupVersionDao().insert(
                SetupVersionEntity(
                    setupId = savedId,
                    versionNumber = nextVersion,
                    title = finalSetup.title,
                    snapshotJson = workspaceEntityJson.encodeToString(finalSetup),
                    changeSummary = changeSummary.ifBlank { if (nextVersion == 1) "Initial definition" else "Updated playbook v$nextVersion" },
                    createdAtMs = now
                )
            )
            savedId
        }
    }

    suspend fun toggleSetupFlag(setup: SetupModelEntity, pin: Boolean? = null, fav: Boolean? = null) {
        activeDb().setupModelDao().update(
            setup.copy(
                isPinned = pin ?: setup.isPinned,
                isFavourite = fav ?: setup.isFavourite,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun cloneSetup(source: SetupModelEntity): Long {
        val copyTitle = "${source.title} (Copy)"
        return saveSetupWithVersion(
            source.copy(
                id = 0L,
                uuid = UUID.randomUUID().toString(),
                title = copyTitle,
                currentVersion = 1,
                isPinned = false
            ),
            changeSummary = "Cloned from '${source.title}' v${source.currentVersion}"
        )
    }

    suspend fun getVersionsForSetup(setupId: Long): List<SetupVersionEntity> =
        activeDb().setupVersionDao().getForSetup(setupId)

    suspend fun deleteSetupModel(setup: SetupModelEntity) {
        activeDb().setupModelDao().delete(setup)
        cleanupOrphanedMedia()
    }

    // --- References & Research Experiments ---

    suspend fun saveReferenceItem(item: ReferenceItemEntity): Long {
        val now = System.currentTimeMillis()
        val prepared = item.copy(
            uuid = item.uuid.ifBlank { UUID.randomUUID().toString() },
            updatedAtMs = now
        )
        return activeDb().referenceItemDao().insert(prepared)
    }

    suspend fun deleteReferenceItem(item: ReferenceItemEntity) {
        activeDb().referenceItemDao().delete(item)
        cleanupOrphanedMedia()
    }

    suspend fun saveExperiment(exp: ResearchExperimentEntity): Long {
        val now = System.currentTimeMillis()
        val prepared = exp.copy(
            uuid = exp.uuid.ifBlank { UUID.randomUUID().toString() },
            updatedAtMs = now
        )
        return activeDb().researchExperimentDao().insert(prepared)
    }

    suspend fun deleteExperiment(exp: ResearchExperimentEntity) {
        activeDb().researchExperimentDao().delete(exp)
    }

    // --- Opportunities & Media Annotations ---

    suspend fun saveOpportunity(opp: OpportunityEntity): Long {
        val prepared = opp.copy(uuid = opp.uuid.ifBlank { UUID.randomUUID().toString() })
        return activeDb().opportunityDao().insert(prepared)
    }

    suspend fun deleteOpportunity(opp: OpportunityEntity) {
        activeDb().opportunityDao().delete(opp)
        cleanupOrphanedMedia()
    }

    suspend fun saveMediaAnnotation(annotation: MediaAnnotationEntity) {
        val db = activeDb()
        val existing = db.mediaAnnotationDao().getByPath(annotation.mediaPath)
        db.mediaAnnotationDao().upsert(
            annotation.copy(
                id = existing?.id ?: 0L,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun getMediaAnnotation(mediaPath: String): MediaAnnotationEntity? =
        activeDb().mediaAnnotationDao().getByPath(mediaPath)

    // --- Presets, Rules, Daily Plan, Saved Filters ---

    suspend fun saveInstrumentPreset(preset: InstrumentPresetEntity): Long =
        activeDb().instrumentPresetDao().upsert(preset)

    suspend fun deleteInstrumentPreset(preset: InstrumentPresetEntity) =
        activeDb().instrumentPresetDao().delete(preset)

    suspend fun saveCalculatorPreset(preset: CalculatorPresetEntity): Long =
        activeDb().calculatorPresetDao().upsert(preset.copy(updatedAtMs = System.currentTimeMillis()))

    suspend fun deleteCalculatorPreset(preset: CalculatorPresetEntity) =
        activeDb().calculatorPresetDao().delete(preset)

    suspend fun saveTradingRule(rule: TradingRuleEntity): Long {
        val db = activeDb()
        return db.withTransaction {
            val id = db.tradingRuleDao().upsert(rule)
            val settings = db.settingsDao().getSettings() ?: SettingsEntity()
            when (rule.ruleType) {
                TradingRuleEntity.TYPE_MAX_TRADES_DAY -> {
                    val v = (rule.numericValue ?: settings.maxTradesPerDay.toDouble()).toInt().coerceAtLeast(0)
                    db.settingsDao().upsert(settings.copy(maxTradesPerDay = if (rule.isActive) v else 0))
                }
                TradingRuleEntity.TYPE_KILL_SWITCH_LOSSES -> {
                    val v = (rule.numericValue ?: 1.0).toInt().coerceAtLeast(1)
                    db.settingsDao().upsert(
                        settings.copy(
                            stopAfterFirstLoss = rule.isActive && v <= 1,
                            killSwitchMaxLosses = if (rule.isActive) v else 0
                        )
                    )
                }
                TradingRuleEntity.TYPE_MIN_PLANNED_RR -> {
                    val v = (rule.numericValue ?: settings.minPlannedRr).coerceAtLeast(0.0)
                    db.settingsDao().upsert(settings.copy(minPlannedRr = if (rule.isActive) v else 0.0))
                }
            }
            id
        }
    }

    suspend fun deleteTradingRule(rule: TradingRuleEntity) =
        activeDb().tradingRuleDao().delete(rule)

    suspend fun saveDailyPlan(plan: DailyPlanEntity): Long {
        val db = activeDb()
        val existing = db.dailyPlanDao().getForDateAndMode(plan.dateIso, plan.tradeMode)
        val merged = if (existing != null && plan.id == 0L) plan.copy(id = existing.id, uuid = existing.uuid) else plan
        return db.dailyPlanDao().upsert(merged.copy(updatedAtMs = System.currentTimeMillis()))
    }

    suspend fun saveSavedFilter(filter: SavedFilterEntity): Long =
        activeDb().savedFilterDao().upsert(filter)

    suspend fun deleteSavedFilter(filter: SavedFilterEntity) =
        activeDb().savedFilterDao().delete(filter)

    // --- Journal & Voice Notes ---

    suspend fun saveJournalEntry(entry: JournalEntryEntity): Long {
        val db = activeDb()
        val prepared = if (entry.uuid.isBlank()) entry.copy(uuid = UUID.randomUUID().toString()) else entry
        return if (prepared.id == 0L) {
            db.journalDao().insert(prepared)
        } else {
            db.journalDao().update(prepared)
            prepared.id
        }
    }

    suspend fun deleteJournalEntry(entry: JournalEntryEntity) {
        activeDb().journalDao().delete(entry)
        cleanupOrphanedMedia()
    }

    suspend fun saveVoiceNote(note: VoiceNoteEntity): Long {
        val db = activeDb()
        val prepared = if (note.uuid.isBlank()) note.copy(uuid = UUID.randomUUID().toString()) else note
        return if (prepared.id == 0L) {
            db.voiceNoteDao().insert(prepared)
        } else {
            db.voiceNoteDao().update(prepared)
            prepared.id
        }
    }

    suspend fun renameVoiceNote(note: VoiceNoteEntity, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isNotEmpty()) {
            activeDb().voiceNoteDao().update(note.copy(title = trimmed))
        }
    }

    suspend fun deleteVoiceNote(note: VoiceNoteEntity) {
        activeDb().voiceNoteDao().delete(note)
        mediaStoreHelper.deleteMediaFile(note.filePath)
    }

    // --- Legacy Datasets, Milestones, Strategies, Mistakes, Weekly Reviews ---

    suspend fun saveMilestone(milestone: MilestoneEntity) = activeDb().milestoneDao().insert(milestone).let {}
    suspend fun deleteMilestone(milestone: MilestoneEntity) = activeDb().milestoneDao().delete(milestone)
    suspend fun saveDataset(dataset: DatasetEntity) = activeDb().datasetDao().insert(dataset).let {}
    suspend fun deleteDataset(dataset: DatasetEntity) = activeDb().datasetDao().delete(dataset)
    suspend fun saveStrategy(strategy: StrategyEntity) = activeDb().strategyDao().insert(strategy).let {}
    suspend fun deleteStrategy(strategy: StrategyEntity) = activeDb().strategyDao().delete(strategy)

    suspend fun upsertMistakeTagMeta(meta: MistakeTagMetaEntity) {
        val db = activeDb()
        db.withTransaction {
            db.mistakeTagMetaDao().upsert(meta)
            val settings = db.settingsDao().getSettings() ?: SettingsEntity()
            if (meta.name.isNotBlank() && meta.name !in settings.mistakeTags) {
                db.settingsDao().upsert(
                    settings.copy(mistakeTagsJson = JsonListCodec.encodeStringList(settings.mistakeTags + meta.name))
                )
            }
        }
    }

    suspend fun deleteMistakeTagMeta(meta: MistakeTagMetaEntity) {
        val db = activeDb()
        db.withTransaction {
            db.mistakeTagMetaDao().delete(meta)
            val settings = db.settingsDao().getSettings() ?: SettingsEntity()
            if (meta.name in settings.mistakeTags) {
                db.settingsDao().upsert(
                    settings.copy(mistakeTagsJson = JsonListCodec.encodeStringList(settings.mistakeTags.filterNot { it == meta.name }))
                )
            }
        }
    }

    suspend fun generateAndSaveWeeklyReview(): WeeklyReviewEntity {
        val db = activeDb()
        val settings = db.settingsDao().getSettings() ?: SettingsEntity()
        val cycles = db.cycleDao().getAllCyclesAsc()
        val trades = db.tradeDao().getAllTradesAsc()
        val sessions = db.sessionDao().observeAllSessions().first()
        val report = AnalyticsEngine.generateRuleBasedWeeklyReview(settings, cycles, trades, sessions)
        val existing = db.weeklyReviewDao().getByWeekStart(report.weekStartIso)
        val finalReport = if (existing != null) report.copy(id = existing.id) else report
        val id = db.weeklyReviewDao().upsert(finalReport)
        return finalReport.copy(id = id)
    }

    suspend fun getDraft(key: String): String? = activeDb().draftDao().getDraft(key)?.payloadJson
    suspend fun saveDraft(key: String, payloadJson: String) =
        activeDb().draftDao().upsert(DraftEntity(key = key, payloadJson = payloadJson, updatedAtMs = System.currentTimeMillis()))
    suspend fun clearDraft(key: String) = activeDb().draftDao().deleteByKey(key)

    /**
     * Collects all referenced media paths across every table before purging orphaned files.
     * Guarantees shared deduplicated images or still-linked files are never deleted prematurely.
     */
    suspend fun cleanupOrphanedMedia(): Int {
        val db = activeDb()
        val refs = linkedSetOf<String>()
        db.cycleDao().getAllCyclesAsc().forEach { refs.addAll(it.screenshotPaths) }
        db.tradeDao().getAllTradesAsc().forEach { refs.addAll(it.screenshotPaths) }
        db.tradeDao().observeTemplates().first().forEach { refs.addAll(it.screenshotPaths) }
        db.journalDao().getAllEntriesAsc().forEach { j ->
            refs.addAll(j.photoPaths)
            j.attachments().forEach { if (it.path.isNotBlank()) refs.add(it.path) }
        }
        db.voiceNoteDao().getAllVoiceNotesAsc().forEach { if (it.filePath.isNotBlank()) refs.add(it.filePath) }
        db.setupModelDao().getAll().forEach { s ->
            refs.addAll(s.idealExamplePaths)
            refs.addAll(s.failedExamplePaths)
        }
        db.referenceItemDao().getAll().forEach { r ->
            if (r.uriOrPath.startsWith("media/")) refs.add(r.uriOrPath)
        }
        db.opportunityDao().getAll().forEach { refs.addAll(it.screenshotPaths) }
        return mediaStoreHelper.cleanupUnreferencedMedia(refs)
    }

    fun computeStorageUsage(context: Context): StorageUsageInfo {
        val liveDbFile = context.getDatabasePath("backtest_journal.db")
        val dbBytes = if (liveDbFile.exists()) liveDbFile.length() else 0L

        val images = mediaStoreHelper.imagesDir().listFiles()?.toList().orEmpty().filter { it.isFile }
        val audio = mediaStoreHelper.audioDir().listFiles()?.toList().orEmpty().filter { it.isFile }
        val docs = mediaStoreHelper.docsDir().listFiles()?.toList().orEmpty().filter { it.isFile }
        val safetyDir = File(context.filesDir, "safety_backups")
        val safetyBytes = safetyDir.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L

        return StorageUsageInfo(
            databaseBytes = dbBytes,
            imagesBytes = images.sumOf { it.length() },
            imageCount = images.size,
            audioBytes = audio.sumOf { it.length() },
            audioCount = audio.size,
            docsBytes = docs.sumOf { it.length() },
            docsCount = docs.size,
            safetyBackupBytes = safetyBytes
        )
    }

    suspend fun resetAllLiveData() {
        liveDb.withTransaction {
            liveDb.savedFilterDao().deleteAll()
            liveDb.dailyPlanDao().deleteAll()
            liveDb.tradingRuleDao().deleteAll()
            liveDb.calculatorPresetDao().deleteAll()
            liveDb.instrumentPresetDao().deleteAll()
            liveDb.mediaAnnotationDao().deleteAll()
            liveDb.opportunityDao().deleteAll()
            liveDb.researchExperimentDao().deleteAll()
            liveDb.referenceItemDao().deleteAll()
            liveDb.setupVersionDao().deleteAll()
            liveDb.setupModelDao().deleteAll()
            liveDb.weeklyReviewDao().deleteAll()
            liveDb.mistakeTagMetaDao().deleteAll()
            liveDb.strategyDao().deleteAll()
            liveDb.datasetDao().deleteAll()
            liveDb.milestoneDao().deleteAll()
            liveDb.draftDao().deleteAll()
            liveDb.voiceNoteDao().deleteAll()
            liveDb.journalDao().deleteAll()
            liveDb.sessionDao().deleteAll()
            liveDb.tradeDao().deleteAll()
            liveDb.cycleDao().deleteAll()
            liveDb.settingsDao().upsert(SettingsEntity())
        }
        prefs.setActiveSessionRecovery(0L, 0L)
        prefs.setLastDisciplineShownDate("")
        mediaStoreHelper.deleteAllMedia()
        ensureDefaultSettings()
    }
}
