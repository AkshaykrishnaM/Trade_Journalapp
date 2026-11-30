package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Upload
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.StorageUsageInfo
import com.example.data.backup.BackupPreview
import com.example.data.local.DatasetEntity
import com.example.data.local.JsonListCodec
import com.example.data.local.SettingsEntity
import com.example.data.local.StrategyEntity
import com.example.domain.IstDateUtils
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TerminalCard
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.TelemetryBlue
import com.example.ui.theme.WarningAmber
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: SettingsEntity,
    datasets: List<DatasetEntity>,
    strategies: List<StrategyEntity>,
    storageInfo: StorageUsageInfo?,
    backupPreview: Pair<Uri, BackupPreview>?,
    canUseBiometrics: Boolean,
    isBusy: Boolean,
    onSaveSettings: (SettingsEntity) -> Unit,
    onSaveDataset: (DatasetEntity) -> Unit,
    onDeleteDataset: (DatasetEntity) -> Unit,
    onSaveStrategy: (StrategyEntity) -> Unit,
    onDeleteStrategy: (StrategyEntity) -> Unit,
    onRefreshStorageInfo: () -> Unit,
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

    // Appearance & Locale
    var themeMode by remember(settings) { mutableStateOf(settings.themeMode) }
    var currencyCode by remember(settings) { mutableStateOf(settings.currencyCode) }
    var timezoneId by remember(settings) { mutableStateOf(settings.timezoneId) }

    // Goal & Milestone
    var goalCyclesText by remember(settings) { mutableStateOf(settings.goalCycles.toString()) }
    var goalCreatedText by remember(settings) { mutableStateOf(settings.goalCreatedDateIso) }
    var goalDeadlineText by remember(settings) { mutableStateOf(settings.goalDeadlineIso) }
    var milestoneCycleText by remember(settings) { mutableStateOf(settings.milestoneCycleNumber.toString()) }
    var milestoneDateText by remember(settings) { mutableStateOf(settings.milestoneDateIso) }

    // Daily Focus & Rules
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

    // Security & UX
    var biometricLockEnabled by remember(settings) { mutableStateOf(settings.biometricLockEnabled) }
    var lockTimeoutText by remember(settings) { mutableStateOf(settings.appLockTimeoutMinutes.toString()) }
    var screenshotProtectionEnabled by remember(settings) { mutableStateOf(settings.screenshotProtectionEnabled) }
    var celebrationAnimationsEnabled by remember(settings) { mutableStateOf(settings.celebrationAnimationsEnabled) }

    var validationError by remember { mutableStateOf<String?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }
    var resetConfirmInput by remember { mutableStateOf("") }
    var showAddDatasetDialog by remember { mutableStateOf(false) }
    var showAddStrategyDialog by remember { mutableStateOf(false) }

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
        onSaveSettings(
            settings.copy(
                themeMode = themeMode,
                currencyCode = currencyCode,
                timezoneId = timezoneId.trim().ifBlank { "Asia/Kolkata" },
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
                instrumentsJson = JsonListCodec.encodeStringList(instruments.ifEmpty { SettingsEntity.DEFAULT_INSTRUMENTS }),
                strategiesJson = JsonListCodec.encodeStringList(strategyNames.ifEmpty { SettingsEntity.DEFAULT_STRATEGIES }),
                setupsJson = JsonListCodec.encodeStringList(setups.ifEmpty { SettingsEntity.DEFAULT_SETUPS }),
                mistakeTagsJson = JsonListCodec.encodeStringList(mistakeTags.ifEmpty { SettingsEntity.DEFAULT_MISTAKE_TAGS }),
                confluenceFieldsJson = JsonListCodec.encodeStringList(confluenceFields.ifEmpty { SettingsEntity.DEFAULT_CONFLUENCE_FIELDS }),
                reviewPromptsJson = JsonListCodec.encodeStringList(reviewPrompts.ifEmpty { SettingsEntity.DEFAULT_REVIEW_PROMPTS }),
                maxTradesPerDay = maxTrades,
                killSwitchMaxLosses = (killSwitchMaxLossesText.toIntOrNull() ?: 1).coerceAtLeast(1),
                stopAfterFirstLoss = stopAfterFirstLoss,
                minPlannedRr = minRr,
                lastQuantity = (defaultQtyText.toLongOrNull() ?: 50L).coerceAtLeast(1L),
                defaultTimeframe = defaultTimeframe,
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
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    TextButton(onClick = { saveAll() }, modifier = Modifier.testTag("settings_save_button")) {
                        Text("SAVE", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                validationError?.let { err ->
                    item { Text(err, style = MaterialTheme.typography.bodySmall, color = LossRed) }
                }

                // 1. Appearance & Locale
                item {
                    TerminalCard(modifier = Modifier.fillMaxWidth()) {
                        SectionHeader("Appearance, Currency & Timezone")
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = themeMode == SettingsEntity.THEME_DARK, onClick = { themeMode = SettingsEntity.THEME_DARK }, label = { Text("Dark Terminal") })
                            FilterChip(selected = themeMode == SettingsEntity.THEME_LIGHT, onClick = { themeMode = SettingsEntity.THEME_LIGHT }, label = { Text("Light Clean") })
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("INR", "USD", "EUR", "GBP").forEach { c ->
                                FilterChip(selected = currencyCode == c, onClick = { currencyCode = c }, label = { Text(c) })
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = timezoneId, onValueChange = { timezoneId = it }, label = { Text("Timezone ID (default Asia/Kolkata)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Cycle completion celebration animation", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Switch(checked = celebrationAnimationsEnabled, onCheckedChange = { celebrationAnimationsEnabled = it })
                        }
                    }
                }

                // 2. Goal, Milestones & Daily Targets
                item {
                    TerminalCard(modifier = Modifier.fillMaxWidth()) {
                        SectionHeader("Goal, Milestone & Daily Targets")
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = goalCyclesText, onValueChange = { goalCyclesText = it.filter { ch -> ch.isDigit() } }, label = { Text("Goal Cycles", maxLines = 1, overflow = TextOverflow.Ellipsis) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = milestoneCycleText, onValueChange = { milestoneCycleText = it.filter { ch -> ch.isDigit() } }, label = { Text("Milestone #", maxLines = 1, overflow = TextOverflow.Ellipsis) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = goalCreatedText, onValueChange = { goalCreatedText = it }, label = { Text("Start Date", maxLines = 1, overflow = TextOverflow.Ellipsis) }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = goalDeadlineText, onValueChange = { goalDeadlineText = it }, label = { Text("Goal Deadline", maxLines = 1, overflow = TextOverflow.Ellipsis) }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = milestoneDateText, onValueChange = { milestoneDateText = it }, label = { Text("Milestone Target Date (YYYY-MM-DD)", maxLines = 1, overflow = TextOverflow.Ellipsis) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = todayTargetCyclesText, onValueChange = { todayTargetCyclesText = it.filter { ch -> ch.isDigit() } }, label = { Text("Daily Cycles", maxLines = 1, overflow = TextOverflow.Ellipsis) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = todayTargetMinsText, onValueChange = { todayTargetMinsText = it.filter { ch -> ch.isDigit() } }, label = { Text("Daily Mins", maxLines = 1, overflow = TextOverflow.Ellipsis) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = objectiveText, onValueChange = { objectiveText = it }, label = { Text("Current Improvement Objective") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = motivationalNote, onValueChange = { motivationalNote = it }, label = { Text("Optional Personal Reminder / Quote") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }

                // 3. Trading Rules & Defaults
                item {
                    TerminalCard(modifier = Modifier.fillMaxWidth()) {
                        SectionHeader("Trading Rules & Fast-Log Defaults", "Triggers non-blocking warnings in Trade Editor")
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = maxTradesText, onValueChange = { maxTradesText = it.filter { ch -> ch.isDigit() } }, label = { Text("Max Trades/Day", maxLines = 1, overflow = TextOverflow.Ellipsis) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = killSwitchMaxLossesText, onValueChange = { killSwitchMaxLossesText = it.filter { ch -> ch.isDigit() } }, label = { Text("Kill-Switch Losses", maxLines = 1, overflow = TextOverflow.Ellipsis) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = minPlannedRrText, onValueChange = { minPlannedRrText = it }, label = { Text("Min R:R", maxLines = 1, overflow = TextOverflow.Ellipsis) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = defaultQtyText, onValueChange = { defaultQtyText = it.filter { ch -> ch.isDigit() } }, label = { Text("Default Qty", maxLines = 1, overflow = TextOverflow.Ellipsis) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = defaultTimeframe, onValueChange = { defaultTimeframe = it }, label = { Text("Default Timeframe") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Stop after first loss", style = MaterialTheme.typography.bodyMedium)
                                Text("Warn when logging another trade on the same date after a loss", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = stopAfterFirstLoss, onCheckedChange = { stopAfterFirstLoss = it })
                        }
                    }
                }

                // 4. Datasets & Versioned Strategies
                item {
                    TerminalCard(modifier = Modifier.fillMaxWidth()) {
                        SectionHeader("Replay Datasets", trailing = {
                            TextButton(onClick = { showAddDatasetDialog = true }) { Text("+ Add", color = TelemetryBlue) }
                        })
                        Spacer(Modifier.height(6.dp))
                        datasets.forEach { ds ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ds.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${ds.startDateIso} → ${ds.endDateIso} · ${ds.defaultInstrument}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (datasets.size > 1) {
                                    IconButton(onClick = { onDeleteDataset(ds) }) { Icon(Icons.Default.Delete, contentDescription = "Delete dataset", tint = LossRed) }
                                }
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        SectionHeader("Versioned Strategies", trailing = {
                            TextButton(onClick = { showAddStrategyDialog = true }) { Text("+ Add", color = TelemetryBlue) }
                        })
                        Spacer(Modifier.height(6.dp))
                        strategies.forEach { st ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${st.name} (${st.version})", style = MaterialTheme.typography.titleSmall)
                                    if (st.description.isNotBlank()) {
                                        Text(st.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (strategies.size > 1) {
                                    IconButton(onClick = { onDeleteStrategy(st) }) { Icon(Icons.Default.Delete, contentDescription = "Delete strategy", tint = LossRed) }
                                }
                            }
                        }
                    }
                }

                // 5. Editable Tag & Checklist Lists
                item { EditableChipListCard("Replay Months", "Checklist months for each cycle (default May–Nov)", months, "e.g. Dec") { months = it } }
                item { EditableChipListCard("Instruments", "Quick-select instruments", instruments, "e.g. SENSEX") { instruments = it } }
                item { EditableChipListCard("Strategy Names", "Filterable strategies", strategyNames, "e.g. Opening Drive") { strategyNames = it } }
                item { EditableChipListCard("Setup Names", "Tracked in Setup Performance", setups, "e.g. Inside Bar") { setups = it } }
                item { EditableChipListCard("Mistake Tags", "Defaults included; add custom behavioral tags", mistakeTags, "e.g. Hesitated Entry") { mistakeTags = it } }
                item { EditableChipListCard("Order Flow Confluences", "Tracked in Trade Editor", confluenceFields, "Add confluence item...") { confluenceFields = it } }
                item { EditableChipListCard("Daily Review Prompts", "Auto-inserted by Daily Review template", reviewPrompts, "Add prompt...") { reviewPrompts = it } }

                // 6. Notifications
                item {
                    TerminalCard(modifier = Modifier.fillMaxWidth()) {
                        SectionHeader("Local Notifications & Reminders", "Scheduled via WorkManager (approximate under Android Doze)")
                        Spacer(Modifier.height(10.dp))
                        SwitchRow("Daily Backtest Reminder", reminderEnabled) { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                                if (granted) { reminderEnabled = true; notifDeniedMsg = null }
                                else notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                reminderEnabled = enable
                            }
                        }
                        if (reminderEnabled) {
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(value = reminderHourText, onValueChange = { reminderHourText = it.filter { ch -> ch.isDigit() }.take(2) }, label = { Text("Hour (00–23)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = reminderMinuteText, onValueChange = { reminderMinuteText = it.filter { ch -> ch.isDigit() }.take(2) }, label = { Text("Minute (00–59)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            }
                        }
                        SwitchRow("Pending Daily Review Alert", pendingDailyReviewEnabled) { pendingDailyReviewEnabled = it }
                        SwitchRow("Weekly Review Summary Alert", weeklyReviewEnabled) { weeklyReviewEnabled = it }
                        SwitchRow("Milestone Target Alert", milestoneReminderEnabled) { milestoneReminderEnabled = it }
                        SwitchRow("Falling Behind Pace Alert", paceWarningEnabled) { paceWarningEnabled = it }
                        notifDeniedMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = WarningAmber) }
                    }
                }

                // 7. Privacy & Security
                item {
                    TerminalCard(modifier = Modifier.fillMaxWidth()) {
                        SectionHeader("App Lock & Privacy", "Honest local device controls")
                        Spacer(Modifier.height(8.dp))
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
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            )
                        }
                        SwitchRow("Block Screenshots & App Preview (FLAG_SECURE)", screenshotProtectionEnabled) { screenshotProtectionEnabled = it }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Privacy note: App lock & FLAG_SECURE protect UI visibility; local SQLite/media files use standard Android app-private sandbox storage (not separately encrypted).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 8. Save All Settings CTA
                item {
                    Button(
                        onClick = { saveAll() },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("SAVE ALL SETTINGS", fontWeight = FontWeight.Bold)
                    }
                }

                // 9. Storage Usage + Backup & Full CSV Suite
                item {
                    TerminalCard(modifier = Modifier.fillMaxWidth()) {
                        SectionHeader(
                            title = "Storage, Backup & CSV Export Suite",
                            subtitle = "ZIP v2 includes manifest + SHA-256 checksums. CSV escapes spreadsheet formulas.",
                            trailing = {
                                IconButton(onClick = onRefreshStorageInfo) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Refresh storage usage")
                                }
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                        storageInfo?.let { info ->
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Total Local Usage: ${formatMb(info.totalBytes)}", style = MonoSmallStyle, color = TelemetryBlue)
                                    Text(
                                        "DB: ${formatMb(info.databaseBytes)} · Images (${info.imageCount}): ${formatMb(info.imagesBytes)} · Audio (${info.audioCount}): ${formatMb(info.audioBytes)} · Safety: ${formatMb(info.safetyBackupBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }

                        if (isBusy) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text("Processing archive/export...", style = MaterialTheme.typography.bodySmall)
                            }
                            Spacer(Modifier.height(10.dp))
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { exportZipLauncher.launch("backtest_journal_backup_${IstDateUtils.todayIstIso()}.zip") },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("export_zip_button"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TelemetryBlue, contentColor = MaterialTheme.colorScheme.background)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Export ZIP", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { importZipLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("import_zip_button"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp), tint = TelemetryBlue)
                                Spacer(Modifier.width(4.dp))
                                Text("Restore ZIP", color = TelemetryBlue, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(10.dp))
                        Text("CSV Reports", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(6.dp))

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { exportTradesCsvLauncher.launch("backtest_trades_${IstDateUtils.todayIstIso()}.csv") }, enabled = !isBusy) { Text("All Trades CSV") }
                            OutlinedButton(onClick = { exportCyclesCsvLauncher.launch("backtest_cycles_${IstDateUtils.todayIstIso()}.csv") }, enabled = !isBusy) { Text("Cycles CSV") }
                            OutlinedButton(onClick = { exportMonthlyCsvLauncher.launch("backtest_monthly_${IstDateUtils.todayIstIso()}.csv") }, enabled = !isBusy) { Text("Monthly CSV") }
                            OutlinedButton(onClick = { exportMistakesCsvLauncher.launch("backtest_mistakes_${IstDateUtils.todayIstIso()}.csv") }, enabled = !isBusy) { Text("Mistakes CSV") }
                            OutlinedButton(onClick = { exportSetupsCsvLauncher.launch("backtest_setups_${IstDateUtils.todayIstIso()}.csv") }, enabled = !isBusy) { Text("Setups CSV") }
                        }
                    }
                }

                // 10. Danger Zone
                item {
                    TerminalCard(modifier = Modifier.fillMaxWidth(), borderColor = LossRed.copy(alpha = 0.5f)) {
                        SectionHeader("Danger Zone", "Permanently wipe all live cycles, trades, journals, voice notes, photos, and settings")
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { resetConfirmInput = ""; showResetDialog = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("reset_all_data_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, LossRed),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = LossRed)
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Reset All Live Data", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // ZIP Backup Preview Dialog (Merge vs Replace + SHA-256 verification)
    backupPreview?.let { (uri, preview) ->
        AlertDialog(
            onDismissRequest = onDismissBackupPreview,
            title = { Text("Backup Archive Preview (v${preview.schemaVersion})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Exported: ${preview.exportedAtIst}", style = MaterialTheme.typography.bodySmall)
                    Text("Cycles: ${preview.cyclesCount} · Trades: ${preview.tradesCount}", style = MonoSmallStyle)
                    Text("Journals: ${preview.journalsCount} · Voice Notes: ${preview.voiceNotesCount}", style = MonoSmallStyle)
                    Text("Milestones: ${preview.milestonesCount} · Media files: ${preview.mediaFilesCount}", style = MonoSmallStyle)
                    StatusPill(
                        text = if (preview.checksumVerified) "SHA-256 CHECKSUM VERIFIED" else "LEGACY / NO CHECKSUM",
                        textColor = if (preview.checksumVerified) MaterialTheme.colorScheme.primary else WarningAmber,
                        backgroundColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Text(
                        "A safety backup of your current live database will be saved locally before restoring.",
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
                    Text("This permanently deletes every cycle, trade, journal entry, screenshot, and voice note on this device. Export a ZIP backup first.")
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
        var inst by remember { mutableStateOf("NIFTY") }
        AlertDialog(
            onDismissRequest = { showAddDatasetDialog = false },
            title = { Text("Add Replay Dataset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Dataset Name") }, singleLine = true)
                    OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Start Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("End Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = inst, onValueChange = { inst = it }, label = { Text("Default Instrument") }, singleLine = true)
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
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditableChipListCard(
    title: String,
    subtitle: String,
    items: List<String>,
    addPlaceholder: String,
    onItemsChanged: (List<String>) -> Unit
) {
    var input by remember { mutableStateOf("") }

    TerminalCard(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(title = title, subtitle = subtitle)
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = input, onValueChange = { input = it }, placeholder = { Text(addPlaceholder) }, singleLine = true, modifier = Modifier.weight(1f))
            Button(
                onClick = {
                    val trimmed = input.trim()
                    if (trimmed.isNotEmpty() && items.none { it.equals(trimmed, ignoreCase = true) }) {
                        onItemsChanged(items + trimmed)
                        input = ""
                    }
                },
                modifier = Modifier.height(54.dp),
                shape = RoundedCornerShape(10.dp)
            ) { Icon(Icons.Default.Add, contentDescription = "Add item") }
        }
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items.forEach { item ->
                InputChip(
                    selected = false,
                    onClick = {},
                    label = { Text(item) },
                    trailingIcon = {
                        IconButton(
                            onClick = { if (items.size > 1) onItemsChanged(items - item) },
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Remove $item", modifier = Modifier.size(14.dp))
                        }
                    }
                )
            }
        }
    }
}
