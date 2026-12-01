package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CycleEntity
import com.example.data.local.DailyPlanEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.MilestoneEntity
import com.example.data.local.SettingsEntity
import com.example.data.local.SetupModelEntity
import com.example.data.local.TradeEntity
import com.example.data.local.TradingRuleEntity
import com.example.domain.DashboardFilter
import com.example.domain.FinanceUtils
import com.example.domain.HomeSnapshot
import com.example.domain.IstDateUtils
import com.example.domain.PaceStatus
import com.example.ui.components.EdgePrinterBrandBadge
import com.example.ui.components.GoalProgressRing
import com.example.ui.components.HeroGradientCard
import com.example.ui.components.MetricCell
import com.example.ui.components.ModeScopeBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TerminalCard
import com.example.ui.components.pnlColor
import com.example.ui.components.rColor
import com.example.ui.components.rememberPerformHaptic
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoLargeStyle
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.SelectedAccentGradientBrush
import com.example.ui.theme.SignalBlue
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.WarningAmber
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    snapshot: HomeSnapshot,
    settings: SettingsEntity,
    cycles: List<CycleEntity>,
    activeCycle: CycleEntity?,
    trades: List<TradeEntity>,
    journals: List<JournalEntryEntity>,
    setupModels: List<SetupModelEntity>,
    dailyPlans: List<DailyPlanEntity>,
    tradingRules: List<TradingRuleEntity>,
    milestones: List<MilestoneEntity>,
    dashboardFilter: DashboardFilter,
    nowMs: Long,
    onUpdateFilter: (DashboardFilter) -> Unit,
    onSaveSettings: (SettingsEntity) -> Unit,
    onCaptureTrade: (String) -> Unit,
    onOpenTradesFiltered: (DashboardFilter) -> Unit,
    onOpenPlaybook: (Long?) -> Unit,
    onOpenJournal: () -> Unit,
    onOpenNewJournal: (Boolean, String) -> Unit,
    onOpenVoiceRecorder: () -> Unit,
    onOpenTools: (Int) -> Unit,
    onOpenRulebookPlan: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenCyclesTab: () -> Unit,
    onStartCycle: () -> Unit,
    onPauseCycle: () -> Unit,
    onResumeCycle: () -> Unit,
    onRequestFinishCycle: (CycleEntity) -> Unit,
    onSaveMilestone: (MilestoneEntity) -> Unit,
    onDeleteMilestone: (MilestoneEntity) -> Unit
) {
    var showMilestoneManager by remember { mutableStateOf(false) }

    val tz = settings.timezoneId.ifBlank { "Asia/Kolkata" }
    val todayIso = remember(nowMs, tz) { IstDateUtils.todayIstIso(nowMs, tz) }
    val activeScope = dashboardFilter.tradeMode ?: settings.dashboardScope

    val scopedRecentTrades = remember(trades, activeScope) {
        trades.filter { it.tradeMode.equals(activeScope, ignoreCase = true) }
            .sortedWith(compareByDescending<TradeEntity> { it.historicalDateIso }.thenByDescending { it.createdAtMs })
            .take(4)
    }
    val todayScopedTradesCount = remember(trades, activeScope, todayIso) {
        trades.count {
            it.tradeMode.equals(activeScope, ignoreCase = true) &&
                (it.historicalDateIso == todayIso || it.loggedDateIst == todayIso)
        }
    }
    val pinnedSetups = remember(setupModels) {
        val pinned = setupModels.filter { it.isPinned || it.isFavourite }
        (pinned.ifEmpty { setupModels.filter { it.status != SetupModelEntity.STATUS_ARCHIVED } }).take(4)
    }
    val todayPlan = remember(dailyPlans, todayIso, activeScope) {
        dailyPlans.firstOrNull { it.dateIso == todayIso && it.tradeMode.equals(activeScope, ignoreCase = true) }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ZONE 1: GUIDED DAILY FLOW HERO CARD (EdgeBook-inspired chart-first workflow)
            item(key = "zone_hero_flow") {
                GuidedFlowHeroCard(
                    todayIso = todayIso,
                    activeScope = activeScope,
                    todayPlanDone = todayPlan != null,
                    todayTradesCount = todayScopedTradesCount,
                    hasDailyReviewToday = snapshot.hasDailyReviewToday,
                    streakDays = snapshot.consecutiveTrainingDays,
                    onSelectScope = { mode ->
                        onUpdateFilter(dashboardFilter.copy(tradeMode = mode))
                        if (mode != settings.dashboardScope) {
                            onSaveSettings(settings.copy(dashboardScope = mode))
                        }
                    },
                    onDropTradeCard = { onCaptureTrade(activeScope) },
                    onOpenDailyPlan = onOpenRulebookPlan,
                    onOpenDailyReview = { onOpenNewJournal(true, "Daily Review") }
                )
            }

            // Active Backtest Replay Banner (shown cleanly when in BACKTEST scope or when a cycle is running)
            if (activeScope == TradeEntity.MODE_BACKTEST || activeCycle != null) {
                item(key = "zone_active_cycle") {
                    TrainingProgressWidgetCard(
                        snapshot = snapshot,
                        settings = settings,
                        activeCycle = activeCycle,
                        milestones = milestones,
                        nowMs = nowMs,
                        onStartCycle = onStartCycle,
                        onPauseCycle = onPauseCycle,
                        onResumeCycle = onResumeCycle,
                        onRequestFinishCycle = onRequestFinishCycle,
                        onOpenCyclesTab = onOpenCyclesTab,
                        onManageMilestones = { showMilestoneManager = true }
                    )
                }
            }

            // ZONE 2: CLEAN 4-METRIC EDGE SNAPSHOT
            item(key = "zone_edge_snapshot") {
                PerformanceSnapshotCard(
                    snapshot = snapshot,
                    settings = settings,
                    filter = dashboardFilter,
                    todayIso = todayIso,
                    onUpdateFilter = onUpdateFilter,
                    onOpenFilteredTrades = { onOpenTradesFiltered(dashboardFilter.copy(tradeMode = activeScope)) },
                    onOpenAnalytics = onOpenAnalytics
                )
            }

            // ZONE 3: RECENT VISUAL TRADE CARDS & PLAYBOOK SETUPS
            item(key = "zone_recent_trades") {
                RecentTradeCardsSection(
                    activeScope = activeScope,
                    recentTrades = scopedRecentTrades,
                    currencyCode = settings.currencyCode,
                    onCaptureTrade = { onCaptureTrade(activeScope) },
                    onOpenAllTrades = { onOpenTradesFiltered(DashboardFilter(tradeMode = activeScope)) }
                )
            }

            item(key = "zone_playbook_setups") {
                PinnedPlaybookCard(
                    setups = pinnedSetups,
                    onOpenSetup = { onOpenPlaybook(it) },
                    onOpenPlaybook = { onOpenPlaybook(null) }
                )
            }
        }
    }

    if (showMilestoneManager) {
        MilestoneManagerDialog(
            milestones = milestones,
            completedCycles = snapshot.completedCycles,
            todayIso = todayIso,
            onSave = onSaveMilestone,
            onDelete = onDeleteMilestone,
            onDismiss = { showMilestoneManager = false }
        )
    }
}

