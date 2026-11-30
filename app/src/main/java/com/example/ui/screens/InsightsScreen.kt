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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.domain.FinanceUtils
import com.example.domain.GroupPerfMetric
import com.example.domain.IstDateUtils
import com.example.domain.MistakeTrend
import com.example.domain.SetupRankBy
import com.example.ui.components.ChartBarPoint
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TerminalBarChart
import com.example.ui.components.TerminalCard
import com.example.ui.components.TerminalLineChart
import com.example.ui.components.pnlColor
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.TelemetryBlue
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
    var subTab by remember { mutableIntStateOf(0) } // 0=Charts, 1=Compare & Replay, 2=Mistakes, 3=Setups & Discipline
    val cyclesAsc = remember(cycles) { cycles.sortedBy { it.cycleNumber } }
    val completedAsc = remember(cyclesAsc) { cyclesAsc.filter { it.isCompleted } }

    // Chart datasets
    val equityPoints = remember(cyclesAsc, trades, cur) {
        AnalyticsEngine.computeEquityCurve(cyclesAsc, trades).map { pt ->
            ChartBarPoint(pt.label, pt.cumulativePnlPaise / 100.0, FinanceUtils.formatInr(pt.cumulativePnlPaise, showSign = true, currencyCode = cur))
        }
    }
    val drawdownPoints = remember(cyclesAsc, trades, cur) {
        AnalyticsEngine.computeEquityCurve(cyclesAsc, trades).map { pt ->
            ChartBarPoint(pt.label, -pt.drawdownPaise / 100.0, FinanceUtils.formatInr(-pt.drawdownPaise, showSign = true, currencyCode = cur))
        }
    }
    var selectedSingleCycleId by remember(cyclesAsc) { mutableStateOf(cyclesAsc.lastOrNull()?.id) }
    var showSingleCycleMenu by remember { mutableStateOf(false) }
    val singleCycleEquityPoints = remember(selectedSingleCycleId, trades, cur) {
        val cTrades = trades.filter { it.cycleId == selectedSingleCycleId }
        AnalyticsEngine.computeSingleCycleEquityCurve(cTrades).map { pt ->
            ChartBarPoint(pt.label, pt.cumulativePnlPaise / 100.0, FinanceUtils.formatInr(pt.cumulativePnlPaise, showSign = true, currencyCode = cur))
        }
    }

    val pnlPoints = remember(cyclesAsc, cycleMetricsMap, cur) {
        cyclesAsc.mapNotNull { c ->
            val m = cycleMetricsMap[c.id] ?: return@mapNotNull null
            if (m.tradeCount == 0 && !m.usedManualSummary) return@mapNotNull null
            ChartBarPoint("C${c.cycleNumber}", m.netPnlPaise / 100.0, FinanceUtils.formatInr(m.netPnlPaise, showSign = true, currencyCode = cur))
        }
    }
    val winRatePoints = remember(cyclesAsc, cycleMetricsMap) {
        cyclesAsc.mapNotNull { c ->
            val wr = cycleMetricsMap[c.id]?.winRate ?: return@mapNotNull null
            ChartBarPoint("C${c.cycleNumber}", wr * 100.0, FinanceUtils.formatPercent(wr))
        }
    }
    val pfPoints = remember(cyclesAsc, cycleMetricsMap) {
        cyclesAsc.mapNotNull { c ->
            val pf = cycleMetricsMap[c.id]?.profitFactor ?: return@mapNotNull null
            val capped = if (pf.isInfinite()) 5.0 else pf.coerceAtMost(10.0)
            ChartBarPoint("C${c.cycleNumber}", capped, FinanceUtils.formatProfitFactor(pf))
        }
    }
    val avgRPoints = remember(cyclesAsc, cycleMetricsMap) {
        cyclesAsc.mapNotNull { c ->
            val r = cycleMetricsMap[c.id]?.avgR ?: return@mapNotNull null
            ChartBarPoint("C${c.cycleNumber}", r, FinanceUtils.formatRMultiple(r))
        }
    }
    val ruleScorePoints = remember(completedAsc) {
        completedAsc.mapNotNull { c ->
            val rs = c.ruleScore ?: return@mapNotNull null
            ChartBarPoint("C${c.cycleNumber}", rs.toDouble(), "$rs/5")
        }
    }
    val durationPoints = remember(completedAsc) {
        completedAsc.map { c ->
            val mins = c.elapsedActiveMs() / 60_000.0
            ChartBarPoint("C${c.cycleNumber}", mins, IstDateUtils.formatDurationCompact(c.elapsedActiveMs()))
        }
    }

    val monthlyPerf = remember(trades, settings.months) {
        AnalyticsEngine.computeMonthlyPerformance(trades, settings.months)
    }
    val mistakeStats = remember(cyclesAsc, trades) {
        AnalyticsEngine.computeMistakeStats(cyclesAsc, trades)
    }
    var setupRankBy by remember { mutableStateOf(SetupRankBy.EXPECTANCY) }
    val setupStats = remember(trades, setupRankBy) {
        AnalyticsEngine.computeSetupStats(trades, setupRankBy)
    }
    val discipline = remember(trades) { AnalyticsEngine.computeDisciplineAnalytics(trades) }
    val baselineRows = remember(cyclesAsc, trades) { AnalyticsEngine.computeBaselineComparisons(cyclesAsc, trades) }
    val repeatedGroups = remember(cyclesAsc, trades) { AnalyticsEngine.computeRepeatedReplayGroups(cyclesAsc, trades) }

    var comparedCycleIds by remember(cyclesAsc) { mutableStateOf(cyclesAsc.takeLast(2).map { it.id }.toSet()) }
    var editingMistakeMeta by remember { mutableStateOf<MistakeTagMetaEntity?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Practice disclaimer note
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = TelemetryBlue.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, TelemetryBlue.copy(alpha = 0.4f))
                ) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.Info, contentDescription = "Practice results note", tint = TelemetryBlue, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Note: Repeated replays of the same historical dataset measure execution consistency and discipline, not statistical proof of an edge on unseen market data.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // Sub-tab selector
            item {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Charts", "Compare & Replay", "Mistakes", "Setups & Discipline").forEachIndexed { idx, label ->
                        val active = subTab == idx
                        Surface(
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { subTab = idx },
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
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader("Cumulative Equity Curve", if (equityPoints.isEmpty()) "N/A" else "Combined curve across cycles ($cur)")
                            Spacer(Modifier.height(10.dp))
                            TerminalLineChart(points = equityPoints, pnlDynamicColor = true, chartDescription = "Cumulative Equity Curve")
                        }
                    }
                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader("Drawdown Curve", if (drawdownPoints.isEmpty()) "N/A" else "Peak-to-trough drawdown ($cur)")
                            Spacer(Modifier.height(10.dp))
                            TerminalLineChart(points = drawdownPoints, lineColor = LossRed, chartDescription = "Drawdown Curve")
                        }
                    }
                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            val selectedCycleObj = cyclesAsc.firstOrNull { it.id == selectedSingleCycleId }
                            SectionHeader(
                                title = "Individual Cycle Equity Curve",
                                subtitle = selectedCycleObj?.let { "Cycle #${it.cycleNumber}" } ?: "N/A",
                                trailing = {
                                    Box {
                                        TextButton(onClick = { showSingleCycleMenu = true }) {
                                            Text(selectedCycleObj?.let { "C#${it.cycleNumber}" } ?: "Select", color = TelemetryBlue)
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
                            TerminalLineChart(points = singleCycleEquityPoints, pnlDynamicColor = true, chartDescription = "Individual Cycle Equity Curve")
                        }
                    }
                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader("Net P&L per Cycle", if (pnlPoints.isEmpty()) "N/A" else "$cur per replay cycle")
                            Spacer(Modifier.height(10.dp))
                            TerminalBarChart(points = pnlPoints, usePnlColors = true, chartDescription = "Net P&L per Cycle")
                        }
                    }
                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader("Win Rate per Cycle", if (winRatePoints.isEmpty()) "N/A" else "0% – 100%")
                            Spacer(Modifier.height(10.dp))
                            TerminalLineChart(points = winRatePoints, lineColor = TelemetryBlue, fixedMin = 0.0, fixedMax = 100.0)
                        }
                    }
                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader("Profit Factor per Cycle", if (pfPoints.isEmpty()) "N/A" else "Gross profit / Gross loss")
                            Spacer(Modifier.height(10.dp))
                            TerminalBarChart(points = pfPoints, barColor = TelemetryBlue, fixedMin = 0.0)
                        }
                    }
                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader("Average R per Cycle", if (avgRPoints.isEmpty()) "N/A" else "Mean risk-reward realized")
                            Spacer(Modifier.height(10.dp))
                            TerminalBarChart(points = avgRPoints, usePnlColors = true)
                        }
                    }
                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader("Rule Score & Duration per Cycle", if (ruleScorePoints.isEmpty()) "N/A" else "Rule score (1–5) & Active minutes")
                            Spacer(Modifier.height(10.dp))
                            TerminalBarChart(points = ruleScorePoints, barColor = MaterialTheme.colorScheme.primary, fixedMin = 0.0, fixedMax = 5.0)
                            Spacer(Modifier.height(12.dp))
                            TerminalBarChart(points = durationPoints, barColor = TelemetryBlue, fixedMin = 0.0)
                        }
                    }
                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader("Performance by Historical Month", if (monthlyPerf.isEmpty()) "N/A" else "May–Nov breakdown")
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
                                                    "WR ${FinanceUtils.formatPercent(mp.winRate)} · ${FinanceUtils.formatRMultiple(mp.avgR)}",
                                                    style = MonoSmallStyle,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = FinanceUtils.formatInr(mp.netPnlPaise, showSign = true, currencyCode = cur),
                                                style = MonoSmallStyle,
                                                color = pnlColor(mp.netPnlPaise),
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
                                                modifier = Modifier.width(172.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                            ) {
                                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text("Cycle #${c.cycleNumber}", style = MaterialTheme.typography.titleMedium, color = TelemetryBlue)
                                                    HorizontalDivider()
                                                    CompareRow("Net P&L", m?.let { FinanceUtils.formatInr(it.netPnlPaise, showSign = true, currencyCode = cur) } ?: "N/A", m?.let { pnlColor(it.netPnlPaise) } ?: MaterialTheme.colorScheme.onSurfaceVariant)
                                                    CompareRow("Trades", m?.tradeCount?.toString() ?: "0")
                                                    CompareRow("Win Rate", FinanceUtils.formatPercent(m?.winRate))
                                                    CompareRow("PF", FinanceUtils.formatProfitFactor(m?.profitFactor))
                                                    CompareRow("Avg R", FinanceUtils.formatRMultiple(m?.avgR))
                                                    CompareRow("Max DD", m?.let { FinanceUtils.formatInr(it.maxDrawdownPaise, currencyCode = cur) } ?: "N/A")
                                                    CompareRow("Compliance", m?.disciplineCompliancePct?.let { String.format(Locale.US, "%.0f%%", it) } ?: "N/A", TelemetryBlue)
                                                    CompareRow("Rule", c.ruleScore?.let { "$it/5" } ?: "N/A", TelemetryBlue)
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
                                                Text(row.title, style = MaterialTheme.typography.titleSmall, color = TelemetryBlue)
                                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(row.leftLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text(FinanceUtils.formatInr(row.leftNetPnlPaise, showSign = true, currencyCode = cur), style = MonoSmallStyle, color = pnlColor(row.leftNetPnlPaise), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text("WR ${FinanceUtils.formatPercent(row.leftWinRate)} · Rule ${FinanceUtils.formatScore(row.leftRuleScore)}", style = MonoSmallStyle, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                    }
                                                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                                        Text(row.rightLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text(FinanceUtils.formatInr(row.rightNetPnlPaise, showSign = true, currencyCode = cur), style = MonoSmallStyle, color = pnlColor(row.rightNetPnlPaise), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                            SectionHeader("Repeated Replay Market Comparisons", "Same historical date + instrument across cycles")
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Note: Improved results on repeated dates partly reflect chart familiarity, not only pure strategy edge.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarningAmber
                            )
                            Spacer(Modifier.height(8.dp))
                            if (repeatedGroups.isEmpty()) {
                                Text("Log trades on the same historical date across 2+ cycles to compare repeated decisions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                                            text = "C#${obs.cycleNumber}: ${t.direction} ${t.setupName}",
                                                            style = MonoSmallStyle,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Text(
                                                            text = "${FinanceUtils.formatInr(t.netPnlPaise, showSign = true, currencyCode = cur)} (${FinanceUtils.formatRMultiple(t.rMultiple)})",
                                                            style = MonoSmallStyle,
                                                            color = pnlColor(t.netPnlPaise),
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

                2 -> {
                    item {
                        TerminalCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader(
                                title = "Mistake Intelligence",
                                subtitle = if (mistakeStats.isEmpty()) "No tagged mistakes yet (N/A)" else "${trades.size} trades analyzed · tap to edit action plan",
                                trailing = {
                                    IconButton(onClick = { editingMistakeMeta = MistakeTagMetaEntity(name = "") }) {
                                        Icon(Icons.Default.Add, contentDescription = "Add custom mistake tag", tint = TelemetryBlue)
                                    }
                                }
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Note: Mistake correlations highlight associated outcomes, not guaranteed single-factor causation.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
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
                                                        "${ms.count} trades (${FinanceUtils.formatPercent(ms.percentOfTrades)} · ${String.format(Locale.US, "%.1f", ms.per100Trades)}/100) · Avg R: ${FinanceUtils.formatRMultiple(ms.avgR)}",
                                                        style = MonoSmallStyle,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(FinanceUtils.formatInr(ms.associatedPnlPaise, showSign = true, currencyCode = cur), style = MonoSmallStyle, color = pnlColor(ms.associatedPnlPaise))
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
                                                Text("Action Plan (${meta.severity}): ${meta.actionPlan}", style = MaterialTheme.typography.bodySmall, color = TelemetryBlue)
                                            } else {
                                                Text("Tap to set category, severity & corrective action plan", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                Text("N/A — log trades with setup names to rank expectancy and profit factor.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                                val expText = st.expectancyPaise?.let { FinanceUtils.formatInr(it, showSign = true, currencyCode = cur) } ?: "N/A"
                                                val expColor = st.expectancyPaise?.let { pnlColor(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant
                                                if (maxWidth < 360.dp) {
                                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                            MiniStat("WR", FinanceUtils.formatPercent(st.winRate), modifier = Modifier.weight(1f))
                                                            MiniStat("Avg R", FinanceUtils.formatRMultiple(st.avgR), modifier = Modifier.weight(1f))
                                                        }
                                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                            MiniStat("PF", FinanceUtils.formatProfitFactor(st.profitFactor), modifier = Modifier.weight(1f))
                                                            MiniStat("Exp.", expText, expColor, modifier = Modifier.weight(1f))
                                                        }
                                                    }
                                                } else {
                                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        MiniStat("WR", FinanceUtils.formatPercent(st.winRate), modifier = Modifier.weight(1f))
                                                        MiniStat("Avg R", FinanceUtils.formatRMultiple(st.avgR), modifier = Modifier.weight(1f))
                                                        MiniStat("PF", FinanceUtils.formatProfitFactor(st.profitFactor), modifier = Modifier.weight(1f))
                                                        MiniStat("Exp.", expText, expColor, modifier = Modifier.weight(1.2f))
                                                    }
                                                }
                                            }
                                            Text(
                                                "Rule Adherence ${String.format(Locale.US, "%.0f%%", st.ruleAdherencePct)} · Top Mistake: ${st.mostFrequentMistake ?: "None"} · Grade: ${st.avgQualityGrade ?: "N/A"}",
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
                            SectionHeader("Discipline & Rule Adherence Intelligence", "Does following your rules pay off?")
                            Spacer(Modifier.height(10.dp))
                            if (trades.isEmpty()) {
                                Text("N/A — log trades to compare rule-compliant vs rule-violating results.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                title = "Offline Rule-Based Weekly Review",
                                subtitle = "100% deterministic local summary (no AI)",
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
                                                Text("${wr.weekStartIso} → ${wr.weekEndIso}", style = MaterialTheme.typography.titleSmall, color = TelemetryBlue)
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
        MistakeMetaEditDialog(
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
private fun GroupPairCard(left: GroupPerfMetric, right: GroupPerfMetric, currencyCode: String) {
    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${left.label} (${left.tradeCount})", style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(FinanceUtils.formatInr(left.netPnlPaise, showSign = true, currencyCode = currencyCode), style = MonoSmallStyle, color = pnlColor(left.netPnlPaise), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("WR ${FinanceUtils.formatPercent(left.winRate)} · ${FinanceUtils.formatRMultiple(left.avgR)}", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${right.label} (${right.tradeCount})", style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End)
                Text(FinanceUtils.formatInr(right.netPnlPaise, showSign = true, currencyCode = currencyCode), style = MonoSmallStyle, color = pnlColor(right.netPnlPaise), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("WR ${FinanceUtils.formatPercent(right.winRate)} · ${FinanceUtils.formatRMultiple(right.avgR)}", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End)
            }
        }
    }
}

@Composable
private fun MistakeMetaEditDialog(
    initial: MistakeTagMetaEntity,
    onSave: (MistakeTagMetaEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var category by remember { mutableStateOf(initial.category) }
    var severity by remember { mutableStateOf(initial.severity) }
    var actionPlan by remember { mutableStateOf(initial.actionPlan) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.name.isBlank()) "New Mistake Tag" else "Mistake Tag Plan: ${initial.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (initial.name.isBlank()) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Tag Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("DISCIPLINE", "TECHNICAL", "RISK", "PSYCHOLOGY").forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("LOW", "MEDIUM", "HIGH", "CRITICAL").forEach { s ->
                        FilterChip(selected = severity == s, onClick = { severity = s }, label = { Text(s) })
                    }
                }
                OutlinedTextField(
                    value = actionPlan,
                    onValueChange = { actionPlan = it },
                    label = { Text("Corrective Action Plan") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(initial.copy(name = name.trim(), category = category, severity = severity, actionPlan = actionPlan.trim()))
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun MiniStat(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(value, style = MonoSmallStyle, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun CompareRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(value, style = MonoSmallStyle, color = valueColor, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
    }
}
