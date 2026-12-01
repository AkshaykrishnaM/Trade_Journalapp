package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.BacktestApplication
import com.example.R
import com.example.data.StorageUsageInfo
import com.example.data.backup.BackupPreview
import com.example.data.local.DatasetEntity
import com.example.data.local.InstrumentPresetEntity
import com.example.data.local.JsonListCodec
import com.example.data.local.PersonalPrincipleRecord
import com.example.data.local.SettingsEntity
import com.example.data.local.StrategyEntity
import com.example.data.local.TradeEntity
import com.example.data.local.workspaceEntityJson
import com.example.domain.FinanceUtils
import com.example.domain.IstDateUtils
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShadcnAccordionCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TerminalCard
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.SignalBlue
import com.example.ui.theme.TelemetryBlue
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.WarningAmber
import kotlinx.serialization.encodeToString
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: SettingsEntity,
    datasets: List<DatasetEntity>,
    strategies: List<StrategyEntity>,
    instrumentPresets: List<InstrumentPresetEntity>,
    storageInfo: StorageUsageInfo?,
    backupPreview: Pair<Uri, BackupPreview>?,
    canUseBiometrics: Boolean,
    isBusy: Boolean,
    onSaveSettings: (SettingsEntity) -> Unit,
    onSaveDataset: (DatasetEntity) -> Unit,
    onDeleteDataset: (DatasetEntity) -> Unit,
    onSaveStrategy: (StrategyEntity) -> Unit,
    onDeleteStrategy: (StrategyEntity) -> Unit,
    onSaveInstrumentPreset: (InstrumentPresetEntity) -> Unit,
    onDeleteInstrumentPreset: (InstrumentPresetEntity) -> Unit,
    onPreviewDisciplineModal: () -> Unit,
    onOpenRulebook: () -> Unit,
    onRefreshStorageInfo: () -> Unit,
    onCleanupOrphanMedia: () -> Unit,
    onExportZip: (Uri) -> Unit,
    onInspectBackupZip: (Uri) -> Unit,
    onConfirmImportZip: (Uri, mergeWithExisting: Boolean) -> Unit,
    onDismissBackupPreview: () -> Unit,
    onExportTradesCsv: (Uri) -> Unit,
    onExportCyclesCsv: (Uri) -> Unit,
    onExportMonthlyCsv: (Uri) -> Unit,
    onExportMistakesCsv: (Uri) -> Unit,
    onExportSetupsCsv: (Uri) -> Unit,
    onResetAllData: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    // Radix / shadcn Accordion state (Section 1 open by default; clean progressive disclosure)
    var expandWorkspace by remember { mutableStateOf(true) }
    var expandRules by remember { mutableStateOf(false) }
    var expandTagsDiscipline by remember { mutableStateOf(false) }
    var expandBackupSecurity by remember { mutableStateOf(false) }

    // Appearance, Display & Locale
    var themeMode by remember(settings) { mutableStateOf(settings.themeMode) }
    var useCompactDensity by remember(settings) { mutableStateOf(settings.useCompactDensity) }
    var hapticsEnabled by remember(settings) { mutableStateOf(settings.hapticsEnabled) }
    var reducedMotion by remember(settings) { mutableStateOf(settings.reducedMotion) }
    var currencyCode by remember(settings) { mutableStateOf(settings.currencyCode) }
    var timezoneId by remember(settings) { mutableStateOf(settings.timezoneId) }
    var celebrationAnimationsEnabled by remember(settings) { mutableStateOf(settings.celebrationAnimationsEnabled) }

    // Workspace & Logging Defaults
    var defaultLandingTab by remember(settings) { mutableStateOf(settings.defaultLandingTab) }
    var dashboardScope by remember(settings) { mutableStateOf(settings.dashboardScope) }
    var defaultTradeMode by remember(settings) { mutableStateOf(settings.defaultTradeMode) }
    var lastCaptureMode by remember(settings) { mutableStateOf(settings.lastCaptureMode) }
    var preferredTradeView by remember(settings) { mutableStateOf(settings.preferredTradeView) }
    var defaultRiskBudgetText by remember(settings) {
        mutableStateOf(
            if (settings.defaultRiskBudgetPaise > 0L) FinanceUtils.paiseToEditableString(settings.defaultRiskBudgetPaise) else ""
        )
    }
    var defaultRiskPctText by remember(settings) { mutableStateOf(settings.defaultRiskPct.toString()) }

    // Opening Discipline Modal
    var openingDisciplineMode by remember(settings) { mutableStateOf(settings.openingDisciplineMode) }
    var practicalReminderText by remember(settings) { mutableStateOf(settings.practicalReminderText) }
    var personalPrinciples by remember(settings) { mutableStateOf(settings.personalPrinciples()) }
    var newPrincipleInput by remember { mutableStateOf("") }

    // Goal & Milestone
    var goalCyclesText by remember(settings) { mutableStateOf(settings.goalCycles.toString()) }
    var goalCreatedText by remember(settings) { mutableStateOf(settings.goalCreatedDateIso) }
    var goalDeadlineText by remember(settings) { mutableStateOf(settings.goalDeadlineIso) }
    var milestoneCycleText by remember(settings) { mutableStateOf(settings.milestoneCycleNumber.toString()) }
    var milestoneDateText by remember(settings) { mutableStateOf(settings.milestoneDateIso) }

    // Daily Focus & Rule Guardrails
    var todayTargetCyclesText by remember(settings) { mutableStateOf(settings.todayTargetCycles.toString()) }
    var todayTargetMinsText by remember(settings) { mutableStateOf(settings.todayTargetMinutes.toString()) }
    var objectiveText by remember(settings) { mutableStateOf(settings.currentObjectiveText) }
    var motivationalNote by remember(settings) { mutableStateOf(settings.motivationalNote) }
    var maxTradesText by remember(settings) { mutableStateOf(settings.maxTradesPerDay.toString()) }
    var killSwitchMaxLossesText by remember(settings) { mutableStateOf(settings.killSwitchMaxLosses.toString()) }
    var stopAfterFirstLoss by remember(settings) { mutableStateOf(settings.stopAfterFirstLoss) }
    var minPlannedRrText by remember(settings) { mutableStateOf(settings.minPlannedRr.toString()) }
    var defaultQtyText by remember(settings) { mutableStateOf(settings.lastQuantity.toString()) }
    var defaultTimeframe by remember(settings) { mutableStateOf(settings.defaultTimeframe) }

    // Lists
    var months by remember(settings) { mutableStateOf(settings.months) }
    var instruments by remember(settings) { mutableStateOf(settings.instruments) }
    var strategyNames by remember(settings) { mutableStateOf(settings.strategies) }
    var setups by remember(settings) { mutableStateOf(settings.setups) }
    var mistakeTags by remember(settings) { mutableStateOf(settings.mistakeTags) }
    var confluenceFields by remember(settings) { mutableStateOf(settings.confluenceFields) }
    var reviewPrompts by remember(settings) { mutableStateOf(settings.reviewPrompts) }

    // Notifications
    var reminderEnabled by remember(settings) { mutableStateOf(settings.dailyReminderEnabled) }
    var pendingDailyReviewEnabled by remember(settings) { mutableStateOf(settings.pendingDailyReviewReminderEnabled) }
    var weeklyReviewEnabled by remember(settings) { mutableStateOf(settings.weeklyReviewReminderEnabled) }
    var milestoneReminderEnabled by remember(settings) { mutableStateOf(settings.milestoneReminderEnabled) }
    var paceWarningEnabled by remember(settings) { mutableStateOf(settings.paceWarningEnabled) }
    var reminderHourText by remember(settings) { mutableStateOf(settings.dailyReminderHour.toString().padStart(2, '0')) }
    var reminderMinuteText by remember(settings) { mutableStateOf(settings.dailyReminderMinute.toString().padStart(2, '0')) }
    var notifDeniedMsg by remember { mutableStateOf<String?>(null) }

    // Security
    var biometricLockEnabled by remember(settings) { mutableStateOf(settings.biometricLockEnabled) }
    var lockTimeoutText by remember(settings) { mutableStateOf(settings.appLockTimeoutMinutes.toString()) }
    var screenshotProtectionEnabled by remember(settings) { mutableStateOf(settings.screenshotProtectionEnabled) }

    var validationError by remember { mutableStateOf<String?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }
    var resetConfirmInput by remember { mutableStateOf("") }
    var showAddDatasetDialog by remember { mutableStateOf(false) }
    var showAddStrategyDialog by remember { mutableStateOf(false) }
    var showAddPresetDialog by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            notifDeniedMsg = null
            reminderEnabled = true
        } else {
            reminderEnabled = false
            notifDeniedMsg = "Notification permission denied. Enable notifications in Android Settings."
        }
    }

    val exportZipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) onExportZip(uri)
    }
    val importZipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onInspectBackupZip(uri)
    }
    val exportTradesCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) onExportTradesCsv(uri)
    }
    val exportCyclesCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) onExportCyclesCsv(uri)
    }
    val exportMonthlyCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) onExportMonthlyCsv(uri)
    }
    val exportMistakesCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) onExportMistakesCsv(uri)
    }
    val exportSetupsCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) onExportSetupsCsv(uri)
    }

    fun saveAll() {
        val gCycles = goalCyclesText.toIntOrNull()
        val mCycle = milestoneCycleText.toIntOrNull()
        val maxTrades = maxTradesText.toIntOrNull()
        val minRr = minPlannedRrText.toDoubleOrNull()
        val rHour = reminderHourText.toIntOrNull()
        val rMin = reminderMinuteText.toIntOrNull()

        if (gCycles == null || gCycles < 1) {
            validationError = "Goal cycles must be at least 1."; return
        }
        if (!IstDateUtils.isValidIsoDate(goalDeadlineText) || !IstDateUtils.isValidIsoDate(goalCreatedText)) {
            validationError = "Goal start & deadline must be valid YYYY-MM-DD dates."; return
        }
        if (mCycle == null || mCycle < 1 || !IstDateUtils.isValidIsoDate(milestoneDateText)) {
            validationError = "Milestone cycle and date (YYYY-MM-DD) must be valid."; return
        }
        if (maxTrades == null || maxTrades < 1 || minRr == null || minRr < 0.0) {
            validationError = "Enter valid trading rules (max trades >= 1, min R:R >= 0)."; return
        }
        if (rHour == null || rHour !in 0..23 || rMin == null || rMin !in 0..59) {
            validationError = "Reminder time must be 00-23 hours and 00-59 minutes."; return
        }

        validationError = null
        val parsedRiskBudget = FinanceUtils.parseRupeesToPaise(defaultRiskBudgetText) ?: 0L
        val parsedRiskPct = defaultRiskPctText.toDoubleOrNull()?.coerceIn(0.05, 100.0) ?: 1.0

        onSaveSettings(
            settings.copy(
                themeMode = themeMode,
                useCompactDensity = useCompactDensity,
                hapticsEnabled = hapticsEnabled,
                reducedMotion = reducedMotion,
                currencyCode = currencyCode,
                timezoneId = timezoneId.trim().ifBlank { "Asia/Kolkata" },
                defaultLandingTab = defaultLandingTab,
                dashboardScope = dashboardScope,
                defaultTradeMode = defaultTradeMode,
                lastCaptureMode = lastCaptureMode,
                preferredTradeView = preferredTradeView,
                defaultRiskBudgetPaise = parsedRiskBudget,
                defaultRiskPct = parsedRiskPct,
                openingDisciplineMode = openingDisciplineMode,
                practicalReminderText = practicalReminderText.trim().ifBlank { SettingsEntity.DEFAULT_PRACTICAL_REMINDER },
                personalPrinciplesJson = workspaceEntityJson.encodeToString(personalPrinciples),
                goalCycles = gCycles,
                goalCreatedDateIso = goalCreatedText.trim(),
                goalDeadlineIso = goalDeadlineText.trim(),
                milestoneCycleNumber = mCycle,
                milestoneDateIso = milestoneDateText.trim(),
                todayTargetCycles = (todayTargetCyclesText.toIntOrNull() ?: 1).coerceAtLeast(1),
                todayTargetMinutes = (todayTargetMinsText.toIntOrNull() ?: 60).coerceAtLeast(5),
                currentObjectiveText = objectiveText.trim(),
                motivationalNote = motivationalNote.trim(),
                monthsJson = JsonListCodec.encodeStringList(months.ifEmpty { SettingsEntity.DEFAULT_MONTHS }),
                instrumentsJson = JsonListCodec.encodeStringList(instruments),
                strategiesJson = JsonListCodec.encodeStringList(strategyNames),
                setupsJson = JsonListCodec.encodeStringList(setups),
                mistakeTagsJson = JsonListCodec.encodeStringList(mistakeTags.ifEmpty { SettingsEntity.DEFAULT_MISTAKE_TAGS }),
                confluenceFieldsJson = JsonListCodec.encodeStringList(confluenceFields),
                reviewPromptsJson = JsonListCodec.encodeStringList(reviewPrompts.ifEmpty { SettingsEntity.DEFAULT_REVIEW_PROMPTS }),
                maxTradesPerDay = maxTrades,
                killSwitchMaxLosses = (killSwitchMaxLossesText.toIntOrNull() ?: 1).coerceAtLeast(1),
                stopAfterFirstLoss = stopAfterFirstLoss,
                minPlannedRr = minRr,
                lastQuantity = (defaultQtyText.toLongOrNull() ?: 0L).coerceAtLeast(0L),
                defaultTimeframe = defaultTimeframe.trim().ifBlank { "5m" },
                dailyReminderEnabled = reminderEnabled,
                pendingDailyReviewReminderEnabled = pendingDailyReviewEnabled,
                weeklyReviewReminderEnabled = weeklyReviewEnabled,
                milestoneReminderEnabled = milestoneReminderEnabled,
                paceWarningEnabled = paceWarningEnabled,
                dailyReminderHour = rHour,
                dailyReminderMinute = rMin,
                biometricLockEnabled = biometricLockEnabled,
                appLockTimeoutMinutes = (lockTimeoutText.toIntOrNull() ?: 5).coerceIn(0, 120),
                screenshotProtectionEnabled = screenshotProtectionEnabled,
                celebrationAnimationsEnabled = celebrationAnimationsEnabled
            )
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Workspace Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Organized into 4 clean collapsible drawers", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    Button(
                        onClick = { saveAll() },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 8.dp).height(36.dp).testTag("settings_save_button")
                    ) {
                        Text("Save", fontWeight = FontWeight.SemiBold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 820.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                validationError?.let { err ->
                    item {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = LossRed.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, LossRed.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(err, style = MaterialTheme.typography.bodySmall, color = LossRed, modifier = Modifier.padding(12.dp))
                        }
                    }
                }

                // Quick Section Jump Strip (shadcn Tabs-style pills)
                item {
                    val allOpen = expandWorkspace && expandRules && expandTagsDiscipline && expandBackupSecurity
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            Triple("1. Workspace", expandWorkspace) { expandWorkspace = !expandWorkspace },
                            Triple("2. Guardrails", expandRules) { expandRules = !expandRules },
                            Triple("3. Tags & Discipline", expandTagsDiscipline) { expandTagsDiscipline = !expandTagsDiscipline },
                            Triple("4. Backup & Lock", expandBackupSecurity) { expandBackupSecurity = !expandBackupSecurity }
                        ).forEach { (label, active, toggle) ->
                            Surface(
                                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { toggle() },
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) VioletPrimary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (active) VioletPrimary else MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) LavenderAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                                val next = !allOpen
                                expandWorkspace = next
                                expandRules = next
                                expandTagsDiscipline = next
                                expandBackupSecurity = next
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = if (allOpen) "Collapse All" else "Expand All",
                                style = MaterialTheme.typography.labelMedium,
                                color = SignalBlue,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // =========================================================================
                // ACCORDION 1: Workspace, Appearance & Logging Defaults (Expanded by default)
                // =========================================================================
                item {
                    ShadcnAccordionCard(
                        title = "1. Workspace & Appearance",
                        subtitle = "Theme, currency, default visual trade cards & quick capture defaults",
                        icon = Icons.Outlined.Palette,
                        expanded = expandWorkspace,
                        onToggle = { expandWorkspace = !expandWorkspace },
                        accentColor = VioletPrimary,
                        badgeText = "$themeMode · $currencyCode",
                        testTag = "settings_accordion_workspace"
                    ) {
                        Text("Theme & Currency", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = themeMode == SettingsEntity.THEME_DARK, onClick = { themeMode = SettingsEntity.THEME_DARK }, label = { Text("Obsidian Dark") })
                            FilterChip(selected = themeMode == SettingsEntity.THEME_LIGHT, onClick = { themeMode = SettingsEntity.THEME_LIGHT }, label = { Text("Clean Light") })
                            listOf("INR", "USD", "EUR", "GBP").forEach { c ->
                                FilterChip(selected = currencyCode == c, onClick = { currencyCode = c }, label = { Text(c) })
                            }
                        }

                        Text("Preferred Trade Archive View", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                SettingsEntity.VIEW_GALLERY to "Visual Cards (EdgeBook)",
                                SettingsEntity.VIEW_LIST to "Compact List",
                                SettingsEntity.VIEW_CALENDAR to "Calendar",
                                SettingsEntity.VIEW_BOARD to "Setup Board"
                            ).forEach { (k, lbl) ->
                                FilterChip(selected = preferredTradeView == k, onClick = { preferredTradeView = k }, label = { Text(lbl) })
                            }
                        }

                        Text("Default Trade Mode & Home Scope", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(TradeEntity.MODE_BACKTEST, TradeEntity.MODE_LIVE, TradeEntity.MODE_PAPER).forEach { m ->
                                FilterChip(
                                    selected = defaultTradeMode == m,
                                    onClick = { defaultTradeMode = m; dashboardScope = m },
                                    label = { Text(m) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = defaultRiskBudgetText,
                                onValueChange = { defaultRiskBudgetText = it },
                                label = { Text("Default 1R Risk ($currencyCode)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = defaultRiskPctText,
                                onValueChange = { defaultRiskPctText = it },
                                label = { Text("Default Risk %", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text("Default Landing Tab", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("HOME", "TRADES", "PLAYBOOK", "JOURNAL", "TOOLS").forEach { tab ->
                                FilterChip(selected = defaultLandingTab == tab, onClick = { defaultLandingTab = tab }, label = { Text(tab) })
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        SwitchRow("Compact card density", useCompactDensity) { useCompactDensity = it }
                        SwitchRow("Haptic feedback on actions", hapticsEnabled) { hapticsEnabled = it }
                        SwitchRow("Reduced motion", reducedMotion) { reducedMotion = it }
                        SwitchRow("Cycle completion celebration animation", celebrationAnimationsEnabled) { celebrationAnimationsEnabled = it }
                    }
                }

                // =========================================================================
                // ACCORDION 2: Risk Guardrails, Training Goals & Presets
                // =========================================================================
                item {
                    ShadcnAccordionCard(
                        title = "2. Trading Rules, Guardrails & Presets",
                        subtitle = "Max daily trades, kill-switch losses, instrument lot presets & training goal",
                        icon = Icons.Outlined.Tune,
                        expanded = expandRules,
                        onToggle = { expandRules = !expandRules },
                        accentColor = SignalBlue,
                        badgeText = "Max ${maxTradesText}/day",
                        testTag = "settings_accordion_rules"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Daily Guardrails", style = MaterialTheme.typography.labelMedium, color = SignalBlue)
                            TextButton(onClick = onOpenRulebook) {
                                Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(16.dp), tint = SignalBlue)
                                Spacer(Modifier.width(4.dp))
                                Text("Open Rulebook", color = SignalBlue)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = maxTradesText, onValueChange = { maxTradesText = it.filter { ch -> ch.isDigit() } }, label = { Text("Max Trades/Day", maxLines = 1) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = killSwitchMaxLossesText, onValueChange = { killSwitchMaxLossesText = it.filter { ch -> ch.isDigit() } }, label = { Text("Kill-Switch Losses", maxLines = 1) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = minPlannedRrText, onValueChange = { minPlannedRrText = it }, label = { Text("Min R:R", maxLines = 1) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = defaultTimeframe, onValueChange = { defaultTimeframe = it }, label = { Text("Default Timeframe", maxLines = 1) }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        SwitchRow("Stop trading after first loss", stopAfterFirstLoss) { stopAfterFirstLoss = it }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        SectionHeader(
                            title = "Instrument Lot Presets",
                            subtitle = "Lot size & tick multipliers for position calculators",
                            trailing = {
                                TextButton(onClick = { showAddPresetDialog = true }) { Text("+ Add Preset", color = SignalBlue) }
                            }
                        )
                        if (instrumentPresets.isEmpty()) {
                            Text(
                                text = "No instrument presets saved yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            instrumentPresets.forEach { preset ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${preset.symbol} (${preset.currencyCode})", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Lot: ${preset.lotSize} · Tick: ${preset.tickSize} · Mult: ${preset.pointMultiplier}",
                                            style = MonoSmallStyle,
                                            color = SignalBlue
                                        )
                                    }
                                    IconButton(onClick = { onDeleteInstrumentPreset(preset) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete preset", tint = LossRed)
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        Text("Backtest Training Goal & Daily Pace", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = goalCyclesText, onValueChange = { goalCyclesText = it.filter { ch -> ch.isDigit() } }, label = { Text("Goal Cycles", maxLines = 1) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = milestoneCycleText, onValueChange = { milestoneCycleText = it.filter { ch -> ch.isDigit() } }, label = { Text("Milestone #", maxLines = 1) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = goalCreatedText, onValueChange = { goalCreatedText = it }, label = { Text("Start Date", maxLines = 1) }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = goalDeadlineText, onValueChange = { goalDeadlineText = it }, label = { Text("Goal Deadline", maxLines = 1) }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = objectiveText, onValueChange = { objectiveText = it }, label = { Text("Current Improvement Objective") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        SectionHeader("Replay Datasets", trailing = {
                            TextButton(onClick = { showAddDatasetDialog = true }) { Text("+ Add Dataset", color = TelemetryBlue) }
                        })
                        datasets.forEach { ds ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ds.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${ds.startDateIso} → ${ds.endDateIso}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (datasets.size > 1) {
                                    IconButton(onClick = { onDeleteDataset(ds) }) { Icon(Icons.Default.Delete, contentDescription = "Delete dataset", tint = LossRed) }
                                }
                            }
                        }
                    }
                }

                // =========================================================================
                // ACCORDION 3: Quick Tags, Prompts & Opening Discipline
                // =========================================================================
                item {
                    ShadcnAccordionCard(
                        title = "3. Quick Tags & Opening Discipline",
                        subtitle = "Customize 1-tap symbols, behavioral mistake pills, opening prompt & reminders",
                        icon = Icons.Outlined.Sell,
                        expanded = expandTagsDiscipline,
                        onToggle = { expandTagsDiscipline = !expandTagsDiscipline },
                        accentColor = LavenderAccent,
                        badgeText = "${instruments.size + mistakeTags.size} tags",
                        testTag = "settings_accordion_tags"
                    ) {
                        SectionHeader(
                            title = "Opening Discipline Screen",
                            subtitle = "Focused pre-session mindset reminder",
                            trailing = {
                                TextButton(onClick = onPreviewDisciplineModal) {
                                    Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp), tint = LavenderAccent)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Preview", color = LavenderAccent)
                                }
                            }
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                SettingsEntity.DISCIPLINE_EVERY_SESSION to "Every Session",
                                SettingsEntity.DISCIPLINE_ONCE_PER_DAY to "Once / Day",
                                SettingsEntity.DISCIPLINE_DISABLED to "Disabled"
                            ).forEach { (k, lbl) ->
                                FilterChip(selected = openingDisciplineMode == k, onClick = { openingDisciplineMode = k }, label = { Text(lbl) })
                            }
                        }
                        OutlinedTextField(
                            value = practicalReminderText,
                            onValueChange = { practicalReminderText = it },
                            label = { Text("Practical Discipline Reminder") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newPrincipleInput,
                                onValueChange = { newPrincipleInput = it },
                                placeholder = { Text("Add a personal principle...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val t = newPrincipleInput.trim()
                                    if (t.isNotEmpty()) {
                                        personalPrinciples = personalPrinciples + PersonalPrincipleRecord(text = t)
                                        newPrincipleInput = ""
                                    }
                                },
                                modifier = Modifier.height(50.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) { Icon(Icons.Default.Add, contentDescription = "Add principle") }
                        }
                        personalPrinciples.forEach { p ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("• ${p.text}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                IconButton(onClick = { personalPrinciples = personalPrinciples.filterNot { it.id == p.id } }) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove principle", tint = LossRed, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        EditableChipSection("Quick Symbols / Instruments", instruments, "e.g. NIFTY", allowEmpty = true) { instruments = it }
                        EditableChipSection("Behavioral & Mistake Tags", mistakeTags, "e.g. FOMO Entry", allowEmpty = false) { mistakeTags = it }
                        EditableChipSection("Quick Setup Tags", setups, "e.g. Opening Drive", allowEmpty = true) { setups = it }
                        EditableChipSection("Daily Review Prompts", reviewPrompts, "Add prompt...", allowEmpty = false) { reviewPrompts = it }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        Text("Reminders", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                        SwitchRow("Daily Review Reminder", reminderEnabled) { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    reminderEnabled = true; notifDeniedMsg = null
                                } else {
                                    BacktestApplication.suppressNextForegroundTrigger()
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            } else {
                                reminderEnabled = enable
                            }
                        }
                        if (reminderEnabled) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(value = reminderHourText, onValueChange = { reminderHourText = it.filter { ch -> ch.isDigit() }.take(2) }, label = { Text("Hour (00–23)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = reminderMinuteText, onValueChange = { reminderMinuteText = it.filter { ch -> ch.isDigit() }.take(2) }, label = { Text("Minute (00–59)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            }
                        }
                        notifDeniedMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = WarningAmber) }
                    }
                }

                // =========================================================================
                // ACCORDION 4: Backup, CSV Export, Privacy & Danger Zone
                // =========================================================================
                item {
                    ShadcnAccordionCard(
                        title = "4. Backup, Export & Security",
                        subtitle = "ZIP v3 archive with chart images, CSV exports, biometric lock & reset",
                        icon = Icons.Outlined.Security,
                        expanded = expandBackupSecurity,
                        onToggle = { expandBackupSecurity = !expandBackupSecurity },
                        accentColor = ProfitGreen,
                        badgeText = "ZIP v3",
                        testTag = "settings_accordion_backup"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Full ZIP v3 Backup & Restore", style = MaterialTheme.typography.labelMedium, color = ProfitGreen)
                            IconButton(onClick = onRefreshStorageInfo, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh storage usage", modifier = Modifier.size(18.dp))
                            }
                        }
                        storageInfo?.let { info ->
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Total Local Usage: ${formatMb(info.totalBytes)}", style = MonoSmallStyle, color = TelemetryBlue)
                                    Text(
                                        "DB: ${formatMb(info.databaseBytes)} · Charts (${info.imageCount}): ${formatMb(info.imagesBytes)} · Audio (${info.audioCount}): ${formatMb(info.audioBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (isBusy) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text("Processing archive/export...", style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    BacktestApplication.suppressNextForegroundTrigger()
                                    exportZipLauncher.launch("edgeprinter_backup_${IstDateUtils.todayIstIso()}.zip")
                                },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f).height(46.dp).testTag("export_zip_button"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TelemetryBlue, contentColor = MaterialTheme.colorScheme.background)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Export ZIP", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    BacktestApplication.suppressNextForegroundTrigger()
                                    importZipLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                                },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f).height(46.dp).testTag("import_zip_button"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp), tint = TelemetryBlue)
                                Spacer(Modifier.width(4.dp))
                                Text("Restore ZIP", color = TelemetryBlue, maxLines = 1)
                            }
                        }

                        OutlinedButton(
                            onClick = onCleanupOrphanMedia,
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp), tint = LavenderAccent)
                            Spacer(Modifier.width(6.dp))
                            Text("Clean Unlinked Orphan Media", maxLines = 1)
                        }

                        Text("CSV Reports", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                BacktestApplication.suppressNextForegroundTrigger()
                                exportTradesCsvLauncher.launch("edgeprinter_trades_${IstDateUtils.todayIstIso()}.csv")
                            }, enabled = !isBusy) { Text("Trades CSV") }
                            OutlinedButton(onClick = {
                                BacktestApplication.suppressNextForegroundTrigger()
                                exportCyclesCsvLauncher.launch("edgeprinter_cycles_${IstDateUtils.todayIstIso()}.csv")
                            }, enabled = !isBusy) { Text("Cycles CSV") }
                            OutlinedButton(onClick = {
                                BacktestApplication.suppressNextForegroundTrigger()
                                exportMonthlyCsvLauncher.launch("edgeprinter_monthly_${IstDateUtils.todayIstIso()}.csv")
                            }, enabled = !isBusy) { Text("Monthly CSV") }
                            OutlinedButton(onClick = {
                                BacktestApplication.suppressNextForegroundTrigger()
                                exportMistakesCsvLauncher.launch("edgeprinter_mistakes_${IstDateUtils.todayIstIso()}.csv")
                            }, enabled = !isBusy) { Text("Mistakes CSV") }
                            OutlinedButton(onClick = {
                                BacktestApplication.suppressNextForegroundTrigger()
                                exportSetupsCsvLauncher.launch("edgeprinter_setups_${IstDateUtils.todayIstIso()}.csv")
                            }, enabled = !isBusy) { Text("Setups CSV") }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        Text("Privacy & Device Lock", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                        SwitchRow(
                            label = if (canUseBiometrics) "Biometric / Device Credential Lock" else "App Lock (Unavailable on this device)",
                            checked = biometricLockEnabled,
                            enabled = canUseBiometrics
                        ) { biometricLockEnabled = it }
                        if (biometricLockEnabled) {
                            OutlinedTextField(
                                value = lockTimeoutText,
                                onValueChange = { lockTimeoutText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Re-lock Timeout (minutes, 0 = immediate)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        SwitchRow("Block Screenshots & App Preview (FLAG_SECURE)", screenshotProtectionEnabled) { screenshotProtectionEnabled = it }

                        HorizontalDivider(color = LossRed.copy(alpha = 0.4f))
                        OutlinedButton(
                            onClick = { resetConfirmInput = ""; showResetDialog = true },
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("reset_all_data_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, LossRed),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = LossRed)
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Reset All Workspace Data", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Bottom Save All CTA
                item {
                    Button(
                        onClick = { saveAll() },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary)
                    ) {
                        Text("Save Workspace Settings", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    backupPreview?.let { (uri, preview) ->
        AlertDialog(
            onDismissRequest = onDismissBackupPreview,
            title = { Text("Backup Archive Preview (v${preview.schemaVersion})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Exported: ${preview.exportedAtIst}", style = MaterialTheme.typography.bodySmall)
                    Text("Cycles: ${preview.cyclesCount} · Trades: ${preview.tradesCount}", style = MonoSmallStyle)
                    Text("Setups: ${preview.setupsCount} · Refs: ${preview.referencesCount} · Studies: ${preview.opportunitiesCount}", style = MonoSmallStyle)
                    Text("Journals: ${preview.journalsCount} · Voice: ${preview.voiceNotesCount}", style = MonoSmallStyle)
                    Text("Milestones: ${preview.milestonesCount} · Media files: ${preview.mediaFilesCount}", style = MonoSmallStyle)
                    StatusPill(
                        text = if (preview.checksumVerified) "SHA-256 CHECKSUM VERIFIED" else "LEGACY / NO CHECKSUM",
                        textColor = if (preview.checksumVerified) MaterialTheme.colorScheme.primary else WarningAmber,
                        backgroundColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Text(
                        "A local safety backup of your current database will be written before restoring.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { onConfirmImportZip(uri, true) }) { Text("Merge", maxLines = 1) }
                    Button(
                        onClick = { onConfirmImportZip(uri, false) },
                        colors = ButtonDefaults.buttonColors(containerColor = WarningAmber, contentColor = MaterialTheme.colorScheme.background)
                    ) { Text("Replace", maxLines = 1) }
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissBackupPreview) { Text("Cancel") }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Confirm Full Data Wipe", color = LossRed) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("This permanently deletes every cycle, trade, setup, reference, journal entry, screenshot, and voice note on this device. Export a ZIP backup first.")
                    OutlinedTextField(value = resetConfirmInput, onValueChange = { resetConfirmInput = it }, label = { Text("Type RESET to confirm") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = { showResetDialog = false; onResetAllData() },
                    enabled = resetConfirmInput.trim() == "RESET",
                    colors = ButtonDefaults.buttonColors(containerColor = LossRed, contentColor = MaterialTheme.colorScheme.onError)
                ) { Text("Wipe Everything") }
            },
            dismissButton = { TextButton(onClick = { showResetDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddDatasetDialog) {
        var name by remember { mutableStateOf("") }
        var start by remember { mutableStateOf("2026-05-01") }
        var end by remember { mutableStateOf("2026-11-30") }
        var inst by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDatasetDialog = false },
            title = { Text("Add Replay Dataset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Dataset Name") }, singleLine = true)
                    OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Start Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("End Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = inst, onValueChange = { inst = it }, label = { Text("Default Instrument (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onSaveDataset(DatasetEntity(name = name.trim(), startDateIso = start.trim(), endDateIso = end.trim(), monthsJson = JsonListCodec.encodeStringList(months), defaultInstrument = inst.trim()))
                        showAddDatasetDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDatasetDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddStrategyDialog) {
        var name by remember { mutableStateOf("") }
        var ver by remember { mutableStateOf("v1.0") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddStrategyDialog = false },
            title = { Text("Add Versioned Strategy") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Strategy Name") }, singleLine = true)
                    OutlinedTextField(value = ver, onValueChange = { ver = it }, label = { Text("Version (e.g. v2.0)") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Rules / Notes") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onSaveStrategy(StrategyEntity(name = name.trim(), version = ver.trim().ifBlank { "v1.0" }, description = desc.trim()))
                        showAddStrategyDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddStrategyDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddPresetDialog) {
        var symbol by remember { mutableStateOf("") }
        var lotText by remember { mutableStateOf("1") }
        var tickText by remember { mutableStateOf("0.05") }
        var multText by remember { mutableStateOf("1") }
        var cur by remember { mutableStateOf(currencyCode) }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddPresetDialog = false },
            title = { Text("Add Instrument Preset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = symbol, onValueChange = { symbol = it.uppercase() }, label = { Text("Symbol (e.g. NIFTY)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = lotText, onValueChange = { lotText = it }, label = { Text("Lot Size") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = tickText, onValueChange = { tickText = it }, label = { Text("Tick Size") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = multText, onValueChange = { multText = it }, label = { Text("Multiplier") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = cur, onValueChange = { cur = it.uppercase() }, label = { Text("Currency") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val lot = lotText.toDoubleOrNull()
                    val tick = tickText.toDoubleOrNull()
                    val mult = multText.toDoubleOrNull()
                    if (symbol.isNotBlank() && lot != null && lot > 0 && tick != null && tick > 0 && mult != null && mult > 0) {
                        onSaveInstrumentPreset(
                            InstrumentPresetEntity(
                                symbol = symbol.trim(),
                                lotSize = lot,
                                tickSize = tick,
                                pointMultiplier = mult,
                                currencyCode = cur.trim().ifBlank { "INR" },
                                notes = notes.trim()
                            )
                        )
                        showAddPresetDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddPresetDialog = false }) { Text("Cancel") } }
        )
    }
}

private fun formatMb(bytes: Long): String = String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditableChipSection(
    title: String,
    items: List<String>,
    addPlaceholder: String,
    allowEmpty: Boolean = true,
    onItemsChanged: (List<String>) -> Unit
) {
    var input by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(addPlaceholder) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    val trimmed = input.trim()
                    if (trimmed.isNotEmpty() && items.none { it.equals(trimmed, ignoreCase = true) }) {
                        onItemsChanged(items + trimmed)
                        input = ""
                    }
                },
                modifier = Modifier.height(50.dp),
                shape = RoundedCornerShape(10.dp)
            ) { Icon(Icons.Default.Add, contentDescription = "Add $title") }
        }
        if (items.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items.forEach { item ->
                    InputChip(
                        selected = false,
                        onClick = {},
                        label = { Text(item) },
                        trailingIcon = {
                            IconButton(
                                onClick = { if (allowEmpty || items.size > 1) onItemsChanged(items - item) },
                                modifier = Modifier.size(18.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Remove $item", modifier = Modifier.size(13.dp))
                            }
                        }
                    )
                }
            }
        }
    }
}
