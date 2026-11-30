package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.LinkedDataSummary
import com.example.data.local.CycleEntity
import com.example.data.local.ScreenshotAnnotation
import com.example.data.local.SettingsEntity
import com.example.data.local.TradeEntity
import com.example.domain.FinanceUtils
import com.example.domain.IstDateUtils
import com.example.media.MediaStoreHelper
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FullscreenImageViewerDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.TerminalCard
import com.example.ui.components.pnlColor
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.TelemetryBlue
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch

private enum class TradeSort(val label: String) {
    RECENT_LOGGED("Newest Logged"),
    HIST_DATE_DESC("Hist. Date ↓"),
    PNL_HIGH("P&L High → Low"),
    PNL_LOW("P&L Low → High"),
    R_HIGH("R-Multiple ↓")
}

@Composable
fun TradesScreen(
    trades: List<TradeEntity>,
    cycles: List<CycleEntity>,
    settings: SettingsEntity,
    mediaStoreHelper: MediaStoreHelper,
    onAddTrade: () -> Unit,
    onEditTrade: (TradeEntity) -> Unit,
    onDuplicateTrade: (TradeEntity) -> Unit,
    onExportFilteredCsv: (Uri, List<TradeEntity>) -> Unit,
    onGetLinkedSummary: suspend (Long) -> LinkedDataSummary,
    onDeleteTrade: (TradeEntity) -> Unit
) {
    val cyclesById = remember(cycles) { cycles.associateBy { it.id } }
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var filterCycleId by remember { mutableStateOf<Long?>(null) }
    var filterMonth by remember { mutableStateOf<String?>(null) }
    var filterHistDate by remember { mutableStateOf<String?>(null) }
    var filterSetup by remember { mutableStateOf<String?>(null) }
    var filterStrategy by remember { mutableStateOf<String?>(null) }
    var filterInstrument by remember { mutableStateOf<String?>(null) }
    var filterOutcome by remember { mutableStateOf<String?>(null) }
    var filterMistake by remember { mutableStateOf<String?>(null) }
    var filterCompliance by remember { mutableStateOf<String?>(null) } // COMPLIANT, VIOLATING
    var filterRBucket by remember { mutableStateOf<String?>(null) } // <0R, 0-2R, >=2R
    var filterGrade by remember { mutableStateOf<String?>(null) }
    var filterScreenshotsOnly by remember { mutableStateOf(false) }
    var sortBy by remember { mutableStateOf(TradeSort.RECENT_LOGGED) }

    var showCycleMenu by remember { mutableStateOf(false) }
    var showMonthMenu by remember { mutableStateOf(false) }
    var showSetupMenu by remember { mutableStateOf(false) }
    var showStrategyMenu by remember { mutableStateOf(false) }
    var showInstMenu by remember { mutableStateOf(false) }
    var showOutcomeMenu by remember { mutableStateOf(false) }
    var showMistakeMenu by remember { mutableStateOf(false) }
    var showCompMenu by remember { mutableStateOf(false) }
    var showRMenu by remember { mutableStateOf(false) }
    var showGradeMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    var pendingDelete by remember { mutableStateOf<Pair<TradeEntity, LinkedDataSummary>?>(null) }
    var previewScreenshot by remember { mutableStateOf<ScreenshotAnnotation?>(null) }

    val availableSetups = remember(trades, settings) { (settings.setups + trades.map { it.setupName }.filter { it.isNotBlank() }).distinct() }
    val availableStrategies = remember(trades, settings) { (settings.strategies + trades.map { it.strategyName }.filter { it.isNotBlank() }).distinct() }
    val availableInstruments = remember(trades, settings) { (settings.instruments + trades.map { it.instrument }.filter { it.isNotBlank() }).distinct() }
    val availableMistakes = remember(trades, settings) { (settings.mistakeTags + trades.flatMap { it.mistakeTags }).distinct() }

    val filteredTrades = remember(
        trades, searchQuery, filterCycleId, filterMonth, filterHistDate, filterSetup, filterStrategy,
        filterInstrument, filterOutcome, filterMistake, filterCompliance, filterRBucket, filterGrade,
        filterScreenshotsOnly, sortBy
    ) {
        val q = searchQuery.trim().lowercase()
        val list = trades.filter { t ->
            val compliant = t.ruleViolations.isEmpty() && t.ruleComplianceFraction() >= 0.99
            val matchComp = when (filterCompliance) {
                "COMPLIANT" -> compliant
                "VIOLATING" -> !compliant
                else -> true
            }
            val r = t.rMultiple
            val matchR = when (filterRBucket) {
                "<0R" -> r != null && r < 0.0
                "0-2R" -> r != null && r >= 0.0 && r < 2.0
                ">=2R" -> r != null && r >= 2.0
                else -> true
            }
            (filterCycleId == null || t.cycleId == filterCycleId) &&
                (filterMonth == null || t.historicalMonth.equals(filterMonth, ignoreCase = true)) &&
                (filterHistDate == null || t.historicalDateIso == filterHistDate) &&
                (filterSetup == null || t.setupName.equals(filterSetup, ignoreCase = true)) &&
                (filterStrategy == null || t.strategyName.equals(filterStrategy, ignoreCase = true)) &&
                (filterInstrument == null || t.instrument.equals(filterInstrument, ignoreCase = true)) &&
                (filterOutcome == null || t.outcome == filterOutcome) &&
                (filterMistake == null || filterMistake in t.mistakeTags) &&
                matchComp && matchR &&
                (filterGrade == null || t.setupGrade == filterGrade) &&
                (!filterScreenshotsOnly || t.screenshotPaths.isNotEmpty()) &&
                (q.isEmpty() ||
                    t.instrument.lowercase().contains(q) ||
                    t.setupName.lowercase().contains(q) ||
                    t.strategyName.lowercase().contains(q) ||
                    t.notes.lowercase().contains(q) ||
                    t.historicalDateIso.lowercase().contains(q) ||
                    t.mistakeTags.any { it.lowercase().contains(q) })
        }
        when (sortBy) {
            TradeSort.RECENT_LOGGED -> list.sortedByDescending { it.createdAtMs }
            TradeSort.HIST_DATE_DESC -> list.sortedByDescending { it.historicalDateIso }
            TradeSort.PNL_HIGH -> list.sortedByDescending { it.netPnlPaise }
            TradeSort.PNL_LOW -> list.sortedBy { it.netPnlPaise }
            TradeSort.R_HIGH -> list.sortedByDescending { it.rMultiple ?: Double.NEGATIVE_INFINITY }
        }
    }

    val exportFilteredCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null) onExportFilteredCsv(uri, filteredTrades) }

    val hasActiveFilters = filterCycleId != null || filterMonth != null || filterHistDate != null ||
        filterSetup != null || filterStrategy != null || filterInstrument != null ||
        filterOutcome != null || filterMistake != null || filterCompliance != null ||
        filterRBucket != null || filterGrade != null || filterScreenshotsOnly || searchQuery.isNotBlank()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search instrument, setup, strategy, notes, date...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("trades_search_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            FilterChip(selected = filterCycleId != null, onClick = { showCycleMenu = true }, label = { Text(filterCycleId?.let { "Cycle #${cyclesById[it]?.cycleNumber ?: it}" } ?: "Cycle") })
                            DropdownMenu(expanded = showCycleMenu, onDismissRequest = { showCycleMenu = false }) {
                                DropdownMenuItem(text = { Text("All Cycles") }, onClick = { filterCycleId = null; showCycleMenu = false })
                                cycles.forEach { c -> DropdownMenuItem(text = { Text("Cycle #${c.cycleNumber}") }, onClick = { filterCycleId = c.id; showCycleMenu = false }) }
                            }
                        }
                        Box {
                            FilterChip(selected = filterMonth != null, onClick = { showMonthMenu = true }, label = { Text(filterMonth ?: "Month") })
                            DropdownMenu(expanded = showMonthMenu, onDismissRequest = { showMonthMenu = false }) {
                                DropdownMenuItem(text = { Text("All Months") }, onClick = { filterMonth = null; showMonthMenu = false })
                                settings.months.forEach { m -> DropdownMenuItem(text = { Text(m) }, onClick = { filterMonth = m; showMonthMenu = false }) }
                            }
                        }
                        Box {
                            FilterChip(selected = filterInstrument != null, onClick = { showInstMenu = true }, label = { Text(filterInstrument ?: "Instrument") })
                            DropdownMenu(expanded = showInstMenu, onDismissRequest = { showInstMenu = false }) {
                                DropdownMenuItem(text = { Text("All Instruments") }, onClick = { filterInstrument = null; showInstMenu = false })
                                availableInstruments.forEach { i -> DropdownMenuItem(text = { Text(i) }, onClick = { filterInstrument = i; showInstMenu = false }) }
                            }
                        }
                        Box {
                            FilterChip(selected = filterStrategy != null, onClick = { showStrategyMenu = true }, label = { Text(filterStrategy ?: "Strategy") })
                            DropdownMenu(expanded = showStrategyMenu, onDismissRequest = { showStrategyMenu = false }) {
                                DropdownMenuItem(text = { Text("All Strategies") }, onClick = { filterStrategy = null; showStrategyMenu = false })
                                availableStrategies.forEach { s -> DropdownMenuItem(text = { Text(s) }, onClick = { filterStrategy = s; showStrategyMenu = false }) }
                            }
                        }
                        Box {
                            FilterChip(selected = filterSetup != null, onClick = { showSetupMenu = true }, label = { Text(filterSetup ?: "Setup") })
                            DropdownMenu(expanded = showSetupMenu, onDismissRequest = { showSetupMenu = false }) {
                                DropdownMenuItem(text = { Text("All Setups") }, onClick = { filterSetup = null; showSetupMenu = false })
                                availableSetups.forEach { s -> DropdownMenuItem(text = { Text(s) }, onClick = { filterSetup = s; showSetupMenu = false }) }
                            }
                        }
                        Box {
                            FilterChip(selected = filterOutcome != null, onClick = { showOutcomeMenu = true }, label = { Text(filterOutcome ?: "Outcome") })
                            DropdownMenu(expanded = showOutcomeMenu, onDismissRequest = { showOutcomeMenu = false }) {
                                DropdownMenuItem(text = { Text("All Outcomes") }, onClick = { filterOutcome = null; showOutcomeMenu = false })
                                listOf("WIN", "LOSS", "BREAKEVEN").forEach { o -> DropdownMenuItem(text = { Text(o) }, onClick = { filterOutcome = o; showOutcomeMenu = false }) }
                            }
                        }
                        Box {
                            FilterChip(selected = filterMistake != null, onClick = { showMistakeMenu = true }, label = { Text(filterMistake ?: "Mistake") })
                            DropdownMenu(expanded = showMistakeMenu, onDismissRequest = { showMistakeMenu = false }) {
                                DropdownMenuItem(text = { Text("All Mistakes") }, onClick = { filterMistake = null; showMistakeMenu = false })
                                availableMistakes.forEach { m -> DropdownMenuItem(text = { Text(m) }, onClick = { filterMistake = m; showMistakeMenu = false }) }
                            }
                        }
                        Box {
                            FilterChip(selected = filterCompliance != null, onClick = { showCompMenu = true }, label = { Text(filterCompliance ?: "Rules") })
                            DropdownMenu(expanded = showCompMenu, onDismissRequest = { showCompMenu = false }) {
                                DropdownMenuItem(text = { Text("All") }, onClick = { filterCompliance = null; showCompMenu = false })
                                DropdownMenuItem(text = { Text("Rule-Compliant") }, onClick = { filterCompliance = "COMPLIANT"; showCompMenu = false })
                                DropdownMenuItem(text = { Text("Rule-Violating") }, onClick = { filterCompliance = "VIOLATING"; showCompMenu = false })
                            }
                        }
                        Box {
                            FilterChip(selected = filterRBucket != null, onClick = { showRMenu = true }, label = { Text(filterRBucket ?: "R-Bucket") })
                            DropdownMenu(expanded = showRMenu, onDismissRequest = { showRMenu = false }) {
                                DropdownMenuItem(text = { Text("All R") }, onClick = { filterRBucket = null; showRMenu = false })
                                listOf("<0R", "0-2R", ">=2R").forEach { b -> DropdownMenuItem(text = { Text(b) }, onClick = { filterRBucket = b; showRMenu = false }) }
                            }
                        }
                        Box {
                            FilterChip(selected = filterGrade != null, onClick = { showGradeMenu = true }, label = { Text(filterGrade ?: "Grade") })
                            DropdownMenu(expanded = showGradeMenu, onDismissRequest = { showGradeMenu = false }) {
                                DropdownMenuItem(text = { Text("All Grades") }, onClick = { filterGrade = null; showGradeMenu = false })
                                listOf("A+", "A", "B", "C").forEach { g -> DropdownMenuItem(text = { Text(g) }, onClick = { filterGrade = g; showGradeMenu = false }) }
                            }
                        }
                        FilterChip(
                            selected = filterScreenshotsOnly,
                            onClick = { filterScreenshotsOnly = !filterScreenshotsOnly },
                            label = { Text("Has Chart") }
                        )
                        Box {
                            FilterChip(selected = sortBy != TradeSort.RECENT_LOGGED, onClick = { showSortMenu = true }, label = { Text("Sort: ${sortBy.label}") })
                            DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                                TradeSort.entries.forEach { s -> DropdownMenuItem(text = { Text(s.label) }, onClick = { sortBy = s; showSortMenu = false }) }
                            }
                        }
                        if (hasActiveFilters) {
                            TextButton(
                                onClick = {
                                    searchQuery = ""; filterCycleId = null; filterMonth = null; filterHistDate = null
                                    filterSetup = null; filterStrategy = null; filterInstrument = null; filterOutcome = null
                                    filterMistake = null; filterCompliance = null; filterRBucket = null; filterGrade = null
                                    filterScreenshotsOnly = false
                                }
                            ) {
                                Text("Clear", color = TelemetryBlue)
                            }
                        }
                    }

                    if (filteredTrades.isNotEmpty()) {
                        val totalNet = filteredTrades.sumOf { it.netPnlPaise }
                        val wins = filteredTrades.count { it.outcome == "WIN" }
                        val wr = wins.toDouble() / filteredTrades.size.toDouble()
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${filteredTrades.size} trades · WR ${FinanceUtils.formatPercent(wr)}",
                                    style = MonoSmallStyle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = FinanceUtils.formatInr(totalNet, showSign = true, currencyCode = settings.currencyCode),
                                        style = MonoSmallStyle,
                                        color = pnlColor(totalNet),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    IconButton(
                                        onClick = { exportFilteredCsvLauncher.launch("trades_filtered_${IstDateUtils.todayIstIso()}.csv") },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = "Export filtered trades CSV", tint = TelemetryBlue, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (filteredTrades.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Default.ShowChart,
                        title = if (trades.isEmpty()) "No Trades Logged Yet" else "No Matching Trades",
                        subtitle = if (trades.isEmpty()) {
                            "Log trades in under 20 seconds with auto-calculated P&L, R-multiple, and rule compliance checks."
                        } else {
                            "Try clearing or adjusting your search and filter chips."
                        },
                        actionLabel = if (trades.isEmpty()) "Log First Trade" else null,
                        onAction = if (trades.isEmpty()) onAddTrade else null
                    )
                }
            } else {
                items(filteredTrades, key = { it.id }) { trade ->
                    val cycleNumber = cyclesById[trade.cycleId]?.cycleNumber
                    TradeListCard(
                        trade = trade,
                        cycleNumber = cycleNumber,
                        settings = settings,
                        mediaStoreHelper = mediaStoreHelper,
                        onEdit = { onEditTrade(trade) },
                        onDuplicate = { onDuplicateTrade(trade) },
                        onFilterByDate = { filterHistDate = if (filterHistDate == trade.historicalDateIso) null else trade.historicalDateIso },
                        onPreviewImage = { ann -> previewScreenshot = ann },
                        onDelete = {
                            scope.launch {
                                val linked = onGetLinkedSummary(trade.id)
                                pendingDelete = trade to linked
                            }
                        }
                    )
                }
            }
        }
    }

    previewScreenshot?.let { ann ->
        val file = remember(ann.path) { runCatching { mediaStoreHelper.resolveFile(ann.path) }.getOrNull() }
        if (file != null && file.exists()) {
            FullscreenImageViewerDialog(
                imageFile = file,
                stage = ann.stage,
                initialCaption = ann.caption,
                onDismiss = { previewScreenshot = null }
            )
        }
    }

    pendingDelete?.let { (trade, linked) ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Trade?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${trade.instrument.ifBlank { "Trade" }} (${trade.direction}) on ${IstDateUtils.formatIsoDisplay(trade.historicalDateIso)} · ${FinanceUtils.formatInr(trade.netPnlPaise, showSign = true, currencyCode = settings.currencyCode)}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (linked.totalLinked > 0) {
                        Text(
                            text = "Linked items: ${linked.linkedJournals} journal entries and ${linked.linkedVoiceNotes} voice notes link to this trade and will be unlinked.",
                            color = WarningAmber,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onDeleteTrade(trade); pendingDelete = null },
                    colors = ButtonDefaults.buttonColors(containerColor = LossRed, contentColor = MaterialTheme.colorScheme.onError)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TradeListCard(
    trade: TradeEntity,
    cycleNumber: Int?,
    settings: SettingsEntity,
    mediaStoreHelper: MediaStoreHelper,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onFilterByDate: () -> Unit,
    onPreviewImage: (ScreenshotAnnotation) -> Unit,
    onDelete: () -> Unit
) {
    val cur = settings.currencyCode
    val outcomeColor = when (trade.outcome) {
        "WIN" -> ProfitGreen
        "LOSS" -> LossRed
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val outcomeBg = outcomeColor.copy(alpha = 0.14f)

    TerminalCard(
        modifier = Modifier.fillMaxWidth().testTag("trade_card_${trade.id}"),
        onClick = onEdit,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(trade.direction, TelemetryBlue, TelemetryBlue.copy(alpha = 0.14f))
                    Text(
                        text = trade.instrument.ifBlank { "Instrument" },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (cycleNumber != null) {
                        Text("C#$cycleNumber", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                    }
                }
                Text(
                    text = "${IstDateUtils.formatIsoDisplay(trade.historicalDateIso)} · Qty ${trade.quantity} · ${trade.timeframe} · ${trade.marketSegment.replace("_", " ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TelemetryBlue,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onFilterByDate)
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = FinanceUtils.formatInr(trade.netPnlPaise, showSign = true, currencyCode = cur),
                    style = MonoMediumStyle,
                    color = pnlColor(trade.netPnlPaise),
                    maxLines = 1,
                    softWrap = false
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = FinanceUtils.formatRMultiple(trade.rMultiple),
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                    StatusPill(trade.outcome, outcomeColor, outcomeBg)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("E: ${FinanceUtils.formatInr(trade.entryPaise, currencyCode = cur)}", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Text("SL: ${FinanceUtils.formatInr(trade.stopPaise, currencyCode = cur)}", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Text("X: ${FinanceUtils.formatInr(trade.exitPaise, currencyCode = cur)}", style = MonoSmallStyle, maxLines = 1)
        }

        if (trade.setupName.isNotBlank() || trade.mistakeTags.isNotEmpty() || trade.ruleViolations.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (trade.setupName.isNotBlank()) {
                    val grade = if (trade.setupGrade.isNotBlank()) " (${trade.setupGrade})" else ""
                    StatusPill("${trade.setupName}$grade", MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.surfaceVariant)
                }
                if (trade.executionType == "IMPULSIVE") {
                    StatusPill("IMPULSIVE", WarningAmber, WarningAmber.copy(alpha = 0.14f))
                }
                if (trade.ruleViolations.isNotEmpty()) {
                    StatusPill("${trade.ruleViolations.size} RULE WARN", WarningAmber, WarningAmber.copy(alpha = 0.14f))
                }
                trade.mistakeTags.take(3).forEach { tag ->
                    StatusPill(tag, WarningAmber, WarningAmber.copy(alpha = 0.14f))
                }
            }
        }

        val anns = remember(trade.id, trade.screenshotPathsJson, trade.screenshotAnnotationsJson) { trade.annotations() }
        if (anns.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                anns.take(3).forEach { ann ->
                    val file = remember(ann.path) { runCatching { mediaStoreHelper.resolveFile(ann.path) }.getOrNull() }
                    if (file != null && file.exists()) {
                        AsyncImage(
                            model = file,
                            contentDescription = "Trade screenshot (${ann.stage})",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onPreviewImage(ann) }
                        )
                    }
                }
                if (anns.size > 3) {
                    Text("+${anns.size - 3}", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.End,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            TextButton(onClick = onDuplicate, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp), tint = TelemetryBlue)
                Spacer(Modifier.width(4.dp))
                Text("Duplicate", color = TelemetryBlue, maxLines = 1, softWrap = false)
            }
            TextButton(onClick = onEdit, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Edit", maxLines = 1, softWrap = false)
            }
            TextButton(onClick = onDelete, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(15.dp), tint = LossRed)
                Spacer(Modifier.width(4.dp))
                Text("Delete", color = LossRed, maxLines = 1, softWrap = false)
            }
        }
    }
}
