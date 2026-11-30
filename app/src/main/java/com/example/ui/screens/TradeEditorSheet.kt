package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.local.ConfluenceRecord
import com.example.data.local.CycleEntity
import com.example.data.local.JsonListCodec
import com.example.data.local.ScreenshotAnnotation
import com.example.data.local.SettingsEntity
import com.example.data.local.StrategyEntity
import com.example.data.local.TradeEntity
import com.example.domain.AnalyticsEngine
import com.example.domain.FinanceUtils
import com.example.domain.IstDateUtils
import com.example.media.MediaStoreHelper
import com.example.ui.components.FullscreenImageViewerDialog
import com.example.ui.components.SelectableTagGrid
import com.example.ui.components.StatusPill
import com.example.ui.components.WarningBanner
import com.example.ui.components.pnlColor
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.TelemetryBlue
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TradeEditorSheet(
    editingTrade: TradeEntity?,
    duplicateFromTrade: TradeEntity? = null,
    cycles: List<CycleEntity>,
    activeCycle: CycleEntity?,
    preselectedCycleId: Long?,
    allTrades: List<TradeEntity>,
    tradeTemplates: List<TradeEntity>,
    strategies: List<StrategyEntity>,
    settings: SettingsEntity,
    mediaStoreHelper: MediaStoreHelper,
    onImportImage: suspend (Uri) -> String?,
    onCreateCameraUri: () -> Pair<Uri, File>,
    onCommitCameraPhoto: suspend (File) -> String?,
    onAutoStartCycle: suspend () -> CycleEntity,
    onSaveTrade: (trade: TradeEntity, allowDuplicate: Boolean, onDuplicate: () -> Unit, onSaved: () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val seed = editingTrade ?: duplicateFromTrade

    val seedKey: Long = seed?.id ?: -1L
    val editingId: Long? = editingTrade?.id
    val defaults = remember(seedKey, activeCycle?.id, settings.confluenceFieldsJson) {
        buildTradeEditorDefaults(seed, activeCycle, settings)
    }

    val initialCycleId = editingTrade?.cycleId ?: preselectedCycleId ?: activeCycle?.id ?: cycles.firstOrNull()?.id
    var selectedCycleId by remember(editingId) { mutableStateOf(initialCycleId) }
    var showCycleDropdown by remember { mutableStateOf(false) }
    var showTemplateMenu by remember { mutableStateOf(false) }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var templateNameInput by remember { mutableStateOf("") }

    // 7 Required Core Fields
    var historicalDate by remember(seedKey) { mutableStateOf(defaults.historicalDate) }
    var direction by remember(seedKey) { mutableStateOf(defaults.direction) }
    var entryText by remember(seedKey) { mutableStateOf(defaults.entryText) }
    var stopText by remember(seedKey) { mutableStateOf(defaults.stopText) }
    var exitText by remember(seedKey) { mutableStateOf(defaults.exitText) }
    var quantityText by remember(seedKey) { mutableStateOf(defaults.quantityText) }

    // Manual override controls
    var showOverrides by remember(seedKey) { mutableStateOf(defaults.showOverrides) }
    var manualPnlText by remember(seedKey) { mutableStateOf(defaults.manualPnlText) }
    var manualRText by remember(seedKey) { mutableStateOf(defaults.manualRText) }
    var manualOutcome by remember(seedKey) { mutableStateOf(defaults.manualOutcome) }

    // Collapsed "More details"
    var moreExpanded by remember(editingId) { mutableStateOf(editingTrade != null) }
    var instrument by remember(seedKey) { mutableStateOf(defaults.instrument) }
    var marketSegment by remember(seedKey) { mutableStateOf(defaults.marketSegment) }
    var underlyingBias by remember(seedKey) { mutableStateOf(defaults.underlyingBias) }
    var optionStrike by remember(seedKey) { mutableStateOf(defaults.optionStrike) }
    var expiryDateIso by remember(seedKey) { mutableStateOf(defaults.expiryDateIso) }
    var lotSizeText by remember(seedKey) { mutableStateOf(defaults.lotSizeText) }
    var entryTimeText by remember(seedKey) { mutableStateOf(defaults.entryTimeText) }
    var exitTimeText by remember(seedKey) { mutableStateOf(defaults.exitTimeText) }

    var strategyName by remember(seedKey) { mutableStateOf(defaults.strategyName) }
    var strategyVersion by remember(seedKey) { mutableStateOf(defaults.strategyVersion) }
    var setupName by remember(seedKey) { mutableStateOf(defaults.setupName) }
    var setupGrade by remember(seedKey) { mutableStateOf(defaults.setupGrade) }
    var entryModel by remember(seedKey) { mutableStateOf(defaults.entryModel) }
    var marketCondition by remember(seedKey) { mutableStateOf(defaults.marketCondition) }
    var entryConfirmation by remember(seedKey) { mutableStateOf(defaults.entryConfirmation) }
    var exitReason by remember(seedKey) { mutableStateOf(defaults.exitReason) }
    var targetText by remember(seedKey) { mutableStateOf(defaults.targetText) }
    var feesText by remember(seedKey) { mutableStateOf(defaults.feesText) }
    var timeframe by remember(seedKey) { mutableStateOf(defaults.timeframe) }
    var executionType by remember(seedKey) { mutableStateOf(defaults.executionType) }

    // Order Flow & Confluence Checklist
    var confluencesExpanded by remember { mutableStateOf(false) }
    var confluenceList by remember(seedKey, settings.confluenceFieldsJson) { mutableStateOf(defaults.confluenceList) }

    // 11 Execution Rules Checklist
    var ruleFollowedPlan by remember(seedKey) { mutableStateOf(defaults.ruleFollowedPlan) }
    var ruleWaitedConfirmation by remember(seedKey) { mutableStateOf(defaults.ruleWaitedConfirmation) }
    var ruleCorrectLevel by remember(seedKey) { mutableStateOf(defaults.ruleCorrectLevel) }
    var ruleCorrectSize by remember(seedKey) { mutableStateOf(defaults.ruleCorrectSize) }
    var ruleMinRr by remember(seedKey) { mutableStateOf(defaults.ruleMinRr) }
    var ruleRespectedStop by remember(seedKey) { mutableStateOf(defaults.ruleRespectedStop) }
    var ruleAvoidedChasing by remember(seedKey) { mutableStateOf(defaults.ruleAvoidedChasing) }
    var ruleAvoidedRevenge by remember(seedKey) { mutableStateOf(defaults.ruleAvoidedRevenge) }
    var ruleWithinDailyLimit by remember(seedKey) { mutableStateOf(defaults.ruleWithinDailyLimit) }
    var ruleRespectedKillSwitch by remember(seedKey) { mutableStateOf(defaults.ruleRespectedKillSwitch) }
    var ruleExitedOnPlan by remember(seedKey) { mutableStateOf(defaults.ruleExitedOnPlan) }
    var secondTradeJustification by remember(seedKey) { mutableStateOf(defaults.secondTradeJustification) }

    var selectedMistakes by remember(seedKey) { mutableStateOf(defaults.selectedMistakes) }
    var screenshotAnnotations by remember(seedKey) { mutableStateOf(defaults.screenshotAnnotations) }
    var previewAnnotation by remember { mutableStateOf<ScreenshotAnnotation?>(null) }
    var notes by remember(seedKey) { mutableStateOf(defaults.notes) }

    var validationError by remember { mutableStateOf<String?>(null) }
    var pendingDuplicateTrade by remember { mutableStateOf<TradeEntity?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var cameraPermissionMessage by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = onImportImage(uri)
                if (saved != null) {
                    screenshotAnnotations = screenshotAnnotations + ScreenshotAnnotation(path = saved)
                }
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingCameraFile
        if (success && file != null) {
            scope.launch {
                val saved = onCommitCameraPhoto(file)
                if (saved != null) {
                    screenshotAnnotations = screenshotAnnotations + ScreenshotAnnotation(path = saved)
                }
            }
        }
        pendingCameraFile = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraPermissionMessage = null
            val (uri, file) = onCreateCameraUri()
            pendingCameraFile = file
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionMessage = "Camera permission denied. You can still attach screenshots from Gallery."
        }
    }

    val entryPaise = FinanceUtils.parseRupeesToPaise(entryText)
    val stopPaise = FinanceUtils.parseRupeesToPaise(stopText)
    val exitPaise = FinanceUtils.parseRupeesToPaise(exitText)
    val targetPaise = FinanceUtils.parseRupeesToPaise(targetText)
    val feesPaise = (FinanceUtils.parseRupeesToPaise(feesText) ?: 0L).coerceAtLeast(0L)
    val qty = quantityText.trim().toLongOrNull()
    val lotSize = (lotSizeText.trim().toLongOrNull() ?: 1L).coerceAtLeast(1L)

    val manualPnlOverride = if (showOverrides) FinanceUtils.parseRupeesToPaise(manualPnlText) else null
    val manualROverride = if (showOverrides) manualRText.trim().toDoubleOrNull() else null
    val manualOutcomeOverride = if (showOverrides) manualOutcome else null

    val liveCalc = if (entryPaise != null && stopPaise != null && exitPaise != null && qty != null && qty > 0L) {
        FinanceUtils.calculateTrade(
            direction = direction,
            entryPaise = entryPaise,
            stopPaise = stopPaise,
            exitPaise = exitPaise,
            quantity = qty,
            lotSize = lotSize,
            feesPaise = feesPaise,
            targetPaise = targetPaise,
            manualNetPnlPaise = manualPnlOverride,
            manualRMultiple = manualROverride,
            manualOutcome = manualOutcomeOverride
        )
    } else null

    val tradesInSelectedCycle = remember(allTrades, selectedCycleId) {
        if (selectedCycleId == null) emptyList() else allTrades.filter { it.cycleId == selectedCycleId }
    }

    val ruleViolations = remember(
        settings, tradesInSelectedCycle, editingTrade?.id, historicalDate, direction, entryPaise, stopPaise, targetPaise, secondTradeJustification
    ) {
        if (IstDateUtils.isValidIsoDate(historicalDate)) {
            AnalyticsEngine.evaluateTradeRuleViolations(
                settings = settings,
                existingTradesInCycle = tradesInSelectedCycle,
                editingTradeId = editingTrade?.id,
                historicalDateIso = historicalDate,
                direction = direction,
                entryPaise = entryPaise,
                stopPaise = stopPaise,
                targetPaise = targetPaise,
                secondTradeJustification = secondTradeJustification
            )
        } else emptyList()
    }

    val selectedCycleObj = cycles.firstOrNull { it.id == selectedCycleId }

    fun applyTemplate(tpl: TradeEntity) {
        instrument = tpl.instrument
        marketSegment = tpl.marketSegment
        underlyingBias = tpl.underlyingBias
        direction = tpl.direction
        quantityText = tpl.quantity.toString()
        lotSizeText = tpl.lotSize.toString()
        strategyName = tpl.strategyName
        strategyVersion = tpl.strategyVersion
        setupName = tpl.setupName
        setupGrade = tpl.setupGrade
        timeframe = tpl.timeframe
        entryModel = tpl.entryModel
        marketCondition = tpl.marketCondition
        notes = tpl.notes
    }

    fun buildEntity(asTemplate: Boolean = false, tplName: String = "", targetCycleId: Long): TradeEntity {
        val safeEntry = entryPaise ?: 0L
        val safeStop = stopPaise ?: 0L
        val safeExit = exitPaise ?: 0L
        val safeQty = (qty ?: settings.lastQuantity).coerceAtLeast(1L)
        val calc = FinanceUtils.calculateTrade(
            direction = direction,
            entryPaise = safeEntry,
            stopPaise = safeStop,
            exitPaise = safeExit,
            quantity = safeQty,
            lotSize = lotSize,
            feesPaise = feesPaise,
            targetPaise = targetPaise,
            manualNetPnlPaise = manualPnlOverride,
            manualRMultiple = manualROverride,
            manualOutcome = manualOutcomeOverride
        )
        val now = IstDateUtils.nowMs()
        val activeConfs = confluenceList.filter { it.state != ConfluenceRecord.STATE_NA || it.notes.isNotBlank() }
        return TradeEntity(
            id = if (asTemplate) 0L else (editingTrade?.id ?: 0L),
            cycleId = targetCycleId,
            historicalDateIso = historicalDate.trim(),
            historicalMonth = IstDateUtils.monthShortFromIso(historicalDate.trim()),
            loggedDateIst = editingTrade?.loggedDateIst ?: IstDateUtils.todayIstIso(now, settings.timezoneId),
            createdAtMs = editingTrade?.createdAtMs ?: now,
            instrument = instrument.trim(),
            direction = direction,
            entryPaise = safeEntry,
            stopPaise = safeStop,
            exitPaise = safeExit,
            quantity = safeQty,
            targetPaise = targetPaise,
            feesPaise = feesPaise,
            grossProfitPaise = calc.grossProfitPaise,
            grossLossPaise = calc.grossLossPaise,
            netPnlPaise = calc.netPnlPaise,
            isManualPnlOverride = manualPnlOverride != null,
            rMultiple = calc.rMultiple,
            isManualROverride = manualROverride != null,
            outcome = calc.outcome,
            isManualOutcomeOverride = manualOutcomeOverride != null,
            setupName = setupName.trim(),
            setupGrade = setupGrade,
            timeframe = timeframe,
            executionType = executionType,
            ruleFollowedPlan = ruleFollowedPlan,
            ruleWaitedConfirmation = ruleWaitedConfirmation,
            ruleRespectedStop = ruleRespectedStop,
            ruleWithinDailyLimit = ruleWithinDailyLimit,
            mistakeTagsJson = JsonListCodec.encodeStringList(selectedMistakes.toList()),
            screenshotPathsJson = JsonListCodec.encodeStringList(screenshotAnnotations.map { it.path }),
            notes = notes.trim(),
            ruleViolationsJson = JsonListCodec.encodeStringList(ruleViolations),
            marketSegment = marketSegment,
            underlyingBias = underlyingBias,
            optionStrike = optionStrike.trim(),
            expiryDateIso = expiryDateIso.trim(),
            entryTimeText = entryTimeText.trim(),
            exitTimeText = exitTimeText.trim(),
            lotSize = lotSize,
            initialRiskPaise = calc.initialRiskPaise,
            plannedRr = calc.plannedRr,
            strategyName = strategyName.trim(),
            strategyVersion = strategyVersion.trim(),
            entryModel = entryModel.trim(),
            marketCondition = marketCondition,
            entryConfirmation = entryConfirmation.trim(),
            exitReason = exitReason.trim(),
            confluenceJson = TradeEntity.encodeConfluences(activeConfs),
            ruleCorrectLevel = ruleCorrectLevel,
            ruleCorrectSize = ruleCorrectSize,
            ruleMinRr = ruleMinRr,
            ruleAvoidedChasing = ruleAvoidedChasing,
            ruleAvoidedRevenge = ruleAvoidedRevenge,
            ruleRespectedKillSwitch = ruleRespectedKillSwitch,
            ruleExitedOnPlan = ruleExitedOnPlan,
            secondTradeJustification = secondTradeJustification.trim(),
            screenshotAnnotationsJson = TradeEntity.encodeAnnotations(screenshotAnnotations),
            isTemplate = asTemplate,
            templateName = tplName
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (editingTrade == null) "Fast Log Trade" else "Edit Trade",
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${instrument.ifBlank { settings.lastInstrument }} · ${setupName.ifBlank { settings.lastSetup }}",
                        style = MonoSmallStyle,
                        color = TelemetryBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (tradeTemplates.isNotEmpty()) {
                        Box {
                            TextButton(onClick = { showTemplateMenu = true }) {
                                Text("Templates", color = TelemetryBlue)
                            }
                            DropdownMenu(expanded = showTemplateMenu, onDismissRequest = { showTemplateMenu = false }) {
                                tradeTemplates.forEach { tpl ->
                                    DropdownMenuItem(
                                        text = { Text(tpl.templateName.ifBlank { "${tpl.instrument} ${tpl.setupName}" }) },
                                        onClick = { applyTemplate(tpl); showTemplateMenu = false }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 1. Cycle + 2. Historical Date
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { if (cycles.isNotEmpty()) showCycleDropdown = true },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(selectedCycleObj?.let { "Cycle #${it.cycleNumber}" } ?: "Auto: Cycle #1")
                    }
                    DropdownMenu(expanded = showCycleDropdown, onDismissRequest = { showCycleDropdown = false }) {
                        cycles.forEach { c ->
                            DropdownMenuItem(
                                text = { Text("Cycle #${c.cycleNumber} (${c.status})") },
                                onClick = { selectedCycleId = c.id; showCycleDropdown = false }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = historicalDate,
                    onValueChange = { historicalDate = it },
                    label = { Text("Hist. Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1.25f).testTag("trade_date_input")
                )
            }

            // Quick month chips
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val monthMap = mapOf(
                    "Jan" to "01", "Feb" to "02", "Mar" to "03", "Apr" to "04",
                    "May" to "05", "Jun" to "06", "Jul" to "07", "Aug" to "08",
                    "Sep" to "09", "Oct" to "10", "Nov" to "11", "Dec" to "12"
                )
                val currentMonthShort = IstDateUtils.monthShortFromIso(historicalDate)
                settings.months.forEach { m ->
                    val mm = monthMap[m]
                    if (mm != null) {
                        FilterChip(
                            selected = currentMonthShort == m,
                            onClick = {
                                val parts = IstDateUtils.parseIsoParts(historicalDate)
                                val year = parts?.first ?: 2026
                                val day = (parts?.third ?: 1).coerceAtMost(28)
                                historicalDate = IstDateUtils.toIsoDate(year, mm.toInt(), day)
                            },
                            label = { Text(m) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TelemetryBlue.copy(alpha = 0.16f),
                                selectedLabelColor = TelemetryBlue
                            )
                        )
                    }
                }
            }

            // 3. Direction
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("LONG", "SHORT").forEach { dir ->
                    val selected = direction == dir
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { direction = dir }
                            .testTag("trade_dir_$dir"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) TelemetryBlue.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (selected) TelemetryBlue else MaterialTheme.colorScheme.outline)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = dir,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) TelemetryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 4. Entry, 5. Stop, 6. Exit, 7. Quantity
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = entryText,
                    onValueChange = { entryText = it },
                    label = { Text("Entry") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("trade_entry_input")
                )
                OutlinedTextField(
                    value = stopText,
                    onValueChange = { stopText = it },
                    label = { Text("Stop") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("trade_stop_input")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = exitText,
                    onValueChange = { exitText = it },
                    label = { Text("Exit") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("trade_exit_input")
                )
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { quantityText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Quantity") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("trade_qty_input")
                )
            }

            // Live calculation summary + manual overrides
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (liveCalc != null) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = FinanceUtils.formatInr(liveCalc.netPnlPaise, showSign = true, currencyCode = settings.currencyCode),
                                    style = MonoMediumStyle,
                                    color = pnlColor(liveCalc.netPnlPaise),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "R: ${FinanceUtils.formatRMultiple(liveCalc.rMultiple)} · Risk ${FinanceUtils.formatInr(liveCalc.initialRiskPaise, currencyCode = settings.currencyCode)} · ${liveCalc.outcome}",
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Text(
                                text = "Enter Entry, Stop, Exit & Qty to auto-calculate",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        TextButton(onClick = { showOverrides = !showOverrides }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Text(if (showOverrides) "Hide" else "Override", color = TelemetryBlue, maxLines = 1, softWrap = false)
                        }
                    }

                    AnimatedVisibility(visible = showOverrides) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = manualPnlText, onValueChange = { manualPnlText = it }, label = { Text("Manual Net P&L") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = manualRText, onValueChange = { manualRText = it }, label = { Text("Manual R") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(null to "Auto", "WIN" to "WIN", "LOSS" to "LOSS", "BREAKEVEN" to "BE").forEach { (code, label) ->
                                    FilterChip(selected = manualOutcome == code, onClick = { manualOutcome = code }, label = { Text(label) })
                                }
                            }
                        }
                    }
                }
            }

            if (ruleViolations.isNotEmpty()) {
                WarningBanner(
                    title = "Rule Warnings (you can still save)",
                    messages = ruleViolations
                )
                if (ruleViolations.any { it.contains("Daily limit", ignoreCase = true) || it.contains("Kill-switch", ignoreCase = true) }) {
                    OutlinedTextField(
                        value = secondTradeJustification,
                        onValueChange = { secondTradeJustification = it },
                        label = { Text("Rare Same-Day / Additional Trade Justification") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // More details accordion
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { moreExpanded = !moreExpanded }
                    .testTag("trade_more_details_toggle"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("More details", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Options, Order Flow Confluences, 11 Rules, Mistakes, Screenshots",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(if (moreExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = "Toggle more details")
                }
            }

            AnimatedVisibility(visible = moreExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Instrument & Market Segment
                    OutlinedTextField(value = instrument, onValueChange = { instrument = it }, label = { Text("Instrument") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        settings.instruments.forEach { inst ->
                            FilterChip(selected = instrument == inst, onClick = { instrument = inst }, label = { Text(inst) })
                        }
                    }

                    Text("Market Segment & Bias", style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("FUTURES", "EQUITY", "CALL_OPTION", "PUT_OPTION", "OTHER").forEach { seg ->
                            FilterChip(selected = marketSegment == seg, onClick = { marketSegment = seg }, label = { Text(seg.replace("_", " ")) })
                        }
                    }
                    if (marketSegment == "CALL_OPTION" || marketSegment == "PUT_OPTION") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = optionStrike, onValueChange = { optionStrike = it }, label = { Text("Option Strike") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = expiryDateIso, onValueChange = { expiryDateIso = it }, label = { Text("Expiry (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Bias:", style = MaterialTheme.typography.labelMedium)
                        listOf("BULLISH", "BEARISH", "NEUTRAL").forEach { b ->
                            FilterChip(selected = underlyingBias == b, onClick = { underlyingBias = b }, label = { Text(b) })
                        }
                    }

                    // Lot Size + Entry/Exit times
                    OutlinedTextField(value = lotSizeText, onValueChange = { lotSizeText = it.filter { c -> c.isDigit() } }, label = { Text("Lot Multiplier") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = entryTimeText, onValueChange = { entryTimeText = it }, label = { Text("Entry Time") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = exitTimeText, onValueChange = { exitTimeText = it }, label = { Text("Exit Time") }, singleLine = true, modifier = Modifier.weight(1f))
                    }

                    // Strategy, Version, Setup, Grade
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = strategyName, onValueChange = { strategyName = it }, label = { Text("Strategy") }, singleLine = true, modifier = Modifier.weight(1.5f))
                        OutlinedTextField(value = strategyVersion, onValueChange = { strategyVersion = it }, label = { Text("Version") }, singleLine = true, modifier = Modifier.weight(0.7f))
                    }
                    if (strategies.isNotEmpty()) {
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            strategies.forEach { st ->
                                FilterChip(
                                    selected = strategyName == st.name && strategyVersion == st.version,
                                    onClick = { strategyName = st.name; strategyVersion = st.version },
                                    label = { Text("${st.name} (${st.version})") }
                                )
                            }
                        }
                    }

                    OutlinedTextField(value = setupName, onValueChange = { setupName = it }, label = { Text("Setup Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        settings.setups.forEach { s ->
                            FilterChip(selected = setupName == s, onClick = { setupName = s }, label = { Text(s) })
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Grade:", style = MaterialTheme.typography.labelMedium)
                        listOf("A+", "A", "B", "C").forEach { grade ->
                            FilterChip(selected = setupGrade == grade, onClick = { setupGrade = if (setupGrade == grade) "" else grade }, label = { Text(grade) })
                        }
                    }

                    // Entry Model, Market Condition, Confirmation, Exit Reason
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = entryModel, onValueChange = { entryModel = it }, label = { Text("Entry Model") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = entryConfirmation, onValueChange = { entryConfirmation = it }, label = { Text("Confirmation") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = exitReason, onValueChange = { exitReason = it }, label = { Text("Exit Reason (e.g. Target hit, SL, Trail)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Condition:", style = MaterialTheme.typography.labelMedium)
                        listOf("TRENDING", "RANGING", "VOLATILE", "OPENING_DRIVE").forEach { mc ->
                            FilterChip(selected = marketCondition == mc, onClick = { marketCondition = mc }, label = { Text(mc.replace("_", " ")) })
                        }
                    }

                    // Target & Fees
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = targetText, onValueChange = { targetText = it }, label = { Text("Target") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = feesText, onValueChange = { feesText = it }, label = { Text("Fees / Charges") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    }

                    // Timeframe & Execution Type
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("TF:", style = MaterialTheme.typography.labelMedium)
                        listOf("1m", "3m", "5m", "15m", "1H", "1D").forEach { tf ->
                            FilterChip(selected = timeframe == tf, onClick = { timeframe = tf }, label = { Text(tf) })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("PLANNED", "IMPULSIVE").forEach { exec ->
                            FilterChip(selected = executionType == exec, onClick = { executionType = exec }, label = { Text(exec) }, modifier = Modifier.weight(1f))
                        }
                    }

                    // 25+ Order Flow Confluence Checklist
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { confluencesExpanded = !confluencesExpanded },
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val presentCount = confluenceList.count { it.state == ConfluenceRecord.STATE_PRESENT }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Order Flow & Setup Confluences (${confluenceList.size})", style = MaterialTheme.typography.titleSmall)
                            Text("$presentCount Present — tap to toggle Present / Absent / N/A", style = MaterialTheme.typography.bodySmall, color = TelemetryBlue)
                        }
                        Icon(if (confluencesExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = "Toggle confluences")
                    }
                    AnimatedVisibility(visible = confluencesExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            confluenceList.forEachIndexed { idx, rec ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(rec.name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            listOf(
                                                ConfluenceRecord.STATE_PRESENT to "Yes",
                                                ConfluenceRecord.STATE_ABSENT to "No",
                                                ConfluenceRecord.STATE_NA to "N/A"
                                            ).forEach { (st, lbl) ->
                                                val sel = rec.state == st
                                                Surface(
                                                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable {
                                                        confluenceList = confluenceList.toMutableList().also { list ->
                                                            list[idx] = rec.copy(state = st)
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = when {
                                                        sel && st == ConfluenceRecord.STATE_PRESENT -> MaterialTheme.colorScheme.primaryContainer
                                                        sel && st == ConfluenceRecord.STATE_ABSENT -> WarningAmber.copy(alpha = 0.16f)
                                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                                    },
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (sel) TelemetryBlue else MaterialTheme.colorScheme.outline
                                                    )
                                                ) {
                                                    Text(lbl, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 11-Rule Execution Checklist
                    HorizontalDivider()
                    Text("Trade Execution Rule Checklist (11 Rules)", style = MaterialTheme.typography.titleSmall)
                    RuleCheckRow("1. Followed trading plan", ruleFollowedPlan) { ruleFollowedPlan = it }
                    RuleCheckRow("2. Waited for confirmation", ruleWaitedConfirmation) { ruleWaitedConfirmation = it }
                    RuleCheckRow("3. Entered at valid structural level", ruleCorrectLevel) { ruleCorrectLevel = it }
                    RuleCheckRow("4. Used correct position size", ruleCorrectSize) { ruleCorrectSize = it }
                    RuleCheckRow("5. Met minimum planned R:R", ruleMinRr) { ruleMinRr = it }
                    RuleCheckRow("6. Respected stop-loss (never widened)", ruleRespectedStop) { ruleRespectedStop = it }
                    RuleCheckRow("7. Avoided chasing price", ruleAvoidedChasing) { ruleAvoidedChasing = it }
                    RuleCheckRow("8. Avoided revenge trading", ruleAvoidedRevenge) { ruleAvoidedRevenge = it }
                    RuleCheckRow("9. Within daily trade limit", ruleWithinDailyLimit) { ruleWithinDailyLimit = it }
                    RuleCheckRow("10. Respected daily loss kill-switch", ruleRespectedKillSwitch) { ruleRespectedKillSwitch = it }
                    RuleCheckRow("11. Exited per plan", ruleExitedOnPlan) { ruleExitedOnPlan = it }

                    // Mistake Tags
                    HorizontalDivider()
                    Text("Mistake Tags", style = MaterialTheme.typography.titleSmall)
                    SelectableTagGrid(
                        options = settings.mistakeTags,
                        selected = selectedMistakes,
                        onToggle = { tag ->
                            selectedMistakes = if (tag in selectedMistakes) selectedMistakes - tag else selectedMistakes + tag
                        }
                    )

                    // Screenshots with stage annotations
                    HorizontalDivider()
                    Text("Screenshots & Stage Annotations (tap thumbnail to zoom/tag)", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Gallery", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    val (uri, file) = onCreateCameraUri()
                                    pendingCameraFile = file
                                    takePictureLauncher.launch(uri)
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Camera", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    cameraPermissionMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = WarningAmber) }

                    if (screenshotAnnotations.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            screenshotAnnotations.forEachIndexed { idx, ann ->
                                val file = remember(ann.path) { runCatching { mediaStoreHelper.resolveFile(ann.path) }.getOrNull() }
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(modifier = Modifier.size(88.dp)) {
                                        if (file != null && file.exists()) {
                                            AsyncImage(
                                                model = file,
                                                contentDescription = "Screenshot ${ann.stage}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(88.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { previewAnnotation = ann }
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.85f))
                                                .clickable { screenshotAnnotations = screenshotAnnotations.filterIndexed { i, _ -> i != idx } },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    StatusPill(ann.stage, TelemetryBlue, TelemetryBlue.copy(alpha = 0.14f))
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Execution notes & post-trade reflection") },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedButton(
                        onClick = {
                            templateNameInput = "${instrument.ifBlank { "NIFTY" }} ${setupName.ifBlank { "Setup" }}"
                            showSaveTemplateDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Current Setup as Trade Template")
                    }
                }
            }

            validationError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = LossRed) }

            Button(
                onClick = {
                    if (!IstDateUtils.isValidIsoDate(historicalDate)) {
                        validationError = "Enter a valid historical date (YYYY-MM-DD)."
                        return@Button
                    }
                    if (entryPaise == null || stopPaise == null || exitPaise == null || qty == null || qty <= 0L) {
                        validationError = "Entry, Stop, Exit, and positive Quantity are required."
                        return@Button
                    }
                    validationError = null
                    scope.launch {
                        val targetCycleId = selectedCycleId ?: onAutoStartCycle().id
                        val entity = buildEntity(asTemplate = false, targetCycleId = targetCycleId)
                        onSaveTrade(entity, false, { pendingDuplicateTrade = entity }, onDismiss)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_trade_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (editingTrade == null) "SAVE TRADE" else "UPDATE TRADE", fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    previewAnnotation?.let { ann ->
        val file = remember(ann.path) { runCatching { mediaStoreHelper.resolveFile(ann.path) }.getOrNull() }
        if (file != null && file.exists()) {
            FullscreenImageViewerDialog(
                imageFile = file,
                stage = ann.stage,
                initialCaption = ann.caption,
                onSaveCaption = { newStage, newCaption ->
                    screenshotAnnotations = screenshotAnnotations.map {
                        if (it.path == ann.path) it.copy(stage = newStage, caption = newCaption) else it
                    }
                },
                onDismiss = { previewAnnotation = null }
            )
        }
    }

    if (showSaveTemplateDialog) {
        AlertDialog(
            onDismissRequest = { showSaveTemplateDialog = false },
            title = { Text("Save Trade Template") },
            text = {
                OutlinedTextField(
                    value = templateNameInput,
                    onValueChange = { templateNameInput = it },
                    label = { Text("Template Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSaveTemplateDialog = false
                        val entity = buildEntity(
                            asTemplate = true,
                            tplName = templateNameInput.trim().ifBlank { "Template" },
                            targetCycleId = selectedCycleId ?: 0L
                        )
                        onSaveTrade(entity, true, {}, {})
                    }
                ) {
                    Text("Save Template")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveTemplateDialog = false }) { Text("Cancel") }
            }
        )
    }

    pendingDuplicateTrade?.let { dupTrade ->
        AlertDialog(
            onDismissRequest = { pendingDuplicateTrade = null },
            title = { Text("Possible Duplicate Trade") },
            text = {
                Text("An identical trade (same cycle, date, direction, entry, stop, exit, quantity) was logged within the last minute. Log anyway?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDuplicateTrade = null
                        onSaveTrade(dupTrade, true, {}, onDismiss)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WarningAmber, contentColor = MaterialTheme.colorScheme.background)
                ) {
                    Text("Log Anyway")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDuplicateTrade = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun RuleCheckRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private data class TradeEditorDefaults(
    val historicalDate: String,
    val direction: String,
    val entryText: String,
    val stopText: String,
    val exitText: String,
    val quantityText: String,
    val showOverrides: Boolean,
    val manualPnlText: String,
    val manualRText: String,
    val manualOutcome: String?,
    val instrument: String,
    val marketSegment: String,
    val underlyingBias: String,
    val optionStrike: String,
    val expiryDateIso: String,
    val lotSizeText: String,
    val entryTimeText: String,
    val exitTimeText: String,
    val strategyName: String,
    val strategyVersion: String,
    val setupName: String,
    val setupGrade: String,
    val entryModel: String,
    val marketCondition: String,
    val entryConfirmation: String,
    val exitReason: String,
    val targetText: String,
    val feesText: String,
    val timeframe: String,
    val executionType: String,
    val confluenceList: List<ConfluenceRecord>,
    val ruleFollowedPlan: Boolean,
    val ruleWaitedConfirmation: Boolean,
    val ruleCorrectLevel: Boolean,
    val ruleCorrectSize: Boolean,
    val ruleMinRr: Boolean,
    val ruleRespectedStop: Boolean,
    val ruleAvoidedChasing: Boolean,
    val ruleAvoidedRevenge: Boolean,
    val ruleWithinDailyLimit: Boolean,
    val ruleRespectedKillSwitch: Boolean,
    val ruleExitedOnPlan: Boolean,
    val secondTradeJustification: String,
    val selectedMistakes: Set<String>,
    val screenshotAnnotations: List<ScreenshotAnnotation>,
    val notes: String
)

private fun buildTradeEditorDefaults(
    seed: TradeEntity?,
    activeCycle: CycleEntity?,
    settings: SettingsEntity
): TradeEditorDefaults {
    val defaultDate = activeCycle?.currentReplayDateIso ?: "2026-05-01"
    val defaultStrategy = activeCycle?.strategyName
        ?: settings.strategies.firstOrNull()
        ?: "Order Flow & Price Action"
    val defaultVersion = activeCycle?.strategyVersion ?: "v1.0"

    if (seed == null) {
        return TradeEditorDefaults(
            historicalDate = defaultDate,
            direction = "LONG",
            entryText = "",
            stopText = "",
            exitText = "",
            quantityText = settings.lastQuantity.toString(),
            showOverrides = false,
            manualPnlText = "",
            manualRText = "",
            manualOutcome = null,
            instrument = settings.lastInstrument,
            marketSegment = "FUTURES",
            underlyingBias = "BULLISH",
            optionStrike = "",
            expiryDateIso = "",
            lotSizeText = settings.defaultLotSize.toString(),
            entryTimeText = "09:30",
            exitTimeText = "09:45",
            strategyName = defaultStrategy,
            strategyVersion = defaultVersion,
            setupName = settings.lastSetup,
            setupGrade = "A",
            entryModel = "",
            marketCondition = "TRENDING",
            entryConfirmation = "",
            exitReason = "",
            targetText = "",
            feesText = "0",
            timeframe = settings.defaultTimeframe,
            executionType = "PLANNED",
            confluenceList = settings.confluenceFields.map { name ->
                ConfluenceRecord(name = name, state = ConfluenceRecord.STATE_NA)
            },
            ruleFollowedPlan = true,
            ruleWaitedConfirmation = true,
            ruleCorrectLevel = true,
            ruleCorrectSize = true,
            ruleMinRr = true,
            ruleRespectedStop = true,
            ruleAvoidedChasing = true,
            ruleAvoidedRevenge = true,
            ruleWithinDailyLimit = true,
            ruleRespectedKillSwitch = true,
            ruleExitedOnPlan = true,
            secondTradeJustification = "",
            selectedMistakes = emptySet(),
            screenshotAnnotations = emptyList(),
            notes = ""
        )
    }

    val existingByName = seed.confluences().associateBy { it.name }
    val confluences = settings.confluenceFields.map { name ->
        existingByName[name] ?: ConfluenceRecord(name = name, state = ConfluenceRecord.STATE_NA)
    }
    val targetPaiseVal = seed.targetPaise
    return TradeEditorDefaults(
        historicalDate = seed.historicalDateIso,
        direction = seed.direction,
        entryText = if (seed.entryPaise > 0L) FinanceUtils.paiseToEditableString(seed.entryPaise) else "",
        stopText = if (seed.stopPaise > 0L) FinanceUtils.paiseToEditableString(seed.stopPaise) else "",
        exitText = if (seed.exitPaise > 0L) FinanceUtils.paiseToEditableString(seed.exitPaise) else "",
        quantityText = seed.quantity.toString(),
        showOverrides = seed.isManualPnlOverride || seed.isManualROverride || seed.isManualOutcomeOverride,
        manualPnlText = if (seed.isManualPnlOverride) FinanceUtils.paiseToEditableString(seed.netPnlPaise) else "",
        manualRText = if (seed.isManualROverride) seed.rMultiple?.toString() ?: "" else "",
        manualOutcome = if (seed.isManualOutcomeOverride) seed.outcome else null,
        instrument = seed.instrument,
        marketSegment = seed.marketSegment,
        underlyingBias = seed.underlyingBias,
        optionStrike = seed.optionStrike,
        expiryDateIso = seed.expiryDateIso,
        lotSizeText = seed.lotSize.toString(),
        entryTimeText = seed.entryTimeText,
        exitTimeText = seed.exitTimeText,
        strategyName = seed.strategyName,
        strategyVersion = seed.strategyVersion,
        setupName = seed.setupName,
        setupGrade = seed.setupGrade,
        entryModel = seed.entryModel,
        marketCondition = seed.marketCondition,
        entryConfirmation = seed.entryConfirmation,
        exitReason = seed.exitReason,
        targetText = if (targetPaiseVal != null) FinanceUtils.paiseToEditableString(targetPaiseVal) else "",
        feesText = if (seed.feesPaise > 0L) FinanceUtils.paiseToEditableString(seed.feesPaise) else "0",
        timeframe = seed.timeframe,
        executionType = seed.executionType,
        confluenceList = confluences,
        ruleFollowedPlan = seed.ruleFollowedPlan,
        ruleWaitedConfirmation = seed.ruleWaitedConfirmation,
        ruleCorrectLevel = seed.ruleCorrectLevel,
        ruleCorrectSize = seed.ruleCorrectSize,
        ruleMinRr = seed.ruleMinRr,
        ruleRespectedStop = seed.ruleRespectedStop,
        ruleAvoidedChasing = seed.ruleAvoidedChasing,
        ruleAvoidedRevenge = seed.ruleAvoidedRevenge,
        ruleWithinDailyLimit = seed.ruleWithinDailyLimit,
        ruleRespectedKillSwitch = seed.ruleRespectedKillSwitch,
        ruleExitedOnPlan = seed.ruleExitedOnPlan,
        secondTradeJustification = seed.secondTradeJustification,
        selectedMistakes = seed.mistakeTags.toSet(),
        screenshotAnnotations = seed.annotations(),
        notes = seed.notes
    )
}
