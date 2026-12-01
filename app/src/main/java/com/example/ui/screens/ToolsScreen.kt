package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CalculatorPresetEntity
import com.example.data.local.InstrumentPresetEntity
import com.example.data.local.SettingsEntity
import com.example.domain.FinanceUtils
import com.example.domain.ToolsCalculatorEngine
import com.example.domain.ToolsCalculatorEngine.InstrumentPositionType
import com.example.ui.components.MetricCell
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TerminalCard
import com.example.ui.components.WarningBanner
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.SignalBlue
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.WarningAmber
import java.math.BigDecimal

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolsScreen(
    settings: SettingsEntity,
    instrumentPresets: List<InstrumentPresetEntity>,
    calculatorPresets: List<CalculatorPresetEntity>,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onSaveCalculatorPreset: (CalculatorPresetEntity) -> Unit,
    onDeleteCalculatorPreset: (CalculatorPresetEntity) -> Unit,
    onApplyToTrade: (TradeEditorPrefill) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val tabs = listOf("Sizing", "Planner", "Calculators", "Custom")
    val safeTab = selectedTab.coerceIn(0, tabs.lastIndex)

    fun copyToClipboard(label: String, text: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cb?.setPrimaryClip(ClipData.newPlainText(label, text))
        onShowMessage("$label copied to clipboard.")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 920.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column {
            Text("Quantitative Tools", style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Exact BigDecimal position sizing, R targets, and risk calculators", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEachIndexed { idx, title ->
                val sel = safeTab == idx
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectTab(idx) }
                        .testTag("tools_tab_${title.lowercase()}"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) VioletPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (sel) VioletPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        when (safeTab) {
            0 -> PositionSizingTab(settings, instrumentPresets, ::copyToClipboard, onApplyToTrade)
            1 -> PreTradePlannerTab(settings, instrumentPresets, ::copyToClipboard, onApplyToTrade)
            2 -> QuickCalculatorsTab(settings)
            3 -> CustomFormulasTab(calculatorPresets, onSaveCalculatorPreset, onDeleteCalculatorPreset, ::copyToClipboard)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PositionSizingTab(
    settings: SettingsEntity,
    instrumentPresets: List<InstrumentPresetEntity>,
    onCopy: (String, String) -> Unit,
    onApplyToTrade: (TradeEditorPrefill) -> Unit
) {
    val sym = FinanceUtils.currencySymbol(settings.currencyCode)
    var fixedRiskMode by remember { mutableStateOf(true) }
    var fixedRiskText by remember { mutableStateOf(if (settings.defaultRiskBudgetPaise > 0L) FinanceUtils.paiseToEditableString(settings.defaultRiskBudgetPaise) else "1000") }
    var capitalText by remember { mutableStateOf("100000") }
    var riskPctText by remember { mutableStateOf(settings.defaultRiskPct.toString()) }
    var stopPtsText by remember { mutableStateOf("20") }
    var unitsPerLotText by remember { mutableStateOf(settings.defaultLotSize.coerceAtLeast(1L).toString()) }
    var multiplierText by remember { mutableStateOf("1") }
    var costPerLotText by remember { mutableStateOf("0") }
    var selectedType by remember { mutableStateOf(InstrumentPositionType.CASH_EQUITY) }
    var optionPremText by remember { mutableStateOf("") }
    var marginPerLotText by remember { mutableStateOf("") }
    var symbolLabel by remember { mutableStateOf(settings.lastInstrument) }

    val result = remember(
        fixedRiskMode, fixedRiskText, capitalText, riskPctText, stopPtsText,
        unitsPerLotText, multiplierText, costPerLotText, selectedType, optionPremText, marginPerLotText
    ) {
        ToolsCalculatorEngine.calculatePositionSize(
            ToolsCalculatorEngine.PositionSizingInput(
                riskBudgetModeFixed = fixedRiskMode,
                fixedRiskAmount = FinanceUtils.parseDecimalOrNull(fixedRiskText),
                accountCapital = FinanceUtils.parseDecimalOrNull(capitalText),
                riskPercent = FinanceUtils.parseDecimalOrNull(riskPctText),
                stopDistancePoints = FinanceUtils.parseDecimalOrNull(stopPtsText),
                unitsPerLot = FinanceUtils.parseDecimalOrNull(unitsPerLotText),
                moneyPerPointPerUnit = FinanceUtils.parseDecimalOrNull(multiplierText) ?: BigDecimal.ONE,
                estimatedCostPerLot = FinanceUtils.parseDecimalOrNull(costPerLotText) ?: BigDecimal.ZERO,
                instrumentType = selectedType,
                optionPremium = FinanceUtils.parseDecimalOrNull(optionPremText),
                marginPerLot = FinanceUtils.parseDecimalOrNull(marginPerLotText)
            )
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 84.dp)
    ) {
        if (instrumentPresets.isNotEmpty()) {
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    instrumentPresets.forEach { preset ->
                        Surface(
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                                symbolLabel = preset.symbol
                                unitsPerLotText = preset.lotSize.toString()
                                multiplierText = preset.pointMultiplier.toString()
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) { Text(preset.symbol, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) }
                    }
                }
            }
        }

        item {
            TerminalCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(true to "Fixed $sym Risk", false to "% of Capital").forEach { (isFixed, lbl) ->
                        val sel = fixedRiskMode == isFixed
                        Surface(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { fixedRiskMode = isFixed },
                            shape = RoundedCornerShape(8.dp),
                            color = if (sel) VioletPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                        ) { Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) { Text(lbl, style = MaterialTheme.typography.labelMedium) } }
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (fixedRiskMode) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = fixedRiskText, onValueChange = { fixedRiskText = it }, label = { Text("Risk Budget ($sym)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = capitalText, onValueChange = { capitalText = it }, label = { Text("Account Capital (opt)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = capitalText, onValueChange = { capitalText = it }, label = { Text("Account Capital ($sym)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1.2f))
                        OutlinedTextField(value = riskPctText, onValueChange = { riskPctText = it }, label = { Text("Risk %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(0.8f))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = stopPtsText, onValueChange = { stopPtsText = it }, label = { Text("Stop Distance (pts)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = unitsPerLotText, onValueChange = { unitsPerLotText = it }, label = { Text("Units / Lot") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = multiplierText, onValueChange = { multiplierText = it }, label = { Text("$sym/Pt Mult") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = costPerLotText, onValueChange = { costPerLotText = it }, label = { Text("Fees / Lot") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        InstrumentPositionType.CASH_EQUITY to "Cash/Eq",
                        InstrumentPositionType.LONG_OPTION to "Long Opt",
                        InstrumentPositionType.SHORT_OPTION_OR_FUTURES to "Fut/Short Opt"
                    ).forEach { (tp, lbl) ->
                        val sel = selectedType == tp
                        Surface(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { selectedType = tp },
                            shape = RoundedCornerShape(8.dp),
                            color = if (sel) SignalBlue.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (sel) SignalBlue else MaterialTheme.colorScheme.outline)
                        ) { Box(modifier = Modifier.padding(vertical = 7.dp), contentAlignment = Alignment.Center) { Text(lbl, style = MaterialTheme.typography.labelSmall) } }
                    }
                }
                if (selectedType == InstrumentPositionType.LONG_OPTION) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = optionPremText, onValueChange = { optionPremText = it }, label = { Text("Option Premium / unit (capital cap)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                } else if (selectedType == InstrumentPositionType.SHORT_OPTION_OR_FUTURES) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = marginPerLotText, onValueChange = { marginPerLotText = it }, label = { Text("User-Entered Margin / Lot (optional)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        item {
            if (!result.isValid) {
                WarningBanner("Position Sizing Input", listOf(result.errorMessage ?: "Invalid inputs"))
            } else {
                TerminalCard(borderColor = VioletPrimary) {
                    SectionHeader("Sizing Output")
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricCell("Lots", "${result.recommendedLots}", Modifier.weight(1f), ProfitGreen)
                        MetricCell("Total Qty", result.totalQuantity.toPlainString(), Modifier.weight(1f), SignalBlue)
                        MetricCell("Risk / Lot", "$sym${result.riskPerLot.toPlainString()}", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricCell("Actual Risk", "$sym${result.actualRiskAmount.toPlainString()}", Modifier.weight(1f), WarningAmber)
                        MetricCell("Unused Budget", "$sym${result.unusedRiskBudget.toPlainString()}", Modifier.weight(1f))
                        MetricCell("2R Reward", "$sym${result.targetRewardAtR.toPlainString()}", Modifier.weight(1f), ProfitGreen)
                    }
                    if (result.capitalCapped) {
                        Spacer(Modifier.height(6.dp))
                        Text("Capital/margin cap limited lots from ${result.maxLotsByRisk} down to ${result.recommendedLots}.", style = MaterialTheme.typography.bodySmall, color = WarningAmber)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Note: Actual fill slippage and overnight gaps can exceed stop-loss risk.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            onCopy("Position Size", "Lots: ${result.recommendedLots}, Qty: ${result.totalQuantity}, Actual Risk: $sym${result.actualRiskAmount}")
                        }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy")
                        }
                        Button(
                            onClick = {
                                onApplyToTrade(
                                    TradeEditorPrefill(
                                        entryMode = com.example.data.local.TradeEntity.ENTRY_POINTS,
                                        instrument = symbolLabel,
                                        stopPointsText = stopPtsText,
                                        quantityText = result.totalQuantity.toPlainString(),
                                        riskBudgetText = result.actualRiskAmount.toPlainString()
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                            modifier = Modifier.weight(1.2f)
                        ) { Text("Apply to Trade") }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreTradePlannerTab(
    settings: SettingsEntity,
    instrumentPresets: List<InstrumentPresetEntity>,
    onCopy: (String, String) -> Unit,
    onApplyToTrade: (TradeEditorPrefill) -> Unit
) {
    var isBuy by remember { mutableStateOf(true) }
    var entryText by remember { mutableStateOf("") }
    var stopPtsText by remember { mutableStateOf("25") }
    var tickSizeText by remember { mutableStateOf("0.05") }
    var reverseTargetText by remember { mutableStateOf("") }

    val res = remember(isBuy, entryText, stopPtsText, tickSizeText, reverseTargetText) {
        ToolsCalculatorEngine.calculatePreTradePoints(
            isBuy = isBuy,
            entryPrice = FinanceUtils.parseDecimalOrNull(entryText),
            stopPoints = FinanceUtils.parseDecimalOrNull(stopPtsText),
            stopPriceOverride = null,
            targetPriceReverse = FinanceUtils.parseDecimalOrNull(reverseTargetText),
            tickSize = FinanceUtils.parseDecimalOrNull(tickSizeText) ?: BigDecimal("0.05")
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 84.dp)
    ) {
        item {
            TerminalCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(true to "BUY / LONG", false to "SELL / SHORT").forEach { (buy, lbl) ->
                        val sel = isBuy == buy
                        val c = if (buy) ProfitGreen else LossRed
                        Surface(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { isBuy = buy },
                            shape = RoundedCornerShape(8.dp),
                            color = if (sel) c.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (sel) c else MaterialTheme.colorScheme.outline)
                        ) { Box(modifier = Modifier.padding(vertical = 9.dp), contentAlignment = Alignment.Center) { Text(lbl, style = MaterialTheme.typography.labelMedium, color = if (sel) c else MaterialTheme.colorScheme.onSurfaceVariant) } }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = entryText, onValueChange = { entryText = it }, label = { Text("Entry Price (opt)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = stopPtsText, onValueChange = { stopPtsText = it }, label = { Text("Stop Distance (pts)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = tickSizeText, onValueChange = { tickSizeText = it }, label = { Text("Tick Size") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = reverseTargetText, onValueChange = { reverseTargetText = it }, label = { Text("Reverse Target (opt)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        }

        item {
            if (!res.isValid) {
                WarningBanner("Planner Input", listOf(res.errorMessage ?: "Invalid inputs"))
            } else {
                TerminalCard(borderColor = VioletPrimary) {
                    SectionHeader("Stop & R Target Ladder")
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Effective Stop: ${res.effectiveStopPoints.toPlainString()} pts" + (res.stopPrice?.let { " · Stop Price: ${it.toPlainString()}" } ?: " (Points-Only Mode)"),
                        style = MonoMediumStyle,
                        color = LossRed
                    )
                    Spacer(Modifier.height(8.dp))
                    res.targets.forEach { lvl ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill("${lvl.rMultiple.toPlainString()}R", ProfitGreen, ProfitGreen.copy(alpha = 0.14f))
                            Text("+${lvl.targetPointsDistance.toPlainString()} pts", style = MonoSmallStyle)
                            Text(lvl.roundedTargetPrice?.toPlainString() ?: "—", style = MonoMediumStyle, color = SignalBlue)
                            Text(lvl.effectiveRrAfterRounding?.let { "Eff ${it.toPlainString()}R" } ?: "", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val summary = res.targets.joinToString("\n") { "${it.rMultiple}R -> +${it.targetPointsDistance} pts (${it.roundedTargetPrice ?: "N/A"})" }
                            onCopy("Target Ladder", summary)
                        }, modifier = Modifier.weight(1f)) { Text("Copy Ladder") }
                        Button(
                            onClick = {
                                val t2 = res.targets.firstOrNull { it.rMultiple == BigDecimal("2") }?.roundedTargetPrice?.toPlainString()
                                onApplyToTrade(
                                    TradeEditorPrefill(
                                        entryMode = if (entryText.isNotBlank()) com.example.data.local.TradeEntity.ENTRY_DETAILED else com.example.data.local.TradeEntity.ENTRY_POINTS,
                                        direction = if (isBuy) "LONG" else "SHORT",
                                        entryPriceText = entryText.ifBlank { null },
                                        stopPriceText = res.stopPrice?.toPlainString(),
                                        targetPriceText = t2,
                                        stopPointsText = res.effectiveStopPoints.toPlainString()
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                            modifier = Modifier.weight(1.2f)
                        ) { Text("Apply to Trade") }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCalculatorsTab(settings: SettingsEntity) {
    val sym = FinanceUtils.currencySymbol(settings.currencyCode)
    // Shared quick inputs
    var ptsText by remember { mutableStateOf("20") }
    var qtyText by remember { mutableStateOf("50") }
    var multText by remember { mutableStateOf("1") }
    var moneyText by remember { mutableStateOf("2000") }

    var expWinPct by remember { mutableStateOf("45") }
    var expAvgWin by remember { mutableStateOf("2.2") }
    var expAvgLoss by remember { mutableStateOf("1.0") }
    var ddPctText by remember { mutableStateOf("20") }

    var feesText by remember { mutableStateOf("120") }
    var entryBeText by remember { mutableStateOf("100") }

    var compStartText by remember { mutableStateOf("100000") }
    var compRetText by remember { mutableStateOf("3") }
    var compPeriodsText by remember { mutableStateOf("12") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 84.dp)
    ) {
        item {
            TerminalCard {
                SectionHeader("Points <-> Money & Cost Breakeven")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = ptsText, onValueChange = { ptsText = it }, label = { Text("Points") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = qtyText, onValueChange = { qtyText = it }, label = { Text("Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = multText, onValueChange = { multText = it }, label = { Text("Mult") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(0.8f))
                }
                val convertedMoney = remember(ptsText, qtyText, multText) {
                    val p = FinanceUtils.parseDecimalOrNull(ptsText)
                    val q = FinanceUtils.parseDecimalOrNull(qtyText)
                    val m = FinanceUtils.parseDecimalOrNull(multText)
                    if (p != null && q != null && m != null) ToolsCalculatorEngine.pointsToMoney(p, q, m) else null
                }
                Spacer(Modifier.height(6.dp))
                Text("Points -> Money: ${convertedMoney?.let { "$sym${it.toPlainString()}" } ?: "N/A"}", style = MonoMediumStyle, color = ProfitGreen)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = entryBeText, onValueChange = { entryBeText = it }, label = { Text("Entry Price") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = feesText, onValueChange = { feesText = it }, label = { Text("Fees + Slippage") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                val beBuy = remember(entryBeText, feesText, qtyText, multText) {
                    val e = FinanceUtils.parseDecimalOrNull(entryBeText)
                    val f = FinanceUtils.parseDecimalOrNull(feesText)
                    val q = FinanceUtils.parseDecimalOrNull(qtyText)
                    val m = FinanceUtils.parseDecimalOrNull(multText)
                    if (e != null && f != null && q != null && m != null) ToolsCalculatorEngine.costAdjustedBreakeven(true, e, f, q, m) else null
                }
                Spacer(Modifier.height(6.dp))
                Text("Buy Cost-Adjusted Breakeven: ${beBuy?.toPlainString() ?: "N/A"}", style = MonoSmallStyle, color = SignalBlue)
            }
        }

        item {
            TerminalCard {
                SectionHeader("Expectancy (R) & Drawdown Recovery")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = expWinPct, onValueChange = { expWinPct = it }, label = { Text("Win %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = expAvgWin, onValueChange = { expAvgWin = it }, label = { Text("Avg Win R") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = expAvgLoss, onValueChange = { expAvgLoss = it }, label = { Text("Avg Loss R") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                val expRes = remember(expWinPct, expAvgWin, expAvgLoss) {
                    val w = FinanceUtils.parseDecimalOrNull(expWinPct)?.divide(BigDecimal(100))
                    val aw = FinanceUtils.parseDecimalOrNull(expAvgWin)
                    val al = FinanceUtils.parseDecimalOrNull(expAvgLoss)
                    if (w != null && aw != null && al != null) ToolsCalculatorEngine.calculateExpectancyR(w, aw, al) else null
                }
                Spacer(Modifier.height(6.dp))
                Text("Expected Value / Trade: ${expRes?.let { "${it.toPlainString()}R" } ?: "N/A"}", style = MonoMediumStyle, color = VioletPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = ddPctText, onValueChange = { ddPctText = it }, label = { Text("Drawdown %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    val rec = FinanceUtils.parseDecimalOrNull(ddPctText)?.let { ToolsCalculatorEngine.calculateDrawdownRecoveryPct(it) }
                    MetricCell("Recovery Needed", rec?.let { "${it.toPlainString()}%" } ?: "N/A", Modifier.weight(1f), WarningAmber)
                }
            }
        }

        item {
            TerminalCard {
                SectionHeader("Hypothetical Compounding Simulator", subtitle = "Strictly hypothetical steady-rate math")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = compStartText, onValueChange = { compStartText = it }, label = { Text("Start") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = compRetText, onValueChange = { compRetText = it }, label = { Text("% / Period") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = compPeriodsText, onValueChange = { compPeriodsText = it }, label = { Text("Periods") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(0.8f))
                }
                val curve = remember(compStartText, compRetText, compPeriodsText) {
                    val s = FinanceUtils.parseDecimalOrNull(compStartText)
                    val r = FinanceUtils.parseDecimalOrNull(compRetText)
                    val p = compPeriodsText.trim().toIntOrNull()
                    if (s != null && r != null && p != null) ToolsCalculatorEngine.calculateHypotheticalCompounding(s, r, p) else null
                }
                Spacer(Modifier.height(6.dp))
                Text("Hypothetical End Equity: ${curve?.lastOrNull()?.second?.let { "$sym${it.toPlainString()}" } ?: "N/A"}", style = MonoMediumStyle, color = SignalBlue)
            }
        }
    }
}

@Composable
private fun CustomFormulasTab(
    presets: List<CalculatorPresetEntity>,
    onSavePreset: (CalculatorPresetEntity) -> Unit,
    onDeletePreset: (CalculatorPresetEntity) -> Unit,
    onCopy: (String, String) -> Unit
) {
    var nameText by remember { mutableStateOf("") }
    var exprText by remember { mutableStateOf("(a * b) / c") }
    var varA by remember { mutableStateOf("1000") }
    var varB by remember { mutableStateOf("2") }
    var varC by remember { mutableStateOf("25") }
    var varD by remember { mutableStateOf("1") }

    val evalRes = remember(exprText, varA, varB, varC, varD) {
        val vars = buildMap {
            FinanceUtils.parseDecimalOrNull(varA)?.let { put("a", it) }
            FinanceUtils.parseDecimalOrNull(varB)?.let { put("b", it) }
            FinanceUtils.parseDecimalOrNull(varC)?.let { put("c", it) }
            FinanceUtils.parseDecimalOrNull(varD)?.let { put("d", it) }
        }
        ToolsCalculatorEngine.evaluateSafeFormula(exprText, vars)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 84.dp)
    ) {
        item {
            TerminalCard {
                SectionHeader("Custom Formula Evaluator", subtitle = "Safe math (+ - * / ( )) with variables a, b, c, d")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = exprText, onValueChange = { exprText = it }, label = { Text("Expression") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = varA, onValueChange = { varA = it }, label = { Text("a") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = varB, onValueChange = { varB = it }, label = { Text("b") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = varC, onValueChange = { varC = it }, label = { Text("c") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = varD, onValueChange = { varD = it }, label = { Text("d") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                if (evalRes.isSuccess) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Result: ${evalRes.getOrNull()?.toPlainString()}", style = MonoMediumStyle, color = ProfitGreen)
                        IconButton(onClick = { onCopy("Formula Result", evalRes.getOrNull()?.toPlainString() ?: "") }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy result")
                        }
                    }
                } else {
                    Text(evalRes.exceptionOrNull()?.message ?: "Invalid formula", style = MaterialTheme.typography.bodySmall, color = LossRed)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = nameText, onValueChange = { nameText = it }, label = { Text("Save Preset As") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(
                        onClick = {
                            if (nameText.isNotBlank()) {
                                onSavePreset(CalculatorPresetEntity(name = nameText.trim(), formulaExpression = exprText.trim()))
                                nameText = ""
                            }
                        },
                        enabled = nameText.isNotBlank() && exprText.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save")
                    }
                }
            }
        }

        items(presets, key = { it.id }) { p ->
            TerminalCard(onClick = { exprText = p.formulaExpression }) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(p.formulaExpression, style = MonoSmallStyle, color = LavenderAccent)
                    }
                    IconButton(onClick = { onDeletePreset(p) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete preset", tint = LossRed)
                    }
                }
            }
        }
    }
}
