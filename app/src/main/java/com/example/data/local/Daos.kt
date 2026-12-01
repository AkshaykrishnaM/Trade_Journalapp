package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SettingsDao {
    @Query("SELECT * FROM settings WHERE id = 1")
    fun observeSettings(): Flow<SettingsEntity?>

    @Query("SELECT * FROM settings WHERE id = 1")
    suspend fun getSettings(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: SettingsEntity)
}

@Dao
interface CycleDao {
    @Query("SELECT * FROM cycles ORDER BY cycleNumber DESC, id DESC")
    fun observeAllCycles(): Flow<List<CycleEntity>>

    @Query("SELECT * FROM cycles ORDER BY cycleNumber ASC, id ASC")
    suspend fun getAllCyclesAsc(): List<CycleEntity>

    @Query("SELECT * FROM cycles WHERE status IN ('ACTIVE', 'PAUSED') ORDER BY id DESC LIMIT 1")
    suspend fun getOpenCycle(): CycleEntity?

    @Query("SELECT * FROM cycles WHERE id = :id")
    suspend fun getById(id: Long): CycleEntity?

    @Query("SELECT COALESCE(MAX(cycleNumber), 0) FROM cycles")
    suspend fun getMaxCycleNumber(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(cycle: CycleEntity): Long

    @Update
    suspend fun update(cycle: CycleEntity)

    @Delete
    suspend fun delete(cycle: CycleEntity)

    @Query("DELETE FROM cycles")
    suspend fun deleteAll()
}

@Dao
interface BacktestSessionDao {
    @Query("SELECT * FROM backtest_sessions ORDER BY startedAtMs DESC")
    fun observeAllSessions(): Flow<List<BacktestSessionEntity>>

    @Query("SELECT * FROM backtest_sessions WHERE cycleId = :cycleId ORDER BY startedAtMs DESC")
    suspend fun getSessionsForCycle(cycleId: Long): List<BacktestSessionEntity>

    @Query("SELECT * FROM backtest_sessions WHERE endedAtMs IS NULL ORDER BY startedAtMs DESC LIMIT 1")
    suspend fun getOpenSession(): BacktestSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: BacktestSessionEntity): Long

    @Update
    suspend fun update(session: BacktestSessionEntity)

    @Query("DELETE FROM backtest_sessions")
    suspend fun deleteAll()
}

@Dao
interface TradeDao {
    @Query("SELECT * FROM trades WHERE isTemplate = 0 ORDER BY historicalDateIso DESC, createdAtMs DESC")
    fun observeAllTrades(): Flow<List<TradeEntity>>

    @Query("SELECT * FROM trades WHERE isTemplate = 1 ORDER BY templateName ASC, createdAtMs DESC")
    fun observeTemplates(): Flow<List<TradeEntity>>

    @Query("SELECT * FROM trades WHERE isTemplate = 0 ORDER BY createdAtMs ASC")
    suspend fun getAllTradesAsc(): List<TradeEntity>

    @Query("SELECT * FROM trades WHERE cycleId = :cycleId AND isTemplate = 0 ORDER BY historicalDateIso ASC, createdAtMs ASC")
    suspend fun getTradesForCycle(cycleId: Long): List<TradeEntity>

    @Query("SELECT COUNT(*) FROM trades WHERE cycleId = :cycleId AND isTemplate = 0")
    suspend fun countForCycle(cycleId: Long): Int

    @Query("SELECT * FROM trades WHERE id = :id")
    suspend fun getById(id: Long): TradeEntity?

    @Query(
        """
        SELECT * FROM trades
        WHERE isTemplate = 0
          AND tradeMode = :tradeMode
          AND entryMode = :entryMode
          AND ((cycleId IS NULL AND :cycleId IS NULL) OR cycleId = :cycleId)
          AND historicalDateIso = :historicalDateIso
          AND direction = :direction
          AND COALESCE(rMultiple, -999999.0) = COALESCE(:rMultiple, -999999.0)
          AND COALESCE(entryPaise, -1) = COALESCE(:entryPaise, -1)
          AND COALESCE(exitPaise, -1) = COALESCE(:exitPaise, -1)
          AND createdAtMs >= :sinceMs
        LIMIT 1
        """
    )
    suspend fun findRecentDuplicate(
        tradeMode: String,
        entryMode: String,
        cycleId: Long?,
        historicalDateIso: String,
        direction: String,
        rMultiple: Double?,
        entryPaise: Long?,
        exitPaise: Long?,
        sinceMs: Long
    ): TradeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(trade: TradeEntity): Long

