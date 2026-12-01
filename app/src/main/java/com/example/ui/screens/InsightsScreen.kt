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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CycleEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.MistakeTagMetaEntity
import com.example.data.local.SettingsEntity
import com.example.data.local.TradeEntity
import com.example.data.local.WeeklyReviewEntity
import com.example.domain.AnalyticsEngine
import com.example.domain.CycleMetrics
import com.example.domain.DashboardFilter
import com.example.domain.FinanceUtils
import com.example.domain.GroupPerfMetric
import com.example.domain.IstDateUtils
import com.example.domain.MistakeTrend
import com.example.domain.SetupRankBy
import com.example.ui.components.AdaptiveMetricRow
import com.example.ui.components.CalendarHeatmapGrid
import com.example.ui.components.ChartBarPoint
import com.example.ui.components.ModeScopeBar
import com.example.ui.components.MonteCarloFanChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TerminalBarChart
import com.example.ui.components.TerminalCard
import com.example.ui.components.TerminalLineChart
import com.example.ui.components.pnlColor
import com.example.ui.components.rColor
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.SignalBlue
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.WarningAmber
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InsightsScreen(
    cycles: List<CycleEntity>,
    trades: List<TradeEntity>,
    journals: List<JournalEntryEntity>,
    mistakeTagMeta: List<MistakeTagMetaEntity>,
    weeklyReviews: List<WeeklyReviewEntity>,
    cycleMetricsMap: Map<Long, CycleMetrics>,
    settings: SettingsEntity,
    onSaveMistakeMeta: (MistakeTagMetaEntity) -> Unit,
    onGenerateWeeklyReview: () -> Unit
) {
    val cur = settings.currencyCode
    var scopeMode by remember { mutableStateOf("ALL") } // ALL, LIVE, PAPER, BACKTEST
    var dateFrom by remember { mutableStateOf("") }
    var dateTo by remember { mutableStateOf("") }
    var subTab by remember { mutableIntStateOf(0) } // 0=R & Equity, 1=Monte Carlo & Calendar, 2=Compare & Replay, 3=Setups, Mistakes & Discipline
    var heatmapUseLogged by remember { mutableStateOf(false) }
    var mcSeed by remember { mutableLongStateOf(42L) }

    val cyclesAsc = remember(cycles) { cycles.sortedBy { it.cycleNumber } }
    val completedAsc = remember(cyclesAsc) { cyclesAsc.filter { it.isCompleted } }

    val scopedTrades = remember(trades, scopeMode, dateFrom, dateTo) {
        AnalyticsEngine.filterTrades(
            trades,
            DashboardFilter(
                tradeMode = if (scopeMode == "ALL") null else scopeMode,
                dateFromIso = dateFrom.trim().takeIf { IstDateUtils.isValidIsoDate(it) },
                dateToIso = dateTo.trim().takeIf { IstDateUtils.isValidIsoDate(it) }
            )
        )
    }

    val scopedSnapshot = remember(settings, cycles, scopedTrades, journals, scopeMode) {
        AnalyticsEngine.computeHomeSnapshot(
            settings = settings,
            cycles = cycles,
            trades = scopedTrades,
            journals = journals,
            filter = DashboardFilter(tradeMode = null) // scopedTrades already filtered; computeHomeSnapshot checks filter
        ).let {
            // Recompute cleanly with explicit scopedTrades
            AnalyticsEngine.computeHomeSnapshot(
                settings = settings.copy(dashboardScope = if (scopeMode == "ALL") settings.dashboardScope else scopeMode),
                cycles = cycles,
                trades = scopedTrades,
                journals = journals,
                filter = DashboardFilter(tradeMode = if (scopeMode == "ALL") "ALL_EXPLICIT" else scopeMode)
            )
        }
    }

    // R-First Summary Metrics calculated strictly from scopedTrades
    val closedTrades = remember(scopedTrades) { scopedTrades.filter { it.isClosed } }
    val closedWins = remember(closedTrades) { closedTrades.count { it.outcome == TradeEntity.OUTCOME_WIN } }
    val closedRs = remember(closedTrades) { closedTrades.mapNotNull { it.rMultiple } }
    val winRate = remember(closedTrades, closedWins) {
        if (closedTrades.isNotEmpty()) closedWins.toDouble() / closedTrades.size.toDouble() else null
    }
    val rCurvePoints = remember(cyclesAsc, scopedTrades) {
        AnalyticsEngine.computeRCurve(cyclesAsc, scopedTrades).map { pt ->
            ChartBarPoint(pt.label, pt.cumulativeR, FinanceUtils.formatRMultiple(pt.cumulativeR))
        }
    }
    val rDistPoints = remember(scopedTrades) {
        AnalyticsEngine.computeRDistribution(scopedTrades).map { bin ->
            ChartBarPoint(bin.label, bin.count.toDouble(), "${bin.count} trades")
        }
    }

    val equityCurve = remember(cyclesAsc, scopedTrades) {
        AnalyticsEngine.computeEquityCurve(cyclesAsc, scopedTrades)
    }
    val equityPoints = remember(equityCurve, cur) {
        equityCurve.map { pt ->
            ChartBarPoint(pt.label, pt.cumulativePnlPaise / 100.0, FinanceUtils.formatInr(pt.cumulativePnlPaise, showSign = true, currencyCode = cur))
        }
    }
    val drawdownPoints = remember(equityCurve, cur) {
        equityCurve.map { pt ->
            ChartBarPoint(pt.label, -pt.drawdownPaise / 100.0, FinanceUtils.formatInr(-pt.drawdownPaise, showSign = true, currencyCode = cur))
        }
    }

    var selectedSingleCycleId by remember(cyclesAsc) { mutableStateOf(cyclesAsc.lastOrNull()?.id) }
    var showSingleCycleMenu by remember { mutableStateOf(false) }
    val singleCycleObj = remember(cyclesAsc, selectedSingleCycleId) { cyclesAsc.firstOrNull { it.id == selectedSingleCycleId } }
    val singleCycleRPoints = remember(selectedSingleCycleId, scopedTrades, cyclesAsc) {
        val cTrades = scopedTrades.filter { it.cycleId == selectedSingleCycleId }
        AnalyticsEngine.computeRCurve(listOfNotNull(singleCycleObj), cTrades).map { pt ->
            ChartBarPoint(pt.label, pt.cumulativeR, FinanceUtils.formatRMultiple(pt.cumulativeR))
        }
    }

    val rPerCyclePoints = remember(cyclesAsc, cycleMetricsMap) {
        cyclesAsc.mapNotNull { c ->
            val r = cycleMetricsMap[c.id]?.totalR ?: return@mapNotNull null
            ChartBarPoint("C${c.cycleNumber}", r, FinanceUtils.formatRMultiple(r))
        }
    }
    val avgRPoints = remember(cyclesAsc, cycleMetricsMap) {
        cyclesAsc.mapNotNull { c ->
            val r = cycleMetricsMap[c.id]?.avgR ?: return@mapNotNull null
            ChartBarPoint("C${c.cycleNumber}", r, FinanceUtils.formatRMultiple(r))
        }
    }
    val pnlPoints = remember(cyclesAsc, cycleMetricsMap, cur) {
        cyclesAsc.mapNotNull { c ->
            val net = cycleMetricsMap[c.id]?.netPnlPaise ?: return@mapNotNull null
            ChartBarPoint("C${c.cycleNumber}", net / 100.0, FinanceUtils.formatInr(net, showSign = true, currencyCode = cur))
        }
    }
    val winRatePoints = remember(cyclesAsc, cycleMetricsMap) {
        cyclesAsc.mapNotNull { c ->
            val wr = cycleMetricsMap[c.id]?.winRate ?: return@mapNotNull null
            ChartBarPoint("C${c.cycleNumber}", wr * 100.0, FinanceUtils.formatPercent(wr))
        }
    }
    val ruleScorePoints = remember(completedAsc) {
        completedAsc.mapNotNull { c ->
            val rs = c.ruleScore ?: return@mapNotNull null
            ChartBarPoint("C${c.cycleNumber}", rs.toDouble(), "$rs/5")
        }
    }

    val calendarCells = remember(scopedTrades, heatmapUseLogged) {
        AnalyticsEngine.computeCalendarHeatmap(scopedTrades, useLoggedDate = heatmapUseLogged)
    }
    val monteCarlo = remember(closedRs, mcSeed) {
        AnalyticsEngine.runMonteCarloBootstrap(rValues = closedRs, seed = mcSeed, iterations = 250)
    }

    val monthlyPerf = remember(scopedTrades, settings.months) {
        AnalyticsEngine.computeMonthlyPerformance(scopedTrades, settings.months)
    }
    val mistakeStats = remember(cyclesAsc, scopedTrades) {
        AnalyticsEngine.computeMistakeStats(cyclesAsc, scopedTrades)
    }
    var setupRankBy by remember { mutableStateOf(SetupRankBy.AVG_R) }
    val setupStats = remember(scopedTrades, setupRankBy) {
        AnalyticsEngine.computeSetupStats(scopedTrades, setupRankBy)
    }
    val discipline = remember(scopedTrades) { AnalyticsEngine.computeDisciplineAnalytics(scopedTrades) }
    val baselineRows = remember(cyclesAsc, scopedTrades) { AnalyticsEngine.computeBaselineComparisons(cyclesAsc, scopedTrades) }
    val repeatedGroups = remember(cyclesAsc, scopedTrades) { AnalyticsEngine.computeRepeatedReplayGroups(cyclesAsc, scopedTrades) }

    var comparedCycleIds by remember(cyclesAsc) { mutableStateOf(cyclesAsc.takeLast(2).map { it.id }.toSet()) }
    var editingMistakeMeta by remember { mutableStateOf<MistakeTagMetaEntity?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 840.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModeScopeBar(
                        selectedScope = scopeMode,
                        onSelectScope = { scopeMode = it },
                        includeAll = true
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = dateFrom,
                            onValueChange = { dateFrom = it },
                            label = { Text("From YYYY-MM-DD", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = dateTo,
                            onValueChange = { dateTo = it },
                            label = { Text("To YYYY-MM-DD", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        if (dateFrom.isNotBlank() || dateTo.isNotBlank()) {
                            TextButton(onClick = { dateFrom = ""; dateTo = "" }) {
                                Text("Clear", color = LavenderAccent)
                            }
                        }
                    }
                }
            }

            // Statistical honesty disclaimer
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = SignalBlue.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, SignalBlue.copy(alpha = 0.4f))
                ) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.Info, contentDescription = "Practice results note", tint = SignalBlue, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (scopeMode == TradeEntity.MODE_BACKTEST) {
                                "Repeated replays of the same historical dataset track execution consistency & rule discipline — not statistical proof on unseen data."
                            } else {
                                "Metrics shown strictly reflect logged trades in selected scope (${scopedTrades.size} total, ${closedTrades.size} closed). Missing values appear as N/A or —."
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // Sub-tab selector
            item {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("R & Equity Curves", "Monte Carlo & Calendar", "Compare & Replay", "Setups & Discipline").forEachIndexed { idx, label ->
                        val active = subTab == idx
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { subTab = idx }
                                .testTag("insights_subtab_$idx"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            when (subTab) {
                0 -> {
                    item {
                        val totalR = if (closedRs.isNotEmpty()) closedRs.sum() else null
                        val avgR = if (closedRs.isNotEmpty()) closedRs.average() else null
                        val maeAvg = scopedTrades.mapNotNull { it.maeR }.takeIf { it.isNotEmpty() }?.average()
                        val mfeAvg = scopedTrades.mapNotNull { it.mfeR }.takeIf { it.isNotEmpty() }?.average()
                        val moneyTrades = closedTrades.mapNotNull { it.netPnlPaise }
                        val netMoney = if (moneyTrades.isNotEmpty()) moneyTrades.sum() else null

                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader("R-First Performance Summary", "$scopeMode · ${closedTrades.size} closed / ${scopedTrades.size} total")
                            Spacer(Modifier.height(10.dp))
                            AdaptiveMetricRow(
                                items = listOf(
                                    Triple("Total R", FinanceUtils.formatRMultiple(totalR), rColor(totalR)),
                                    Triple("Avg R", FinanceUtils.formatRMultiple(avgR), rColor(avgR)),
                                    Triple("Win Rate", FinanceUtils.formatPercent(winRate), SignalBlue),
                                    Triple("Net Money", FinanceUtils.formatMoneyOrDash(netMoney, showSign = true, currencyCode = cur), netMoney?.let { pnlColor(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant)
                                )
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "MAE Avg: ${FinanceUtils.formatRMultiple(maeAvg)} · MFE Avg: ${FinanceUtils.formatRMultiple(mfeAvg)} · Monetary coverage: ${moneyTrades.size}/${closedTrades.size} closed trades",
                                style = MonoSmallStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader("Cumulative R Curve", if (rCurvePoints.isEmpty()) "N/A" else "${rCurvePoints.size} closed R trades")
                            Spacer(Modifier.height(10.dp))
                            TerminalLineChart(points = rCurvePoints, pnlDynamicColor = true, chartDescription = "Cumulative R Curve")
                        }
                    }

                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader("R-Multiple Distribution", if (rDistPoints.isEmpty()) "N/A" else "Realized R outcome buckets")
                            Spacer(Modifier.height(10.dp))
                            TerminalBarChart(points = rDistPoints, barColor = VioletPrimary, fixedMin = 0.0, chartDescription = "R Distribution")
                        }
                    }

                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            val moneyCoverageCount = closedTrades.count { it.netPnlPaise != null }
                            SectionHeader(
                                title = "Monetary Equity Curve ($cur)",
                                subtitle = if (equityPoints.isEmpty()) "N/A — no monetary P&L logged" else "Based on $moneyCoverageCount / ${closedTrades.size} closed trades with monetary values"
                            )
                            Spacer(Modifier.height(10.dp))
                            TerminalLineChart(points = equityPoints, pnlDynamicColor = true, chartDescription = "Monetary Equity Curve")
                            if (drawdownPoints.isNotEmpty()) {
                                Spacer(Modifier.height(12.dp))
                                SectionHeader("Monetary Drawdown ($cur)")
                                Spacer(Modifier.height(6.dp))
                                TerminalLineChart(points = drawdownPoints, lineColor = LossRed, chartDescription = "Drawdown Curve")
                            }
                        }
                    }

                    if (scopeMode == "ALL" || scopeMode == TradeEntity.MODE_BACKTEST) {
                        item {
                            TerminalCard(modifier = Modifier.fillMaxWidth()) {
                                SectionHeader(
                                    title = "Single-Cycle R Curve",
                                    subtitle = singleCycleObj?.let { "Cycle #${it.cycleNumber}" } ?: "N/A",
                                    trailing = {
                                        Box {
                                            TextButton(onClick = { showSingleCycleMenu = true }) {
                                                Text(singleCycleObj?.let { "C#${it.cycleNumber}" } ?: "Select", color = SignalBlue)
                                            }
                                            DropdownMenu(expanded = showSingleCycleMenu, onDismissRequest = { showSingleCycleMenu = false }) {
                                                cyclesAsc.forEach { c ->
                                                    DropdownMenuItem(text = { Text("Cycle #${c.cycleNumber}") }, onClick = { selectedSingleCycleId = c.id; showSingleCycleMenu = false })
                                                }
                                            }
                                        }
                                    }
                                )
                                Spacer(Modifier.height(10.dp))
                                TerminalLineChart(points = singleCycleRPoints, pnlDynamicColor = true, chartDescription = "Single Cycle R Curve")
                            }
                        }

                        item {
                            TerminalCard(modifier = Modifier.fillMaxWidth()) {
                                SectionHeader("Cycle Total R & Avg R", if (rPerCyclePoints.isEmpty()) "N/A" else "Cumulative & mean R per cycle")
                                Spacer(Modifier.height(10.dp))
                                TerminalBarChart(points = rPerCyclePoints, usePnlColors = true, chartDescription = "Total R per Cycle")
                                Spacer(Modifier.height(10.dp))
                                TerminalBarChart(points = avgRPoints, usePnlColors = true, chartDescription = "Avg R per Cycle")
                            }
                        }

                        if (pnlPoints.isNotEmpty() || winRatePoints.isNotEmpty() || ruleScorePoints.isNotEmpty()) {
                            item {
                                TerminalCard(modifier = Modifier.fillMaxWidth()) {
                                    SectionHeader("Cycle Net P&L, Win Rate & Rule Score")
                                    Spacer(Modifier.height(10.dp))
                                    if (pnlPoints.isNotEmpty()) {
                                        TerminalBarChart(points = pnlPoints, usePnlColors = true, chartDescription = "Net P&L per Cycle")
                                        Spacer(Modifier.height(10.dp))
                                    }
                                    if (winRatePoints.isNotEmpty()) {
                                        TerminalLineChart(points = winRatePoints, lineColor = SignalBlue, fixedMin = 0.0, fixedMax = 100.0)
                                        Spacer(Modifier.height(10.dp))
                                    }
                                    if (ruleScorePoints.isNotEmpty()) {
                                        TerminalBarChart(points = ruleScorePoints, barColor = MaterialTheme.colorScheme.primary, fixedMin = 0.0, fixedMax = 5.0)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader("Performance by Historical Month", if (monthlyPerf.isEmpty()) "N/A" else "${monthlyPerf.size} month(s)")
                            Spacer(Modifier.height(8.dp))
                            if (monthlyPerf.isEmpty()) {
                                Text("N/A", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    monthlyPerf.forEach { mp ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${mp.month} (${mp.tradeCount})", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(
                                                    "WR ${FinanceUtils.formatPercent(mp.winRate)} · Total ${FinanceUtils.formatRMultiple(mp.totalR)} · Avg ${FinanceUtils.formatRMultiple(mp.avgR)}",
                                                    style = MonoSmallStyle,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = FinanceUtils.formatMoneyOrDash(mp.netPnlPaise, showSign = true, currencyCode = cur),
                                                style = MonoSmallStyle,
                                                color = mp.netPnlPaise?.let { pnlColor(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader(
                                title = "Monte Carlo Bootstrap Simulation",
                                subtitle = "Requires >= 15 real closed R outcomes (no simulated trades)"
                            )
                            Spacer(Modifier.height(10.dp))
                            if (!monteCarlo.eligible) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = WarningAmber.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f))
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Monte Carlo Locked (${monteCarlo.sampleSize} / ${monteCarlo.minRequiredSample} closed R trades)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = WarningAmber
                                        )
                                        Text(
                                            text = "Log at least 15 closed trades with realized R-multiples in this scope to run deterministic 250-run resampling.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf(42L, 101L, 777L).forEach { seedVal ->
                                        FilterChip(
                                            selected = mcSeed == seedVal,
                                            onClick = { mcSeed = seedVal },
                                            label = { Text("Seed $seedVal") }
                                        )
                                    }
                                    OutlinedButton(onClick = { mcSeed += 1L }, contentPadding = PaddingValues(horizontal = 10.dp)) {
                                        Text("Reseed (${mcSeed})")
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                AdaptiveMetricRow(
                                    items = listOf(
                                        Triple("P10 Terminal", FinanceUtils.formatRMultiple(monteCarlo.p10TerminalR), LossRed),
                                        Triple("Median (P50)", FinanceUtils.formatRMultiple(monteCarlo.medianTerminalR), LavenderAccent),
                                        Triple("P90 Terminal", FinanceUtils.formatRMultiple(monteCarlo.p90TerminalR), ProfitGreen),
                                        Triple("P95 Max DD", FinanceUtils.formatRMultiple(monteCarlo.p95MaxDrawdownR?.let { -it }), WarningAmber)
                                    )
                                )
                                Spacer(Modifier.height(10.dp))
                                MonteCarloFanChart(result = monteCarlo)
                                Spacer(Modifier.height(8.dp))
                                Text(monteCarlo.caveat, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader(
                                title = "Session Calendar Heatmap",
                                subtitle = "Tap a day cell to inspect trade count, R & P&L",
                                trailing = {
                                    FilterChip(
                                        selected = heatmapUseLogged,
                                        onClick = { heatmapUseLogged = !heatmapUseLogged },
                                        label = { Text(if (heatmapUseLogged) "Logged Date" else "Trade Date", maxLines = 1, softWrap = false) }
                                    )
                                }
                            )
                            Spacer(Modifier.height(10.dp))
                            CalendarHeatmapGrid(cells = calendarCells, currencyCode = cur)
                        }
                    }
                }

                2 -> {
                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader("Compare 2+ Cycles Side by Side")
                            Spacer(Modifier.height(10.dp))
                            if (cyclesAsc.size < 2) {
                                Text("Log at least 2 cycles to compare metrics side by side.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    cyclesAsc.forEach { c ->
                                        val selected = c.id in comparedCycleIds
                                        FilterChip(
                                            selected = selected,
                                            onClick = { comparedCycleIds = if (selected) comparedCycleIds - c.id else comparedCycleIds + c.id },
                                            label = { Text("Cycle #${c.cycleNumber}") }
                                        )
                                    }
                                }
                                val selectedList = cyclesAsc.filter { it.id in comparedCycleIds }
                                Spacer(Modifier.height(10.dp))
                                if (selectedList.size < 2) {
                                    Text("Select at least 2 cycles above.", style = MaterialTheme.typography.bodySmall, color = WarningAmber)
                                } else {
                                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        selectedList.forEach { c ->
                                            val m = cycleMetricsMap[c.id]
                                            Surface(
                                                modifier = Modifier.width(178.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                            ) {
                                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text("Cycle #${c.cycleNumber}", style = MaterialTheme.typography.titleMedium, color = SignalBlue)
                                                    HorizontalDivider()
                                                    CompareRow("Total R", FinanceUtils.formatRMultiple(m?.totalR), rColor(m?.totalR))
                                                    CompareRow("Avg R", FinanceUtils.formatRMultiple(m?.avgR), rColor(m?.avgR))
                                                    CompareRow("Net P&L", FinanceUtils.formatMoneyOrDash(m?.netPnlPaise, showSign = true, currencyCode = cur), m?.netPnlPaise?.let { pnlColor(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant)
                                                    CompareRow("Trades", m?.tradeCount?.toString() ?: "0")
                                                    CompareRow("Win Rate", FinanceUtils.formatPercent(m?.winRate))
                                                    CompareRow("PF", FinanceUtils.formatProfitFactor(m?.rProfitFactor ?: m?.profitFactor))
                                                    CompareRow("Max DD (R)", FinanceUtils.formatRMultiple(m?.maxDrawdownR?.let { -it }))
                                                    CompareRow("Compliance", m?.disciplineCompliancePct?.let { String.format(Locale.US, "%.0f%%", it) } ?: "N/A", SignalBlue)
                                                    CompareRow("Rule Score", c.ruleScore?.let { "$it/5" } ?: "N/A", SignalBlue)
                                                    CompareRow("Time", IstDateUtils.formatDurationCompact(c.elapsedActiveMs()))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader("Baseline & Progression Comparisons", "Cycle 1 vs Latest · First Half vs Second Half")
                            Spacer(Modifier.height(10.dp))
                            if (baselineRows.isEmpty()) {
                                Text("Complete at least 2 cycles to unlock baseline progression comparisons.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    baselineRows.forEach { row ->
                                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(row.title, style = MaterialTheme.typography.titleSmall, color = SignalBlue)
                                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(row.leftLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text("${FinanceUtils.formatRMultiple(row.leftTotalR)} · ${FinanceUtils.formatMoneyOrDash(row.leftNetPnlPaise, showSign = true, currencyCode = cur)}", style = MonoSmallStyle, color = rColor(row.leftTotalR), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text("WR ${FinanceUtils.formatPercent(row.leftWinRate)} · Rule ${FinanceUtils.formatScore(row.leftRuleScore)}", style = MonoSmallStyle, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                    }
                                                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                                        Text(row.rightLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text("${FinanceUtils.formatRMultiple(row.rightTotalR)} · ${FinanceUtils.formatMoneyOrDash(row.rightNetPnlPaise, showSign = true, currencyCode = cur)}", style = MonoSmallStyle, color = rColor(row.rightTotalR), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text("WR ${FinanceUtils.formatPercent(row.rightWinRate)} · Rule ${FinanceUtils.formatScore(row.rightRuleScore)}", style = MonoSmallStyle, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader("Repeated Replay Familiarity Comparison", "Same historical date + instrument across cycles")
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Note: Improved results on repeated historical dates partly reflect chart familiarity, not only out-of-sample strategy edge.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarningAmber
                            )
                            Spacer(Modifier.height(8.dp))
                            if (repeatedGroups.isEmpty()) {
                                Text("Log Backtest trades on the same historical date across 2+ cycles to compare repeated decisions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    repeatedGroups.forEach { grp ->
                                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text("${IstDateUtils.formatIsoDisplay(grp.historicalDateIso)} · ${grp.instrument}", style = MaterialTheme.typography.titleSmall)
                                                grp.observations.forEach { obs ->
                                                    val t = obs.trade
                                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            text = "C#${obs.cycleNumber}: ${t.direction} ${t.setupName.ifBlank { "Trade" }}",
                                                            style = MonoSmallStyle,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Text(
                                                            text = "${FinanceUtils.formatRMultiple(t.rMultiple)} (${FinanceUtils.formatMoneyOrDash(t.netPnlPaise, showSign = true, currencyCode = cur)})",
                                                            style = MonoSmallStyle,
                                                            color = rColor(t.rMultiple),
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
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

                3 -> {
                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader("Setup Performance Ranking")
                            Spacer(Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SetupRankBy.entries.forEach { r ->
                                    FilterChip(
                                        selected = setupRankBy == r,
                                        onClick = { setupRankBy = r },
                                        label = { Text(r.name.replace("_", " ")) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            if (setupStats.isEmpty()) {
                                Text("N/A — log trades with setup names to rank Avg R, Total R, and Win Rate.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    setupStats.forEachIndexed { idx, st ->
                                        if (idx > 0) HorizontalDivider()
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "${st.setupName} (${st.tradeCount})",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (st.lowSampleWarning) {
                                                    StatusPill("LOW SAMPLE (<10)", WarningAmber, WarningAmber.copy(alpha = 0.14f))
                                                }
                                            }
                                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                                val expText = st.expectancyPaise?.let { FinanceUtils.formatInr(it, showSign = true, currencyCode = cur) } ?: "—"
                                                val expColor = st.expectancyPaise?.let { pnlColor(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant
                                                if (maxWidth < 380.dp) {
                                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                            MiniStat("WR", FinanceUtils.formatPercent(st.winRate), modifier = Modifier.weight(1f))
                                                            MiniStat("Total R", FinanceUtils.formatRMultiple(st.totalR), rColor(st.totalR), modifier = Modifier.weight(1f))
                                                        }
                                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                            MiniStat("Avg R", FinanceUtils.formatRMultiple(st.avgR), rColor(st.avgR), modifier = Modifier.weight(1f))
                                                            MiniStat("Exp.", expText, expColor, modifier = Modifier.weight(1f))
                                                        }
                                                    }
                                                } else {
                                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        MiniStat("WR", FinanceUtils.formatPercent(st.winRate), modifier = Modifier.weight(1f))
                                                        MiniStat("Total R", FinanceUtils.formatRMultiple(st.totalR), rColor(st.totalR), modifier = Modifier.weight(1f))
                                                        MiniStat("Avg R", FinanceUtils.formatRMultiple(st.avgR), rColor(st.avgR), modifier = Modifier.weight(1f))
                                                        MiniStat("Exp.", expText, expColor, modifier = Modifier.weight(1.2f))
                                                    }
                                                }
                                            }
                                            Text(
                                                "Rule Adherence ${st.ruleAdherencePct?.let { String.format(Locale.US, "%.0f%%", it) } ?: "N/A"} · Top Mistake: ${st.mostFrequentMistake ?: "None"} · Grade: ${st.avgQualityGrade ?: "N/A"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader("Discipline & Rule Adherence Intelligence", "Compliant wins/losses vs Rule-violating execution")
                            Spacer(Modifier.height(10.dp))
                            if (scopedTrades.isEmpty()) {
                                Text("N/A — log trades to compare rule-compliant vs rule-violating results.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Compliant: ${discipline.compliantWins}W / ${discipline.compliantLosses}L · Violating: ${discipline.violatingWins}W / ${discipline.violatingLosses}L · Unassessed: ${discipline.unassessedOrNa.tradeCount} · Critical Fails: ${discipline.criticalViolationsCount}",
                                        style = MonoSmallStyle,
                                        color = LavenderAccent
                                    )
                                    GroupPairCard(discipline.ruleCompliant, discipline.ruleViolating, cur)
                                    GroupPairCard(discipline.aPlusSetups, discipline.lowerQualitySetups, cur)
                                    GroupPairCard(discipline.plannedTrades, discipline.impulsiveTrades, cur)
                                    GroupPairCard(discipline.firstTradeOfDay, discipline.additionalTradesOfDay, cur)
                                    GroupPairCard(discipline.killSwitchRespected, discipline.killSwitchViolated, cur)
                                }
                            }
                        }
                    }

                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader(
                                title = "Mistake Intelligence",
                                subtitle = if (mistakeStats.isEmpty()) "No tagged mistakes yet (N/A)" else "${scopedTrades.size} trades · tap to edit action plan",
                                trailing = {
                                    IconButton(onClick = { editingMistakeMeta = MistakeTagMetaEntity(name = "") }) {
                                        Icon(Icons.Default.Add, contentDescription = "Add custom mistake tag", tint = SignalBlue)
                                    }
                                }
                            )
                            Spacer(Modifier.height(8.dp))
                            if (mistakeStats.isEmpty()) {
                                Text("N/A — tag mistakes on logged trades to inspect cost, frequency, and trend.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                val metaByName = mistakeTagMeta.associateBy { it.name }
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    mistakeStats.forEachIndexed { idx, ms ->
                                        if (idx > 0) HorizontalDivider()
                                        val meta = metaByName[ms.tag]
                                        Column(
                                            modifier = Modifier.fillMaxWidth().clickable {
                                                editingMistakeMeta = meta ?: MistakeTagMetaEntity(name = ms.tag)
                                            },
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(ms.tag, style = MaterialTheme.typography.titleSmall)
                                                    Text(
                                                        "${ms.count} trades (${FinanceUtils.formatPercent(ms.percentOfTrades)}) · Total ${FinanceUtils.formatRMultiple(ms.associatedR)} · Avg ${FinanceUtils.formatRMultiple(ms.avgR)}",
                                                        style = MonoSmallStyle,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(
                                                        text = FinanceUtils.formatMoneyOrDash(ms.associatedPnlPaise, showSign = true, currencyCode = cur),
                                                        style = MonoSmallStyle,
                                                        color = ms.associatedPnlPaise?.let { pnlColor(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    val (tl, tc) = when (ms.trend) {
                                                        MistakeTrend.IMPROVING -> "IMPROVING" to MaterialTheme.colorScheme.primary
                                                        MistakeTrend.WORSENING -> "WORSENING" to WarningAmber
                                                        MistakeTrend.FLAT -> "FLAT" to MaterialTheme.colorScheme.onSurfaceVariant
                                                        MistakeTrend.NA -> "TREND N/A" to MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                    StatusPill(tl, tc, tc.copy(alpha = 0.14f))
                                                }
                                            }
                                            if (meta != null && meta.actionPlan.isNotBlank()) {
                                                Text("Action Plan (${meta.severity}): ${meta.actionPlan}", style = MaterialTheme.typography.bodySmall, color = SignalBlue)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader(
                                title = "Offline Rule-Based Weekly Review",
                                subtitle = "100% deterministic local summary",
                                trailing = {
                                    OutlinedButton(
                                        onClick = onGenerateWeeklyReview,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Generate", maxLines = 1, softWrap = false)
                                    }
                                }
                            )
                            Spacer(Modifier.height(10.dp))
                            if (weeklyReviews.isEmpty()) {
                                Text("Tap Generate to create this week's rule-based performance & training review.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    weeklyReviews.take(4).forEach { wr ->
                                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text("${wr.weekStartIso} → ${wr.weekEndIso}", style = MaterialTheme.typography.titleSmall, color = SignalBlue)
                                                Text(wr.summaryText, style = MaterialTheme.typography.bodySmall)
                                                Text("Focus: ${wr.nextWeekFocus}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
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
    }

    editingMistakeMeta?.let { meta ->
        MistakeMetaEditorDialog(
            initial = meta,
            onSave = { updated ->
                onSaveMistakeMeta(updated)
                editingMistakeMeta = null
            },
            onDismiss = { editingMistakeMeta = null }
        )
    }
}

@Composable
private fun CompareRow(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MonoSmallStyle, color = valueColor)
    }
}

@Composable
private fun MiniStat(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, style = MonoSmallStyle, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun GroupPairCard(left: GroupPerfMetric, right: GroupPerfMetric, currencyCode: String) {
    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${left.label} (${left.tradeCount})", style = MaterialTheme.typography.labelMedium, color = SignalBlue, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("WR ${FinanceUtils.formatPercent(left.winRate)} · Avg ${FinanceUtils.formatRMultiple(left.avgR)}", style = MonoSmallStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "R: ${FinanceUtils.formatRMultiple(left.totalR)} · ${FinanceUtils.formatMoneyOrDash(left.netPnlPaise, showSign = true, currencyCode = currencyCode)}",
                    style = MonoSmallStyle,
                    color = rColor(left.totalR),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text("${right.label} (${right.tradeCount})", style = MaterialTheme.typography.labelMedium, color = WarningAmber, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("WR ${FinanceUtils.formatPercent(right.winRate)} · Avg ${FinanceUtils.formatRMultiple(right.avgR)}", style = MonoSmallStyle, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End)
                Text(
                    text = "R: ${FinanceUtils.formatRMultiple(right.totalR)} · ${FinanceUtils.formatMoneyOrDash(right.netPnlPaise, showSign = true, currencyCode = currencyCode)}",
                    style = MonoSmallStyle,
                    color = rColor(right.totalR),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

@Composable
private fun MistakeMetaEditorDialog(
    initial: MistakeTagMetaEntity,
    onSave: (MistakeTagMetaEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var category by remember { mutableStateOf(initial.category) }
    val severityOptions = remember { listOf("LOW", "MEDIUM", "HIGH", "CRITICAL") }
    var severity by remember {
        mutableStateOf(
            initial.severity.uppercase().takeIf { it in severityOptions } ?: "MEDIUM"
        )
    }
    var actionPlan by remember { mutableStateOf(initial.actionPlan) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.name.isBlank()) "New Mistake Tag" else "Mistake Intelligence") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Tag Name") }, enabled = initial.name.isBlank(), singleLine = true)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category (Behavioral/Technical/Risk)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    severityOptions.forEach { s ->
                        FilterChip(selected = severity == s, onClick = { severity = s }, label = { Text(s) })
                    }
                }
                OutlinedTextField(value = actionPlan, onValueChange = { actionPlan = it }, label = { Text("Corrective Action Plan") }, minLines = 2)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(initial.copy(name = name.trim(), category = category.trim(), severity = severity, actionPlan = actionPlan.trim())) },
                enabled = name.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
