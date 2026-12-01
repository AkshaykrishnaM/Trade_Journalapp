package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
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
import coil.compose.AsyncImage
import com.example.BacktestApplication
import com.example.MainActivity
import com.example.R
import com.example.data.local.CycleEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.ReferenceItemEntity
import com.example.data.local.SettingsEntity
import com.example.data.local.TradeEntity
import com.example.domain.AnalyticsEngine
import com.example.domain.DashboardFilter
import com.example.domain.IstDateUtils
import com.example.media.MediaStoreHelper
import com.example.ui.components.AnnotatedImageViewerDialog
import com.example.ui.components.CycleCelebrationOverlay
import com.example.ui.components.DisciplineModalDialog
import com.example.ui.components.EdgePrinterBrandBadge
import com.example.ui.components.GlobalSearchResult
import com.example.ui.components.GlobalSearchSheet
import com.example.ui.components.TerminalCard
import com.example.ui.components.rememberPerformHaptic
import com.example.ui.screens.CycleReviewSheet
import com.example.ui.screens.CyclesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.JournalEditorSheet
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.PlaybookScreen
import com.example.ui.screens.ReferencesScreen
import com.example.ui.screens.RulebookPlanScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.TradeEditorPrefill
import com.example.ui.screens.TradeEditorSheet
import com.example.ui.screens.TradesScreen
import com.example.ui.screens.VoiceRecorderSheet
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.SignalBlue
import com.example.ui.theme.TelemetryBlue
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable object DashboardRoute
@Serializable object TradesRoute
@Serializable object PlaybookRoute
@Serializable object JournalRoute
@Serializable object ToolsRoute
@Serializable object CyclesRoute
@Serializable object InsightsRoute
@Serializable object ReferencesRoute
@Serializable object RulebookRoute
@Serializable object SettingsRoute