    @Update
    suspend fun update(trade: TradeEntity)

    @Delete
    suspend fun delete(trade: TradeEntity)

    @Query("UPDATE trades SET cycleId = NULL WHERE cycleId = :cycleId")
    suspend fun unlinkCycle(cycleId: Long)

    @Query("DELETE FROM trades WHERE cycleId = :cycleId")
    suspend fun deleteForCycle(cycleId: Long)

    @Query("DELETE FROM trades")
    suspend fun deleteAll()
}

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_entries ORDER BY isPinned DESC, dateIso DESC, updatedAtMs DESC")
    fun observeAllEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries ORDER BY createdAtMs ASC")
    suspend fun getAllEntriesAsc(): List<JournalEntryEntity>

    @Query("SELECT COUNT(*) FROM journal_entries WHERE linkedCycleId = :cycleId")
    suspend fun countLinkedToCycle(cycleId: Long): Int

    @Query("SELECT COUNT(*) FROM journal_entries WHERE linkedTradeId = :tradeId")
    suspend fun countLinkedToTrade(tradeId: Long): Int

    @Query("UPDATE journal_entries SET linkedCycleId = NULL WHERE linkedCycleId = :cycleId")
    suspend fun unlinkCycle(cycleId: Long)

    @Query("UPDATE journal_entries SET linkedTradeId = NULL WHERE linkedTradeId = :tradeId")
    suspend fun unlinkTrade(tradeId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: JournalEntryEntity): Long

    @Update
    suspend fun update(entry: JournalEntryEntity)

    @Delete
    suspend fun delete(entry: JournalEntryEntity)

    @Query("DELETE FROM journal_entries")
    suspend fun deleteAll()
}

@Dao
interface VoiceNoteDao {
    @Query("SELECT * FROM voice_notes ORDER BY createdAtMs DESC")
    fun observeAllVoiceNotes(): Flow<List<VoiceNoteEntity>>

    @Query("SELECT * FROM voice_notes ORDER BY createdAtMs ASC")
    suspend fun getAllVoiceNotesAsc(): List<VoiceNoteEntity>

    @Query("SELECT COUNT(*) FROM voice_notes WHERE linkedCycleId = :cycleId")
    suspend fun countLinkedToCycle(cycleId: Long): Int

    @Query("SELECT COUNT(*) FROM voice_notes WHERE linkedTradeId = :tradeId")
    suspend fun countLinkedToTrade(tradeId: Long): Int

    @Query("UPDATE voice_notes SET linkedCycleId = NULL WHERE linkedCycleId = :cycleId")
    suspend fun unlinkCycle(cycleId: Long)

    @Query("UPDATE voice_notes SET linkedTradeId = NULL WHERE linkedTradeId = :tradeId")
    suspend fun unlinkTrade(tradeId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: VoiceNoteEntity): Long

    @Update
    suspend fun update(note: VoiceNoteEntity)

    @Delete
    suspend fun delete(note: VoiceNoteEntity)

    @Query("DELETE FROM voice_notes")
    suspend fun deleteAll()
}

@Dao
interface DraftDao {
    @Query("SELECT * FROM drafts WHERE `key` = :key")
    fun observeDraft(key: String): Flow<DraftEntity?>

    @Query("SELECT * FROM drafts WHERE `key` = :key")
    suspend fun getDraft(key: String): DraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(draft: DraftEntity)

    @Query("DELETE FROM drafts WHERE `key` = :key")
    suspend fun deleteByKey(key: String)

    @Query("DELETE FROM drafts")
    suspend fun deleteAll()
}

@Dao
interface MilestoneDao {
    @Query("SELECT * FROM milestones ORDER BY targetCycleNumber ASC, targetDateIso ASC")
    fun observeAll(): Flow<List<MilestoneEntity>>

    @Query("SELECT * FROM milestones ORDER BY targetCycleNumber ASC")
    suspend fun getAll(): List<MilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(milestone: MilestoneEntity): Long

    @Update
    suspend fun update(milestone: MilestoneEntity)

    @Delete
    suspend fun delete(milestone: MilestoneEntity)

    @Query("DELETE FROM milestones")
    suspend fun deleteAll()
}

@Dao
interface DatasetDao {
    @Query("SELECT * FROM datasets ORDER BY id ASC")
    fun observeAll(): Flow<List<DatasetEntity>>

    @Query("SELECT * FROM datasets ORDER BY id ASC")
    suspend fun getAll(): List<DatasetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(dataset: DatasetEntity): Long

    @Update
    suspend fun update(dataset: DatasetEntity)

