package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SettingsEntity::class,
        CycleEntity::class,
        BacktestSessionEntity::class,
        TradeEntity::class,
        JournalEntryEntity::class,
        VoiceNoteEntity::class,
        DraftEntity::class,
        MilestoneEntity::class,
        DatasetEntity::class,
        StrategyEntity::class,
        MistakeTagMetaEntity::class,
        WeeklyReviewEntity::class,
        SetupModelEntity::class,
        SetupVersionEntity::class,
        ReferenceItemEntity::class,
        ResearchExperimentEntity::class,
        OpportunityEntity::class,
        MediaAnnotationEntity::class,
        InstrumentPresetEntity::class,
        CalculatorPresetEntity::class,
        TradingRuleEntity::class,
        DailyPlanEntity::class,
        SavedFilterEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class BacktestDatabase : RoomDatabase() {
    abstract fun settingsDao(): SettingsDao
    abstract fun cycleDao(): CycleDao
    abstract fun sessionDao(): BacktestSessionDao
    abstract fun tradeDao(): TradeDao
    abstract fun journalDao(): JournalDao
    abstract fun voiceNoteDao(): VoiceNoteDao
    abstract fun draftDao(): DraftDao
    abstract fun milestoneDao(): MilestoneDao
    abstract fun datasetDao(): DatasetDao
    abstract fun strategyDao(): StrategyDao
    abstract fun mistakeTagMetaDao(): MistakeTagMetaDao
    abstract fun weeklyReviewDao(): WeeklyReviewDao
    abstract fun setupModelDao(): SetupModelDao
    abstract fun setupVersionDao(): SetupVersionDao
    abstract fun referenceItemDao(): ReferenceItemDao
    abstract fun researchExperimentDao(): ResearchExperimentDao
    abstract fun opportunityDao(): OpportunityDao
    abstract fun mediaAnnotationDao(): MediaAnnotationDao
    abstract fun instrumentPresetDao(): InstrumentPresetDao
    abstract fun calculatorPresetDao(): CalculatorPresetDao
    abstract fun tradingRuleDao(): TradingRuleDao
    abstract fun dailyPlanDao(): DailyPlanDao
    abstract fun savedFilterDao(): SavedFilterDao

    companion object {
        @Volatile
        private var LIVE_INSTANCE: BacktestDatabase? = null

        fun getLiveInstance(context: Context): BacktestDatabase {
            return LIVE_INSTANCE ?: synchronized(this) {
                LIVE_INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BacktestDatabase::class.java,
                    "backtest_journal.db"
                )
                    .addMigrations(
                        DatabaseMigrations.MIGRATION_1_2,
                        DatabaseMigrations.MIGRATION_2_3
                    )
                    .build()
                    .also { LIVE_INSTANCE = it }
            }
        }

        fun getInstance(context: Context): BacktestDatabase = getLiveInstance(context)
    }
}