enum class MainTab(
    val routeObj: Any,
    val tagKey: String,
    val title: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(DashboardRoute, "home", "EdgePrinter", R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    TRADES(TradesRoute, "trades", "Trades", R.string.nav_trades, Icons.AutoMirrored.Filled.ShowChart, Icons.AutoMirrored.Outlined.ShowChart),
    PLAYBOOK(PlaybookRoute, "playbook", "Playbook", R.string.nav_playbook, Icons.Filled.AutoStories, Icons.Outlined.AutoStories),
    JOURNAL(JournalRoute, "journal", "Journal", R.string.nav_journal, Icons.Filled.Book, Icons.Outlined.Book),
    TOOLS(ToolsRoute, "tools", "Tools", R.string.nav_tools, Icons.Filled.Calculate, Icons.Outlined.Calculate)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BacktestJournalApp(viewModel: BacktestViewModel) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()
    val doHaptic = rememberPerformHaptic()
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

    // v3 workspace streams
    val setupModels by viewModel.setupModels.collectAsStateWithLifecycle()
    val references by viewModel.references.collectAsStateWithLifecycle()
    val experiments by viewModel.experiments.collectAsStateWithLifecycle()
    val opportunities by viewModel.opportunities.collectAsStateWithLifecycle()
    val mediaAnnotations by viewModel.mediaAnnotations.collectAsStateWithLifecycle()
    val instrumentPresets by viewModel.instrumentPresets.collectAsStateWithLifecycle()
    val calculatorPresets by viewModel.calculatorPresets.collectAsStateWithLifecycle()
    val tradingRules by viewModel.tradingRules.collectAsStateWithLifecycle()
    val dailyPlans by viewModel.dailyPlans.collectAsStateWithLifecycle()
    val savedFilters by viewModel.savedFilters.collectAsStateWithLifecycle()

    val activeCycle by viewModel.activeCycle.collectAsStateWithLifecycle()
    val nowMs by viewModel.nowMs.collectAsStateWithLifecycle()
    val dashboardFilter by viewModel.dashboardFilter.collectAsStateWithLifecycle()
    val cycleMetricsMap by viewModel.cycleMetricsMap.collectAsStateWithLifecycle()
    val homeSnapshot by viewModel.homeSnapshot.collectAsStateWithLifecycle()
    val recorderState by viewModel.recorderState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val celebrationCycleNum by viewModel.celebrationCycleNumber.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val lastDeletedTrade by viewModel.lastDeletedTrade.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
    val lockError by viewModel.lockError.collectAsStateWithLifecycle()
    val backupPreview by viewModel.backupPreview.collectAsStateWithLifecycle()
    val storageInfo by viewModel.storageInfo.collectAsStateWithLifecycle()

    val showDisciplineModal by viewModel.showDisciplineModal.collectAsStateWithLifecycle()
    val pendingSharedImageUris by viewModel.pendingSharedImageUris.collectAsStateWithLifecycle()
    val pendingShortcutAction by viewModel.pendingShortcutAction.collectAsStateWithLifecycle()
    val selectedToolsTab by viewModel.selectedToolsTab.collectAsStateWithLifecycle()

    var fabExpanded by remember { mutableStateOf(false) }
    var showWorkspaceMenu by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var appliedInitialLanding by remember { mutableStateOf(false) }

    // Deep-link / filtered screen states
    var tradesInitialFilter by remember { mutableStateOf(DashboardFilter()) }
    var inspectSetupId by remember { mutableStateOf<Long?>(null) }
    var inspectReferenceId by remember { mutableStateOf<Long?>(null) }

    // Modal sheet & quick action states
    var finishingCycle by remember { mutableStateOf<CycleEntity?>(null) }
    var editingCompletedCycle by remember { mutableStateOf<CycleEntity?>(null) }
    var showTradeEditor by remember { mutableStateOf(false) }
    var editingTrade by remember { mutableStateOf<TradeEntity?>(null) }
    var duplicatingTrade by remember { mutableStateOf<TradeEntity?>(null) }
    var tradePrefill by remember { mutableStateOf<TradeEditorPrefill?>(null) }

    var showJournalEditor by remember { mutableStateOf(false) }
    var editingJournal by remember { mutableStateOf<JournalEntryEntity?>(null) }
    var journalDailyTemplate by remember { mutableStateOf(false) }
    var journalInitialCategory by remember { mutableStateOf("Daily Journal") }
    var journalPreAttachedPhotos by remember { mutableStateOf<List<String>>(emptyList()) }

    var showVoiceRecorder by remember { mutableStateOf(false) }
    var voiceTargetCycleId by remember { mutableStateOf<Long?>(null) }
    var voiceTargetJournalId by remember { mutableStateOf<Long?>(null) }

    var annotatorRequest by remember { mutableStateOf<Pair<List<String>, Int>?>(null) }
    var intakeImagePaths by remember { mutableStateOf<List<String>>(emptyList()) }

    val quickRefImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val imported = uris.mapNotNull { viewModel.importImageFromUri(it) }
                if (imported.isNotEmpty()) {
                    intakeImagePaths = imported
                } else {
                    viewModel.showMessage("Failed to import selected image.")
                }
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage, lastDeletedTrade) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        val canUndo = lastDeletedTrade != null
        val result = snackbarHostState.showSnackbar(
            message = msg,
            actionLabel = if (canUndo) "UNDO" else null,
            duration = if (canUndo) SnackbarDuration.Long else SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed && canUndo) {
            viewModel.undoDeleteTrade()
        }
        viewModel.clearSnackbar()
    }

    fun navigateToRoute(route: Any) {
        fabExpanded = false
        showWorkspaceMenu = false
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openTradeEditor(
        edit: TradeEntity? = null,
        duplicateFrom: TradeEntity? = null,
        prefill: TradeEditorPrefill? = null
    ) {
        fabExpanded = false
        editingTrade = edit
        duplicatingTrade = duplicateFrom
        tradePrefill = prefill
        showTradeEditor = true
    }

    fun openJournalEditor(
        edit: JournalEntryEntity? = null,
        useDailyTemplate: Boolean = false,
        category: String = "Daily Journal",
        preAttachedPhotos: List<String> = emptyList()
    ) {
        fabExpanded = false
        editingJournal = edit
        journalDailyTemplate = useDailyTemplate
        journalInitialCategory = category
        journalPreAttachedPhotos = preAttachedPhotos
        showJournalEditor = true
    }

    // Apply user-configured landing tab once at startup
    LaunchedEffect(settings.id, settings.defaultLandingTab, appliedInitialLanding) {
        if (!appliedInitialLanding) {
            appliedInitialLanding = true
            when (settings.defaultLandingTab) {
                "TRADES" -> navigateToRoute(TradesRoute)
                "PLAYBOOK" -> navigateToRoute(PlaybookRoute)
                "JOURNAL" -> navigateToRoute(JournalRoute)
                "TOOLS" -> navigateToRoute(ToolsRoute)
                else -> Unit
            }
        }
    }

    // Process incoming Android Share Sheet images once unlocked
    LaunchedEffect(pendingSharedImageUris, isLocked) {
        if (!isLocked && pendingSharedImageUris.isNotEmpty()) {
            val uris = pendingSharedImageUris
            viewModel.clearSharedImages()
            val imported = uris.mapNotNull { viewModel.importImageFromUri(it) }
            if (imported.isNotEmpty()) {
                intakeImagePaths = imported
            } else {
                viewModel.showMessage("Could not import shared image.")
            }
        }
    }

    // Process App Shortcuts once unlocked
    LaunchedEffect(pendingShortcutAction, isLocked) {
        val action = pendingShortcutAction
        if (!isLocked && action != null) {
            viewModel.consumeShortcutAction()
            when (action) {
                MainActivity.SHORTCUT_TRADE -> openTradeEditor(
                    prefill = TradeEditorPrefill(tradeMode = dashboardFilter.tradeMode ?: settings.defaultTradeMode)
                )
                MainActivity.SHORTCUT_TOOLS -> {
                    viewModel.selectToolsTab(0)
                    navigateToRoute(ToolsRoute)
                }
                MainActivity.SHORTCUT_JOURNAL -> openJournalEditor()
                MainActivity.SHORTCUT_VOICE -> {
                    voiceTargetCycleId = activeCycle?.id
                    voiceTargetJournalId = null
                    showVoiceRecorder = true
                }
            }
        }
    }

    val currentDest = backStackEntry?.destination
    val isSettingsRoute = currentDest?.hasRoute<SettingsRoute>() == true
    val activeTab: MainTab? = MainTab.entries.firstOrNull { tab ->
        when (tab) {
            MainTab.HOME -> currentDest?.hasRoute<DashboardRoute>() == true
            MainTab.TRADES -> currentDest?.hasRoute<TradesRoute>() == true
            MainTab.PLAYBOOK -> currentDest?.hasRoute<PlaybookRoute>() == true
            MainTab.JOURNAL -> currentDest?.hasRoute<JournalRoute>() == true
            MainTab.TOOLS -> currentDest?.hasRoute<ToolsRoute>() == true
        }
    }
    val topBarTitle = when {
        currentDest?.hasRoute<DashboardRoute>() == true -> "EdgePrinter"
        currentDest?.hasRoute<TradesRoute>() == true -> "Trades"
        currentDest?.hasRoute<PlaybookRoute>() == true -> "Playbook"
        currentDest?.hasRoute<JournalRoute>() == true -> "Journal"
        currentDest?.hasRoute<ToolsRoute>() == true -> "Tools"
        currentDest?.hasRoute<CyclesRoute>() == true -> "Training Cycles"
        currentDest?.hasRoute<InsightsRoute>() == true -> "Analytics"
        currentDest?.hasRoute<ReferencesRoute>() == true -> "References & Lab"
        currentDest?.hasRoute<RulebookRoute>() == true -> "Rulebook & Plan"
        else -> "EdgePrinter"
    }
    val isSecondaryRoute = currentDest != null && activeTab == null && !isSettingsRoute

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
            instrumentPresets = instrumentPresets,
            storageInfo = storageInfo,
            backupPreview = backupPreview,
            canUseBiometrics = viewModel.canUseBiometrics(),
            isBusy = isBusy,
            onSaveSettings = { viewModel.saveSettings(it) },
            onSaveDataset = { viewModel.saveDataset(it) },
            onDeleteDataset = { viewModel.deleteDataset(it) },
            onSaveStrategy = { viewModel.saveStrategy(it) },
            onDeleteStrategy = { viewModel.deleteStrategy(it) },
            onSaveInstrumentPreset = { viewModel.saveInstrumentPreset(it) },
            onDeleteInstrumentPreset = { viewModel.deleteInstrumentPreset(it) },
            onPreviewDisciplineModal = {
                navController.popBackStack()
                viewModel.previewDisciplineModal()
            },
            onOpenRulebook = {
                navController.popBackStack()
                navigateToRoute(RulebookRoute)
            },
            onRefreshStorageInfo = { viewModel.refreshStorageInfo() },
            onCleanupOrphanMedia = { viewModel.cleanupOrphanMediaNow() },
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
                                onClick = {
                                    doHaptic()
                                    navigateToRoute(tab.routeObj)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes), maxLines = 1) },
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
                        TopAppBar(
                            navigationIcon = {
                                if (isSecondaryRoute) {
                                    IconButton(
                                        onClick = {
                                            fabExpanded = false
                                            navController.popBackStack()
                                        },
                                        modifier = Modifier.testTag("top_bar_back_button")
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = stringResource(R.string.cd_back)
                                        )
                                    }
                                } else {
                                    Box(modifier = Modifier.padding(start = 12.dp, end = 4.dp)) {
                                        EdgePrinterBrandBadge(size = 30.dp)
                                    }
                                }
                            },
                            title = {
                                Text(
                                    text = topBarTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            actions = {
                                activeCycle?.let { active ->
                                    val color = if (active.isRunning) ProfitGreen else WarningAmber
                                    val bg = color.copy(alpha = 0.14f)
                                    Surface(
                                        modifier = Modifier
                                            .padding(end = 2.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { navigateToRoute(CyclesRoute) }
                                            .testTag("top_bar_active_cycle_pill"),
                                        shape = RoundedCornerShape(10.dp),
                                        color = bg,
                                        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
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
                                        showGlobalSearch = true
                                    },
                                    modifier = Modifier.testTag("top_bar_search_button")
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = stringResource(R.string.cd_search))
                                }
                                IconButton(
                                    onClick = {
                                        fabExpanded = false
                                        showWorkspaceMenu = true
                                    },
                                    modifier = Modifier.testTag("top_bar_workspace_menu")
                                ) {
                                    Icon(Icons.Default.Apps, contentDescription = stringResource(R.string.cd_workspace_menu))
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                        )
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
                                        onClick = {
                                            doHaptic()
                                            navigateToRoute(tab.routeObj)
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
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
                                        label = stringResource(R.string.cd_start_session),
                                        icon = Icons.Default.PlayArrow,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = ProfitGreen,
                                        testTag = "fab_start_session",
                                        onClick = {
                                            fabExpanded = false
                                            if (activeCycle == null) viewModel.startNewCycle()
                                            else if (activeCycle?.isPaused == true) viewModel.resumeActiveCycle()
                                            navigateToRoute(CyclesRoute)
                                        }
                                    )
                                    SpeedDialActionRow(
                                        label = stringResource(R.string.cd_open_calculator),
                                        icon = Icons.Default.Calculate,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = SignalBlue,
                                        testTag = "fab_open_calculator",
                                        onClick = {
                                            fabExpanded = false
                                            viewModel.selectToolsTab(0)
                                            navigateToRoute(ToolsRoute)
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
                                        label = stringResource(R.string.cd_add_reference),
                                        icon = Icons.Default.Image,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = LavenderAccent,
                                        testTag = "fab_add_reference",
                                        onClick = {
                                            fabExpanded = false
                                            BacktestApplication.suppressNextForegroundTrigger()
                                            quickRefImagePicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                    )
                                    SpeedDialActionRow(
                                        label = stringResource(R.string.cd_add_journal),
                                        icon = Icons.Default.Book,
                                        containerColor = TelemetryBlue,
                                        contentColor = MaterialTheme.colorScheme.background,
                                        testTag = "fab_add_journal",
                                        onClick = { openJournalEditor() }
                                    )
                                    SpeedDialActionRow(
                                        label = stringResource(R.string.cd_add_trade),
                                        icon = Icons.AutoMirrored.Filled.ShowChart,
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        testTag = "fab_add_trade",
                                        onClick = {
                                            openTradeEditor(
                                                prefill = TradeEditorPrefill(
                                                    tradeMode = dashboardFilter.tradeMode ?: settings.defaultTradeMode
                                                )
                                            )
                                        }
                                    )
                                }
                            }

                            FloatingActionButton(
                                onClick = {
                                    doHaptic()
                                    fabExpanded = !fabExpanded
                                },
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
                                    trades = trades,
                                    journals = journals,
                                    setupModels = setupModels,
                                    dailyPlans = dailyPlans,
                                    tradingRules = tradingRules,
                                    milestones = milestones,
                                    dashboardFilter = dashboardFilter,
                                    nowMs = nowMs,
                                    onUpdateFilter = { viewModel.updateDashboardFilter(it) },
                                    onSaveSettings = { viewModel.saveSettings(it) },
                                    onCaptureTrade = { mode ->
                                        openTradeEditor(prefill = TradeEditorPrefill(tradeMode = mode))
                                    },
                                    onOpenTradesFiltered = { filter ->
                                        tradesInitialFilter = filter
                                        navigateToRoute(TradesRoute)
                                    },
                                    onOpenPlaybook = { setupId ->
                                        inspectSetupId = setupId
                                        navigateToRoute(PlaybookRoute)
                                    },
                                    onOpenJournal = { navigateToRoute(JournalRoute) },
                                    onOpenNewJournal = { useDailyTemplate, category ->
                                        openJournalEditor(
                                            useDailyTemplate = useDailyTemplate,
                                            category = category
                                        )
                                    },
                                    onOpenVoiceRecorder = {
                                        voiceTargetCycleId = activeCycle?.id
                                        voiceTargetJournalId = null
                                        showVoiceRecorder = true
                                    },
                                    onOpenTools = { tabIdx ->
                                        viewModel.selectToolsTab(tabIdx)
                                        navigateToRoute(ToolsRoute)
                                    },
                                    onOpenRulebookPlan = { navigateToRoute(RulebookRoute) },
                                    onOpenAnalytics = { navigateToRoute(InsightsRoute) },
                                    onOpenCyclesTab = { navigateToRoute(CyclesRoute) },
                                    onStartCycle = { viewModel.startNewCycle() },
                                    onPauseCycle = { viewModel.pauseActiveCycle() },
                                    onResumeCycle = { viewModel.resumeActiveCycle() },
                                    onRequestFinishCycle = { finishingCycle = it },
                                    onSaveMilestone = { viewModel.saveMilestone(it) },
                                    onDeleteMilestone = { viewModel.deleteMilestone(it) }
                                )
                            }

                            composable<TradesRoute> {
                                TradesScreen(
                                    settings = settings,
                                    cycles = cycles,
                                    trades = trades,
                                    opportunities = opportunities,
                                    setupModels = setupModels,
                                    savedFilters = savedFilters,
                                    mediaStoreHelper = viewModel.mediaStoreHelper,
                                    initialFilter = tradesInitialFilter,
                                    onAddTrade = { prefill -> openTradeEditor(prefill = prefill) },
                                    onEditTrade = { t -> openTradeEditor(edit = t) },
                                    onDuplicateTrade = { t -> openTradeEditor(duplicateFrom = t) },
                                    onDeleteTrade = { viewModel.deleteTrade(it) },
                                    onBulkUpdateTrades = { list, tag, status -> viewModel.bulkUpdateTrades(list, tag, status) },
                                    onBulkDeleteTrades = { viewModel.deleteTradesBulk(it) },
                                    onSaveOpportunity = { viewModel.saveOpportunity(it) },
                                    onDeleteOpportunity = { viewModel.deleteOpportunity(it) },
                                    onSaveSavedFilter = { viewModel.saveSavedFilter(it) },
                                    onDeleteSavedFilter = { viewModel.deleteSavedFilter(it) },
                                    onExportTradesCsv = { uri, list -> viewModel.exportTradesCsv(uri, list) },
                                    onOpenImageAnnotator = { paths, idx -> annotatorRequest = paths to idx },
                                    onImportImage = { viewModel.importImageFromUri(it) }
                                )
                            }

                            composable<PlaybookRoute> {
                                PlaybookScreen(
                                    settings = settings,
                                    setupModels = setupModels,
                                    trades = trades,
                                    references = references,
                                    mediaStoreHelper = viewModel.mediaStoreHelper,
                                    initialInspectSetupId = inspectSetupId,
                                    onConsumeInspectSetupId = { inspectSetupId = null },
                                    onLoadVersions = { setupId -> viewModel.getVersionsForSetup(setupId) },
                                    onSaveSetup = { setup, summary -> viewModel.saveSetupModel(setup, summary) },
                                    onCloneSetup = { viewModel.cloneSetupModel(it) },
                                    onTogglePin = { viewModel.toggleSetupPin(it) },
                                    onToggleFav = { viewModel.toggleSetupFav(it) },
                                    onDeleteSetup = { viewModel.deleteSetupModel(it) },
                                    onUseSetupInTrade = { setup ->
                                        openTradeEditor(
                                            prefill = TradeEditorPrefill(
                                                tradeMode = dashboardFilter.tradeMode ?: settings.defaultTradeMode,
                                                setupId = setup.id,
                                                setupName = setup.title
                                            )
                                        )
                                    },
                                    onOpenImageAnnotator = { paths, idx -> annotatorRequest = paths to idx },
                                    onImportImage = { viewModel.importImageFromUri(it) }
                                )
                            }

                            composable<JournalRoute> {
                                JournalScreen(
                                    entries = journals,
                                    voiceNotes = voiceNotes,
                                    cycles = cycles,
                                    trades = trades,
                                    setupModels = setupModels,
                                    references = references,
                                    playbackState = playbackState,
                                    mediaStoreHelper = viewModel.mediaStoreHelper,
                                    onAddEntry = { useTemplate, defaultCat ->
                                        openJournalEditor(
                                            useDailyTemplate = useTemplate,
                                            category = defaultCat
                                        )
                                    },
                                    onEditEntry = { entry -> openJournalEditor(edit = entry) },
                                    onSaveEntryDirect = { entry -> viewModel.saveJournalEntry(entry) },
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
                                    onDeleteVoiceNote = { viewModel.deleteVoiceNote(it) },
                                    onBuildOpenDocIntent = { path, mime -> viewModel.buildOpenDocumentIntent(path, mime) },
                                    onOpenImageAnnotator = { paths, idx -> annotatorRequest = paths to idx },
                                    onShowMessage = { viewModel.showMessage(it) }
                                )
                            }

                            composable<ToolsRoute> {
                                ToolsScreen(
                                    settings = settings,
                                    instrumentPresets = instrumentPresets,
                                    calculatorPresets = calculatorPresets,
                                    selectedTab = selectedToolsTab,
                                    onSelectTab = { viewModel.selectToolsTab(it) },
                                    onSaveCalculatorPreset = { viewModel.saveCalculatorPreset(it) },
                                    onDeleteCalculatorPreset = { viewModel.deleteCalculatorPreset(it) },
                                    onApplyToTrade = { prefill -> openTradeEditor(prefill = prefill) },
                                    onShowMessage = { viewModel.showMessage(it) }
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
                                        val c = cycles.firstOrNull { it.id == cId }
                                        openTradeEditor(
                                            prefill = TradeEditorPrefill(
                                                tradeMode = TradeEntity.MODE_BACKTEST,
                                                setupName = c?.strategyName?.takeIf { it.isNotBlank() }
                                            )
                                        )
                                    },
                                    onGetLinkedSummary = { id -> viewModel.getCycleLinkedData(id) },
                                    onDeleteCycle = { cycle, delLinked -> viewModel.deleteCycle(cycle, delLinked) }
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

                            composable<ReferencesRoute> {
                                ReferencesScreen(
                                    references = references,
                                    experiments = experiments,
                                    setupModels = setupModels,
                                    datasets = datasets,
                                    mediaStoreHelper = viewModel.mediaStoreHelper,
                                    initialInspectReferenceId = inspectReferenceId,
                                    onConsumeInspectReferenceId = { inspectReferenceId = null },
                                    onImportImage = { viewModel.importImageFromUri(it) },
                                    onImportDocument = { viewModel.importDocumentFromUri(it) },
                                    onBuildOpenDocIntent = { path, mime -> viewModel.buildOpenDocumentIntent(path, mime) },
                                    onSaveReference = { viewModel.saveReferenceItem(it) },
                                    onDeleteReference = { viewModel.deleteReferenceItem(it) },
                                    onSaveExperiment = { viewModel.saveExperiment(it) },
                                    onDeleteExperiment = { viewModel.deleteExperiment(it) },
                                    onOpenImageAnnotator = { paths, idx -> annotatorRequest = paths to idx },
                                    onShowMessage = { viewModel.showMessage(it) }
                                )
                            }

                            composable<RulebookRoute> {
                                RulebookPlanScreen(
                                    settings = settings,
                                    tradingRules = tradingRules,
                                    dailyPlans = dailyPlans,
                                    onSaveRule = { viewModel.saveTradingRule(it) },
                                    onDeleteRule = { viewModel.deleteTradingRule(it) },
                                    onSaveDailyPlan = { viewModel.saveDailyPlan(it) }
                                )
                            }

                            composable<SettingsRoute> { }
                        }

                        if (fabExpanded) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.58f))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { fabExpanded = false }
                            )
                        }
                    }
                }
            }

            // Workspace Menu Sheet
            if (showWorkspaceMenu) {
                WorkspaceMenuSheet(
                    activeCycle = activeCycle,
                    tradesCount = trades.size,
                    referencesCount = references.size,
                    rulesCount = tradingRules.count { it.isActive },
                    onNavigateCycles = { navigateToRoute(CyclesRoute) },
                    onNavigateInsights = { navigateToRoute(InsightsRoute) },
                    onNavigateReferences = { navigateToRoute(ReferencesRoute) },
                    onNavigateRulebook = { navigateToRoute(RulebookRoute) },
                    onNavigateSettings = {
                        showWorkspaceMenu = false
                        viewModel.refreshStorageInfo()
                        navController.navigate(SettingsRoute)
                    },
                    onShowDisciplineQuotes = {
                        showWorkspaceMenu = false
                        viewModel.previewDisciplineModal()
                    },
                    onDismiss = { showWorkspaceMenu = false }
                )
            }

            // Global Search Sheet
            if (showGlobalSearch) {
                GlobalSearchSheet(
                    trades = trades,
                    setups = setupModels,
                    references = references,
                    experiments = experiments,
                    opportunities = opportunities,
                    journals = journals,
                    voiceNotes = voiceNotes,
                    cycles = cycles,
                    onSelectResult = { res ->
                        showGlobalSearch = false
                        when (res) {
                            is GlobalSearchResult.TradeHit -> openTradeEditor(edit = res.trade)
                            is GlobalSearchResult.SetupHit -> {
                                inspectSetupId = res.setup.id
                                navigateToRoute(PlaybookRoute)
                            }
                            is GlobalSearchResult.ReferenceHit -> {
                                inspectReferenceId = res.item.id
                                navigateToRoute(ReferencesRoute)
                            }
                            is GlobalSearchResult.ExperimentHit -> navigateToRoute(ReferencesRoute)
                            is GlobalSearchResult.OpportunityHit -> {
                                tradesInitialFilter = DashboardFilter(searchText = res.opp.instrument)
                                navigateToRoute(TradesRoute)
                            }
                            is GlobalSearchResult.JournalHit -> openJournalEditor(edit = res.entry)
                            is GlobalSearchResult.VoiceHit -> {
                                navigateToRoute(JournalRoute)
                                viewModel.toggleVoicePlayback(res.note)
                            }
                            is GlobalSearchResult.CycleHit -> navigateToRoute(CyclesRoute)
                        }
                    },
                    onDismiss = { showGlobalSearch = false }
                )
            }

            // Mandatory App-Open Discipline Modal (once per genuine foreground session after unlock)
            if (showDisciplineModal) {
                DisciplineModalDialog(
                    settings = settings,
                    activeRules = tradingRules,
                    onDismiss = { viewModel.dismissDisciplineModal() },
                    onEditPreferences = {
                        viewModel.refreshStorageInfo()
                        navController.navigate(SettingsRoute)
                    }
                )
            }

            // Image Intake Dialog (from Android Share Sheet or Speed-Dial Screenshot / Reference)
            if (intakeImagePaths.isNotEmpty()) {
                ImageIntakeDialog(
                    imagePaths = intakeImagePaths,
                    mediaStoreHelper = viewModel.mediaStoreHelper,
                    onAttachToTrade = {
                        val paths = intakeImagePaths
                        intakeImagePaths = emptyList()
                        openTradeEditor(
                            prefill = TradeEditorPrefill(
                                tradeMode = dashboardFilter.tradeMode ?: settings.defaultTradeMode,
                                attachedImagePaths = paths
                            )
                        )
                    },
                    onSaveAsReferences = { titlePrefix, folder ->
                        val now = IstDateUtils.nowMs()
                        intakeImagePaths.forEachIndexed { idx, relPath ->
                            val itemTitle = if (intakeImagePaths.size == 1) {
                                titlePrefix.ifBlank { "Chart Reference" }
                            } else {
                                "${titlePrefix.ifBlank { "Chart Reference" }} #${idx + 1}"
                            }
                            viewModel.saveReferenceItem(
                                ReferenceItemEntity(
                                    title = itemTitle,
                                    type = ReferenceItemEntity.TYPE_IMAGE,
                                    uriOrPath = relPath,
                                    folder = folder.ifBlank { "Charts" },
                                    caption = "Imported screenshot",
                                    createdAtMs = now + idx,
                                    updatedAtMs = now + idx
                                )
                            )
                        }
                        intakeImagePaths = emptyList()
                        navigateToRoute(ReferencesRoute)
                    },
                    onAttachToJournal = {
                        val paths = intakeImagePaths
                        intakeImagePaths = emptyList()
                        openJournalEditor(preAttachedPhotos = paths)
                    },
                    onDismiss = { intakeImagePaths = emptyList() }
                )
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
                val initialForEditor = remember(editingTrade, duplicatingTrade) {
                    editingTrade ?: duplicatingTrade?.copy(
                        id = 0L,
                        uuid = UUID.randomUUID().toString(),
                        createdAtMs = System.currentTimeMillis(),
                        actualCaptureTimestampMs = System.currentTimeMillis()
                    )
                }
                TradeEditorSheet(
                    settings = settings,
                    activeCycle = activeCycle,
                    cycles = cycles,
                    existingTrades = trades,
                    setupModels = setupModels,
                    tradingRules = tradingRules,
                    instrumentPresets = instrumentPresets,
                    templates = tradeTemplates,
                    mediaStoreHelper = viewModel.mediaStoreHelper,
                    initialTrade = initialForEditor,
                    prefill = tradePrefill,
                    onImportImage = { viewModel.importImageFromUri(it) },
                    onCreateCameraUri = { viewModel.createCameraCaptureUri() },
                    onCommitCameraPhoto = { viewModel.commitCameraPhoto(it) },
                    onOpenImageAnnotator = { paths, idx -> annotatorRequest = paths to idx },
                    onSave = { trade, allowDup, onDup, onSaved ->
                        viewModel.saveTrade(trade, allowDup, onDup) { onSaved() }
                    },
                    onDismiss = {
                        showTradeEditor = false
                        editingTrade = null
                        duplicatingTrade = null
                        tradePrefill = null
                    }
                )
            }

            if (showJournalEditor) {
                JournalEditorSheet(
                    editingEntry = editingJournal,
                    useDailyTemplate = journalDailyTemplate,
                    initialCategory = journalInitialCategory,
                    initialPreAttachedPhotos = journalPreAttachedPhotos,
                    cycles = cycles,
                    trades = trades,
                    setupModels = setupModels,
                    references = references,
                    settings = settings,
                    mediaStoreHelper = viewModel.mediaStoreHelper,
                    onLoadDraft = { viewModel.loadJournalDraft() },
                    onSaveDraft = { viewModel.saveJournalDraft(it) },
                    onClearDraft = { viewModel.clearJournalDraft() },
                    onImportImage = { viewModel.importImageFromUri(it) },
                    onImportDocument = { viewModel.importDocumentFromUri(it) },
                    onCreateCameraUri = { viewModel.createCameraCaptureUri() },
                    onCommitCameraPhoto = { viewModel.commitCameraPhoto(it) },
                    onOpenImageAnnotator = { paths, idx -> annotatorRequest = paths to idx },
                    onSaveEntry = { viewModel.saveJournalEntry(it) },
                    onDismiss = {
                        showJournalEditor = false
                        editingJournal = null
                        journalDailyTemplate = false
                        journalPreAttachedPhotos = emptyList()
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

            annotatorRequest?.let { (paths, startIdx) ->
                val strokesMap = remember(mediaAnnotations) {
                    mediaAnnotations.associate { it.mediaPath to it.strokes() }
                }
                AnnotatedImageViewerDialog(
                    imagePaths = paths,
                    initialIndex = startIdx,
                    mediaStoreHelper = viewModel.mediaStoreHelper,
                    existingAnnotations = strokesMap,
                    onSaveAnnotations = { path, strokes -> viewModel.saveMediaAnnotation(path, strokes) },
                    onExportFeedback = { msg -> viewModel.showMessage(msg) },
                    onDismiss = { annotatorRequest = null }
                )
            }

            celebrationCycleNum?.let { num ->
                CycleCelebrationOverlay(cycleNumber = num, onDismiss = { viewModel.dismissCelebration() })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkspaceMenuSheet(
    activeCycle: CycleEntity?,
    tradesCount: Int,
    referencesCount: Int,
    rulesCount: Int,
    onNavigateCycles: () -> Unit,
    onNavigateInsights: () -> Unit,
    onNavigateReferences: () -> Unit,
    onNavigateRulebook: () -> Unit,
    onNavigateSettings: () -> Unit,
    onShowDisciplineQuotes: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EdgePrinterBrandBadge(size = 38.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text("EdgePrinter Workspace", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Discipline • Precision • Execution",
                        style = MaterialTheme.typography.labelSmall,
                        color = LavenderAccent
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close menu")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            WorkspaceMenuTile(
                icon = Icons.Default.Refresh,
                iconTint = ProfitGreen,
                title = "Training Cycles",
                subtitle = activeCycle?.let { "Cycle #${it.cycleNumber} (${it.status})" } ?: "Backtest replay cycles & session timers",
                testTag = "menu_cycles",
                onClick = onNavigateCycles
            )
            WorkspaceMenuTile(
                icon = Icons.Default.Analytics,
                iconTint = SignalBlue,
                title = "Analytics & Simulation",
                subtitle = "$tradesCount trade(s) · R-curves, Monte Carlo, Replay & Mistakes",
                testTag = "menu_insights",
                onClick = onNavigateInsights
            )
            WorkspaceMenuTile(
                icon = Icons.Default.LibraryBooks,
                iconTint = LavenderAccent,
                title = "References & Research Lab",
                subtitle = "$referencesCount saved item(s) · Screenshots, docs, charts & hypotheses",
                testTag = "menu_references",
                onClick = onNavigateReferences
            )
            WorkspaceMenuTile(
                icon = Icons.Default.Gavel,
                iconTint = WarningAmber,
                title = "Rulebook & Daily Plan",
                subtitle = "$rulesCount active rule(s) · Pre/post session focus & limits",
                testTag = "menu_rulebook",
                onClick = onNavigateRulebook
            )
            WorkspaceMenuTile(
                icon = Icons.Default.VerifiedUser,
                iconTint = VioletPrimary,
                title = "Opening Execution Check",
                subtitle = "Review quotes, practical reminder & active guardrails",
                testTag = "menu_discipline_preview",
                onClick = onShowDisciplineQuotes
            )
            WorkspaceMenuTile(
                icon = Icons.Default.Settings,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                title = "Settings & Encrypted/ZIP Backup",
                subtitle = "Appearance, instruments, presets, security & data export",
                testTag = "menu_settings",
                onClick = onNavigateSettings
            )
        }
    }
}

@Composable
private fun WorkspaceMenuTile(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    TerminalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        onClick = onClick,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = iconTint.copy(alpha = 0.14f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ImageIntakeDialog(
    imagePaths: List<String>,
    mediaStoreHelper: MediaStoreHelper,
    onAttachToTrade: () -> Unit,
    onSaveAsReferences: (titlePrefix: String, folder: String) -> Unit,
    onAttachToJournal: () -> Unit,
    onDismiss: () -> Unit
) {
    var titleInput by remember { mutableStateOf("") }
    var folderInput by remember { mutableStateOf("Charts") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (imagePaths.size == 1) "Import Screenshot / Chart" else "Import ${imagePaths.size} Images",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(imagePaths) { path ->
                        val file = remember(path) { mediaStoreHelper.resolveThumbnailOrOriginal(path) }
                        AsyncImage(
                            model = file,
                            contentDescription = "Imported chart thumbnail",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                }
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("Reference Title (if saving to Library)") },
                    placeholder = { Text("e.g. NIFTY 5m ORB Example") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = folderInput,
                    onValueChange = { folderInput = it },
                    label = { Text("Reference Folder") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = onAttachToTrade,
                        colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Attach to New Trade", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onSaveAsReferences(titleInput.trim(), folderInput.trim()) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Save to Reference Library", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onAttachToJournal,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Attach to Journal Note", maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {},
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
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        TerminalCard(modifier = Modifier.padding(24.dp).widthIn(max = 380.dp)) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                EdgePrinterBrandBadge(size = 54.dp)
                Icon(
                    Icons.Default.Lock,
                    contentDescription = "App locked",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "EdgePrinter Locked",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Authenticate with Biometrics or Device PIN/Pattern to access your trading workspace.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = LossRed) }
                Button(
                    onClick = onUnlockClick,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Unlock EdgePrinter", fontWeight = FontWeight.Bold)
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
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                maxLines = 1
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