@Composable
private fun GuidedFlowHeroCard(
    todayIso: String,
    activeScope: String,
    todayPlanDone: Boolean,
    todayTradesCount: Int,
    hasDailyReviewToday: Boolean,
    streakDays: Int,
    onSelectScope: (String) -> Unit,
    onDropTradeCard: () -> Unit,
    onOpenDailyPlan: () -> Unit,
    onOpenDailyReview: () -> Unit
) {
    val doHaptic = rememberPerformHaptic()
    HeroGradientCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_workspace_header"),
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EdgePrinterBrandBadge(size = 42.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = IstDateUtils.formatIsoDisplay(todayIso),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Chart-first journal • ${streakDays}d active streak",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusPill(
                text = activeScope,
                textColor = LavenderAccent,
                backgroundColor = VioletPrimary.copy(alpha = 0.22f)
            )
        }

        Spacer(Modifier.height(12.dp))

        // Clean 1-Tap Mode Switcher (Live / Paper / Backtest)
        ModeScopeBar(
            selectedScope = activeScope,
            onSelectScope = onSelectScope,
            includeAll = false
        )

        Spacer(Modifier.height(14.dp))

        // Primary CTA: Drop & Tag Chart TradeCard
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(SelectedAccentGradientBrush)
        ) {
            Button(
                onClick = {
                    doHaptic()
                    onDropTradeCard()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("home_drop_trade_btn")
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Drop Chart & Log $activeScope Trade",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Guided 3-Step Daily Flow Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GuidedStepChip(
                stepNumber = "1",
                title = "Plan Day",
                subtitle = if (todayPlanDone) "Ready" else "Set Bias",
                isDone = todayPlanDone,
                icon = Icons.Default.Gavel,
                onClick = onOpenDailyPlan,
                modifier = Modifier.weight(1f)
            )
            GuidedStepChip(
                stepNumber = "2",
                title = "Log Charts",
                subtitle = "$todayTradesCount today",
                isDone = todayTradesCount > 0,
                icon = Icons.Default.ShowChart,
                onClick = onDropTradeCard,
                modifier = Modifier.weight(1f)
            )
            GuidedStepChip(
                stepNumber = "3",
                title = "Review",
                subtitle = if (hasDailyReviewToday) "Done" else "Reflect",
                isDone = hasDailyReviewToday,
                icon = Icons.Default.RateReview,
                onClick = onOpenDailyReview,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun GuidedStepChip(
    stepNumber: String,
    title: String,
    subtitle: String,
    isDone: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (isDone) ProfitGreen else LavenderAccent
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (isDone) ProfitGreen.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (isDone) ProfitGreen.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isDone) Icons.Default.CheckCircle else icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "$stepNumber. $title",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (isDone) ProfitGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PerformanceSnapshotCard(
    snapshot: HomeSnapshot,
    settings: SettingsEntity,
    filter: DashboardFilter,
    todayIso: String,
    onUpdateFilter: (DashboardFilter) -> Unit,
    onOpenFilteredTrades: () -> Unit,
    onOpenAnalytics: () -> Unit
) {
    val activeScope = filter.tradeMode ?: settings.dashboardScope
    val cur = settings.currencyCode
    val activeDatePreset = remember(filter.dateFromIso, filter.dateToIso, todayIso) {
        when {
            filter.dateFromIso == null && filter.dateToIso == null -> "ALL"
            filter.dateFromIso == todayIso && filter.dateToIso == todayIso -> "TODAY"
            filter.dateFromIso == IstDateUtils.addDays(todayIso, -6L) -> "7D"
            filter.dateFromIso == IstDateUtils.addDays(todayIso, -29L) -> "30D"
            else -> "CUSTOM"
        }
    }

    TerminalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_performance_card")
    ) {
        SectionHeader(
            title = "$activeScope Edge Snapshot",
            subtitle = if (snapshot.totalTradesCount == 0) {
                "No $activeScope trades in selected range"
            } else {
                "${snapshot.totalTradesCount} trades (${snapshot.closedTradesCount} closed)"
            },
            trailing = {
                TextButton(onClick = onOpenAnalytics, contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Icon(Icons.Default.Insights, contentDescription = null, modifier = Modifier.size(16.dp), tint = SignalBlue)
                    Spacer(Modifier.width(4.dp))
                    Text("Deep Analytics", color = SignalBlue, maxLines = 1)
                }
            }
        )

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "ALL" to "All Time",
                "TODAY" to "Today",
                "7D" to "Last 7D",
                "30D" to "Last 30D"
            ).forEach { (key, label) ->
                val selected = activeDatePreset == key
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            val next = when (key) {
                                "TODAY" -> filter.copy(dateFromIso = todayIso, dateToIso = todayIso)
                                "7D" -> filter.copy(dateFromIso = IstDateUtils.addDays(todayIso, -6L), dateToIso = todayIso)
                                "30D" -> filter.copy(dateFromIso = IstDateUtils.addDays(todayIso, -29L), dateToIso = todayIso)
                                else -> filter.copy(dateFromIso = null, dateToIso = null)
                            }
                            onUpdateFilter(next)
                        },
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) VioletPrimary.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (selected) VioletPrimary else MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) VioletPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricCell(
                label = "Total R",
                value = snapshot.totalRealizedR?.let { FinanceUtils.formatRMultiple(it) } ?: "0.00R",
                valueColor = rColor(snapshot.totalRealizedR),
                sublabel = if (snapshot.monetaryCoveredCount > 0 && snapshot.totalNetPnlPaise != null) {
                    FinanceUtils.formatInr(snapshot.totalNetPnlPaise, showSign = true, currencyCode = cur)
                } else null,
                modifier = Modifier.weight(1f)
            )
            MetricCell(
                label = "Win Rate",
                value = FinanceUtils.formatPercent(snapshot.overallWinRate),
                sublabel = "${snapshot.totalWins}W · ${snapshot.totalLosses}L",
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricCell(
                label = "Expectancy",
                value = snapshot.overallAvgR?.let { FinanceUtils.formatRMultiple(it) } ?: "—",
                valueColor = rColor(snapshot.overallAvgR),
                sublabel = "PF ${FinanceUtils.formatProfitFactor(snapshot.overallRProfitFactor)}",
                modifier = Modifier.weight(1f)
            )
            MetricCell(
                label = "Discipline",
                value = snapshot.overallDisciplineCompliancePct?.let { String.format(Locale.US, "%.0f%%", it) } ?: "—",
                valueColor = if ((snapshot.criticalViolationsCount) > 0) WarningAmber else SignalBlue,
                sublabel = if (snapshot.maxDrawdownR != null) "Max DD ${FinanceUtils.formatRMultiple(-snapshot.maxDrawdownR)}" else null,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecentTradeCardsSection(
    activeScope: String,
    recentTrades: List<TradeEntity>,
    currencyCode: String,
    onCaptureTrade: () -> Unit,
    onOpenAllTrades: () -> Unit
) {
    TerminalCard(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(
            title = "Recent $activeScope TradeCards",
            subtitle = "Visual chart cards & tagged executions",
            trailing = {
                TextButton(onClick = onOpenAllTrades) {
                    Text("View All", color = SignalBlue)
                }
            }
        )
        Spacer(Modifier.height(8.dp))
        if (recentTrades.isEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onCaptureTrade),
                shape = RoundedCornerShape(12.dp),
                color = VioletPrimary.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, VioletPrimary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "No $activeScope TradeCards yet",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Tap to drop a chart screenshot, tag your setup, and log an R-result.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Default.Add, contentDescription = null, tint = VioletPrimary)
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                recentTrades.forEach { t ->
                    val isLong = t.direction.equals("LONG", ignoreCase = true)
                    val sideCol = if (isLong) ProfitGreen else LossRed
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenAllTrades),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = t.instrument.ifBlank { "Trade #${t.id}" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    StatusPill(
                                        text = if (isLong) "▲ LONG" else "▼ SHORT",
                                        textColor = sideCol,
                                        backgroundColor = sideCol.copy(alpha = 0.14f)
                                    )
                                    if (t.setupGrade.isNotBlank()) {
                                        StatusPill(
                                            text = t.setupGrade,
                                            textColor = VioletPrimary,
                                            backgroundColor = VioletPrimary.copy(alpha = 0.16f)
                                        )
                                    }
                                }
                                Text(
                                    text = t.rMultiple?.let { FinanceUtils.formatRMultiple(it) } ?: t.outcome,
                                    style = MonoMediumStyle,
                                    fontWeight = FontWeight.Bold,
                                    color = rColor(t.rMultiple)
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = t.historicalDateIso,
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (t.setupName.isNotBlank()) {
                                    Text(
                                        text = "• ${t.setupName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LavenderAccent
                                    )
                                }
                                if (t.screenshotPaths.isNotEmpty()) {
                                    Text(
                                        text = "• ${t.screenshotPaths.size} chart(s)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SignalBlue
                                    )
                                }
                                if (t.netPnlPaise != null) {
                                    Text(
                                        text = "• ${FinanceUtils.formatMoneyOrDash(t.netPnlPaise, showSign = true, currencyCode)}",
                                        style = MonoSmallStyle,
                                        color = pnlColor(t.netPnlPaise)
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

@Composable
private fun PinnedPlaybookCard(
    setups: List<SetupModelEntity>,
    onOpenSetup: (Long) -> Unit,
    onOpenPlaybook: () -> Unit
) {
    TerminalCard(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(
            title = "Active Playbook Setups",
            subtitle = "Tap any setup to review rules or log a trade",
            trailing = {
                TextButton(onClick = onOpenPlaybook) { Text("Playbook", color = SignalBlue) }
            }
        )
        Spacer(Modifier.height(8.dp))
        if (setups.isEmpty()) {
            Text(
                text = "No setups yet. Create your first Playbook card to link trades to your strategy.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                setups.forEach { setup ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenSetup(setup.id) },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (setup.isPinned) Icons.Default.PushPin else Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = LavenderAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = setup.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "v${setup.currentVersion} · ${setup.status}" +
                                        if (setup.idealExamplePaths.isNotEmpty()) " · ${setup.idealExamplePaths.size} model chart(s)" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrainingProgressWidgetCard(
    snapshot: HomeSnapshot,
    settings: SettingsEntity,
    activeCycle: CycleEntity?,
    milestones: List<MilestoneEntity>,
    nowMs: Long,
    onStartCycle: () -> Unit,
    onPauseCycle: () -> Unit,
    onResumeCycle: () -> Unit,
    onRequestFinishCycle: (CycleEntity) -> Unit,
    onOpenCyclesTab: () -> Unit,
    onManageMilestones: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val primaryMilestone = milestones.firstOrNull { !it.isDefault && snapshot.completedCycles < it.targetCycleNumber }
        ?: milestones.firstOrNull { it.isDefault }
    val targetCycle = primaryMilestone?.targetCycleNumber ?: snapshot.milestoneCycleNumber
    val targetDateIso = primaryMilestone?.targetDateIso ?: settings.milestoneDateIso
    val todayIso = IstDateUtils.todayIstIso(nowMs, settings.timezoneId)
    val delta = IstDateUtils.daysBetween(todayIso, targetDateIso)
    val milestoneLabel = when {
        snapshot.completedCycles >= targetCycle -> "DONE"
        delta == 0 -> "DUE TODAY"
        delta > 0 -> "DUE IN ${delta}D"
        else -> "OVERDUE ${kotlin.math.abs(delta)}D"
    }

    TerminalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_training_card"),
        borderColor = when {
            activeCycle?.isRunning == true -> accent
            activeCycle?.isPaused == true -> WarningAmber
            else -> MaterialTheme.colorScheme.outline
        }
    ) {
        SectionHeader(
            title = "Backtest Replay Session",
            subtitle = "${snapshot.completedCycles}/${snapshot.goalCycles} cycles · Due ${IstDateUtils.formatIsoShort(settings.goalDeadlineIso)}",
            trailing = {
                TextButton(onClick = onOpenCyclesTab) { Text("All Cycles", color = SignalBlue) }
            }
        )
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GoalProgressRing(
                completed = snapshot.completedCycles,
                goal = snapshot.goalCycles,
                size = 76.dp,
                strokeWidth = 8.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatusPill(
                        text = when (snapshot.paceStatus) {
                            PaceStatus.GOAL_MET -> "GOAL MET"
                            PaceStatus.AHEAD -> "AHEAD"
                            PaceStatus.ON_TRACK -> "ON TRACK"
                            PaceStatus.BEHIND -> "BEHIND"
                            PaceStatus.DEADLINE_PASSED -> "EXPIRED"
                        },
                        textColor = if (snapshot.paceStatus == PaceStatus.BEHIND || snapshot.paceStatus == PaceStatus.DEADLINE_PASSED) WarningAmber else accent,
                        backgroundColor = (if (snapshot.paceStatus == PaceStatus.BEHIND || snapshot.paceStatus == PaceStatus.DEADLINE_PASSED) WarningAmber else accent).copy(alpha = 0.14f)
                    )
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onManageMilestones),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Flag, contentDescription = null, tint = SignalBlue, modifier = Modifier.size(12.dp))
                            Text(milestoneLabel, style = MonoSmallStyle, color = SignalBlue)
                        }
                    }
                }
                Text(
                    text = "Today: ${snapshot.todayCyclesDone}/${settings.todayTargetCycles} cycles · ${IstDateUtils.formatDurationCompact(snapshot.todayTrainingMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider()
        Spacer(Modifier.height(10.dp))

        if (activeCycle == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Timer, contentDescription = null, tint = accent)
                Text(
                    "No active replay session",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onStartCycle,
                    modifier = Modifier.height(42.dp).testTag("home_start_cycle_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Start Cycle", maxLines = 1)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cycle #${activeCycle.cycleNumber} · ${activeCycle.currentReplayMonth}",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = IstDateUtils.formatDurationHms(activeCycle.elapsedActiveMs(nowMs)),
                        style = MonoLargeStyle.copy(fontSize = 22.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("active_cycle_timer_text")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (activeCycle.isRunning) {
                        OutlinedButton(
                            onClick = onPauseCycle,
                            border = BorderStroke(1.dp, WarningAmber),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = WarningAmber),
                            modifier = Modifier.height(42.dp).testTag("home_pause_cycle_button")
                        ) {
                            Icon(Icons.Default.Pause, contentDescription = "Pause", modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Button(
                            onClick = onResumeCycle,
                            modifier = Modifier.height(42.dp).testTag("home_resume_cycle_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Resume", modifier = Modifier.size(18.dp))
                        }
                    }
                    Button(
                        onClick = { onRequestFinishCycle(activeCycle) },
                        colors = ButtonDefaults.buttonColors(containerColor = SignalBlue, contentColor = MaterialTheme.colorScheme.background),
                        modifier = Modifier.height(42.dp).testTag("home_finish_cycle_button")
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = "Finish", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Finish", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun MilestoneManagerDialog(
    milestones: List<MilestoneEntity>,
    completedCycles: Int,
    todayIso: String,
    onSave: (MilestoneEntity) -> Unit,
    onDelete: (MilestoneEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var targetCycle by remember { mutableStateOf((completedCycles + 1).toString()) }
    var targetDate by remember { mutableStateOf(IstDateUtils.addDays(todayIso, 7L)) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Milestones") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                milestones.forEach { m ->
                    val done = completedCycles >= m.targetCycleNumber
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Cycle #${m.targetCycleNumber} by ${IstDateUtils.formatIsoShort(m.targetDateIso)} · ${if (done) "Done" else "Pending"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!m.isDefault) {
                            IconButton(onClick = { onDelete(m) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove milestone", tint = LossRed)
                            }
                        }
                    }
                    HorizontalDivider()
                }
                Text("Add Milestone", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (e.g. Reach 5 Cycles)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetCycle,
                        onValueChange = { targetCycle = it.filter { c -> c.isDigit() } },
                        label = { Text("Cycle #") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetDate,
                        onValueChange = { targetDate = it },
                        label = { Text("Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                }
                errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = LossRed) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cy = targetCycle.toIntOrNull()
                    if (title.isBlank() || cy == null || cy < 1 || !IstDateUtils.isValidIsoDate(targetDate)) {
                        errorMsg = "Enter title, valid cycle >= 1, and YYYY-MM-DD date."
                        return@Button
                    }
                    errorMsg = null
                    onSave(
                        MilestoneEntity(
                            title = title.trim(),
                            targetCycleNumber = cy,
                            targetDateIso = targetDate.trim()
                        )
                    )
                    title = ""
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