    @Delete
    suspend fun delete(dataset: DatasetEntity)

    @Query("DELETE FROM datasets")
    suspend fun deleteAll()
}

@Dao
interface StrategyDao {
    @Query("SELECT * FROM strategies ORDER BY id ASC")
    fun observeAll(): Flow<List<StrategyEntity>>

    @Query("SELECT * FROM strategies ORDER BY id ASC")
    suspend fun getAll(): List<StrategyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(strategy: StrategyEntity): Long

    @Update
    suspend fun update(strategy: StrategyEntity)

    @Delete
    suspend fun delete(strategy: StrategyEntity)

    @Query("DELETE FROM strategies")
    suspend fun deleteAll()
}

@Dao
interface MistakeTagMetaDao {
    @Query("SELECT * FROM mistake_tags ORDER BY id ASC")
    fun observeAll(): Flow<List<MistakeTagMetaEntity>>

    @Query("SELECT * FROM mistake_tags ORDER BY id ASC")
    suspend fun getAll(): List<MistakeTagMetaEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(tag: MistakeTagMetaEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tag: MistakeTagMetaEntity): Long

    @Delete
    suspend fun delete(tag: MistakeTagMetaEntity)

    @Query("DELETE FROM mistake_tags")
    suspend fun deleteAll()
}

@Dao
interface WeeklyReviewDao {
    @Query("SELECT * FROM weekly_reviews ORDER BY weekStartIso DESC")
    fun observeAll(): Flow<List<WeeklyReviewEntity>>

    @Query("SELECT * FROM weekly_reviews WHERE weekStartIso = :weekStartIso LIMIT 1")
    suspend fun getByWeekStart(weekStartIso: String): WeeklyReviewEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(review: WeeklyReviewEntity): Long

    @Query("DELETE FROM weekly_reviews")
    suspend fun deleteAll()
}

// --- NEW v3 DAOs ---

@Dao
interface SetupModelDao {
    @Query("SELECT * FROM setup_models ORDER BY isPinned DESC, isFavourite DESC, updatedAtMs DESC")
    fun observeAll(): Flow<List<SetupModelEntity>>

    @Query("SELECT * FROM setup_models ORDER BY id ASC")
    suspend fun getAll(): List<SetupModelEntity>

    @Query("SELECT * FROM setup_models WHERE id = :id")
    suspend fun getById(id: Long): SetupModelEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(setup: SetupModelEntity): Long

    @Update
    suspend fun update(setup: SetupModelEntity)

    @Delete
    suspend fun delete(setup: SetupModelEntity)

    @Query("DELETE FROM setup_models")
    suspend fun deleteAll()
}

@Dao
interface SetupVersionDao {
    @Query("SELECT * FROM setup_versions ORDER BY setupId ASC, versionNumber DESC")
    fun observeAll(): Flow<List<SetupVersionEntity>>

    @Query("SELECT * FROM setup_versions WHERE setupId = :setupId ORDER BY versionNumber DESC")
    suspend fun getForSetup(setupId: Long): List<SetupVersionEntity>

    @Query("SELECT * FROM setup_versions ORDER BY setupId ASC, versionNumber ASC")
    suspend fun getAllAsc(): List<SetupVersionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(version: SetupVersionEntity): Long

    @Query("DELETE FROM setup_versions")
    suspend fun deleteAll()
}

@Dao
interface ReferenceItemDao {
    @Query("SELECT * FROM `references` ORDER BY isPinned DESC, isFavourite DESC, updatedAtMs DESC")
    fun observeAll(): Flow<List<ReferenceItemEntity>>

    @Query("SELECT * FROM `references` ORDER BY id ASC")
    suspend fun getAll(): List<ReferenceItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ReferenceItemEntity): Long

    @Update
    suspend fun update(item: ReferenceItemEntity)

    @Delete
    suspend fun delete(item: ReferenceItemEntity)

    @Query("DELETE FROM `references`")
    suspend fun deleteAll()
}

@Dao
interface ResearchExperimentDao {
    @Query("SELECT * FROM research_experiments ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<ResearchExperimentEntity>>

    @Query("SELECT * FROM research_experiments ORDER BY id ASC")
    suspend fun getAll(): List<ResearchExperimentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(exp: ResearchExperimentEntity): Long

    @Update
    suspend fun update(exp: ResearchExperimentEntity)

    @Delete
    suspend fun delete(exp: ResearchExperimentEntity)

    @Query("DELETE FROM research_experiments")
    suspend fun deleteAll()
}

@Dao
interface OpportunityDao {
    @Query("SELECT * FROM trade_opportunities ORDER BY historicalDateIso DESC, createdAtMs DESC")
    fun observeAll(): Flow<List<OpportunityEntity>>

