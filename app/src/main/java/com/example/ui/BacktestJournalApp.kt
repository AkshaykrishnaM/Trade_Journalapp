package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.local.CycleEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.JsonListCodec
import com.example.data.local.TradeEntity
import com.example.domain.AnalyticsEngine
import com.example.domain.IstDateUtils
import com.example.ui.components.CycleCelebrationOverlay
import com.example.ui.components.SelectableTagGrid
import com.example.ui.components.TerminalCard
import com.example.ui.screens.CycleReviewSheet
import com.example.ui.screens.CyclesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.JournalEditorSheet
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TradeEditorSheet
import com.example.ui.screens.TradesScreen
import com.example.ui.screens.VoiceRecorderSheet
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.TelemetryBlue
import com.example.ui.theme.WarningAmber
import kotlinx.serialization.Serializable

@Serializable object DashboardRoute
@Serializable object CyclesRoute
@Serializable object TradesRoute
@Serializable object JournalRoute
@Serializable object InsightsRoute
@Serializable object SettingsRoute

enum class MainTab(
    val routeObj: Any,
    val tagKey: String,
    val title: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(DashboardRoute, "home", "Backtest Journal", R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    CYCLES(CyclesRoute, "cycles", "Replay Cycles", R.string.nav_cycles, Icons.Filled.Refresh, Icons.Outlined.Refresh),
    TRADES(TradesRoute, "trades", "Trade Log", R.string.nav_trades, Icons.Filled.ShowChart, Icons.Outlined.ShowChart),
    JOURNAL(JournalRoute, "journal", "Journal", R.string.nav_journal, Icons.Filled.Book, Icons.Outlined.Book),
    INSIGHTS(InsightsRoute, "insights", "Insights", R.string.nav_insights, Icons.Filled.Insights, Icons.Outlined.Insights)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BacktestJournalApp(viewModel: BacktestViewModel) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val cycles by viewModel.cycles.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val trades by viewModel.trades.collectAsStateWithLifecycle()
    val tradeTemplates by viewModel.tradeTemplates.collectAsStateWithLifecycle()
    val journals by viewModel.journals.collectAsStateWithLifecycle()
    val voiceNotes by viewModel.voiceNotes.collectAsStateWithLifecycle()
    val milestones by viewModel.milestones.collectAsStateWithLifecycle()
    val datasets by viewModel.datasets.collectAsStateWithLifecycle()
    val strategies by viewModel.strategies.collectAsStateWithLifecycle()
    val mistakeTagMeta by viewModel.mistakeTagMeta.collectAsStateWithLifecycle()
    val weeklyReviews by viewModel.weeklyReviews.collectAsStateWithLifecycle()
    val activeCycle by viewModel.activeCycle.collectAsStateWithLifecycle()
    val nowMs by viewModel.nowMs.collectAsStateWithLifecycle()
    val dashboardFilter by viewModel.dashboardFilter.collectAsStateWithLifecycle()
    val cycleMetricsMap by viewModel.cycleMetricsMap.collectAsStateWithLifecycle()
    val homeSnapshot by viewModel.homeSnapshot.collectAsStateWithLifecycle()
    val recorderState by viewModel.recorderState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val celebrationCycleNum by viewModel.celebrationCycleNumber.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
    val lockError by viewModel.lockError.collectAsStateWithLifecycle()
    val backupPreview by viewModel.backupPreview.collectAsStateWithLifecycle()
    val storageInfo by viewModel.storageInfo.collectAsStateWithLifecycle()

    var fabExpanded by remember { mutableStateOf(false) }

    // Modal sheet & quick action states
    var finishingCycle by remember { mutableStateOf<CycleEntity?>(null) }
    var editingCompletedCycle by remember { mutableStateOf<CycleEntity?>(null) }
    var showTradeEditor by remember { mutableStateOf(false) }
    var editingTrade by remember { mutableStateOf<TradeEntity?>(null) }
    var duplicateTradeTemplate by remember { mutableStateOf<TradeEntity?>(null) }
    var preselectedTradeCycleId by remember { mutableStateOf<Long?>(null) }
    var showJournalEditor by remember { mutableStateOf(false) }
    var editingJournal by remember { mutableStateOf<JournalEntryEntity?>(null) }
    var journalDailyTemplate by remember { mutableStateOf(false) }
    var journalInitialCategory by remember { mutableStateOf("General Notes") }
    var showVoiceRecorder by remember { mutableStateOf(false) }
    var voiceTargetCycleId by remember { mutableStateOf<Long?>(null) }
    var voiceTargetJournalId by remember { mutableStateOf<Long?>(null) }
    var showQuickMistakeDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val currentDest = backStackEntry?.destination
    val isSettingsRoute = currentDest?.hasRoute<SettingsRoute>() == true
    val activeTab = MainTab.entries.firstOrNull { tab ->
        when (tab) {
            MainTab.HOME -> currentDest?.hasRoute<DashboardRoute>() == true
            MainTab.CYCLES -> currentDest?.hasRoute<CyclesRoute>() == true
            MainTab.TRADES -> currentDest?.hasRoute<TradesRoute>() == true
            MainTab.JOURNAL -> currentDest?.hasRoute<JournalRoute>() == true
            MainTab.INSIGHTS -> currentDest?.hasRoute<InsightsRoute>() == true
        }
    } ?: MainTab.HOME

    fun navigateToTab(route: Any) {
        fabExpanded = false
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BackHandler(enabled = fabExpanded) { fabExpanded = false }

    if (isLocked) {
        BiometricLockOverlay(
            errorMsg = lockError,
            onUnlockClick = { if (activity != null) viewModel.unlockWithBiometrics(activity) }
        )
        return
    }

    if (isSettingsRoute) {
        SettingsScreen(
            settings = settings,
            datasets = datasets,
            strategies = strategies,
            storageInfo = storageInfo,
            backupPreview = backupPreview,
            canUseBiometrics = viewModel.canUseBiometrics(),
            isBusy = isBusy,
            onSaveSettings = { viewModel.saveSettings(it) },
            onSaveDataset = { viewModel.saveDataset(it) },
            onDeleteDataset = { viewModel.deleteDataset(it) },
            onSaveStrategy = { viewModel.saveStrategy(it) },
            onDeleteStrategy = { viewModel.deleteStrategy(it) },
            onRefreshStorageInfo = { viewModel.refreshStorageInfo() },
            onExportZip = { viewModel.exportFullZip(it) },
            onInspectBackupZip = { viewModel.inspectBackupZip(it) },
            onConfirmImportZip = { uri, merge -> viewModel.confirmImportZip(uri, merge) },
            onDismissBackupPreview = { viewModel.dismissBackupPreview() },
            onExportTradesCsv = { viewModel.exportTradesCsv(it) },
            onExportCyclesCsv = { viewModel.exportCyclesCsv(it) },
            onExportMonthlyCsv = { viewModel.exportMonthlySummariesCsv(it) },
            onExportMistakesCsv = { viewModel.exportMistakeStatsCsv(it) },
            onExportSetupsCsv = { viewModel.exportSetupPerformanceCsv(it) },
            onResetAllData = { viewModel.resetAllData() },
            onBack = { navController.popBackStack() }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Box(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.size(12.dp))
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.routeObj) },
                                icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = stringResource(tab.labelRes)) },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.tagKey}")
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        Column {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = activeTab.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                actions = {
                                    activeCycle?.let { active ->
                                        val color = if (active.isRunning) MaterialTheme.colorScheme.primary else WarningAmber
                                        val bg = if (active.isRunning) MaterialTheme.colorScheme.primaryContainer else WarningAmber.copy(alpha = 0.14f)
                                        Surface(
                                            modifier = Modifier
                                                .padding(end = 2.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { navigateToTab(CyclesRoute) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = bg,
                                            border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
                                                Text(
                                                    text = "C#${active.cycleNumber} ${IstDateUtils.formatDurationHms(active.elapsedActiveMs(nowMs))}",
                                                    style = MonoSmallStyle.copy(fontSize = 11.sp),
                                                    color = color,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            fabExpanded = false
                                            viewModel.refreshStorageInfo()
                                            navController.navigate(SettingsRoute)
                                        },
                                        modifier = Modifier.testTag("top_bar_settings_button")
                                    ) {
                                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.cd_settings))
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                            )
                        }
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.routeObj) },
                                        icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = stringResource(tab.labelRes)) },
                                        label = {
                                            Text(
                                                text = stringResource(tab.labelRes),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, letterSpacing = 0.sp),
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                        ),
                                        modifier = Modifier.testTag("nav_tab_${tab.tagKey}")
                                    )
                                }
                            }
                        }
                    },
                    floatingActionButton = {
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AnimatedVisibility(
                                visible = fabExpanded,
                                enter = fadeIn() + scaleIn(),
                                exit = fadeOut() + scaleOut()
                            ) {
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SpeedDialActionRow(
                                        label = stringResource(R.string.cd_log_mistake),
                                        icon = Icons.Default.Warning,
                                        containerColor = WarningAmber,
                                        contentColor = MaterialTheme.colorScheme.background,
                                        testTag = "fab_log_mistake",
                                        onClick = { fabExpanded = false; showQuickMistakeDialog = true }
                                    )
                                    SpeedDialActionRow(
                                        label = stringResource(R.string.cd_add_observation),
                                        icon = Icons.Default.NoteAdd,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = TelemetryBlue,
                                        testTag = "fab_add_observation",
                                        onClick = {
                                            fabExpanded = false
                                            editingJournal = null
                                            journalDailyTemplate = false
                                            journalInitialCategory = "Market Observation"
                                            showJournalEditor = true
                                        }
                                    )
                                    SpeedDialActionRow(
                                        label = if (activeCycle == null) stringResource(R.string.cd_start_session) else "Resume/Open Cycle",
                                        icon = Icons.Default.PlayArrow,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.primary,
                                        testTag = "fab_start_session",
                                        onClick = {
                                            fabExpanded = false
                                            if (activeCycle == null) viewModel.startNewCycle()
                                            else if (activeCycle?.isPaused == true) viewModel.resumeActiveCycle()
                                            navigateToTab(CyclesRoute)
                                        }
                                    )
                                    SpeedDialActionRow(
                                        label = stringResource(R.string.cd_record_voice),
                                        icon = Icons.Default.Mic,
                                        containerColor = LossRed,
                                        contentColor = Color.White,
                                        testTag = "fab_record_voice",
                                        onClick = {
                                            fabExpanded = false
                                            voiceTargetCycleId = activeCycle?.id
                                            voiceTargetJournalId = null
                                            showVoiceRecorder = true
                                        }
                                    )
                                    SpeedDialActionRow(
                                        label = stringResource(R.string.cd_add_journal),
                                        icon = Icons.Default.Book,
                                        containerColor = TelemetryBlue,
                                        contentColor = MaterialTheme.colorScheme.background,
                                        testTag = "fab_add_journal",
                                        onClick = {
                                            fabExpanded = false
                                            editingJournal = null
                                            journalDailyTemplate = false
                                            journalInitialCategory = "General Notes"
                                            showJournalEditor = true
                                        }
                                    )
                                    SpeedDialActionRow(
                                        label = stringResource(R.string.cd_add_trade),
                                        icon = Icons.Default.ShowChart,
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        testTag = "fab_add_trade",
                                        onClick = {
                                            fabExpanded = false
                                            editingTrade = null
                                            duplicateTradeTemplate = null
                                            preselectedTradeCycleId = activeCycle?.id
                                            showTradeEditor = true
                                        }
                                    )
                                }
                            }

                            FloatingActionButton(
                                onClick = { fabExpanded = !fabExpanded },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.testTag("quick_add_fab")
                            ) {
                                Icon(
                                    imageVector = if (fabExpanded) Icons.Default.Close else Icons.Default.Add,
                                    contentDescription = stringResource(R.string.cd_quick_add)
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        NavHost(
                            navController = navController,
                            startDestination = DashboardRoute
                        ) {
                            composable<DashboardRoute> {
                                HomeScreen(
                                    snapshot = homeSnapshot,
                                    settings = settings,
                                    cycles = cycles,
                                    activeCycle = activeCycle,
                                    milestones = milestones,
                                    strategies = strategies,
                                    dashboardFilter = dashboardFilter,
                                    nowMs = nowMs,
                                    onUpdateFilter = { viewModel.updateDashboardFilter(it) },
                                    onStartCycle = { viewModel.startNewCycle() },
                                    onOpenStartCycleDialog = { navigateToTab(CyclesRoute) },
                                    onPauseCycle = { viewModel.pauseActiveCycle() },
                                    onResumeCycle = { viewModel.resumeActiveCycle() },
                                    onRequestFinishCycle = { finishingCycle = it },
                                    onOpenCyclesTab = { navigateToTab(CyclesRoute) },
                                    onOpenDailyReview = {
                                        editingJournal = null
                                        journalDailyTemplate = true
                                        journalInitialCategory = "Daily Review"
                                        showJournalEditor = true
                                    },
                                    onSaveMilestone = { viewModel.saveMilestone(it) },
                                    onDeleteMilestone = { viewModel.deleteMilestone(it) }
                                )
                            }

                            composable<CyclesRoute> {
                                CyclesScreen(
                                    cycles = cycles,
                                    activeCycle = activeCycle,
                                    sessions = sessions,
                                    datasets = datasets,
                                    strategies = strategies,
                                    cycleMetricsMap = cycleMetricsMap,
                                    settings = settings,
                                    nowMs = nowMs,
                                    onStartCycleQuick = { viewModel.startNewCycle() },
                                    onStartCycleCustom = { ds, st, ver, cap, obj, beh, notes ->
                                        viewModel.startNewCycle(ds, st, ver, cap, obj, beh, notes)
                                    },
                                    onPauseCycle = { viewModel.pauseActiveCycle() },
                                    onResumeCycle = { viewModel.resumeActiveCycle() },
                                    onUpdateMonthProgress = { id, rec -> viewModel.updateMonthProgress(id, rec) },
                                    onUpdateReplayPointer = { id, m, d -> viewModel.updateCycleReplayPointer(id, m, d) },
                                    onRequestFinishCycle = { finishingCycle = it },
                                    onRequestEditCycle = { editingCompletedCycle = it },
                                    onToggleArchiveCycle = { viewModel.toggleArchiveCycle(it) },
                                    onRequestLogTradeInCycle = { cId ->
                                        editingTrade = null
                                        duplicateTradeTemplate = null
                                        preselectedTradeCycleId = cId
                                        showTradeEditor = true
                                    },
                                    onGetLinkedSummary = { id -> viewModel.getCycleLinkedData(id) },
                                    onDeleteCycle = { cycle, delLinked -> viewModel.deleteCycle(cycle, delLinked) }
                                )
                            }

                            composable<TradesRoute> {
                                TradesScreen(
                                    trades = trades,
                                    cycles = cycles,
                                    settings = settings,
                                    mediaStoreHelper = viewModel.mediaStoreHelper,
                                    onAddTrade = {
                                        editingTrade = null
                                        duplicateTradeTemplate = null
                                        preselectedTradeCycleId = activeCycle?.id
                                        showTradeEditor = true
                                    },
                                    onEditTrade = {
                                        editingTrade = it
                                        duplicateTradeTemplate = null
                                        preselectedTradeCycleId = it.cycleId
                                        showTradeEditor = true
                                    },
                                    onDuplicateTrade = {
                                        editingTrade = null
                                        duplicateTradeTemplate = it
                                        preselectedTradeCycleId = activeCycle?.id ?: it.cycleId
                                        showTradeEditor = true
                                    },
                                    onExportFilteredCsv = { uri, list -> viewModel.exportTradesCsv(uri, list) },
                                    onGetLinkedSummary = { id -> viewModel.getTradeLinkedData(id) },
                                    onDeleteTrade = { viewModel.deleteTrade(it) }
                                )
                            }

                            composable<JournalRoute> {
                                JournalScreen(
                                    entries = journals,
                                    voiceNotes = voiceNotes,
                                    cycles = cycles,
                                    trades = trades,
                                    playbackState = playbackState,
                                    mediaStoreHelper = viewModel.mediaStoreHelper,
                                    onAddEntry = { useTemplate, defaultCat ->
                                        editingJournal = null
                                        journalDailyTemplate = useTemplate
                                        journalInitialCategory = defaultCat
                                        showJournalEditor = true
                                    },
                                    onEditEntry = {
                                        editingJournal = it
                                        journalDailyTemplate = false
                                        journalInitialCategory = it.category
                                        showJournalEditor = true
                                    },
                                    onDeleteEntry = { viewModel.deleteJournalEntry(it) },
                                    onOpenVoiceRecorder = { cId, jId ->
                                        voiceTargetCycleId = cId ?: activeCycle?.id
                                        voiceTargetJournalId = jId
                                        showVoiceRecorder = true
                                    },
                                    onTogglePlayback = { viewModel.toggleVoicePlayback(it) },
                                    onSeekPlayback = { id, pos -> viewModel.seekVoicePlayback(id, pos) },
                                    onCycleSpeed = { viewModel.cyclePlaybackSpeed() },
                                    onRenameVoiceNote = { note, title -> viewModel.renameVoiceNote(note, title) },
                                    onDeleteVoiceNote = { viewModel.deleteVoiceNote(it) }
                                )
                            }

                            composable<InsightsRoute> {
                                InsightsScreen(
                                    cycles = cycles,
                                    trades = trades,
                                    journals = journals,
                                    mistakeTagMeta = mistakeTagMeta,
                                    weeklyReviews = weeklyReviews,
                                    cycleMetricsMap = cycleMetricsMap,
                                    settings = settings,
                                    onSaveMistakeMeta = { viewModel.saveMistakeMeta(it) },
                                    onGenerateWeeklyReview = { viewModel.generateWeeklyReview() }
                                )
                            }

                            composable<SettingsRoute> { }
                        }

                        if (fabExpanded) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.55f))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { fabExpanded = false }
                            )
                        }
                    }
                }
            }

            // Finish Cycle Review Sheet
            finishingCycle?.let { cycle ->
                val cycleTrades = remember(trades, cycle.id) { trades.filter { it.cycleId == cycle.id } }
                val computed = remember(cycle, cycleTrades) { AnalyticsEngine.computeCycleMetrics(cycle, cycleTrades) }
                CycleReviewSheet(
                    cycle = cycle,
                    loggedTradesCount = cycleTrades.size,
                    computedMetrics = computed,
                    isEditingCompleted = false,
                    mistakeOptions = settings.mistakeTags,
                    settings = settings,
                    onDismiss = { finishingCycle = null },
                    onSubmit = { rScore, cScore, fScore, eScore, tags, best, worst, imp, lesson, next, reason, mWins, mLosses, mBe, mPnl, mDd ->
                        viewModel.finishCycle(
                            cycle = cycle,
                            ruleScore = rScore,
                            confidenceScore = cScore,
                            focusScore = fScore,
                            emotionalScore = eScore,
                            mistakeTags = tags,
                            bestSetup = best,
                            worstSetup = worst,
                            biggestImprovement = imp,
                            biggestLesson = lesson,
                            whatToImproveNext = next,
                            incompleteConfirmReason = reason,
                            manualWins = mWins,
                            manualLosses = mLosses,
                            manualBreakevens = mBe,
                            manualNetPnlPaise = mPnl,
                            manualMaxDrawdownPaise = mDd,
                            onComplete = { finishingCycle = null }
                        )
                    }
                )
            }

            // Edit Completed Cycle Review Sheet
            editingCompletedCycle?.let { cycle ->
                val cycleTrades = remember(trades, cycle.id) { trades.filter { it.cycleId == cycle.id } }
                val computed = remember(cycle, cycleTrades) { AnalyticsEngine.computeCycleMetrics(cycle, cycleTrades) }
                CycleReviewSheet(
                    cycle = cycle,
                    loggedTradesCount = cycleTrades.size,
                    computedMetrics = computed,
                    isEditingCompleted = true,
                    mistakeOptions = settings.mistakeTags,
                    settings = settings,
                    onDismiss = { editingCompletedCycle = null },
                    onSubmit = { rScore, cScore, fScore, eScore, tags, best, worst, imp, lesson, next, _, mWins, mLosses, _, mPnl, mDd ->
                        viewModel.updateCompletedCycle(
                            cycle = cycle,
                            ruleScore = rScore,
                            confidenceScore = cScore,
                            focusScore = fScore,
                            emotionalScore = eScore,
                            mistakeTags = tags,
                            bestSetup = best,
                            worstSetup = worst,
                            biggestImprovement = imp,
                            biggestLesson = lesson,
                            whatToImproveNext = next,
                            manualWins = mWins,
                            manualLosses = mLosses,
                            manualNetPnlPaise = mPnl,
                            manualMaxDrawdownPaise = mDd,
                            onDone = { editingCompletedCycle = null }
                        )
                    }
                )
            }

            if (showTradeEditor) {
                TradeEditorSheet(
                    editingTrade = editingTrade,
                    duplicateFromTrade = duplicateTradeTemplate,
                    cycles = cycles,
                    activeCycle = activeCycle,
                    preselectedCycleId = preselectedTradeCycleId,
                    allTrades = trades,
                    tradeTemplates = tradeTemplates,
                    strategies = strategies,
                    settings = settings,
                    mediaStoreHelper = viewModel.mediaStoreHelper,
                    onImportImage = { viewModel.importImageFromUri(it) },
                    onCreateCameraUri = { viewModel.createCameraCaptureUri() },
                    onCommitCameraPhoto = { viewModel.commitCameraPhoto(it) },
                    onAutoStartCycle = { viewModel.ensureActiveOrCreateCycle() },
                    onSaveTrade = { trade, allowDup, onDup, onSaved -> viewModel.saveTrade(trade, allowDup, onDup, onSaved) },
                    onDismiss = {
                        showTradeEditor = false
                        editingTrade = null
                        duplicateTradeTemplate = null
                    }
                )
            }

            if (showJournalEditor) {
                JournalEditorSheet(
                    editingEntry = editingJournal,
                    useDailyTemplate = journalDailyTemplate,
                    initialCategory = journalInitialCategory,
                    cycles = cycles,
                    trades = trades,
                    settings = settings,
                    mediaStoreHelper = viewModel.mediaStoreHelper,
                    onLoadDraft = { viewModel.loadJournalDraft() },
                    onSaveDraft = { viewModel.saveJournalDraft(it) },
                    onClearDraft = { viewModel.clearJournalDraft() },
                    onImportImage = { viewModel.importImageFromUri(it) },
                    onCreateCameraUri = { viewModel.createCameraCaptureUri() },
                    onCommitCameraPhoto = { viewModel.commitCameraPhoto(it) },
                    onSaveEntry = { viewModel.saveJournalEntry(it) },
                    onDismiss = {
                        showJournalEditor = false
                        editingJournal = null
                        journalDailyTemplate = false
                    }
                )
            }

            if (showVoiceRecorder) {
                VoiceRecorderSheet(
                    recorderState = recorderState,
                    activeCycle = activeCycle,
                    initialCycleId = voiceTargetCycleId,
                    onStartRecording = { viewModel.startVoiceRecording() },
                    onPauseRecording = { viewModel.pauseVoiceRecording() },
                    onResumeRecording = { viewModel.resumeVoiceRecording() },
                    onStopAndSave = { title, cId ->
                        viewModel.stopAndSaveVoiceNote(title, cId, null, voiceTargetJournalId)
                    },
                    onCancelRecording = { viewModel.cancelVoiceRecording() },
                    onClearError = { viewModel.clearRecorderError() },
                    onDismiss = { showVoiceRecorder = false }
                )
            }

            if (showQuickMistakeDialog) {
                QuickMistakeLogDialog(
                    mistakeOptions = settings.mistakeTags,
                    activeCycleId = activeCycle?.id,
                    timezoneId = settings.timezoneId,
                    onSaveAsJournal = { entry ->
                        viewModel.saveJournalEntry(entry)
                        showQuickMistakeDialog = false
                    },
                    onDismiss = { showQuickMistakeDialog = false }
                )
            }

            celebrationCycleNum?.let { num ->
                CycleCelebrationOverlay(cycleNumber = num, onDismiss = { viewModel.dismissCelebration() })
            }
        }
    }
}

