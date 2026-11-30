package com.example.data

import android.content.Context
import androidx.room.withTransaction
import com.example.data.local.BacktestDatabase
import com.example.data.local.BacktestSessionEntity
import com.example.data.local.CycleEntity
import com.example.data.local.DatasetEntity
import com.example.data.local.DraftEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.JsonListCodec
import com.example.data.local.MilestoneEntity
import com.example.data.local.MistakeTagMetaEntity
import com.example.data.local.MonthProgressRecord
import com.example.data.local.SettingsEntity
import com.example.data.local.StrategyEntity
import com.example.data.local.TradeEntity
import com.example.data.local.UserPreferencesStore
import com.example.data.local.VoiceNoteEntity
import com.example.data.local.WeeklyReviewEntity
import com.example.domain.AnalyticsEngine
import com.example.domain.IstDateUtils
import com.example.media.MediaStoreHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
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
    val safetyBackupBytes: Long
) {
    val totalBytes: Long get() = databaseBytes + imagesBytes + audioBytes + safetyBackupBytes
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

    suspend fun ensureDefaultSettings() {
        val db = liveDb
        if (db.settingsDao().getSettings() == null) {
            db.settingsDao().upsert(SettingsEntity())
        }
        if (db.milestoneDao().getAll().isEmpty()) {
            db.milestoneDao().insert(
                MilestoneEntity(
                    title = "Complete Cycle 1",
                    targetCycleNumber = 1,
                    targetDateIso = "2026-12-01",
                    isDefault = true
                )
            )
        }
        if (db.datasetDao().getAll().isEmpty()) {
            db.datasetDao().insert(
                DatasetEntity(
                    name = "May–Nov Replay Dataset",
                    startDateIso = "2026-05-01",
                    endDateIso = "2026-11-30",
                    monthsJson = JsonListCodec.encodeStringList(SettingsEntity.DEFAULT_MONTHS),
                    defaultInstrument = "NIFTY"
                )
            )
        }
        if (db.strategyDao().getAll().isEmpty()) {
            db.strategyDao().insert(
                StrategyEntity(
                    name = "Order Flow & Price Action",
                    version = "v1.0",
                    description = "Primary discretionary backtesting playbook"
                )
            )
        }
        if (db.mistakeTagMetaDao().getAll().isEmpty()) {
            SettingsEntity.DEFAULT_MISTAKE_TAGS.forEach { tag ->
                val category = when {
                    tag.contains("Revenge") || tag.contains("FOMO") || tag.contains("Emotional") || tag.contains("Patience") || tag.contains("Hesitation") || tag.contains("Focus") -> "PSYCHOLOGY"
                    tag.contains("Stop") || tag.contains("Sizing") || tag.contains("Risk") -> "RISK"
                    tag.contains("Kill-switch") || tag.contains("Rules") || tag.contains("Overtrading") -> "DISCIPLINE"
                    else -> "TECHNICAL"
                }
                val severity = when {
                    tag.contains("Kill-switch") || tag.contains("Moved Stop") || tag.contains("Ignored Stop") || tag.contains("Revenge") -> "CRITICAL"
                    tag.contains("FOMO") || tag.contains("Overtrading") || tag.contains("Broke Trading") -> "HIGH"
                    else -> "MEDIUM"
                }
                db.mistakeTagMetaDao().insertIgnore(
                    MistakeTagMetaEntity(
                        name = tag,
                        category = category,
                        severity = severity,
                        colorHex = if (severity == "CRITICAL") "#EF4444" else if (severity == "HIGH") "#F59E0B" else "#38BDF8",
                        isDefault = true
                    )
                )
            }
        }
    }

    suspend fun saveSettings(settings: SettingsEntity) {
        val db = activeDb()
        db.settingsDao().upsert(settings.copy(id = 1))
    }

    suspend fun startNewCycle(
        datasetName: String? = null,
        strategyName: String? = null,
        strategyVersion: String = "v1.0",
        startingCapitalPaise: Long = 10_000_000L,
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
                ?: "May–Nov Replay Dataset"
            val resolvedStrategy = strategyName?.takeIf { it.isNotBlank() }
                ?: settings.strategies.firstOrNull()
                ?: "Order Flow & Price Action"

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
                startingCapitalPaise = startingCapitalPaise.coerceAtLeast(100_00L),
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
            val useManual = loggedTradeCount == 0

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

            // Mark reached milestones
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
            val useManual = loggedTradeCount == 0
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
        val db = activeDb()
        db.cycleDao().update(cycle.copy(archived = !cycle.archived))
    }

    suspend fun getCycleLinkedData(cycleId: Long): LinkedDataSummary {
        val db = activeDb()
        return LinkedDataSummary(
            linkedTrades = db.tradeDao().countForCycle(cycleId),
            linkedJournals = db.journalDao().countLinkedToCycle(cycleId),
            linkedVoiceNotes = db.voiceNoteDao().countLinkedToCycle(cycleId)
        )
    }

    suspend fun deleteCycle(cycle: CycleEntity, deleteLinkedMediaAndNotes: Boolean = false) {
        val db = activeDb()
        val trades = db.tradeDao().getTradesForCycle(cycle.id)
        db.withTransaction {
            if (deleteLinkedMediaAndNotes) {
                val linkedJournals = db.journalDao().getAllEntriesAsc().filter { it.linkedCycleId == cycle.id }
                linkedJournals.forEach { j ->
                    j.photoPaths.forEach { mediaStoreHelper.deleteMediaFile(it) }
                    db.journalDao().delete(j)
                }
                val linkedNotes = db.voiceNoteDao().getAllVoiceNotesAsc().filter { it.linkedCycleId == cycle.id }
                linkedNotes.forEach { n ->
                    mediaStoreHelper.deleteMediaFile(n.filePath)
                    db.voiceNoteDao().delete(n)
                }
            } else {
                db.journalDao().unlinkCycle(cycle.id)
                db.voiceNoteDao().unlinkCycle(cycle.id)
            }
            trades.forEach { t ->
                db.journalDao().unlinkTrade(t.id)
                db.voiceNoteDao().unlinkTrade(t.id)
            }
            db.tradeDao().deleteForCycle(cycle.id)
            db.cycleDao().delete(cycle)
        }
        trades.forEach { t ->
            t.screenshotPaths.forEach { mediaStoreHelper.deleteMediaFile(it) }
        }
        if (prefs.getSnapshot().activeCycleRecoveryId == cycle.id) {
            prefs.setActiveSessionRecovery(0L, 0L)
        }
    }

    suspend fun saveTrade(trade: TradeEntity, allowDuplicate: Boolean = false): Result<Long> {
        val db = activeDb()
        return db.withTransaction {
            if (trade.id == 0L && !trade.isTemplate && !allowDuplicate) {
                val duplicate = db.tradeDao().findRecentDuplicate(
                    cycleId = trade.cycleId,
                    historicalDateIso = trade.historicalDateIso,
                    direction = trade.direction,
                    entryPaise = trade.entryPaise,
                    stopPaise = trade.stopPaise,
                    exitPaise = trade.exitPaise,
                    quantity = trade.quantity,
                    sinceMs = System.currentTimeMillis() - 60_000L
                )
                if (duplicate != null) {
                    return@withTransaction Result.failure(
                        IllegalStateException("Identical trade was just logged moments ago.")
                    )
                }
            }

            if (!trade.isTemplate) {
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
                        lastQuantity = if (withUuid.quantity > 0L) withUuid.quantity else settings.lastQuantity
                    )
                )
            }
            Result.success(id)
        }
    }

    suspend fun getTradeLinkedData(tradeId: Long): LinkedDataSummary {
        val db = activeDb()
        return LinkedDataSummary(
            linkedTrades = 0,
            linkedJournals = db.journalDao().countLinkedToTrade(tradeId),
            linkedVoiceNotes = db.voiceNoteDao().countLinkedToTrade(tradeId)
        )
    }

    suspend fun deleteTrade(trade: TradeEntity) {
        val db = activeDb()
        db.withTransaction {
            db.journalDao().unlinkTrade(trade.id)
            db.voiceNoteDao().unlinkTrade(trade.id)
            db.tradeDao().delete(trade)
        }
        trade.screenshotPaths.forEach { mediaStoreHelper.deleteMediaFile(it) }
    }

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
        val db = activeDb()
        db.journalDao().delete(entry)
        entry.photoPaths.forEach { mediaStoreHelper.deleteMediaFile(it) }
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
        val db = activeDb()
        val trimmed = newTitle.trim()
        if (trimmed.isNotEmpty()) {
            db.voiceNoteDao().update(note.copy(title = trimmed))
        }
    }

    suspend fun deleteVoiceNote(note: VoiceNoteEntity) {
        val db = activeDb()
        db.voiceNoteDao().delete(note)
        mediaStoreHelper.deleteMediaFile(note.filePath)
    }

    suspend fun saveMilestone(milestone: MilestoneEntity) {
        activeDb().milestoneDao().insert(milestone)
    }

    suspend fun deleteMilestone(milestone: MilestoneEntity) {
        activeDb().milestoneDao().delete(milestone)
    }

    suspend fun saveDataset(dataset: DatasetEntity) {
        activeDb().datasetDao().insert(dataset)
    }

    suspend fun deleteDataset(dataset: DatasetEntity) {
        activeDb().datasetDao().delete(dataset)
    }

    suspend fun saveStrategy(strategy: StrategyEntity) {
        activeDb().strategyDao().insert(strategy)
    }

    suspend fun deleteStrategy(strategy: StrategyEntity) {
        activeDb().strategyDao().delete(strategy)
    }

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

    suspend fun saveDraft(key: String, payloadJson: String) {
        activeDb().draftDao().upsert(DraftEntity(key = key, payloadJson = payloadJson, updatedAtMs = System.currentTimeMillis()))
    }

    suspend fun clearDraft(key: String) {
        activeDb().draftDao().deleteByKey(key)
    }

    fun computeStorageUsage(context: Context): StorageUsageInfo {
        val liveDbFile = context.getDatabasePath("backtest_journal.db")
        val dbBytes = if (liveDbFile.exists()) liveDbFile.length() else 0L

        val images = mediaStoreHelper.imagesDir().listFiles()?.toList().orEmpty().filter { it.isFile }
        val audio = mediaStoreHelper.audioDir().listFiles()?.toList().orEmpty().filter { it.isFile }
        val safetyDir = File(context.filesDir, "safety_backups")
        val safetyBytes = safetyDir.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L

        return StorageUsageInfo(
            databaseBytes = dbBytes,
            imagesBytes = images.sumOf { it.length() },
            imageCount = images.size,
            audioBytes = audio.sumOf { it.length() },
            audioCount = audio.size,
            safetyBackupBytes = safetyBytes
        )
    }

    suspend fun resetAllLiveData() {
        liveDb.withTransaction {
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
        mediaStoreHelper.deleteAllMedia()
        ensureDefaultSettings()
    }
}
