package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BacktestApplication
import com.example.data.BacktestRepository
import com.example.data.LinkedDataSummary
import com.example.data.StorageUsageInfo
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupPreview
import com.example.data.local.*
import com.example.domain.AnalyticsEngine
import com.example.domain.CycleMetrics
import com.example.domain.DashboardFilter
import com.example.domain.HomeSnapshot
import com.example.domain.IstDateUtils
import com.example.media.ImportedDocInfo
import com.example.media.MediaStoreHelper
import com.example.media.PlaybackUiState
import com.example.media.RecorderUiState
import com.example.media.VoiceAudioManager
import com.example.notifications.DailyReminderScheduler
import com.example.security.BiometricLockManager
import com.example.services.ActiveSessionForegroundService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class BacktestViewModel @Inject constructor(
    application: Application,
    private val repository: BacktestRepository,
    private val backupManager: BackupManager,
    val mediaStoreHelper: MediaStoreHelper,
    private val voiceAudioManager: VoiceAudioManager,
    private val prefs: UserPreferencesStore,
    private val biometricLockManager: BiometricLockManager
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext

    val settings: StateFlow<SettingsEntity> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsEntity())

    val cycles: StateFlow<List<CycleEntity>> = repository.cyclesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<BacktestSessionEntity>> = repository.sessionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trades: StateFlow<List<TradeEntity>> = repository.tradesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tradeTemplates: StateFlow<List<TradeEntity>> = repository.tradeTemplatesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val journals: StateFlow<List<JournalEntryEntity>> = repository.journalFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val voiceNotes: StateFlow<List<VoiceNoteEntity>> = repository.voiceNotesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val milestones: StateFlow<List<MilestoneEntity>> = repository.milestonesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val datasets: StateFlow<List<DatasetEntity>> = repository.datasetsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val strategies: StateFlow<List<StrategyEntity>> = repository.strategiesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mistakeTagMeta: StateFlow<List<MistakeTagMetaEntity>> = repository.mistakeTagMetaFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weeklyReviews: StateFlow<List<WeeklyReviewEntity>> = repository.weeklyReviewsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- v3 Workspace StateFlows ---
    val setupModels: StateFlow<List<SetupModelEntity>> = repository.setupModelsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val setupVersions: StateFlow<List<SetupVersionEntity>> = repository.setupVersionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val references: StateFlow<List<ReferenceItemEntity>> = repository.referencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val experiments: StateFlow<List<ResearchExperimentEntity>> = repository.experimentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val opportunities: StateFlow<List<OpportunityEntity>> = repository.opportunitiesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mediaAnnotations: StateFlow<List<MediaAnnotationEntity>> = repository.mediaAnnotationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val instrumentPresets: StateFlow<List<InstrumentPresetEntity>> = repository.instrumentPresetsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calculatorPresets: StateFlow<List<CalculatorPresetEntity>> = repository.calculatorPresetsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tradingRules: StateFlow<List<TradingRuleEntity>> = repository.tradingRulesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyPlans: StateFlow<List<DailyPlanEntity>> = repository.dailyPlansFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedFilters: StateFlow<List<SavedFilterEntity>> = repository.savedFiltersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeCycle: StateFlow<CycleEntity?> = cycles
        .map { list -> list.firstOrNull { !it.isCompleted && !it.archived } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _nowMs = MutableStateFlow(System.currentTimeMillis())
    val nowMs: StateFlow<Long> = _nowMs.asStateFlow()

    private val _dashboardFilter = MutableStateFlow(DashboardFilter())
    val dashboardFilter: StateFlow<DashboardFilter> = _dashboardFilter.asStateFlow()

    val cycleMetricsMap: StateFlow<Map<Long, CycleMetrics>> = combine(cycles, trades) { cList, tList ->
        val asc = cList.sortedBy { it.cycleNumber }
        AnalyticsEngine.computeAllCycleMetricsWithDeltas(asc, tList).associateBy { it.cycle.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val homeSnapshot: StateFlow<HomeSnapshot> = combine(
        settings,
        cycles,
        trades,
        sessions,
        journals,
        dashboardFilter,
        nowMs
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val s = arr[0] as SettingsEntity
        @Suppress("UNCHECKED_CAST")
        val c = arr[1] as List<CycleEntity>
        @Suppress("UNCHECKED_CAST")
        val t = arr[2] as List<TradeEntity>
        @Suppress("UNCHECKED_CAST")
        val sess = arr[3] as List<BacktestSessionEntity>
        @Suppress("UNCHECKED_CAST")
        val j = arr[4] as List<JournalEntryEntity>
        val f = arr[5] as DashboardFilter
        val now = arr[6] as Long
        AnalyticsEngine.computeHomeSnapshot(s, c, t, sess, j, f, now)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AnalyticsEngine.computeHomeSnapshot(SettingsEntity(), emptyList(), emptyList())
    )

    val recorderState: StateFlow<RecorderUiState> = voiceAudioManager.recorderState
    val playbackState: StateFlow<PlaybackUiState> = voiceAudioManager.playbackState

    private val _celebrationCycleNumber = MutableStateFlow<Int?>(null)
    val celebrationCycleNumber: StateFlow<Int?> = _celebrationCycleNumber.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _lastDeletedTrade = MutableStateFlow<TradeEntity?>(null)
    val lastDeletedTrade: StateFlow<TradeEntity?> = _lastDeletedTrade.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _lockError = MutableStateFlow<String?>(null)
    val lockError: StateFlow<String?> = _lockError.asStateFlow()

    private val _backupPreview = MutableStateFlow<Pair<Uri, BackupPreview>?>(null)
    val backupPreview: StateFlow<Pair<Uri, BackupPreview>?> = _backupPreview.asStateFlow()

    private val _storageInfo = MutableStateFlow<StorageUsageInfo?>(null)
    val storageInfo: StateFlow<StorageUsageInfo?> = _storageInfo.asStateFlow()

    // Opening discipline modal state — triggered strictly once per genuine foreground session after unlock
    private val _settingsReady = MutableStateFlow(false)
    private var lastHandledSessionToken: Long = 0L
    private val _showDisciplineModal = MutableStateFlow(false)
    val showDisciplineModal: StateFlow<Boolean> = _showDisciplineModal.asStateFlow()

    // Share intake & shortcuts
    private val _pendingSharedImageUris = MutableStateFlow<List<Uri>>(emptyList())
    val pendingSharedImageUris: StateFlow<List<Uri>> = _pendingSharedImageUris.asStateFlow()

    private val _pendingShortcutAction = MutableStateFlow<String?>(null)
    val pendingShortcutAction: StateFlow<String?> = _pendingShortcutAction.asStateFlow()

    private val _selectedToolsTab = MutableStateFlow(0)
    val selectedToolsTab: StateFlow<Int> = _selectedToolsTab.asStateFlow()

    private var completingCycleGuard = false
    private var savingTradeGuard = false

    init {
        viewModelScope.launch {
            repository.ensureDefaultSettings()
            val realSettings = repository.settingsFlow.first()
            _dashboardFilter.value = DashboardFilter(tradeMode = realSettings.dashboardScope)
            val snap = prefs.getSnapshot()
            _selectedToolsTab.value = snap.lastSelectedToolsTab
            if (realSettings.biometricLockEnabled) {
                val timeoutMs = realSettings.appLockTimeoutMinutes.coerceAtLeast(0) * 60_000L
                if (snap.lastUnlockedAtMs == 0L || (System.currentTimeMillis() - snap.lastUnlockedAtMs) > timeoutMs) {
                    _isLocked.value = true
                }
            }
            _settingsReady.value = true
            refreshStorageInfo()
        }

        // Observe genuine foreground transitions once settings & unlock allow
        viewModelScope.launch {
            combine(
                BacktestApplication.foregroundSessionToken,
                _settingsReady,
                _isLocked
            ) { token, ready, locked -> Triple(token, ready, locked) }
                .collect { (token, ready, locked) ->
                    if (!ready || locked) return@collect
                    if (token > lastHandledSessionToken) {
                        val s = repository.settingsFlow.first()
                        val todayIso = IstDateUtils.todayIstIso(timezoneId = s.timezoneId)
                        val shouldShow = when (s.openingDisciplineMode) {
                            SettingsEntity.DISCIPLINE_DISABLED -> false
                            SettingsEntity.DISCIPLINE_ONCE_PER_DAY -> {
                                prefs.getSnapshot().lastDisciplineShownDateIso != todayIso
                            }
                            else -> true
                        }
                        if (shouldShow) {
                            _showDisciplineModal.value = true
                        } else {
                            lastHandledSessionToken = token
                        }
                    }
                }
        }

        viewModelScope.launch {
            while (isActive) {
                _nowMs.value = System.currentTimeMillis()
                val delayMs = if (activeCycle.value?.isRunning == true) 1000L else 5000L
                delay(delayMs)
            }
        }
    }

    fun dismissDisciplineModal() {
        lastHandledSessionToken = BacktestApplication.foregroundSessionToken.value
        _showDisciplineModal.value = false
        viewModelScope.launch {
            val todayIso = IstDateUtils.todayIstIso(timezoneId = settings.value.timezoneId)
            prefs.setLastDisciplineShownDate(todayIso)
        }
    }

    fun previewDisciplineModal() {
        _showDisciplineModal.value = true
    }

    fun enqueueSharedImages(uris: List<Uri>) {
        if (uris.isNotEmpty()) {
            _pendingSharedImageUris.value = uris
        }
    }

    fun clearSharedImages() {
        _pendingSharedImageUris.value = emptyList()
    }

    fun triggerShortcutAction(action: String) {
        _pendingShortcutAction.value = action
    }

    fun consumeShortcutAction() {
        _pendingShortcutAction.value = null
    }

    fun selectToolsTab(index: Int) {
        _selectedToolsTab.value = index
        viewModelScope.launch { prefs.setLastToolsTab(index) }
    }

    fun refreshClock() {
        _nowMs.value = System.currentTimeMillis()
    }

    fun checkLockTimeoutOnResume() {
        viewModelScope.launch {
            if (!_settingsReady.value) return@launch
            val s = settings.value
            if (!s.biometricLockEnabled) {
                _isLocked.value = false
                return@launch
            }
            val lastUnlocked = prefs.getSnapshot().lastUnlockedAtMs
            val timeoutMs = s.appLockTimeoutMinutes.coerceAtLeast(0) * 60_000L
            if (lastUnlocked == 0L || (System.currentTimeMillis() - lastUnlocked) > timeoutMs) {
                _isLocked.value = true
            }
        }
    }

    fun unlockWithBiometrics(activity: FragmentActivity) {
        _lockError.value = null
        biometricLockManager.authenticate(
            activity = activity,
            onSuccess = {
                viewModelScope.launch {
                    prefs.setLastUnlockedAt(System.currentTimeMillis())
                    _isLocked.value = false
                }
            },
            onError = { err -> _lockError.value = err }
        )
    }

    fun canUseBiometrics(): Boolean = biometricLockManager.canAuthenticateWithBiometricsOrDeviceCredential()

    fun updateDashboardFilter(filter: DashboardFilter) {
        _dashboardFilter.value = filter
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
        _lastDeletedTrade.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun dismissCelebration() {
        _celebrationCycleNumber.value = null
    }

    // --- Cycle Actions ---

    fun startNewCycle(
        datasetName: String? = null,
        strategyName: String? = null,
        strategyVersion: String = "v1.0",
        startingCapitalPaise: Long = 0L,
        trainingObjective: String = "",
        behaviorToImprove: String = "",
        notes: String = ""
    ) {
        viewModelScope.launch {
            if (activeCycle.value != null) {
                showMessage("Cycle #${activeCycle.value?.cycleNumber} is already open.")
                return@launch
            }
            val created = repository.startNewCycle(
                datasetName = datasetName,
                strategyName = strategyName,
                strategyVersion = strategyVersion,
                startingCapitalPaise = startingCapitalPaise,
                trainingObjective = trainingObjective,
                behaviorToImprove = behaviorToImprove,
                notes = notes
            )
            _nowMs.value = System.currentTimeMillis()
            runCatching { ActiveSessionForegroundService.start(appContext) }
            showMessage("Cycle #${created.cycleNumber} started.")
        }
    }

    fun pauseActiveCycle() {
        val current = activeCycle.value ?: return
        viewModelScope.launch {
            repository.pauseCycle(current.id)
            _nowMs.value = System.currentTimeMillis()
            runCatching { ActiveSessionForegroundService.stop(appContext) }
        }
    }

    fun resumeActiveCycle() {
        val current = activeCycle.value ?: return
        viewModelScope.launch {
            repository.resumeCycle(current.id)
            _nowMs.value = System.currentTimeMillis()
            runCatching { ActiveSessionForegroundService.start(appContext) }
        }
    }

    fun toggleMonthChecklist(cycleId: Long, month: String) {
        viewModelScope.launch {
            repository.toggleCycleMonth(cycleId, month, settings.value.months)
        }
    }

    fun updateMonthProgress(cycleId: Long, record: MonthProgressRecord) {
        viewModelScope.launch {
            repository.updateMonthProgress(cycleId, record, settings.value.months)
            showMessage("${record.month} updated (${record.status}).")
        }
    }

    fun updateCycleReplayPointer(cycleId: Long, month: String, dateIso: String) {
        viewModelScope.launch {
            repository.updateCycleReplayPointer(cycleId, month, dateIso)
        }
    }

    fun finishCycle(
        cycle: CycleEntity,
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
        manualWins: Int = 0,
        manualLosses: Int = 0,
        manualBreakevens: Int = 0,
        manualGrossProfitPaise: Long = 0L,
        manualGrossLossPaise: Long = 0L,
        manualFeesPaise: Long = 0L,
        manualNetPnlPaise: Long = 0L,
        manualMaxDrawdownPaise: Long = 0L,
        manualAvgR: Double? = null,
        onComplete: () -> Unit = {}
    ) {
        if (completingCycleGuard) return
        completingCycleGuard = true
        viewModelScope.launch {
            try {
                val finished = repository.finishCycle(
                    cycleId = cycle.id,
                    ruleScore = ruleScore,
                    confidenceScore = confidenceScore,
                    focusScore = focusScore,
                    emotionalScore = emotionalScore,
                    mistakeTags = mistakeTags,
                    bestSetup = bestSetup,
                    worstSetup = worstSetup,
                    biggestImprovement = biggestImprovement,
                    biggestLesson = biggestLesson,
                    whatToImproveNext = whatToImproveNext,
                    notes = notes,
                    incompleteConfirmReason = incompleteConfirmReason,
                    manualWins = manualWins,
                    manualLosses = manualLosses,
                    manualBreakevens = manualBreakevens,
                    manualGrossProfitPaise = manualGrossProfitPaise,
                    manualGrossLossPaise = manualGrossLossPaise,
                    manualFeesPaise = manualFeesPaise,
                    manualNetPnlPaise = manualNetPnlPaise,
                    manualMaxDrawdownPaise = manualMaxDrawdownPaise,
                    manualAvgR = manualAvgR
                )
                runCatching { ActiveSessionForegroundService.stop(appContext) }
                if (finished) {
                    if (settings.value.celebrationAnimationsEnabled && !settings.value.reducedMotion) {
                        _celebrationCycleNumber.value = cycle.cycleNumber
                    } else {
                        showMessage("Cycle #${cycle.cycleNumber} completed.")
                    }
                    onComplete()
                } else {
                    showMessage("Cycle #${cycle.cycleNumber} was already completed.")
                }
            } finally {
                completingCycleGuard = false
            }
        }
    }

    fun updateCompletedCycle(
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
        manualMaxDrawdownPaise: Long,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.updateCompletedCycleReview(
                cycle = cycle,
                ruleScore = ruleScore,
                confidenceScore = confidenceScore,
                focusScore = focusScore,
                emotionalScore = emotionalScore,
                mistakeTags = mistakeTags,
                bestSetup = bestSetup,
                worstSetup = worstSetup,
                biggestImprovement = biggestImprovement,
                biggestLesson = biggestLesson,
                whatToImproveNext = whatToImproveNext,
                manualWins = manualWins,
                manualLosses = manualLosses,
                manualNetPnlPaise = manualNetPnlPaise,
                manualMaxDrawdownPaise = manualMaxDrawdownPaise
            )
            showMessage("Cycle #${cycle.cycleNumber} updated.")
            onDone()
        }
    }

    fun toggleArchiveCycle(cycle: CycleEntity) {
        viewModelScope.launch {
            repository.toggleArchiveCycle(cycle)
            showMessage(if (cycle.archived) "Cycle #${cycle.cycleNumber} unarchived." else "Cycle #${cycle.cycleNumber} archived.")
        }
    }

    suspend fun getCycleLinkedData(cycleId: Long): LinkedDataSummary =
        repository.getCycleLinkedData(cycleId)

    fun deleteCycle(cycle: CycleEntity, deleteLinkedData: Boolean = false) {
        viewModelScope.launch {
            if (activeCycle.value?.id == cycle.id) {
                runCatching { ActiveSessionForegroundService.stop(appContext) }
            }
            repository.deleteCycle(cycle, deleteLinkedData)
            showMessage("Cycle #${cycle.cycleNumber} deleted.")
        }
    }

    // --- Trade Actions ---

    fun saveTrade(
        trade: TradeEntity,
        allowDuplicate: Boolean = false,
        onDuplicateDetected: () -> Unit = {},
        onSaved: (Long) -> Unit = {}
    ) {
        if (savingTradeGuard) return
        savingTradeGuard = true
        viewModelScope.launch {
            try {
                val res = repository.saveTrade(trade, allowDuplicate)
                if (res.isSuccess) {
                    val savedId = res.getOrDefault(trade.id)
                    showMessage(
                        when {
                            trade.isTemplate -> "Trade template saved."
                            trade.reviewStatus == TradeEntity.REVIEW_DRAFT && trade.id == 0L -> "Draft trade saved."
                            trade.id == 0L -> "Trade captured."
                            else -> "Trade updated."
                        }
                    )
                    onSaved(savedId)
                } else {
                    onDuplicateDetected()
                }
            } finally {
                savingTradeGuard = false
            }
        }
    }

    fun bulkUpdateTrades(tradesList: List<TradeEntity>, tagToAdd: String? = null, newReviewStatus: String? = null) {
        viewModelScope.launch {
            tradesList.forEach { t ->
                val tags = if (!tagToAdd.isNullOrBlank() && tagToAdd !in t.mistakeTags) {
                    t.mistakeTags + tagToAdd
                } else t.mistakeTags
                repository.saveTrade(
                    t.copy(
                        mistakeTagsJson = JsonListCodec.encodeStringList(tags),
                        reviewStatus = newReviewStatus ?: t.reviewStatus
                    ),
                    allowDuplicate = true
                )
            }
            showMessage("Updated ${tradesList.size} trade(s).")
        }
    }

    suspend fun getTradeLinkedData(tradeId: Long): LinkedDataSummary =
        repository.getTradeLinkedData(tradeId)

    fun deleteTrade(trade: TradeEntity) {
        viewModelScope.launch {
            _lastDeletedTrade.value = trade
            repository.deleteTrade(trade, purgeMedia = false)
            showMessage("Trade removed (Undo available).")
        }
    }

    fun undoDeleteTrade() {
        val t = _lastDeletedTrade.value ?: return
        _lastDeletedTrade.value = null
        viewModelScope.launch {
            repository.restoreTrade(t)
            showMessage("Trade restored.")
        }
    }

    fun deleteTradesBulk(tradesList: List<TradeEntity>) {
        viewModelScope.launch {
            tradesList.forEach { repository.deleteTrade(it, purgeMedia = false) }
            repository.cleanupOrphanedMedia()
            showMessage("Deleted ${tradesList.size} trade(s).")
        }
    }

    // --- Playbook / Setup Actions ---

    fun saveSetupModel(setup: SetupModelEntity, changeSummary: String = "", onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveSetupWithVersion(setup, changeSummary)
            showMessage("Setup '${setup.title}' saved (v${if (setup.id == 0L) 1 else setup.currentVersion + 1}).")
            onSaved(id)
        }
    }

    fun cloneSetupModel(setup: SetupModelEntity) {
        viewModelScope.launch {
            repository.cloneSetup(setup)
            showMessage("Cloned '${setup.title}'.")
        }
    }

    fun toggleSetupPin(setup: SetupModelEntity) {
        viewModelScope.launch { repository.toggleSetupFlag(setup, pin = !setup.isPinned) }
    }

    fun toggleSetupFav(setup: SetupModelEntity) {
        viewModelScope.launch { repository.toggleSetupFlag(setup, fav = !setup.isFavourite) }
    }

    suspend fun getVersionsForSetup(setupId: Long): List<SetupVersionEntity> =
        repository.getVersionsForSetup(setupId)

    fun deleteSetupModel(setup: SetupModelEntity) {
        viewModelScope.launch {
            repository.deleteSetupModel(setup)
            showMessage("Setup removed.")
        }
    }

    // --- References & Research Experiments ---

    fun saveReferenceItem(item: ReferenceItemEntity, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveReferenceItem(item)
            showMessage("Reference '${item.title}' saved.")
            onSaved(id)
        }
    }

    fun deleteReferenceItem(item: ReferenceItemEntity) {
        viewModelScope.launch {
            repository.deleteReferenceItem(item)
            showMessage("Reference removed.")
        }
    }

    fun saveExperiment(exp: ResearchExperimentEntity) {
        viewModelScope.launch {
            repository.saveExperiment(exp)
            showMessage("Research experiment saved.")
        }
    }

    fun deleteExperiment(exp: ResearchExperimentEntity) {
        viewModelScope.launch {
            repository.deleteExperiment(exp)
            showMessage("Experiment removed.")
        }
    }

    // --- Opportunities & Media Annotations ---

    fun saveOpportunity(opp: OpportunityEntity) {
        viewModelScope.launch {
            repository.saveOpportunity(opp)
            showMessage("Opportunity logged.")
        }
    }

    fun deleteOpportunity(opp: OpportunityEntity) {
        viewModelScope.launch {
            repository.deleteOpportunity(opp)
            showMessage("Opportunity removed.")
        }
    }

    fun saveMediaAnnotation(mediaPath: String, strokes: List<AnnotationStroke>) {
        viewModelScope.launch {
            repository.saveMediaAnnotation(
                MediaAnnotationEntity(
                    mediaPath = mediaPath,
                    layersJson = MediaAnnotationEntity.encodeStrokes(strokes)
                )
            )
            showMessage("Chart annotation saved.")
        }
    }

    // --- Presets, Rules, Daily Plan, Saved Filters ---

    fun saveInstrumentPreset(preset: InstrumentPresetEntity) {
        viewModelScope.launch {
            repository.saveInstrumentPreset(preset)
            showMessage("Instrument preset '${preset.symbol}' saved.")
        }
    }

    fun deleteInstrumentPreset(preset: InstrumentPresetEntity) {
        viewModelScope.launch {
            repository.deleteInstrumentPreset(preset)
            showMessage("Instrument preset removed.")
        }
    }

    fun saveCalculatorPreset(preset: CalculatorPresetEntity) {
        viewModelScope.launch {
            repository.saveCalculatorPreset(preset)
            showMessage("Calculator preset '${preset.name}' saved.")
        }
    }

    fun deleteCalculatorPreset(preset: CalculatorPresetEntity) {
        viewModelScope.launch {
            repository.deleteCalculatorPreset(preset)
            showMessage("Calculator preset removed.")
        }
    }

    fun saveTradingRule(rule: TradingRuleEntity) {
        viewModelScope.launch {
            repository.saveTradingRule(rule)
            showMessage("Rulebook updated.")
        }
    }

    fun deleteTradingRule(rule: TradingRuleEntity) {
        viewModelScope.launch {
            repository.deleteTradingRule(rule)
            showMessage("Rule removed.")
        }
    }

    fun saveDailyPlan(plan: DailyPlanEntity) {
        viewModelScope.launch {
            repository.saveDailyPlan(plan)
            showMessage("Daily plan saved.")
        }
    }

    fun saveSavedFilter(filter: SavedFilterEntity) {
        viewModelScope.launch {
            repository.saveSavedFilter(filter)
            showMessage("Saved filter '${filter.name}'.")
        }
    }

    fun deleteSavedFilter(filter: SavedFilterEntity) {
        viewModelScope.launch {
            repository.deleteSavedFilter(filter)
            showMessage("Saved filter removed.")
        }
    }

    // --- Media Helpers ---

    suspend fun importImageFromUri(uri: Uri): String? = mediaStoreHelper.importImageFromUri(uri)
    suspend fun importDocumentFromUri(uri: Uri): ImportedDocInfo? = mediaStoreHelper.importDocumentFromUri(uri)
    fun buildOpenDocumentIntent(relativePath: String, mimeType: String): Intent? =
        mediaStoreHelper.buildOpenDocumentIntent(relativePath, mimeType)

    fun createCameraCaptureUri(): Pair<Uri, File> = mediaStoreHelper.createCameraCaptureUri()
    suspend fun commitCameraPhoto(tempFile: File): String? = mediaStoreHelper.commitCameraPhoto(tempFile)

    // --- Journal & Draft Actions ---

    fun saveJournalEntry(entry: JournalEntryEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveJournalEntry(entry)
            if (entry.id == 0L) {
                repository.clearDraft(DraftEntity.KEY_JOURNAL_DRAFT)
            }
            showMessage(if (entry.id == 0L) "Journal entry saved." else "Journal entry updated.")
            onSaved()
        }
    }

    fun deleteJournalEntry(entry: JournalEntryEntity) {
        viewModelScope.launch {
            repository.deleteJournalEntry(entry)
            showMessage("Journal entry deleted.")
        }
    }

    suspend fun loadJournalDraft(): String? = repository.getDraft(DraftEntity.KEY_JOURNAL_DRAFT)
    fun saveJournalDraft(payloadJson: String) {
        viewModelScope.launch { repository.saveDraft(DraftEntity.KEY_JOURNAL_DRAFT, payloadJson) }
    }

    fun clearJournalDraft() {
        viewModelScope.launch { repository.clearDraft(DraftEntity.KEY_JOURNAL_DRAFT) }
    }

    // --- Voice Notes Actions ---

    fun startVoiceRecording(): Boolean = voiceAudioManager.startRecording()
    fun pauseVoiceRecording() = voiceAudioManager.pauseRecording()
    fun resumeVoiceRecording() = voiceAudioManager.resumeRecording()
    fun cancelVoiceRecording() = voiceAudioManager.cancelRecording()
    fun clearRecorderError() = voiceAudioManager.clearRecorderError()

    fun stopAndSaveVoiceNote(
        title: String,
        linkedCycleId: Long?,
        linkedTradeId: Long?,
        linkedJournalId: Long? = null,
        onSaved: (Long) -> Unit = {}
    ) {
        val result = voiceAudioManager.stopAndFinalizeRecording() ?: return
        val (relPath, durationMs) = result
        viewModelScope.launch {
            val now = IstDateUtils.nowMs()
            val tz = settings.value.timezoneId
            val finalTitle = title.trim().ifEmpty {
                "Voice Note ${IstDateUtils.formatTimestampIst(now, "dd MMM HH:mm", tz)}"
            }
            val savedId = repository.saveVoiceNote(
                VoiceNoteEntity(
                    title = finalTitle,
                    dateIso = IstDateUtils.todayIstIso(now, tz),
                    createdAtMs = now,
                    durationMs = durationMs,
                    filePath = relPath,
                    linkedCycleId = linkedCycleId,
                    linkedTradeId = linkedTradeId,
                    linkedJournalId = linkedJournalId
                )
            )
            showMessage("Voice note saved.")
            onSaved(savedId)
        }
    }

    fun toggleVoicePlayback(note: VoiceNoteEntity) = voiceAudioManager.togglePlayback(note.id, note.filePath)
    fun seekVoicePlayback(noteId: Long, positionMs: Long) = voiceAudioManager.seekTo(noteId, positionMs)
    fun cyclePlaybackSpeed() = voiceAudioManager.cycleSpeed()

    fun renameVoiceNote(note: VoiceNoteEntity, newTitle: String) {
        viewModelScope.launch {
            repository.renameVoiceNote(note, newTitle)
            showMessage("Voice note renamed.")
        }
    }

    fun deleteVoiceNote(note: VoiceNoteEntity) {
        if (playbackState.value.playingNoteId == note.id) voiceAudioManager.stopPlayback()
        viewModelScope.launch {
            repository.deleteVoiceNote(note)
            showMessage("Voice note deleted.")
        }
    }

    // --- Milestones, Datasets, Strategies, Mistakes, Weekly Reviews ---

    fun saveMilestone(milestone: MilestoneEntity) {
        viewModelScope.launch {
            repository.saveMilestone(milestone)
            showMessage("Milestone saved.")
        }
    }

    fun deleteMilestone(milestone: MilestoneEntity) {
        viewModelScope.launch {
            repository.deleteMilestone(milestone)
            showMessage("Milestone removed.")
        }
    }

    fun saveDataset(dataset: DatasetEntity) {
        viewModelScope.launch {
            repository.saveDataset(dataset)
            showMessage("Dataset saved.")
        }
    }

    fun deleteDataset(dataset: DatasetEntity) {
        viewModelScope.launch {
            repository.deleteDataset(dataset)
            showMessage("Dataset deleted.")
        }
    }

    fun saveStrategy(strategy: StrategyEntity) {
        viewModelScope.launch {
            repository.saveStrategy(strategy)
            showMessage("Strategy saved.")
        }
    }

    fun deleteStrategy(strategy: StrategyEntity) {
        viewModelScope.launch {
            repository.deleteStrategy(strategy)
            showMessage("Strategy deleted.")
        }
    }

    fun saveMistakeMeta(meta: MistakeTagMetaEntity) {
        viewModelScope.launch {
            repository.upsertMistakeTagMeta(meta)
            showMessage("Mistake tag '${meta.name}' saved.")
        }
    }

    fun deleteMistakeMeta(meta: MistakeTagMetaEntity) {
        viewModelScope.launch {
            repository.deleteMistakeTagMeta(meta)
            showMessage("Mistake tag removed.")
        }
    }

    fun generateWeeklyReview() {
        viewModelScope.launch {
            repository.generateAndSaveWeeklyReview()
            showMessage("Offline weekly review generated.")
        }
    }

    // --- Settings ---

    fun saveSettings(updated: SettingsEntity) {
        viewModelScope.launch {
            repository.saveSettings(updated)
            val anyReminder = updated.dailyReminderEnabled ||
                updated.pendingDailyReviewReminderEnabled ||
                updated.weeklyReviewReminderEnabled ||
                updated.milestoneReminderEnabled ||
                updated.paceWarningEnabled
            if (anyReminder && (updated.dailyReminderEnabled || updated.pendingDailyReviewReminderEnabled || updated.weeklyReviewReminderEnabled)) {
                DailyReminderScheduler.scheduleDaily(
                    appContext,
                    updated.dailyReminderHour,
                    updated.dailyReminderMinute,
                    updated.timezoneId
                )
            } else {
                DailyReminderScheduler.cancelDaily(appContext)
            }
            showMessage("Settings saved.")
        }
    }

    fun refreshStorageInfo() {
        viewModelScope.launch {
            _storageInfo.value = repository.computeStorageUsage(appContext)
        }
    }

    fun cleanupOrphanMediaNow() {
        viewModelScope.launch {
            val count = repository.cleanupOrphanedMedia()
            refreshStorageInfo()
            showMessage(if (count > 0) "Removed $count unlinked media file(s)." else "No unlinked media files found.")
        }
    }

    // --- Backup & Export ---

    fun exportFullZip(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = backupManager.exportFullZip(uri)
                showMessage(res.message)
                refreshStorageInfo()
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun inspectBackupZip(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val preview = backupManager.previewBackupZip(uri)
                if (preview.isValid) {
                    _backupPreview.value = uri to preview
                } else {
                    showMessage(preview.errorMessage ?: "Invalid backup archive.")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun dismissBackupPreview() {
        _backupPreview.value = null
    }

    fun confirmImportZip(uri: Uri, mergeWithExisting: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            _backupPreview.value = null
            voiceAudioManager.stopPlayback()
            try {
                val res = backupManager.importFullZip(uri, mergeWithExisting)
                showMessage(res.message)
                refreshStorageInfo()
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun exportTradesCsv(uri: Uri, filteredTrades: List<TradeEntity>? = null) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                showMessage(backupManager.exportTradesCsv(uri, filteredTrades).message)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun exportCyclesCsv(uri: Uri, singleCycleId: Long? = null) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                showMessage(backupManager.exportCyclesCsv(uri, singleCycleId).message)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun exportMonthlySummariesCsv(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                showMessage(backupManager.exportMonthlySummariesCsv(uri).message)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun exportMistakeStatsCsv(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                showMessage(backupManager.exportMistakeStatsCsv(uri).message)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun exportSetupPerformanceCsv(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                showMessage(backupManager.exportSetupPerformanceCsv(uri).message)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            _isBusy.value = true
            voiceAudioManager.release()
            DailyReminderScheduler.cancelDaily(appContext)
            runCatching { ActiveSessionForegroundService.stop(appContext) }
            try {
                repository.resetAllLiveData()
                showMessage("All local data has been reset.")
                refreshStorageInfo()
            } finally {
                _isBusy.value = false
            }
        }
    }

    override fun onCleared() {
        voiceAudioManager.release()
        super.onCleared()
    }
}
