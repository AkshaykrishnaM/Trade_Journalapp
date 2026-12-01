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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.BacktestApplication
import com.example.data.local.CycleEntity
import com.example.data.local.InstrumentPresetEntity
import com.example.data.local.JsonListCodec
import com.example.data.local.PartialFillRecord
import com.example.data.local.RuleEvaluationRecord
import com.example.data.local.SettingsEntity
import com.example.data.local.SetupModelEntity
import com.example.data.local.TradeEntity
import com.example.data.local.TradingRuleEntity
import com.example.domain.AnalyticsEngine
import com.example.domain.FinanceUtils
import com.example.domain.IstDateUtils
import com.example.media.MediaStoreHelper
import com.example.ui.components.MetricCell
import com.example.ui.components.SelectableTagGrid
import com.example.ui.components.StatusPill
import com.example.ui.components.WarningBanner
import com.example.ui.components.pnlColor
import com.example.ui.components.rColor
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.SignalBlue
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch
import java.io.File

data class TradeEditorPrefill(
    val tradeMode: String? = null,
    val entryMode: String? = null,
    val instrument: String? = null,
    val direction: String? = null,
    val setupId: Long? = null,
    val setupName: String? = null,
    val entryPriceText: String? = null,
    val stopPriceText: String? = null,
    val targetPriceText: String? = null,
    val quantityText: String? = null,
    val riskBudgetText: String? = null,
    val stopPointsText: String? = null,
    val plannedRrText: String? = null,
    val notes: String? = null,
    val attachedImagePaths: List<String> = emptyList()
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TradeEditorSheet(
    settings: SettingsEntity,
    activeCycle: CycleEntity?,
    cycles: List<CycleEntity>,
    existingTrades: List<TradeEntity>,
    setupModels: List<SetupModelEntity>,
    tradingRules: List<TradingRuleEntity>,
    instrumentPresets: List<InstrumentPresetEntity>,
    templates: List<TradeEntity>,
    mediaStoreHelper: MediaStoreHelper,
    initialTrade: TradeEntity?,
    prefill: TradeEditorPrefill? = null,
    onImportImage: suspend (Uri) -> String?,
    onCreateCameraUri: () -> Pair<Uri, File>,
    onCommitCameraPhoto: suspend (File) -> String?,
    onOpenImageAnnotator: (List<String>, Int) -> Unit,
    onSave: (TradeEntity, allowDuplicate: Boolean, onDuplicateDetected: () -> Unit, onSaved: () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tz = settings.timezoneId.ifBlank { "Asia/Kolkata" }
    val todayIso = remember(tz) { IstDateUtils.todayIstIso(timezoneId = tz) }

    val initialTradeKey = initialTrade?.id ?: -1L
    val activeCycleKey = activeCycle?.id ?: -1L

    var tradeMode by remember(initialTradeKey, prefill) {
        mutableStateOf(
            initialTrade?.tradeMode
                ?: prefill?.tradeMode
                ?: settings.defaultTradeMode
        )
    }
    var entryMode by remember(initialTradeKey, prefill) {
        mutableStateOf(
            initialTrade?.entryMode
                ?: prefill?.entryMode
                ?: settings.lastCaptureMode
        )
    }
    var selectedCycleId by remember(initialTradeKey, activeCycleKey) {
        mutableStateOf(
            initialTrade?.cycleId
                ?: if (tradeMode == TradeEntity.MODE_BACKTEST) activeCycle?.id else null
        )
    }
    var historicalDateIso by remember(initialTradeKey) {
        mutableStateOf(
            initialTrade?.historicalDateIso
                ?: if (tradeMode == TradeEntity.MODE_BACKTEST && activeCycle != null) activeCycle.currentReplayDateIso
                else todayIso
        )
    }
    var historicalMonth by remember(initialTradeKey) {
        mutableStateOf(
            initialTrade?.historicalMonth
                ?: activeCycle?.currentReplayMonth
                ?: settings.months.firstOrNull()
                ?: "May"
        )
    }

    var instrument by remember(initialTradeKey, prefill) {
        mutableStateOf(initialTrade?.instrument ?: prefill?.instrument ?: settings.lastInstrument)
    }
    var direction by remember(initialTradeKey, prefill) {
        mutableStateOf(initialTrade?.direction ?: prefill?.direction ?: "LONG")
    }
    var selectedSetupId by remember(initialTradeKey, prefill) {
        mutableStateOf(initialTrade?.setupId ?: prefill?.setupId)
    }
    var setupName by remember(initialTradeKey, prefill) {
        mutableStateOf(initialTrade?.setupName ?: prefill?.setupName ?: settings.lastSetup)
    }
    var setupVersion by remember(initialTradeKey) { mutableStateOf(initialTrade?.setupVersion) }
    var setupGrade by remember(initialTradeKey) { mutableStateOf(initialTrade?.setupGrade ?: "") }

    // R-Only states
    var isDraftOrOpen by remember(initialTradeKey) {
        mutableStateOf(initialTrade?.outcome == TradeEntity.OUTCOME_OPEN || initialTrade?.reviewStatus == TradeEntity.REVIEW_DRAFT)
    }
    var signedRText by remember(initialTradeKey) {
        mutableStateOf(initialTrade?.rMultiple?.let { String.format("%.2f", it).trimEnd('0').trimEnd('.') } ?: "")
    }
    var plannedRrText by remember(initialTradeKey, prefill) {
        mutableStateOf(prefill?.plannedRrText ?: initialTrade?.plannedRr?.toString() ?: "")
    }
    var riskBudgetText by remember(initialTradeKey, prefill) {
        mutableStateOf(
            prefill?.riskBudgetText ?: initialTrade?.initialRiskPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: ""
        )
    }
    var convertRToMoney by remember(initialTradeKey) {
        mutableStateOf(initialTrade?.netPnlPaise != null && initialTrade.entryMode == TradeEntity.ENTRY_R_ONLY)
    }

    // Points Mode states
    var pointsNetText by remember(initialTradeKey) {
        mutableStateOf(initialTrade?.pointsNet?.toString() ?: "")
    }
    var stopPointsText by remember(initialTradeKey, prefill) {
        mutableStateOf(prefill?.stopPointsText ?: initialTrade?.stopPoints?.toString() ?: "")
    }
    var pointMultText by remember(initialTradeKey) {
        mutableStateOf(initialTrade?.pointValueMultiplier?.toString() ?: "1")
    }

    // Detailed Mode states
    var entryText by remember(initialTradeKey, prefill) {
        mutableStateOf(prefill?.entryPriceText ?: initialTrade?.entryPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "")
    }
    var stopText by remember(initialTradeKey, prefill) {
        mutableStateOf(prefill?.stopPriceText ?: initialTrade?.stopPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "")
    }
    var targetText by remember(initialTradeKey, prefill) {
        mutableStateOf(prefill?.targetPriceText ?: initialTrade?.targetPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "")
    }
    var exitText by remember(initialTradeKey) {
        mutableStateOf(initialTrade?.exitPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "")
    }
    var qtyText by remember(initialTradeKey, prefill) {
        mutableStateOf(
            prefill?.quantityText
                ?: initialTrade?.quantity?.takeIf { it > 0L }?.toString()
                ?: settings.lastQuantity.takeIf { it > 0L }?.toString()
                ?: ""
        )
    }
    var lotSizeText by remember(initialTradeKey) {
        mutableStateOf((initialTrade?.lotSize ?: settings.defaultLotSize).coerceAtLeast(1L).toString())
    }
    var feesText by remember(initialTradeKey) {
        mutableStateOf(initialTrade?.feesPaise?.takeIf { it > 0L }?.let { FinanceUtils.paiseToEditableString(it) } ?: "")
    }
    var partialFills by remember(initialTradeKey) {
        mutableStateOf(initialTrade?.partialFills() ?: emptyList())
    }
    var manualNetPnlText by remember(initialTradeKey) {
        mutableStateOf(if (initialTrade?.isManualPnlOverride == true && initialTrade.netPnlPaise != null) FinanceUtils.paiseToEditableString(initialTrade.netPnlPaise) else "")
    }

    // Advanced & Context
    var timeframe by remember(initialTradeKey) { mutableStateOf(initialTrade?.timeframe ?: settings.defaultTimeframe) }
    var executionType by remember(initialTradeKey) { mutableStateOf(initialTrade?.executionType ?: "PLANNED") }
    var reviewStatus by remember(initialTradeKey) { mutableStateOf(initialTrade?.reviewStatus ?: TradeEntity.REVIEW_READY) }
    var strategyName by remember(initialTradeKey) { mutableStateOf(initialTrade?.strategyName ?: activeCycle?.strategyName ?: "") }
    var marketCondition by remember(initialTradeKey) { mutableStateOf(initialTrade?.marketCondition ?: "") }
    var entryModel by remember(initialTradeKey) { mutableStateOf(initialTrade?.entryModel ?: "") }
    var maeText by remember(initialTradeKey) { mutableStateOf(initialTrade?.maeR?.toString() ?: "") }
    var mfeText by remember(initialTradeKey) { mutableStateOf(initialTrade?.mfeR?.toString() ?: "") }
    var notes by remember(initialTradeKey, prefill) { mutableStateOf(prefill?.notes ?: initialTrade?.notes ?: "") }
    var lesson by remember(initialTradeKey) { mutableStateOf(initialTrade?.lesson ?: "") }
    var secondTradeReason by remember(initialTradeKey) { mutableStateOf(initialTrade?.secondTradeJustification ?: "") }

    // Rule Evaluations seeded from Rulebook
    val initialRuleEvals = remember(initialTradeKey, tradingRules, tradeMode) {
        val existing = initialTrade?.ruleEvaluations().orEmpty()
        if (existing.isNotEmpty()) existing
        else tradingRules.filter { it.isActive && (it.applicability == "ALL" || it.applicability == tradeMode) }
            .map {
                RuleEvaluationRecord(
                    ruleId = it.id,
                    ruleTitle = it.title,
                    status = RuleEvaluationRecord.STATUS_NOT_ASSESSED,
                    weight = it.weight,
                    isCritical = it.isCritical
                )
            }
    }
    var ruleEvaluations by remember(initialTradeKey) { mutableStateOf(initialRuleEvals) }
    var selectedMistakes by remember(initialTradeKey) { mutableStateOf(initialTrade?.mistakeTags?.toSet() ?: emptySet()) }
    var screenshotPaths by remember(initialTradeKey, prefill) {
        mutableStateOf(
            (initialTrade?.screenshotPaths.orEmpty() + prefill?.attachedImagePaths.orEmpty()).distinct()
        )
    }

    // Progressive disclosure drawer (closed by default unless prefill or initialTrade uses Points/Detailed)
    var showAdvancedDrawer by remember(initialTradeKey) {
        mutableStateOf(
            initialTrade?.entryMode in setOf(TradeEntity.ENTRY_POINTS, TradeEntity.ENTRY_DETAILED) ||
                prefill?.entryPriceText != null ||
                prefill?.stopPointsText != null
        )
    }
    var showTemplateMenu by remember { mutableStateOf(false) }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var templateTitle by remember { mutableStateOf("") }
    var showDuplicateDialog by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val added = uris.mapNotNull { onImportImage(it) }
                screenshotPaths = (screenshotPaths + added).distinct()
            }
        }
    }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val f = pendingCameraFile
        if (ok && f != null) {
            scope.launch {
                onCommitCameraPhoto(f)?.let { rel ->
                    screenshotPaths = (screenshotPaths + rel).distinct()
                }
            }
        }
    }
    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val (uri, file) = onCreateCameraUri()
            pendingCameraFile = file
            BacktestApplication.suppressNextForegroundTrigger()
            cameraLauncher.launch(uri)
        }
    }

    // Live calculation preview
    val calcPreview = remember(
        entryMode, isDraftOrOpen, signedRText, plannedRrText, riskBudgetText, convertRToMoney,
        pointsNetText, stopPointsText, pointMultText, feesText, qtyText,
        direction, entryText, stopText, exitText, targetText, lotSizeText, partialFills, manualNetPnlText
    ) {
        val fees = FinanceUtils.parseRupeesToPaise(feesText)
        val qty = qtyText.trim().toLongOrNull()
        val plannedRr = plannedRrText.trim().toDoubleOrNull()
        when (entryMode) {
            TradeEntity.ENTRY_R_ONLY -> FinanceUtils.calculateROnlyTrade(
                signedR = signedRText.trim().toDoubleOrNull(),
                isDraftOrObservation = isDraftOrOpen,
                plannedRr = plannedRr,
                explicitRiskPaise = FinanceUtils.parseRupeesToPaise(riskBudgetText),
                feesPaise = fees,
                convertRToActualMoney = convertRToMoney
            )
            TradeEntity.ENTRY_POINTS -> FinanceUtils.calculatePointsBasedTrade(
                pointsNet = pointsNetText.trim().toDoubleOrNull(),
                stopPoints = stopPointsText.trim().toDoubleOrNull(),
                quantity = qty,
                pointValueMultiplier = pointMultText.trim().toDoubleOrNull(),
                feesPaise = fees,
                plannedRr = plannedRr
            )
            else -> {
                val e = FinanceUtils.parseRupeesToPaise(entryText)
                val s = FinanceUtils.parseRupeesToPaise(stopText)
                val x = FinanceUtils.parseRupeesToPaise(exitText)
                val t = FinanceUtils.parseRupeesToPaise(targetText)
                val l = lotSizeText.trim().toLongOrNull()?.coerceAtLeast(1L) ?: 1L
                val mNet = FinanceUtils.parseRupeesToPaise(manualNetPnlText)
                if (e != null && s != null && (x != null || partialFills.isNotEmpty()) && qty != null && qty > 0L) {
                    FinanceUtils.calculateTrade(
                        direction = direction,
                        entryPaise = e,
                        stopPaise = s,
                        exitPaise = x ?: e,
                        quantity = qty,
                        lotSize = l,
                        feesPaise = fees ?: 0L,
                        targetPaise = t,
                        partialFills = partialFills,
                        manualNetPnlPaise = mNet
                    )
                } else null
            }
        }
    }

    val sameScopeTrades = remember(existingTrades, tradeMode) {
        existingTrades.filter { it.tradeMode == tradeMode }
    }
    val liveWarnings = remember(
        settings, sameScopeTrades, initialTrade?.id, historicalDateIso,
        direction, entryText, stopText, targetText, plannedRrText, secondTradeReason
    ) {
        AnalyticsEngine.evaluateTradeRuleViolations(
            settings = settings,
            existingSameScopeTrades = sameScopeTrades,
            editingTradeId = initialTrade?.id,
            historicalDateIso = historicalDateIso,
            direction = direction,
            entryPaise = FinanceUtils.parseRupeesToPaise(entryText),
            stopPaise = FinanceUtils.parseRupeesToPaise(stopText),
            targetPaise = FinanceUtils.parseRupeesToPaise(targetText),
            plannedRr = plannedRrText.trim().toDoubleOrNull(),
            secondTradeJustification = secondTradeReason
        )
    }

    fun buildTradeEntity(forceDraft: Boolean, asTemplate: Boolean = false, tplName: String = ""): TradeEntity? {
        val calc = calcPreview
        val finalReviewStatus = when {
            asTemplate -> reviewStatus
            forceDraft -> TradeEntity.REVIEW_DRAFT
            isDraftOrOpen -> TradeEntity.REVIEW_DRAFT
            reviewStatus == TradeEntity.REVIEW_DRAFT -> TradeEntity.REVIEW_READY
            else -> reviewStatus
        }
        if (!forceDraft && !asTemplate && !isDraftOrOpen) {
            when (entryMode) {
                TradeEntity.ENTRY_R_ONLY -> if (signedRText.trim().toDoubleOrNull() == null) {
                    validationError = "Tap an R-multiple chip (e.g., +2R or -1R) or tap 'Save Draft' for an open chart."
                    return null
                }
                TradeEntity.ENTRY_POINTS -> if (pointsNetText.trim().toDoubleOrNull() == null) {
                    validationError = "Enter net points (+ or -) or save as Draft."
                    return null
                }
                TradeEntity.ENTRY_DETAILED -> if (calc == null) {
                    validationError = "Detailed mode requires valid Entry, Stop, Exit (or partial fills), and positive Quantity."
                    return null
                }
            }
        }

        val now = IstDateUtils.nowMs()
        val chosenSetup = setupModels.firstOrNull { it.id == selectedSetupId }
        val resolvedOutcome = if (forceDraft || isDraftOrOpen) TradeEntity.OUTCOME_OPEN
        else calc?.outcome ?: initialTrade?.outcome ?: TradeEntity.OUTCOME_OPEN

        return TradeEntity(
            id = if (asTemplate) 0L else initialTrade?.id ?: 0L,
            uuid = if (asTemplate) java.util.UUID.randomUUID().toString() else initialTrade?.uuid ?: java.util.UUID.randomUUID().toString(),
            tradeMode = tradeMode,
            entryMode = entryMode,
            cycleId = if (tradeMode == TradeEntity.MODE_BACKTEST) selectedCycleId else selectedCycleId,
            historicalDateIso = historicalDateIso.trim().ifBlank { todayIso },
            historicalMonth = historicalMonth.ifBlank { "May" },
            loggedDateIst = initialTrade?.loggedDateIst ?: todayIso,
            createdAtMs = initialTrade?.createdAtMs ?: now,
            actualCaptureTimestampMs = initialTrade?.actualCaptureTimestampMs ?: now,
            instrument = instrument.trim(),
            direction = direction,
            entryPaise = FinanceUtils.parseRupeesToPaise(entryText),
            stopPaise = FinanceUtils.parseRupeesToPaise(stopText),
            exitPaise = FinanceUtils.parseRupeesToPaise(exitText),
            targetPaise = FinanceUtils.parseRupeesToPaise(targetText),
            quantity = qtyText.trim().toLongOrNull(),
            lotSize = lotSizeText.trim().toLongOrNull()?.coerceAtLeast(1L) ?: 1L,
            feesPaise = calc?.feesPaise ?: FinanceUtils.parseRupeesToPaise(feesText),
            grossProfitPaise = calc?.grossProfitPaise,
            grossLossPaise = calc?.grossLossPaise,
            netPnlPaise = calc?.netPnlPaise,
            initialRiskPaise = calc?.initialRiskPaise ?: FinanceUtils.parseRupeesToPaise(riskBudgetText),
            isManualPnlOverride = manualNetPnlText.isNotBlank(),
            rMultiple = if (forceDraft || isDraftOrOpen) null else calc?.rMultiple,
            plannedRr = plannedRrText.trim().toDoubleOrNull() ?: calc?.plannedRr,
            outcome = resolvedOutcome,
            outcomeProvenance = calc?.outcomeProvenance ?: TradeEntity.PROVENANCE_UNSPECIFIED,
            pointsNet = pointsNetText.trim().toDoubleOrNull(),
            stopPoints = stopPointsText.trim().toDoubleOrNull(),
            pointValueMultiplier = pointMultText.trim().toDoubleOrNull(),
            partialFillsJson = TradeEntity.encodePartialFills(partialFills),
            maeR = maeText.trim().toDoubleOrNull(),
            mfeR = mfeText.trim().toDoubleOrNull(),
            setupId = chosenSetup?.id ?: selectedSetupId,
            setupVersion = chosenSetup?.currentVersion ?: setupVersion,
            setupName = (chosenSetup?.title ?: setupName).trim(),
            setupGrade = setupGrade,
            datasetName = cycles.firstOrNull { it.id == selectedCycleId }?.datasetName ?: "",
            timeframe = timeframe.trim(),
            executionType = executionType,
            reviewStatus = finalReviewStatus,
            ruleEvaluationsJson = TradeEntity.encodeRuleEvaluations(ruleEvaluations),
            mistakeTagsJson = JsonListCodec.encodeStringList(selectedMistakes.toList()),
            screenshotPathsJson = JsonListCodec.encodeStringList(screenshotPaths),
            notes = notes.trim(),
            lesson = lesson.trim(),
            ruleViolationsJson = JsonListCodec.encodeStringList(liveWarnings),
            strategyName = strategyName.trim(),
            entryModel = entryModel.trim(),
            marketCondition = marketCondition.trim(),
            secondTradeJustification = secondTradeReason.trim(),
            isTemplate = asTemplate,
            templateName = tplName.trim()
        )
    }

    val quickSymbols = remember(instrumentPresets, settings.instruments, existingTrades) {
        val fromPresets = instrumentPresets.map { it.symbol }
        val fromSettings = settings.instruments
        val fromRecent = existingTrades.map { it.instrument }.filter { it.isNotBlank() }
        (fromPresets + fromSettings + fromRecent).distinct().take(8)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Clean Header with Inline Mode Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (initialTrade == null) "Drop & Tag Trade" else "Edit TradeCard #${initialTrade.id}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Chart-first capture • Tap screenshot, R-result & setup",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (templates.isNotEmpty()) {
                    Box {
                        TextButton(onClick = { showTemplateMenu = true }) {
                            Text("Template")
                        }
                        DropdownMenu(expanded = showTemplateMenu, onDismissRequest = { showTemplateMenu = false }) {
                            templates.forEach { tpl ->
                                DropdownMenuItem(
                                    text = { Text(tpl.templateName.ifBlank { tpl.setupName.ifBlank { "Template" } }) },
                                    onClick = {
                                        tradeMode = tpl.tradeMode
                                        entryMode = tpl.entryMode
                                        instrument = tpl.instrument
                                        direction = tpl.direction
                                        selectedSetupId = tpl.setupId
                                        setupName = tpl.setupName
                                        timeframe = tpl.timeframe
                                        qtyText = tpl.quantity?.toString() ?: ""
                                        notes = tpl.notes
                                        showTemplateMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .heightIn(max = 580.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Compact Mode Switcher (Live / Paper / Backtest)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        TradeEntity.MODE_LIVE to "Live",
                        TradeEntity.MODE_PAPER to "Paper",
                        TradeEntity.MODE_BACKTEST to "Backtest"
                    ).forEach { (m, label) ->
                        val sel = tradeMode == m
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    tradeMode = m
                                    if (m != TradeEntity.MODE_BACKTEST) selectedCycleId = null
                                    else if (selectedCycleId == null) selectedCycleId = activeCycle?.id
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) VioletPrimary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (sel) VioletPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // STEP 1: HERO CHART SCREENSHOT DROPZONE (EdgeBook-style visual hero)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VioletPrimary.copy(alpha = 0.08f),
                    border = BorderStroke(1.5.dp, VioletPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (screenshotPaths.isEmpty()) "1. Drop Chart Screenshot" else "1. Attached Charts (${screenshotPaths.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (screenshotPaths.isEmpty()) "Pick from gallery or snap your trading chart"
                                    else "Tap any chart thumbnail to zoom or draw annotations",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = {
                                        BacktestApplication.suppressNextForegroundTrigger()
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (screenshotPaths.isEmpty()) "Pick Chart" else "Add")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            val (uri, file) = onCreateCameraUri()
                                            pendingCameraFile = file
                                            BacktestApplication.suppressNextForegroundTrigger()
                                            cameraLauncher.launch(uri)
                                        } else {
                                            BacktestApplication.suppressNextForegroundTrigger()
                                            cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = "Camera", modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        if (screenshotPaths.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                itemsIndexed(screenshotPaths) { idx, path ->
                                    val file = remember(path) { mediaStoreHelper.resolveThumbnailOrOriginal(path) }
                                    Box(
                                        modifier = Modifier
                                            .width(156.dp)
                                            .height(104.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(1.dp, VioletPrimary.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                            .clickable { onOpenImageAnnotator(screenshotPaths, idx) }
                                    ) {
                                        AsyncImage(
                                            model = file,
                                            contentDescription = "Trade chart ${idx + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.matchParentSize()
                                        )
                                        Surface(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(6.dp),
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color.Black.copy(alpha = 0.72f)
                                        ) {
                                            Text(
                                                text = "Annotate",
                                                style = MonoSmallStyle,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.7f))
                                                .clickable {
                                                    screenshotPaths = screenshotPaths.filterNot { it == path }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Remove photo", tint = Color.White, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // STEP 2: 1-TAP RESULT (R-MULTIPLE) & SIDE
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "2. Result & Direction",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            listOf("LONG" to ProfitGreen, "SHORT" to LossRed).forEach { (dir, col) ->
                                val sel = direction == dir
                                Surface(
                                    modifier = Modifier
                                        .padding(start = 6.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { direction = dir },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (sel) col.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (sel) col else MaterialTheme.colorScheme.outline)
                                ) {
                                    Text(
                                        text = if (dir == "LONG") "▲ LONG" else "▼ SHORT",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (sel) col else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 1-Tap R-Multiple Preset Pills
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("-2", "-1", "-0.5", "0", "+0.5", "+1", "+1.5", "+2", "+3", "+4", "+5").forEach { presetR ->
                            val numeric = presetR.toDouble()
                            val sel = !isDraftOrOpen && signedRText.trim().toDoubleOrNull() == numeric
                            val c = when {
                                numeric > 0 -> ProfitGreen
                                numeric < 0 -> LossRed
                                else -> SignalBlue
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        isDraftOrOpen = false
                                        entryMode = TradeEntity.ENTRY_R_ONLY
                                        signedRText = presetR
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) c.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (sel) c else MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    text = "${presetR}R",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (sel) c else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                        // Open / Draft chip
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { isDraftOrOpen = !isDraftOrOpen },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDraftOrOpen) WarningAmber.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (isDraftOrOpen) WarningAmber else MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = "Open / Study",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isDraftOrOpen) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    // Compact custom R & Symbol row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = instrument,
                            onValueChange = { instrument = it },
                            label = { Text("Symbol (e.g. NIFTY, BTC)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("trade_instrument_input")
                        )
                        OutlinedTextField(
                            value = signedRText,
                            onValueChange = {
                                signedRText = it
                                if (it.isNotBlank()) isDraftOrOpen = false
                            },
                            label = { Text("Custom R") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.9f)
                                .testTag("trade_r_input")
                        )
                    }

                    if (quickSymbols.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickSymbols.forEach { sym ->
                                val sel = instrument.equals(sym, ignoreCase = true)
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            instrument = sym
                                            instrumentPresets.firstOrNull { it.symbol.equals(sym, ignoreCase = true) }?.let { preset ->
                                                lotSizeText = preset.lotSize.toLong().coerceAtLeast(1L).toString()
                                                pointMultText = preset.pointMultiplier.toString()
                                            }
                                        },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (sel) VioletPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                                ) {
                                    Text(
                                        text = sym,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sel) VioletPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // STEP 3: PLAYBOOK SETUP & EXECUTION RATING
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "3. Playbook Setup & Rating",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("A+", "A", "B", "C").forEach { g ->
                                val sel = setupGrade == g
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { setupGrade = if (sel) "" else g },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (sel) VioletPrimary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                                ) {
                                    Text(
                                        text = g,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (sel) VioletPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    val activeSetups = setupModels.filter { it.status != SetupModelEntity.STATUS_ARCHIVED }
                    if (activeSetups.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            activeSetups.forEach { sm ->
                                val sel = selectedSetupId == sm.id || (selectedSetupId == null && setupName.equals(sm.title, ignoreCase = true))
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            if (sel) {
                                                selectedSetupId = null
                                                setupName = ""
                                            } else {
                                                selectedSetupId = sm.id
                                                setupName = sm.title
                                                setupVersion = sm.currentVersion
                                            }
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (sel) VioletPrimary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (sel) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = VioletPrimary, modifier = Modifier.size(14.dp))
                                        }
                                        Text(
                                            text = sm.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (sel) VioletPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = setupName,
                        onValueChange = {
                            setupName = it
                            val match = activeSetups.firstOrNull { s -> s.title.equals(it.trim(), ignoreCase = true) }
                            selectedSetupId = match?.id
                        },
                        placeholder = { Text("Or type a setup / pattern name (e.g. ORB, Liquidity Sweep)...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // STEP 4: QUICK BEHAVIORAL / MISTAKE TAGS & NOTE
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "4. Execution & Behavioral Tags",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    SelectableTagGrid(
                        options = settings.mistakeTags,
                        selected = selectedMistakes,
                        onToggle = { tag ->
                            selectedMistakes = if (tag in selectedMistakes) selectedMistakes - tag else selectedMistakes + tag
                        },
                        selectedColor = WarningAmber
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        placeholder = { Text("Quick chart note or takeaway (optional)...") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Live Preview Metrics Strip
                calcPreview?.let { calc ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricCell(
                            label = "Outcome",
                            value = calc.outcome,
                            valueColor = rColor(calc.rMultiple),
                            modifier = Modifier.weight(1f)
                        )
                        MetricCell(
                            label = "Realized R",
                            value = FinanceUtils.formatRMultiple(calc.rMultiple),
                            valueColor = rColor(calc.rMultiple),
                            modifier = Modifier.weight(1f)
                        )
                        MetricCell(
                            label = "Net P&L",
                            value = FinanceUtils.formatMoneyOrDash(calc.netPnlPaise, showSign = true, settings.currencyCode),
                            valueColor = calc.netPnlPaise?.let { pnlColor(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (liveWarnings.isNotEmpty()) {
                    WarningBanner(title = "Rulebook Guardrail Notice", messages = liveWarnings)
                }

                // SINGLE PROGRESSIVE DISCLOSURE ACCORDION FOR PRICES, POINTS, DATES & RULEBOOK
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showAdvancedDrawer = !showAdvancedDrawer },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (showAdvancedDrawer) VioletPrimary else MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, tint = LavenderAccent, modifier = Modifier.size(18.dp))
                            Column {
                                Text(
                                    text = "Prices, Points, Risk ₹ & Advanced Details",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Optional • Entry/Exit prices, points, date, cycle & rule checklist",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            if (showAdvancedDrawer) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null
                        )
                    }
                }

                AnimatedVisibility(visible = showAdvancedDrawer) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Accounting Mode Switcher
                        Text("Calculation Mode", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                TradeEntity.ENTRY_R_ONLY to "R-Only",
                                TradeEntity.ENTRY_POINTS to "Points",
                                TradeEntity.ENTRY_DETAILED to "Exact Prices"
                            ).forEach { (em, label) ->
                                val sel = entryMode == em
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { entryMode = em },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (sel) SignalBlue.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (sel) SignalBlue else MaterialTheme.colorScheme.outline)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(label, style = MaterialTheme.typography.labelMedium, color = if (sel) SignalBlue else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        when (entryMode) {
                            TradeEntity.ENTRY_R_ONLY -> {
                                OutlinedTextField(
                                    value = riskBudgetText,
                                    onValueChange = { riskBudgetText = it },
                                    label = { Text("1R Risk Amount (${FinanceUtils.currencySymbol(settings.currencyCode)}) — optional") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (riskBudgetText.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(checked = convertRToMoney, onCheckedChange = { convertRToMoney = it })
                                        Text("Compute monetary P&L from R × Risk Amount", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }

                            TradeEntity.ENTRY_POINTS -> {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = pointsNetText,
                                        onValueChange = { pointsNetText = it },
                                        label = { Text("Net Points (+/-)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = stopPointsText,
                                        onValueChange = { stopPointsText = it },
                                        label = { Text("Stop Points") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = qtyText,
                                        onValueChange = { qtyText = it },
                                        label = { Text("Qty (opt)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = pointMultText,
                                        onValueChange = { pointMultText = it },
                                        label = { Text("₹/pt Mult") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = feesText,
                                        onValueChange = { feesText = it },
                                        label = { Text("Fees") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            TradeEntity.ENTRY_DETAILED -> {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = entryText,
                                        onValueChange = { entryText = it },
                                        label = { Text("Entry Price") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = stopText,
                                        onValueChange = { stopText = it },
                                        label = { Text("Stop-Loss") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = exitText,
                                        onValueChange = { exitText = it },
                                        label = { Text("Exit Price") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = targetText,
                                        onValueChange = { targetText = it },
                                        label = { Text("Target (opt)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = qtyText,
                                        onValueChange = { qtyText = it },
                                        label = { Text("Qty / Lots") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = lotSizeText,
                                        onValueChange = { lotSizeText = it },
                                        label = { Text("Lot Size") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = feesText,
                                        onValueChange = { feesText = it },
                                        label = { Text("Fees") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Partial Exits (${partialFills.size})", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                                    TextButton(onClick = {
                                        val defPx = FinanceUtils.parseRupeesToPaise(exitText) ?: FinanceUtils.parseRupeesToPaise(entryText) ?: 0L
                                        partialFills = partialFills + PartialFillRecord(quantity = 1L, pricePaise = defPx)
                                    }) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add Fill")
                                    }
                                }
                                partialFills.forEachIndexed { idx, fill ->
                                    var pxText by remember(fill) { mutableStateOf(FinanceUtils.paiseToEditableString(fill.pricePaise)) }
                                    var qText by remember(fill) { mutableStateOf(fill.quantity.toString()) }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = qText,
                                            onValueChange = {
                                                qText = it
                                                partialFills = partialFills.toMutableList().also { list -> list[idx] = fill.copy(quantity = it.toLongOrNull() ?: 0L) }
                                            },
                                            label = { Text("Qty") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = pxText,
                                            onValueChange = {
                                                pxText = it
                                                partialFills = partialFills.toMutableList().also { list -> list[idx] = fill.copy(pricePaise = FinanceUtils.parseRupeesToPaise(it) ?: 0L) }
                                            },
                                            label = { Text("Exit Px") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.weight(1.4f)
                                        )
                                        IconButton(onClick = {
                                            partialFills = partialFills.toMutableList().also { list -> list.removeAt(idx) }
                                        }) {
                                            Icon(Icons.Default.Close, contentDescription = "Remove fill")
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = manualNetPnlText,
                                    onValueChange = { manualNetPnlText = it },
                                    label = { Text("Manual Net P&L Override (optional)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        // Date, Timeframe & Cycle
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = historicalDateIso,
                                onValueChange = { historicalDateIso = it },
                                label = { Text("Date (YYYY-MM-DD)") },
                                singleLine = true,
                                modifier = Modifier.weight(1.3f)
                            )
                            OutlinedTextField(
                                value = timeframe,
                                onValueChange = { timeframe = it },
                                label = { Text("Timeframe") },
                                singleLine = true,
                                modifier = Modifier.weight(0.7f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = plannedRrText,
                                onValueChange = { plannedRrText = it },
                                label = { Text("Planned R:R") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = maeText,
                                onValueChange = { maeText = it },
                                label = { Text("MAE (R)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = mfeText,
                                onValueChange = { mfeText = it },
                                label = { Text("MFE (R)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (tradeMode == TradeEntity.MODE_BACKTEST && cycles.isNotEmpty()) {
                            Text("Link Training Cycle", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { selectedCycleId = null },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selectedCycleId == null) VioletPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (selectedCycleId == null) VioletPrimary else MaterialTheme.colorScheme.outline)
                                ) {
                                    Text("Standalone", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                                }
                                cycles.filter { !it.archived }.take(12).forEach { c ->
                                    val sel = selectedCycleId == c.id
                                    Surface(
                                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { selectedCycleId = c.id },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (sel) VioletPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                                    ) {
                                        Text("Cycle #${c.cycleNumber}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                                    }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = lesson,
                            onValueChange = { lesson = it },
                            label = { Text("Key Lesson (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Rulebook Evaluations if rules exist
                        if (ruleEvaluations.isNotEmpty()) {
                            Text("Rulebook Check", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                            ruleEvaluations.forEachIndexed { idx, rec ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = if (rec.isCritical) "${rec.ruleTitle} (CRITICAL)" else rec.ruleTitle,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (rec.isCritical && rec.status == RuleEvaluationRecord.STATUS_FAIL) LossRed else MaterialTheme.colorScheme.onSurface
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(
                                                RuleEvaluationRecord.STATUS_PASS to ("Pass" to ProfitGreen),
                                                RuleEvaluationRecord.STATUS_FAIL to ("Fail" to LossRed),
                                                RuleEvaluationRecord.STATUS_NOT_APPLICABLE to ("N/A" to SignalBlue),
                                                RuleEvaluationRecord.STATUS_NOT_ASSESSED to ("Unset" to WarningAmber)
                                            ).forEach { (st, pair) ->
                                                val sel = rec.status == st
                                                Surface(
                                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable {
                                                        ruleEvaluations = ruleEvaluations.toMutableList().also {
                                                            it[idx] = rec.copy(status = st)
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (sel) pair.second.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
                                                    border = BorderStroke(1.dp, if (sel) pair.second else MaterialTheme.colorScheme.outline)
                                                ) {
                                                    Box(modifier = Modifier.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                                                        Text(pair.first, style = MaterialTheme.typography.labelSmall, color = if (sel) pair.second else MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                validationError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = LossRed)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            // Sticky Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { showSaveTemplateDialog = true }) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = "Save as template")
                }
                OutlinedButton(
                    onClick = {
                        validationError = null
                        val built = buildTradeEntity(forceDraft = true)
                        if (built != null) {
                            onSave(built, false, { showDuplicateDialog = true }, onDismiss)
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("save_draft_trade_btn")
                ) {
                    Text("Save Draft", maxLines = 1)
                }
                Button(
                    onClick = {
                        validationError = null
                        val built = buildTradeEntity(forceDraft = false)
                        if (built != null) {
                            onSave(built, false, { showDuplicateDialog = true }, onDismiss)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                    modifier = Modifier.weight(1.3f).testTag("save_trade_btn")
                ) {
                    Text("Save TradeCard", fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }

    if (showDuplicateDialog) {
        AlertDialog(
            onDismissRequest = { showDuplicateDialog = false },
            title = { Text("Similar Trade Logged") },
            text = { Text("An identical trade was logged within the last minute. Save this trade anyway?") },
            confirmButton = {
                Button(onClick = {
                    showDuplicateDialog = false
                    val built = buildTradeEntity(forceDraft = false)
                    if (built != null) {
                        onSave(built, true, {}, onDismiss)
                    }
                }) { Text("Save Anyway") }
            },
            dismissButton = {
                TextButton(onClick = { showDuplicateDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showSaveTemplateDialog) {
        AlertDialog(
            onDismissRequest = { showSaveTemplateDialog = false },
            title = { Text("Save Trade Template") },
            text = {
                OutlinedTextField(
                    value = templateTitle,
                    onValueChange = { templateTitle = it },
                    label = { Text("Template Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val tpl = buildTradeEntity(forceDraft = false, asTemplate = true, tplName = templateTitle)
                    if (tpl != null) {
                        onSave(tpl, true, {}, {
                            showSaveTemplateDialog = false
                            templateTitle = ""
                        })
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveTemplateDialog = false }) { Text("Cancel") }
            }
        )
    }
}
