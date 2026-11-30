package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LinkedDataSummary
import com.example.data.local.BacktestSessionEntity
import com.example.data.local.CycleEntity
import com.example.data.local.DatasetEntity
import com.example.data.local.MonthProgressRecord
import com.example.data.local.SettingsEntity
import com.example.data.local.StrategyEntity
import com.example.domain.CycleMetrics
import com.example.domain.FinanceUtils
import com.example.domain.IstDateUtils
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MetricCell
import com.example.ui.components.SectionHeader
import com.example.ui.components.SelectableTagGrid
import com.example.ui.components.StatusPill
import com.example.ui.components.TerminalCard
import com.example.ui.components.WarningBanner
import com.example.ui.components.pnlColor
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoLargeStyle
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.TelemetryBlue
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch

@Composable
fun CyclesScreen(
    cycles: List<CycleEntity>,
    activeCycle: CycleEntity?,
    sessions: List<BacktestSessionEntity>,
    datasets: List<DatasetEntity>,
    strategies: List<StrategyEntity>,
    cycleMetricsMap: Map<Long, CycleMetrics>,
    settings: SettingsEntity,
    nowMs: Long,
    onStartCycleQuick: () -> Unit,
    onStartCycleCustom: (
        datasetName: String,
        strategyName: String,
        strategyVersion: String,
        startingCapitalPaise: Long,
        trainingObjective: String,
        behaviorToImprove: String,
        notes: String
    ) -> Unit,
    onPauseCycle: () -> Unit,
    onResumeCycle: () -> Unit,
    onUpdateMonthProgress: (Long, MonthProgressRecord) -> Unit,
    onUpdateReplayPointer: (Long, String, String) -> Unit,
    onRequestFinishCycle: (CycleEntity) -> Unit,
    onRequestEditCycle: (CycleEntity) -> Unit,
    onToggleArchiveCycle: (CycleEntity) -> Unit,
    onRequestLogTradeInCycle: (Long) -> Unit,
    onGetLinkedSummary: suspend (Long) -> LinkedDataSummary,
    onDeleteCycle: (CycleEntity, deleteLinkedData: Boolean) -> Unit
) {
    val scope = rememberCoroutineScope()
    var showStartSheet by remember { mutableStateOf(false) }
    var duplicateTemplateCycle by remember { mutableStateOf<CycleEntity?>(null) }
    var editingMonthRecord by remember { mutableStateOf<Pair<Long, MonthProgressRecord>?>(null) }
    var pendingDelete by remember { mutableStateOf<Pair<CycleEntity, LinkedDataSummary>?>(null) }
    var deleteLinkedData by remember { mutableStateOf(true) }

    var searchQuery by remember { mutableStateOf("") }
    var showArchived by remember { mutableStateOf(false) }

    val completedCycles = remember(cycles, searchQuery, showArchived) {
        val q = searchQuery.trim().lowercase()
        cycles.filter { c ->
            c.isCompleted &&
                (showArchived || !c.archived) &&
                (q.isEmpty() ||
                    "cycle ${c.cycleNumber}".contains(q) ||
                    c.strategyName.lowercase().contains(q) ||
                    c.datasetName.lowercase().contains(q) ||
                    c.biggestLesson.lowercase().contains(q) ||
                    c.mistakeTags.any { it.lowercase().contains(q) })
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeader(
                    title = "Active Cycle Workspace",
                    trailing = if (activeCycle == null) {
                        {
                            TextButton(onClick = { duplicateTemplateCycle = null; showStartSheet = true }) {
                                Text("Configure Cycle", color = TelemetryBlue)
                            }
                        }
                    } else null
                )
                Spacer(Modifier.height(8.dp))
                if (activeCycle == null) {
                    EmptyStatePanel(
                        icon = Icons.Default.Refresh,
                        title = "No Active Replay Cycle",
                        subtitle = "Start a new ${settings.months.firstOrNull() ?: "May"}–${settings.months.lastOrNull() ?: "Nov"} cycle in 1 tap or configure strategy, capital, and objective.",
                        actionLabel = "Start Cycle",
                        onAction = onStartCycleQuick
                    )
                } else {
                    val cycleSessions = remember(sessions, activeCycle.id) {
                        sessions.filter { it.cycleId == activeCycle.id }
                    }
                    ActiveCycleWorkspaceCard(
                        cycle = activeCycle,
                        sessions = cycleSessions,
                        metrics = cycleMetricsMap[activeCycle.id],
                        settings = settings,
                        nowMs = nowMs,
                        onPause = onPauseCycle,
                        onResume = onResumeCycle,
                        onClickMonth = { rec -> editingMonthRecord = activeCycle.id to rec },
                        onUpdateReplayPointer = { m, d -> onUpdateReplayPointer(activeCycle.id, m, d) },
                        onFinish = { onRequestFinishCycle(activeCycle) },
                        onLogTrade = { onRequestLogTradeInCycle(activeCycle.id) }
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        title = "Cycle History",
                        subtitle = "${cycles.count { it.isCompleted }} of ${settings.goalCycles} completed",
                        trailing = {
                            FilterChip(
                                selected = showArchived,
                                onClick = { showArchived = !showArchived },
                                label = { Text(if (showArchived) "Archived" else "Hide Archived", maxLines = 1, softWrap = false) }
                            )
                        }
                    )
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search cycles by strategy, dataset, mistake, lesson...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            if (completedCycles.isEmpty()) {
                item {
                    TerminalCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (cycles.none { it.isCompleted }) {
                                "No completed cycles yet. Finish your active cycle to record a review and unlock comparison insights."
                            } else {
                                "No cycles match your search or archive filter."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(completedCycles, key = { it.id }) { cycle ->
                    val metrics = cycleMetricsMap[cycle.id]
                    CompletedCycleCard(
                        cycle = cycle,
                        metrics = metrics,
                        settings = settings,
                        canDuplicateStart = activeCycle == null,
                        onEdit = { onRequestEditCycle(cycle) },
                        onToggleArchive = { onToggleArchiveCycle(cycle) },
                        onDuplicateAsNew = {
                            duplicateTemplateCycle = cycle
                            showStartSheet = true
                        },
                        onDelete = {
                            scope.launch {
                                val linked = onGetLinkedSummary(cycle.id)
                                deleteLinkedData = true
                                pendingDelete = cycle to linked
                            }
                        }
                    )
                }
            }
        }
    }

    if (showStartSheet) {
        StartCycleConfigSheet(
            settings = settings,
            datasets = datasets,
            strategies = strategies,
            templateCycle = duplicateTemplateCycle,
            onDismiss = { showStartSheet = false },
            onStart = { ds, st, ver, cap, obj, beh, notes ->
                onStartCycleCustom(ds, st, ver, cap, obj, beh, notes)
                showStartSheet = false
            }
        )
    }

    editingMonthRecord?.let { (cycleId, rec) ->
        MonthProgressDialog(
            record = rec,
            onSave = { updated ->
                onUpdateMonthProgress(cycleId, updated)
                editingMonthRecord = null
            },
            onDismiss = { editingMonthRecord = null }
        )
    }

    pendingDelete?.let { (cycle, linked) ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Cycle #${cycle.cycleNumber}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "This permanently removes Cycle #${cycle.cycleNumber}, its review, and its timer session logs.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (linked.totalLinked > 0) {
                        Text(
                            text = "Linked items: ${linked.linkedTrades} trades, ${linked.linkedJournals} journal entries, ${linked.linkedVoiceNotes} voice notes.",
                            color = WarningAmber,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { deleteLinkedData = !deleteLinkedData },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = deleteLinkedData,
                                onCheckedChange = { deleteLinkedData = it }
                            )
                            Text(
                                text = "Also delete linked trades & unlink/clean references (uncheck to preserve journals/voice notes)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCycle(cycle, deleteLinkedData)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LossRed, contentColor = MaterialTheme.colorScheme.onError)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveCycleWorkspaceCard(
    cycle: CycleEntity,
    sessions: List<BacktestSessionEntity>,
    metrics: CycleMetrics?,
    settings: SettingsEntity,
    nowMs: Long,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onClickMonth: (MonthProgressRecord) -> Unit,
    onUpdateReplayPointer: (String, String) -> Unit,
    onFinish: () -> Unit,
    onLogTrade: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val accentBg = MaterialTheme.colorScheme.primaryContainer
    val progressList = cycle.monthProgressList(settings.months)
    val doneMonths = progressList.count { it.status == MonthProgressRecord.STATUS_COMPLETED }
    var pointerDate by remember(cycle.id, cycle.currentReplayDateIso) { mutableStateOf(cycle.currentReplayDateIso) }

    TerminalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_cycle_card"),
        borderColor = if (cycle.isRunning) accent else WarningAmber
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Cycle #${cycle.cycleNumber} · ${cycle.strategyName} (${cycle.strategyVersion})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${cycle.datasetName} · Capital ${FinanceUtils.formatInr(cycle.startingCapitalPaise, currencyCode = settings.currencyCode)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(
                text = if (cycle.isRunning) "RUNNING" else "PAUSED",
                textColor = if (cycle.isRunning) accent else WarningAmber,
                backgroundColor = if (cycle.isRunning) accentBg else WarningAmber.copy(alpha = 0.14f)
            )
        }

        if (cycle.trainingObjective.isNotBlank() || cycle.behaviorToImprove.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (cycle.trainingObjective.isNotBlank()) {
                        Text("Objective: ${cycle.trainingObjective}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (cycle.behaviorToImprove.isNotBlank()) {
                        Text("Behavior Focus: ${cycle.behaviorToImprove}", style = MaterialTheme.typography.bodySmall, color = TelemetryBlue)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column {
                Text(
                    text = IstDateUtils.formatDurationHms(cycle.elapsedActiveMs(nowMs)),
                    style = MonoLargeStyle.copy(fontSize = 32.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Paused: ${IstDateUtils.formatDurationCompact(cycle.elapsedPausedMs(nowMs))} · ${sessions.size} session segments",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (metrics != null && metrics.tradeCount > 0) {
                Column {
                    Text(
                        text = FinanceUtils.formatInr(metrics.netPnlPaise, showSign = true, currencyCode = settings.currencyCode),
                        style = MonoMediumStyle,
                        color = pnlColor(metrics.netPnlPaise)
                    )
                    Text(
                        text = "${metrics.tradeCount} trades (${metrics.wins}W / ${metrics.losses}L)",
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider()
        Spacer(Modifier.height(10.dp))

        // Historical replay pointer control
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = pointerDate,
                onValueChange = { pointerDate = it },
                label = { Text("Replay Date (YYYY-MM-DD)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = {
                    if (IstDateUtils.isValidIsoDate(pointerDate)) {
                        val m = IstDateUtils.monthShortFromIso(pointerDate)
                        onUpdateReplayPointer(m, pointerDate)
                    }
                },
                modifier = Modifier.height(52.dp),
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                Text("Set", maxLines = 1, softWrap = false)
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MONTH PROGRESS (TAP TO EDIT)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 0.8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$doneMonths / ${progressList.size} done",
                style = MonoSmallStyle,
                color = accent,
                maxLines = 1,
                softWrap = false
            )
        }

        Spacer(Modifier.height(8.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            progressList.forEach { rec ->
                val (bgColor, fgColor, border) = when (rec.status) {
                    MonthProgressRecord.STATUS_COMPLETED -> Triple(accentBg, accent, accent)
                    MonthProgressRecord.STATUS_IN_PROGRESS -> Triple(TelemetryBlue.copy(alpha = 0.14f), TelemetryBlue, TelemetryBlue)
                    MonthProgressRecord.STATUS_SKIPPED -> Triple(WarningAmber.copy(alpha = 0.12f), WarningAmber, WarningAmber)
                    else -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.outline)
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onClickMonth(rec) }
                        .testTag("month_chip_${rec.month}"),
                    shape = RoundedCornerShape(10.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (rec.status == MonthProgressRecord.STATUS_COMPLETED) {
                            Icon(Icons.Default.Check, contentDescription = "Completed", tint = fgColor, modifier = Modifier.size(15.dp))
                        }
                        Text(
                            text = rec.month + if (rec.tradingDaysReviewed > 0) " (${rec.tradingDaysReviewed}d)" else "",
                            style = MaterialTheme.typography.labelLarge,
                            color = fgColor
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (cycle.isRunning) {
                OutlinedButton(
                    onClick = onPause,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, WarningAmber),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WarningAmber)
                ) {
                    Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pause")
                }
            } else {
                Button(
                    onClick = onResume,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Resume")
                }
            }

            Button(
                onClick = onFinish,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("cycles_finish_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TelemetryBlue, contentColor = MaterialTheme.colorScheme.background)
            ) {
                Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Finish")
            }
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(
            onClick = onLogTrade,
            modifier = Modifier.fillMaxWidth().height(44.dp),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Log Trade in Cycle #${cycle.cycleNumber}")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompletedCycleCard(
    cycle: CycleEntity,
    metrics: CycleMetrics?,
    settings: SettingsEntity,
    canDuplicateStart: Boolean,
    onEdit: () -> Unit,
    onToggleArchive: () -> Unit,
    onDuplicateAsNew: () -> Unit,
    onDelete: () -> Unit
) {
    val netPnl = metrics?.netPnlPaise ?: 0L
    val tradesCount = metrics?.tradeCount ?: 0
    val cur = settings.currencyCode

    TerminalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("completed_cycle_${cycle.cycleNumber}")
    ) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Cycle #${cycle.cycleNumber}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                if (metrics?.usedManualSummary == true) {
                    StatusPill("MANUAL", MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
                } else {
                    StatusPill("FROM TRADES", TelemetryBlue, TelemetryBlue.copy(alpha = 0.14f))
                }
                if (cycle.archived) {
                    StatusPill("ARCHIVED", WarningAmber, WarningAmber.copy(alpha = 0.14f))
                }
            }
            Text(
                text = "${cycle.strategyName} (${cycle.strategyVersion}) · ${IstDateUtils.formatDurationCompact(cycle.elapsedActiveMs())}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(10.dp))

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isCompact = maxWidth < 340.dp
            if (isCompact) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricCell(
                            label = "Net P&L",
                            value = if (tradesCount == 0 && netPnl == 0L) FinanceUtils.formatInr(0L, currencyCode = cur) else FinanceUtils.formatInr(netPnl, showSign = true, currencyCode = cur),
                            modifier = Modifier.weight(1f),
                            valueColor = if (tradesCount == 0 && netPnl == 0L) MaterialTheme.colorScheme.onSurfaceVariant else pnlColor(netPnl),
                            sublabel = metrics?.pnlDeltaVsPreviousPaise?.let { "Δ ${FinanceUtils.formatInr(it, showSign = true, currencyCode = cur)}" }
                        )
                        MetricCell(
                            label = "Win Rate",
                            value = FinanceUtils.formatPercent(metrics?.winRate),
                            modifier = Modifier.weight(1f),
                            sublabel = "${metrics?.wins ?: 0}W · ${metrics?.losses ?: 0}L"
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricCell(
                            label = "Rule Score",
                            value = cycle.ruleScore?.let { "$it/5" } ?: "N/A",
                            modifier = Modifier.weight(1f),
                            valueColor = TelemetryBlue,
                            sublabel = metrics?.ruleScoreDeltaVsPrevious?.let { if (it >= 0) "+$it vs prev" else "$it vs prev" }
                        )
                        MetricCell(
                            label = "Max DD",
                            value = FinanceUtils.formatInr(metrics?.maxDrawdownPaise ?: 0L, currencyCode = cur),
                            modifier = Modifier.weight(1f),
                            valueColor = if ((metrics?.maxDrawdownPaise ?: 0L) > 0L) LossRed else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricCell(
                        label = "Net P&L",
                        value = if (tradesCount == 0 && netPnl == 0L) FinanceUtils.formatInr(0L, currencyCode = cur) else FinanceUtils.formatInr(netPnl, showSign = true, currencyCode = cur),
                        modifier = Modifier.weight(1.2f),
                        valueColor = if (tradesCount == 0 && netPnl == 0L) MaterialTheme.colorScheme.onSurfaceVariant else pnlColor(netPnl),
                        sublabel = metrics?.pnlDeltaVsPreviousPaise?.let { "Δ ${FinanceUtils.formatInr(it, showSign = true, currencyCode = cur)}" }
                    )
                    MetricCell(
                        label = "Win Rate",
                        value = FinanceUtils.formatPercent(metrics?.winRate),
                        modifier = Modifier.weight(1f),
                        sublabel = "${metrics?.wins ?: 0}W · ${metrics?.losses ?: 0}L"
                    )
                    MetricCell(
                        label = "Rule / Conf",
                        value = cycle.ruleScore?.let { "$it/5" } ?: "N/A",
                        modifier = Modifier.weight(0.95f),
                        valueColor = TelemetryBlue,
                        sublabel = metrics?.ruleScoreDeltaVsPrevious?.let { if (it >= 0) "+$it vs prev" else "$it vs prev" }
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = "Max DD: ${FinanceUtils.formatInr(metrics?.maxDrawdownPaise ?: 0L, currencyCode = cur)} · PF: ${FinanceUtils.formatProfitFactor(metrics?.profitFactor)} · Avg R: ${FinanceUtils.formatRMultiple(metrics?.avgR)}",
            style = MonoSmallStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (cycle.mistakeTags.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                cycle.mistakeTags.forEach { tag ->
                    StatusPill(tag, WarningAmber, WarningAmber.copy(alpha = 0.14f))
                }
            }
        }

        if (cycle.biggestLesson.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text("Lesson: ${cycle.biggestLesson}", style = MaterialTheme.typography.bodySmall)
        }
        if (cycle.whatToImproveNext.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text("Next Focus: ${cycle.whatToImproveNext}", style = MaterialTheme.typography.bodySmall, color = TelemetryBlue)
        }

        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (canDuplicateStart) {
                IconButton(onClick = onDuplicateAsNew) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Start new cycle with same config", tint = TelemetryBlue)
                }
            }
            IconButton(onClick = onToggleArchive) {
                Icon(
                    imageVector = if (cycle.archived) Icons.Default.Unarchive else Icons.Default.Archive,
                    contentDescription = if (cycle.archived) "Unarchive" else "Archive",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Edit cycle review", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete cycle", tint = LossRed)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun StartCycleConfigSheet(
    settings: SettingsEntity,
    datasets: List<DatasetEntity>,
    strategies: List<StrategyEntity>,
    templateCycle: CycleEntity?,
    onDismiss: () -> Unit,
    onStart: (
        datasetName: String,
        strategyName: String,
        strategyVersion: String,
        startingCapitalPaise: Long,
        trainingObjective: String,
        behaviorToImprove: String,
        notes: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var datasetName by remember {
        mutableStateOf(templateCycle?.datasetName ?: datasets.firstOrNull()?.name ?: "May–Nov Replay Dataset")
    }
    var strategyName by remember {
        mutableStateOf(templateCycle?.strategyName ?: strategies.firstOrNull()?.name ?: settings.strategies.firstOrNull() ?: "Order Flow & Price Action")
    }
    var strategyVersion by remember {
        mutableStateOf(templateCycle?.strategyVersion ?: strategies.firstOrNull()?.version ?: "v1.0")
    }
    var capitalText by remember {
        mutableStateOf(FinanceUtils.paiseToEditableString(templateCycle?.startingCapitalPaise ?: 10_000_000L))
    }
    var objective by remember { mutableStateOf(templateCycle?.trainingObjective ?: settings.currentObjectiveText) }
    var behavior by remember { mutableStateOf(templateCycle?.behaviorToImprove ?: "") }
    var notes by remember { mutableStateOf(templateCycle?.notes ?: "") }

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
            Text(
                text = if (templateCycle != null) "Start Cycle from #${templateCycle.cycleNumber}" else "Configure New Cycle",
                style = MaterialTheme.typography.headlineSmall
            )
            OutlinedTextField(value = datasetName, onValueChange = { datasetName = it }, label = { Text("Dataset") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            if (datasets.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    datasets.forEach { d ->
                        FilterChip(selected = datasetName == d.name, onClick = { datasetName = d.name }, label = { Text(d.name) })
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = strategyName, onValueChange = { strategyName = it }, label = { Text("Strategy") }, singleLine = true, modifier = Modifier.weight(1.5f))
                OutlinedTextField(value = strategyVersion, onValueChange = { strategyVersion = it }, label = { Text("Version") }, singleLine = true, modifier = Modifier.weight(0.8f))
            }
            OutlinedTextField(
                value = capitalText,
                onValueChange = { capitalText = it },
                label = { Text("Starting Capital") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(value = objective, onValueChange = { objective = it }, label = { Text("Training Objective") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = behavior, onValueChange = { behavior = it }, label = { Text("Behavior to Improve") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Cycle Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())

            Button(
                onClick = {
                    val cap = (FinanceUtils.parseRupeesToPaise(capitalText) ?: 10_000_000L).coerceAtLeast(100_000L)
                    onStart(datasetName.trim(), strategyName.trim(), strategyVersion.trim(), cap, objective.trim(), behavior.trim(), notes.trim())
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("START BACKTEST CYCLE", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MonthProgressDialog(
    record: MonthProgressRecord,
    onSave: (MonthProgressRecord) -> Unit,
    onDismiss: () -> Unit
) {
    var status by remember { mutableStateOf(record.status) }
    var skipReason by remember { mutableStateOf(record.skipReason) }
    var daysReviewed by remember { mutableStateOf(record.tradingDaysReviewed.toString()) }
    var observations by remember { mutableStateOf(record.observations) }
    var lessons by remember { mutableStateOf(record.lessonsLearned) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${record.month} Replay Progress") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        MonthProgressRecord.STATUS_NOT_STARTED to "Not Started",
                        MonthProgressRecord.STATUS_IN_PROGRESS to "In Progress",
                        MonthProgressRecord.STATUS_COMPLETED to "Completed",
                        MonthProgressRecord.STATUS_SKIPPED to "Skipped"
                    ).forEach { (code, label) ->
                        FilterChip(selected = status == code, onClick = { status = code }, label = { Text(label) })
                    }
                }
                if (status == MonthProgressRecord.STATUS_SKIPPED) {
                    OutlinedTextField(
                        value = skipReason,
                        onValueChange = { skipReason = it },
                        label = { Text("Reason for skipping") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = daysReviewed,
                    onValueChange = { daysReviewed = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Historical Trading Days Reviewed") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = observations,
                    onValueChange = { observations = it },
                    label = { Text("Key Market Observations") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lessons,
                    onValueChange = { lessons = it },
                    label = { Text("Lessons Learned in ${record.month}") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        record.copy(
                            status = status,
                            skipReason = skipReason.trim(),
                            tradingDaysReviewed = daysReviewed.toIntOrNull() ?: 0,
                            observations = observations.trim(),
                            lessonsLearned = lessons.trim()
                        )
                    )
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CycleReviewSheet(
    cycle: CycleEntity,
    loggedTradesCount: Int,
    computedMetrics: CycleMetrics,
    isEditingCompleted: Boolean,
    mistakeOptions: List<String>,
    settings: SettingsEntity,
    onDismiss: () -> Unit,
    onSubmit: (
        ruleScore: Int,
        confidenceScore: Int,
        focusScore: Int,
        emotionalScore: Int,
        mistakeTags: List<String>,
        bestSetup: String,
        worstSetup: String,
        biggestImprovement: String,
        biggestLesson: String,
        whatToImproveNext: String,
        incompleteConfirmReason: String,
        manualWins: Int,
        manualLosses: Int,
        manualBreakevens: Int,
        manualNetPnlPaise: Long,
        manualMaxDrawdownPaise: Long
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val allowManual = loggedTradesCount == 0

    val monthList = remember(cycle.id, settings.months) { cycle.monthProgressList(settings.months) }
    val incompleteMonths = remember(monthList) {
        monthList.filter {
            it.status != MonthProgressRecord.STATUS_COMPLETED && it.status != MonthProgressRecord.STATUS_SKIPPED
        }.map { it.month }
    }

    var ruleScore by remember(cycle.id) { mutableIntStateOf(cycle.ruleScore ?: 4) }
    var confidenceScore by remember(cycle.id) { mutableIntStateOf(cycle.confidenceScore ?: 4) }
    var focusScore by remember(cycle.id) { mutableIntStateOf(cycle.focusScore ?: 4) }
    var emotionalScore by remember(cycle.id) { mutableIntStateOf(cycle.emotionalScore ?: 4) }

    var selectedMistakes by remember(cycle.id) { mutableStateOf(cycle.mistakeTags.toSet()) }
    var bestSetup by remember(cycle.id) { mutableStateOf(cycle.bestSetup.ifBlank { computedMetrics.bestSetup ?: "" }) }
    var worstSetup by remember(cycle.id) { mutableStateOf(cycle.worstSetup.ifBlank { computedMetrics.worstSetup ?: "" }) }
    var biggestImprovement by remember(cycle.id) { mutableStateOf(cycle.biggestImprovement) }
    var biggestLesson by remember(cycle.id) { mutableStateOf(cycle.biggestLesson) }
    var whatToImproveNext by remember(cycle.id) { mutableStateOf(cycle.whatToImproveNext) }
    var incompleteReason by remember(cycle.id) { mutableStateOf(cycle.incompleteConfirmReason) }
    var acknowledgeIncomplete by remember(cycle.id) { mutableStateOf(isEditingCompleted || incompleteMonths.isEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    var manualWinsText by remember(cycle.id) { mutableStateOf(cycle.manualWins.toString()) }
    var manualLossesText by remember(cycle.id) { mutableStateOf(cycle.manualLosses.toString()) }
    var manualBeText by remember(cycle.id) { mutableStateOf(cycle.manualBreakevens.toString()) }
    var manualPnlText by remember(cycle.id) { mutableStateOf(FinanceUtils.paiseToEditableString(cycle.manualNetPnlPaise)) }
    var manualDdText by remember(cycle.id) { mutableStateOf(FinanceUtils.paiseToEditableString(cycle.manualMaxDrawdownPaise)) }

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
            Text(
                text = if (isEditingCompleted) "Edit Cycle #${cycle.cycleNumber} Review" else "Finish Cycle #${cycle.cycleNumber}",
                style = MaterialTheme.typography.headlineSmall
            )

            if (!isEditingCompleted && incompleteMonths.isNotEmpty()) {
                WarningBanner(
                    title = "${incompleteMonths.size} months not marked Completed/Skipped",
                    messages = listOf("Remaining: ${incompleteMonths.joinToString(", ")}")
                )
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { acknowledgeIncomplete = !acknowledgeIncomplete },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = acknowledgeIncomplete, onCheckedChange = { acknowledgeIncomplete = it })
                    Text("Confirm finishing cycle with incomplete months", style = MaterialTheme.typography.bodySmall)
                }
                if (acknowledgeIncomplete) {
                    OutlinedTextField(
                        value = incompleteReason,
                        onValueChange = { incompleteReason = it },
                        label = { Text("Reason (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (!allowManual) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TelemetryBlue.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, TelemetryBlue.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("AUTO-FILLED FROM $loggedTradesCount LOGGED TRADES (NO DOUBLE-COUNT)", style = MaterialTheme.typography.labelSmall, color = TelemetryBlue)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("W/L/BE: ${computedMetrics.wins}/${computedMetrics.losses}/${computedMetrics.breakevens}", style = MonoSmallStyle)
                            Text(
                                "Net: ${FinanceUtils.formatInr(computedMetrics.netPnlPaise, showSign = true, currencyCode = settings.currencyCode)}",
                                style = MonoSmallStyle,
                                color = pnlColor(computedMetrics.netPnlPaise)
                            )
                            Text(
                                "DD: ${FinanceUtils.formatInr(computedMetrics.maxDrawdownPaise, currencyCode = settings.currencyCode)}",
                                style = MonoSmallStyle
                            )
                        }
                    }
                }
            } else {
                Text("No trades logged in this cycle — enter optional summary totals:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = manualWinsText, onValueChange = { manualWinsText = it.filter { c -> c.isDigit() } }, label = { Text("Wins") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = manualLossesText, onValueChange = { manualLossesText = it.filter { c -> c.isDigit() } }, label = { Text("Losses") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = manualBeText, onValueChange = { manualBeText = it.filter { c -> c.isDigit() } }, label = { Text("BE") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(0.8f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = manualPnlText, onValueChange = { manualPnlText = it }, label = { Text("Net P&L") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = manualDdText, onValueChange = { manualDdText = it }, label = { Text("Max DD") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
            }

            ScoreRatingRow("Rule Discipline Score (1–5)", ruleScore, "rule_score") { ruleScore = it }
            ScoreRatingRow("Confidence Rating (1–5)", confidenceScore, "conf_score") { confidenceScore = it }
            ScoreRatingRow("Focus Rating (1–5)", focusScore, "focus_score") { focusScore = it }
            ScoreRatingRow("Emotional Control Rating (1–5)", emotionalScore, "emo_score") { emotionalScore = it }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = bestSetup, onValueChange = { bestSetup = it }, label = { Text("Best Setup") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = worstSetup, onValueChange = { worstSetup = it }, label = { Text("Worst Setup") }, singleLine = true, modifier = Modifier.weight(1f))
            }

            Text("Mistake Tags", style = MaterialTheme.typography.titleSmall)
            SelectableTagGrid(
                options = mistakeOptions,
                selected = selectedMistakes,
                onToggle = { tag ->
                    selectedMistakes = if (tag in selectedMistakes) selectedMistakes - tag else selectedMistakes + tag
                }
            )

            OutlinedTextField(value = biggestImprovement, onValueChange = { biggestImprovement = it }, label = { Text("Biggest improvement in this cycle") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = biggestLesson, onValueChange = { biggestLesson = it }, label = { Text("Biggest lesson learned") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = whatToImproveNext, onValueChange = { whatToImproveNext = it }, label = { Text("What to improve on next cycle") }, minLines = 2, modifier = Modifier.fillMaxWidth())

            validationError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = LossRed) }

            Button(
                onClick = {
                    if (!isEditingCompleted && incompleteMonths.isNotEmpty() && !acknowledgeIncomplete) {
                        validationError = "Please confirm finishing the cycle with incomplete months above."
                        return@Button
                    }
                    validationError = null
                    val mWins = manualWinsText.toIntOrNull() ?: 0
                    val mLosses = manualLossesText.toIntOrNull() ?: 0
                    val mBe = manualBeText.toIntOrNull() ?: 0
                    val mPnl = FinanceUtils.parseRupeesToPaise(manualPnlText) ?: 0L
                    val mDd = (FinanceUtils.parseRupeesToPaise(manualDdText) ?: 0L).coerceAtLeast(0L)
                    onSubmit(
                        ruleScore,
                        confidenceScore,
                        focusScore,
                        emotionalScore,
                        selectedMistakes.toList(),
                        bestSetup.trim(),
                        worstSetup.trim(),
                        biggestImprovement.trim(),
                        biggestLesson.trim(),
                        whatToImproveNext.trim(),
                        incompleteReason.trim(),
                        mWins,
                        mLosses,
                        mBe,
                        mPnl,
                        mDd
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_cycle_review_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (isEditingCompleted) "SAVE CHANGES" else "COMPLETE CYCLE #${cycle.cycleNumber}",
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ScoreRatingRow(
    label: String,
    selectedValue: Int,
    tagPrefix: String,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..5).forEach { score ->
                val active = selectedValue == score
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(score) }
                        .testTag("${tagPrefix}_$score"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) TelemetryBlue.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (active) TelemetryBlue else MaterialTheme.colorScheme.outline)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "$score",
                            style = MonoMediumStyle,
                            color = if (active) TelemetryBlue else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