    @Query("SELECT * FROM trade_opportunities ORDER BY createdAtMs ASC")
    suspend fun getAll(): List<OpportunityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(opp: OpportunityEntity): Long

    @Update
    suspend fun update(opp: OpportunityEntity)

    @Delete
    suspend fun delete(opp: OpportunityEntity)

    @Query("UPDATE trade_opportunities SET linkedTradeId = NULL WHERE linkedTradeId = :tradeId")
    suspend fun unlinkTrade(tradeId: Long)

    @Query("UPDATE trade_opportunities SET linkedCycleId = NULL WHERE linkedCycleId = :cycleId")
    suspend fun unlinkCycle(cycleId: Long)

    @Query("DELETE FROM trade_opportunities")
    suspend fun deleteAll()
}

@Dao
interface MediaAnnotationDao {
    @Query("SELECT * FROM media_annotations")
    fun observeAll(): Flow<List<MediaAnnotationEntity>>

    @Query("SELECT * FROM media_annotations")
    suspend fun getAll(): List<MediaAnnotationEntity>

    @Query("SELECT * FROM media_annotations WHERE mediaPath = :mediaPath LIMIT 1")
    suspend fun getByPath(mediaPath: String): MediaAnnotationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(annotation: MediaAnnotationEntity): Long

    @Query("DELETE FROM media_annotations WHERE mediaPath = :mediaPath")
    suspend fun deleteByPath(mediaPath: String)

    @Query("DELETE FROM media_annotations")
    suspend fun deleteAll()
}

@Dao
interface InstrumentPresetDao {
    @Query("SELECT * FROM instrument_presets ORDER BY symbol ASC")
    fun observeAll(): Flow<List<InstrumentPresetEntity>>

    @Query("SELECT * FROM instrument_presets ORDER BY symbol ASC")
    suspend fun getAll(): List<InstrumentPresetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(preset: InstrumentPresetEntity): Long

    @Delete
    suspend fun delete(preset: InstrumentPresetEntity)

    @Query("DELETE FROM instrument_presets")
    suspend fun deleteAll()
}

@Dao
interface CalculatorPresetDao {
    @Query("SELECT * FROM calculator_presets ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<CalculatorPresetEntity>>

    @Query("SELECT * FROM calculator_presets ORDER BY id ASC")
    suspend fun getAll(): List<CalculatorPresetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(preset: CalculatorPresetEntity): Long

    @Delete
    suspend fun delete(preset: CalculatorPresetEntity)

    @Query("DELETE FROM calculator_presets")
    suspend fun deleteAll()
}

@Dao
interface TradingRuleDao {
    @Query("SELECT * FROM trading_rules ORDER BY isActive DESC, isCritical DESC, id ASC")
    fun observeAll(): Flow<List<TradingRuleEntity>>

    @Query("SELECT * FROM trading_rules ORDER BY id ASC")
    suspend fun getAll(): List<TradingRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: TradingRuleEntity): Long

    @Delete
    suspend fun delete(rule: TradingRuleEntity)

    @Query("DELETE FROM trading_rules")
    suspend fun deleteAll()
}

@Dao
interface DailyPlanDao {
    @Query("SELECT * FROM daily_plans ORDER BY dateIso DESC, updatedAtMs DESC")
    fun observeAll(): Flow<List<DailyPlanEntity>>

    @Query("SELECT * FROM daily_plans ORDER BY dateIso ASC")
    suspend fun getAll(): List<DailyPlanEntity>

    @Query("SELECT * FROM daily_plans WHERE dateIso = :dateIso AND tradeMode = :tradeMode LIMIT 1")
    suspend fun getForDateAndMode(dateIso: String, tradeMode: String): DailyPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(plan: DailyPlanEntity): Long

    @Delete
    suspend fun delete(plan: DailyPlanEntity)

    @Query("DELETE FROM daily_plans")
    suspend fun deleteAll()
}

@Dao
interface SavedFilterDao {
    @Query("SELECT * FROM saved_filters ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<SavedFilterEntity>>

    @Query("SELECT * FROM saved_filters ORDER BY id ASC")
    suspend fun getAll(): List<SavedFilterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(filter: SavedFilterEntity): Long

    @Delete
    suspend fun delete(filter: SavedFilterEntity)

    @Query("DELETE FROM saved_filters")
    suspend fun deleteAll()
}
