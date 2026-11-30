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

    @Query(
        """
        SELECT * FROM trades
        WHERE isTemplate = 0
          AND cycleId = :cycleId
          AND historicalDateIso = :historicalDateIso
          AND direction = :direction
          AND entryPaise = :entryPaise
          AND stopPaise = :stopPaise
          AND exitPaise = :exitPaise
          AND quantity = :quantity
          AND createdAtMs >= :sinceMs
        LIMIT 1
        """
    )
    suspend fun findRecentDuplicate(
        cycleId: Long,
        historicalDateIso: String,
        direction: String,
        entryPaise: Long,
        stopPaise: Long,
        exitPaise: Long,
        quantity: Long,
        sinceMs: Long
    ): TradeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(trade: TradeEntity): Long

    @Update
    suspend fun update(trade: TradeEntity)

    @Delete
    suspend fun delete(trade: TradeEntity)

    @Query("DELETE FROM trades WHERE cycleId = :cycleId")
    suspend fun deleteForCycle(cycleId: Long)

    @Query("DELETE FROM trades")
    suspend fun deleteAll()
}

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_entries ORDER BY dateIso DESC, updatedAtMs DESC")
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