@Composable
private fun QuickMistakeLogDialog(
    mistakeOptions: List<String>,
    activeCycleId: Long?,
    timezoneId: String,
    onSaveAsJournal: (JournalEntryEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick Log Trading Mistake") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SelectableTagGrid(
                    options = mistakeOptions.take(12),
                    selected = selected,
                    onToggle = { tag -> selected = if (tag in selected) selected - tag else selected + tag }
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Trigger / What happened?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val now = IstDateUtils.nowMs()
                    val today = IstDateUtils.todayIstIso(now, timezoneId)
                    onSaveAsJournal(
                        JournalEntryEntity(
                            dateIso = today,
                            createdAtMs = now,
                            updatedAtMs = now,
                            title = "Mistake Log: ${selected.firstOrNull() ?: "Discipline Note"}",
                            mood = 2,
                            body = note.trim().ifBlank { "Logged quick behavioral mistake." },
                            tagsJson = JsonListCodec.encodeStringList(selected.toList()),
                            linkedCycleId = activeCycleId,
                            category = "Trading Psychology",
                            emotionalState = "Frustrated"
                        )
                    )
                },
                enabled = selected.isNotEmpty() || note.isNotBlank()
            ) { Text("Log Mistake") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun BiometricLockOverlay(
    errorMsg: String?,
    onUnlockClick: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        TerminalCard(modifier = Modifier.padding(24.dp).widthIn(max = 380.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Default.Lock, contentDescription = "App locked", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                Text(
                    text = "Backtest Journal Locked",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Authenticate with Biometrics or Device PIN/Pattern to access your journal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = LossRed) }
                Button(onClick = onUnlockClick, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Unlock Journal", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SpeedDialActionRow(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            )
        }
        SmallFloatingActionButton(
            onClick = onClick,
            containerColor = containerColor,
            contentColor = contentColor,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag(testTag)
        ) {
            Icon(imageVector = icon, contentDescription = label)
        }
    }
}
