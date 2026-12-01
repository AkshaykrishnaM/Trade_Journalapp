package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChecklistItemRecord
import com.example.data.local.DailyPlanEntity
import com.example.data.local.SettingsEntity
import com.example.data.local.TradeEntity
import com.example.data.local.TradingRuleEntity
import com.example.data.local.workspaceEntityJson
import com.example.domain.FinanceUtils
import com.example.domain.IstDateUtils
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ModeScopeBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TerminalCard
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.SignalBlue
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.WarningAmber
import kotlinx.serialization.encodeToString

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RulebookPlanScreen(
    settings: SettingsEntity,
    tradingRules: List<TradingRuleEntity>,
    dailyPlans: List<DailyPlanEntity>,
    onSaveRule: (TradingRuleEntity) -> Unit,
    onDeleteRule: (TradingRuleEntity) -> Unit,
    onSaveDailyPlan: (DailyPlanEntity) -> Unit
) {
    var activeTab by remember { mutableStateOf("PLAN") } // PLAN | RULEBOOK
    var planMode by remember { mutableStateOf(settings.dashboardScope) }
    val todayIso = remember(settings.timezoneId) { IstDateUtils.todayIstIso(timezoneId = settings.timezoneId) }
    var planDateIso by remember { mutableStateOf(todayIso) }

    var editingRule by remember { mutableStateOf<TradingRuleEntity?>(null) }
    var showRuleDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 920.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Rulebook & Daily Plan", style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Pre/Post session plan and weighted compliance rules", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (activeTab == "RULEBOOK") {
                Button(
                    onClick = { editingRule = null; showRuleDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Rule", maxLines = 1)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("PLAN" to "Daily Plan", "RULEBOOK" to "Rulebook (${tradingRules.size})").forEach { (k, lbl) ->
                val sel = activeTab == k
                Surface(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { activeTab = k },
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) VioletPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                ) { Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) { Text(lbl, style = MaterialTheme.typography.labelLarge, color = if (sel) VioletPrimary else MaterialTheme.colorScheme.onSurfaceVariant) } }
            }
        }

        if (activeTab == "PLAN") {
            ModeScopeBar(selectedScope = planMode, onSelectScope = { planMode = it })
            val currentPlan = remember(dailyPlans, planDateIso, planMode) {
                dailyPlans.firstOrNull { it.dateIso == planDateIso && it.tradeMode == planMode }
                    ?: DailyPlanEntity(dateIso = planDateIso, tradeMode = planMode)
            }
            DailyPlanEditorBody(
                plan = currentPlan,
                currencyCode = settings.currencyCode,
                onDateChange = { planDateIso = it },
                onSave = onSaveDailyPlan
            )
        } else {
            if (tradingRules.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Default.Gavel,
                    title = "No rules configured",
                    subtitle = "Define weighted execution rules to score trade compliance.",
                    actionLabel = "Add Rule",
                    onAction = { editingRule = null; showRuleDialog = true }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(tradingRules, key = { it.id }) { rule ->
                        TerminalCard(onClick = { editingRule = rule; showRuleDialog = true }) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(rule.applicability, SignalBlue, SignalBlue.copy(alpha = 0.14f))
                                    if (rule.isCritical) StatusPill("CRITICAL", LossRed, LossRed.copy(alpha = 0.14f))
                                    Text("w=${rule.weight} · v${rule.version}", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = rule.isActive,
                                    onCheckedChange = { onSaveRule(rule.copy(isActive = it)) }
                                )
                            }
                            Text(rule.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            if (rule.description.isNotBlank()) {
                                Text(rule.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { onDeleteRule(rule) }) { Text("Delete", color = LossRed) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRuleDialog) {
        RuleEditorDialog(
            initial = editingRule,
            onSave = {
                onSaveRule(it)
                showRuleDialog = false
            },
            onDismiss = { showRuleDialog = false }
        )
    }
}

@Composable
private fun DailyPlanEditorBody(
    plan: DailyPlanEntity,
    currencyCode: String,
    onDateChange: (String) -> Unit,
    onSave: (DailyPlanEntity) -> Unit
) {
    var bias by remember(plan.id, plan.dateIso, plan.tradeMode) { mutableStateOf(plan.marketBias) }
    var levels by remember(plan.id, plan.dateIso, plan.tradeMode) { mutableStateOf(plan.keyLevels) }
    var maxRiskMoney by remember(plan.id, plan.dateIso, plan.tradeMode) { mutableStateOf(plan.maxRiskPaise?.let { FinanceUtils.paiseToEditableString(it) } ?: "") }
    var maxRiskR by remember(plan.id, plan.dateIso, plan.tradeMode) { mutableStateOf(plan.maxRiskR?.toString() ?: "") }
    var preItems by remember(plan.id, plan.dateIso, plan.tradeMode) { mutableStateOf(plan.preChecklist()) }
    var postItems by remember(plan.id, plan.dateIso, plan.tradeMode) { mutableStateOf(plan.postChecklist()) }
    var newPreText by remember { mutableStateOf("") }
    var newPostText by remember { mutableStateOf("") }
    var reflection by remember(plan.id, plan.dateIso, plan.tradeMode) { mutableStateOf(plan.dailyReflection) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 84.dp)
    ) {
        item {
            TerminalCard {
                OutlinedTextField(value = plan.dateIso, onValueChange = onDateChange, label = { Text("Plan Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = bias, onValueChange = { bias = it }, label = { Text("Market Bias / Regime Context") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = levels, onValueChange = { levels = it }, label = { Text("Key Levels / Zones") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = maxRiskMoney, onValueChange = { maxRiskMoney = it }, label = { Text("Max Risk (${FinanceUtils.currencySymbol(currencyCode)})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = maxRiskR, onValueChange = { maxRiskR = it }, label = { Text("Max Risk (R)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        }

        item {
            TerminalCard {
                SectionHeader("Pre-Session Checklist")
                Spacer(Modifier.height(6.dp))
                preItems.forEachIndexed { idx, item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = item.checked, onCheckedChange = { chk ->
                            preItems = preItems.toMutableList().also { it[idx] = item.copy(checked = chk) }
                        })
                        Text(item.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        IconButton(onClick = { preItems = preItems.toMutableList().also { it.removeAt(idx) } }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove item", modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = newPreText, onValueChange = { newPreText = it }, label = { Text("Add pre-session check") }, singleLine = true, modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        if (newPreText.isNotBlank()) {
                            preItems = preItems + ChecklistItemRecord(text = newPreText.trim())
                            newPreText = ""
                        }
                    }) { Icon(Icons.Default.Add, contentDescription = "Add check", tint = VioletPrimary) }
                }
            }
        }

        item {
            TerminalCard {
                SectionHeader("Post-Session Review & Reflection")
                Spacer(Modifier.height(6.dp))
                postItems.forEachIndexed { idx, item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = item.checked, onCheckedChange = { chk ->
                            postItems = postItems.toMutableList().also { it[idx] = item.copy(checked = chk) }
                        })
                        Text(item.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        IconButton(onClick = { postItems = postItems.toMutableList().also { it.removeAt(idx) } }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove item", modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = newPostText, onValueChange = { newPostText = it }, label = { Text("Add post-session check") }, singleLine = true, modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        if (newPostText.isNotBlank()) {
                            postItems = postItems + ChecklistItemRecord(text = newPostText.trim())
                            newPostText = ""
                        }
                    }) { Icon(Icons.Default.Add, contentDescription = "Add check", tint = VioletPrimary) }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = reflection, onValueChange = { reflection = it }, label = { Text("Post-Session Reflection") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        onSave(
                            plan.copy(
                                marketBias = bias.trim(),
                                keyLevels = levels.trim(),
                                maxRiskPaise = FinanceUtils.parseRupeesToPaise(maxRiskMoney),
                                maxRiskR = maxRiskR.trim().toDoubleOrNull(),
                                preSessionChecklistJson = workspaceEntityJson.encodeToString(preItems),
                                postSessionChecklistJson = workspaceEntityJson.encodeToString(postItems),
                                dailyReflection = reflection.trim()
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save ${plan.tradeMode} Plan for ${plan.dateIso}") }
            }
        }
    }
}

@Composable
private fun RuleEditorDialog(
    initial: TradingRuleEntity?,
    onSave: (TradingRuleEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial?.title ?: "") }
    var description by remember(initial) { mutableStateOf(initial?.description ?: "") }
    var applicability by remember(initial) { mutableStateOf(initial?.applicability ?: "ALL") }
    var weightText by remember(initial) { mutableStateOf((initial?.weight ?: 1.0).toString()) }
    var numericText by remember(initial) { mutableStateOf(initial?.numericValue?.toString() ?: "") }
    var isCritical by remember(initial) { mutableStateOf(initial?.isCritical ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Rule" else "Edit Rule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Rule Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL", TradeEntity.MODE_LIVE, TradeEntity.MODE_PAPER, TradeEntity.MODE_BACKTEST).forEach { app ->
                        val sel = applicability == app
                        Surface(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { applicability = app },
                            shape = RoundedCornerShape(8.dp),
                            color = if (sel) VioletPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (sel) VioletPrimary else MaterialTheme.colorScheme.outline)
                        ) { Box(modifier = Modifier.padding(vertical = 6.dp), contentAlignment = Alignment.Center) { Text(app, style = MaterialTheme.typography.labelSmall) } }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = weightText, onValueChange = { weightText = it }, label = { Text("Weight") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    if (initial != null && initial.ruleType != TradingRuleEntity.TYPE_CUSTOM) {
                        OutlinedTextField(value = numericText, onValueChange = { numericText = it }, label = { Text("Limit Value") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isCritical, onCheckedChange = { isCritical = it })
                    Text("Mark as Critical Rule", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) return@Button
                    onSave(
                        TradingRuleEntity(
                            id = initial?.id ?: 0L,
                            uuid = initial?.uuid ?: java.util.UUID.randomUUID().toString(),
                            title = title.trim(),
                            description = description.trim(),
                            ruleType = initial?.ruleType ?: TradingRuleEntity.TYPE_CUSTOM,
                            numericValue = numericText.trim().toDoubleOrNull() ?: initial?.numericValue,
                            applicability = applicability,
                            weight = weightText.trim().toDoubleOrNull()?.coerceAtLeast(0.1) ?: 1.0,
                            isCritical = isCritical,
                            version = if (initial == null) 1 else initial.version + 1,
                            isActive = initial?.isActive ?: true
                        )
                    )
                },
                enabled = title.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
