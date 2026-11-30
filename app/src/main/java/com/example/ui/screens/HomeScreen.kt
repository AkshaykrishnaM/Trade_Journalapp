package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.data.local.CycleEntity
import com.example.data.local.MilestoneEntity
import com.example.data.local.SettingsEntity
import com.example.data.local.StrategyEntity
import com.example.domain.DashboardFilter
import com.example.domain.FinanceUtils
import com.example.domain.HomeSnapshot
import com.example.domain.IstDateUtils
import com.example.domain.MilestoneStatus
import com.example.domain.PaceStatus
import com.example.ui.components.GoalProgressRing
import com.example.ui.components.MetricCell
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TerminalCard
import com.example.ui.components.pnlColor
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoLargeStyle
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.TelemetryBlue
import com.example.ui.theme.WarningAmber
import java.util.Locale

@Composable
fun HomeScreen(
    snapshot: HomeSnapshot,
    settings: SettingsEntity,
    cycles: List<CycleEntity>,
    activeCycle: CycleEntity?,
    milestones: List<MilestoneEntity>,
    strategies: List<StrategyEntity>,
    dashboardFilter: DashboardFilter,
    nowMs: Long,
    onUpdateFilter: (DashboardFilter) -> Unit,
    onStartCycle: () -> Unit,
    onOpenStartCycleDialog: () -> Unit,
    onPauseCycle: () -> Unit,
    onResumeCycle: () -> Unit,
    onRequestFinishCycle: (CycleEntity) -> Unit,
    onOpenCyclesTab: () -> Unit,
    onOpenDailyReview: () -> Unit,
    onSaveMilestone: (MilestoneEntity) -> Unit,
    onDeleteMilestone: (MilestoneEntity) -> Unit
) {
    var showMilestoneManager by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Dashboard Filter Strip (Cycle, Month, Instrument, Strategy)
            item {
                DashboardFilterStrip(
                    filter = dashboardFilter,
                    cycles = cycles,
                    settings = settings,
                    strategies = strategies,
                    onUpdateFilter = onUpdateFilter
                )
            }

            // 2. Goal Progress & Pace Card
            item {
                GoalProgressCard(snapshot = snapshot, settings = settings)
            }

            // 3. Milestone Tracker Card (Primary + Custom Milestones)
            item {
                MilestoneCountdownCard(
                    snapshot = snapshot,
                    settings = settings,
                    milestones = milestones,
                    onManageMilestones = { showMilestoneManager = true }
                )
            }

            // 4. Active Training Session Card
            item {
                ActiveTimerHeroCard(
                    activeCycle = activeCycle,
                    settings = settings,
                    nowMs = nowMs,
                    onStartCycle = onStartCycle,
                    onOpenStartCycleDialog = onOpenStartCycleDialog,
                    onPauseCycle = onPauseCycle,
                    onResumeCycle = onResumeCycle,
                    onRequestFinishCycle = onRequestFinishCycle,
                    onOpenCyclesTab = onOpenCyclesTab
                )
            }

            // 5. Daily Focus & Streak Card
            item {
                DailyFocusCard(
                    snapshot = snapshot,
                    settings = settings,
                    nowMs = nowMs,
                    onOpenDailyReview = onOpenDailyReview
                )
            }

            // 6. Trading Performance Overview Grid (15 metrics)
            item {
                PerformanceOverviewGrid(
                    snapshot = snapshot,
                    settings = settings,
                    filterActive = dashboardFilter.isActive
                )
            }
        }
    }

    if (showMilestoneManager) {
        MilestoneManagerDialog(
            milestones = milestones,
            completedCycles = snapshot.completedCycles,
            onSave = onSaveMilestone,
            onDelete = onDeleteMilestone,
            onDismiss = { showMilestoneManager = false }
        )
    }
}

@Composable
private fun DashboardFilterStrip(
    filter: DashboardFilter,
    cycles: List<CycleEntity>,
    settings: SettingsEntity,
    strategies: List<StrategyEntity>,
    onUpdateFilter: (DashboardFilter) -> Unit
) {
    var showCycleMenu by remember { mutableStateOf(false) }
    var showMonthMenu by remember { mutableStateOf(false) }
    var showInstMenu by remember { mutableStateOf(false) }
    var showStratMenu by remember { mutableStateOf(false) }

    val availableStrategies = remember(settings, strategies) {
        (settings.strategies + strategies.map { it.name }).distinct()
    }
    val cyclesById = remember(cycles) { cycles.associateBy { it.id } }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            FilterChip(
                selected = filter.cycleId != null,
                onClick = { showCycleMenu = true },
                label = {
                    Text(filter.cycleId?.let { "Cycle #${cyclesById[it]?.cycleNumber ?: it}" } ?: "All Cycles")
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.primary
                )
            )
            DropdownMenu(
                expanded = showCycleMenu,
                onDismissRequest = { showCycleMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text("All Cycles") },
                    onClick = { onUpdateFilter(filter.copy(cycleId = null)); showCycleMenu = false }
                )
                cycles.forEach { c ->
                    DropdownMenuItem(
                        text = { Text("Cycle #${c.cycleNumber} (${c.status})") },
                        onClick = { onUpdateFilter(filter.copy(cycleId = c.id)); showCycleMenu = false }
                    )
                }
            }
        }

        Box {
            FilterChip(
                selected = filter.month != null,
                onClick = { showMonthMenu = true },
                label = { Text(filter.month ?: "Month") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.primary
                )
            )
            DropdownMenu(
                expanded = showMonthMenu,
                onDismissRequest = { showMonthMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text("All Months") },
                    onClick = { onUpdateFilter(filter.copy(month = null)); showMonthMenu = false }
                )
                settings.months.forEach { m ->
                    DropdownMenuItem(
                        text = { Text(m) },
                        onClick = { onUpdateFilter(filter.copy(month = m)); showMonthMenu = false }
                    )
                }
            }
        }

        Box {
            FilterChip(
                selected = filter.instrument != null,
                onClick = { showInstMenu = true },
                label = { Text(filter.instrument ?: "Instrument") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.primary
                )
            )
            DropdownMenu(
                expanded = showInstMenu,
                onDismissRequest = { showInstMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text("All Instruments") },
                    onClick = { onUpdateFilter(filter.copy(instrument = null)); showInstMenu = false }
                )
                settings.instruments.forEach { inst ->
                    DropdownMenuItem(
                        text = { Text(inst) },
                        onClick = { onUpdateFilter(filter.copy(instrument = inst)); showInstMenu = false }
                    )
                }
            }
        }

        Box {
            FilterChip(
                selected = filter.strategy != null,
                onClick = { showStratMenu = true },
                label = { Text(filter.strategy ?: "Strategy") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.primary
                )
            )
            DropdownMenu(
                expanded = showStratMenu,
                onDismissRequest = { showStratMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text("All Strategies") },
                    onClick = { onUpdateFilter(filter.copy(strategy = null)); showStratMenu = false }
                )
                availableStrategies.forEach { st ->
                    DropdownMenuItem(
                        text = { Text(st) },
                        onClick = { onUpdateFilter(filter.copy(strategy = st)); showStratMenu = false }
                    )
                }
            }
        }

        if (filter.isActive) {
            TextButton(onClick = { onUpdateFilter(DashboardFilter()) }) {
                Text("Reset", color = TelemetryBlue)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalProgressCard(
    snapshot: HomeSnapshot,
    settings: SettingsEntity
) {
    val accent = MaterialTheme.colorScheme.primary
    val accentBg = MaterialTheme.colorScheme.primaryContainer
    val (badgeLabel, badgeTextColor, badgeBgColor) = when (snapshot.paceStatus) {
        PaceStatus.GOAL_MET -> Triple("GOAL MET", accent, accentBg)
        PaceStatus.AHEAD -> Triple("AHEAD", accent, accentBg)
        PaceStatus.ON_TRACK -> Triple("ON TRACK", TelemetryBlue, TelemetryBlue.copy(alpha = 0.14f))
        PaceStatus.BEHIND -> Triple("BEHIND", WarningAmber, WarningAmber.copy(alpha = 0.14f))
        PaceStatus.DEADLINE_PASSED -> Triple("EXPIRED", WarningAmber, WarningAmber.copy(alpha = 0.14f))
    }

    val reqText = when {
        snapshot.completedCycles >= snapshot.goalCycles -> "0.00 / day"
        snapshot.requiredCyclesPerDay == null -> "N/A"
        else -> String.format(Locale.US, "%.2f / day", snapshot.requiredCyclesPerDay)
    }
    val pctText = String.format(Locale.US, "%.0f%%", snapshot.completionFraction * 100f)
    val deadlineLine = when {
        snapshot.isDeadlineExpired -> "Deadline passed (${IstDateUtils.formatIsoShort(settings.goalDeadlineIso)})"
        snapshot.daysLeft <= 2 -> "${snapshot.daysLeft}d (${snapshot.hoursRemaining}h) left"
        else -> "${snapshot.daysLeft} days left · Due ${IstDateUtils.formatIsoShort(settings.goalDeadlineIso)}"
    }
    val estFinishText = snapshot.estimatedCompletionDateIso?.let { IstDateUtils.formatIsoShort(it) } ?: "N/A"

    TerminalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_goal_card")
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isCompact = maxWidth < 380.dp
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 14.dp else 16.dp)
                ) {
                    GoalProgressRing(
                        completed = snapshot.completedCycles,
                        goal = snapshot.goalCycles,
                        size = if (isCompact) 98.dp else 116.dp,
                        strokeWidth = if (isCompact) 9.dp else 11.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "GOAL ($pctText) · ${snapshot.remainingCycles} LEFT",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                letterSpacing = 0.6.sp,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            StatusPill(
                                text = badgeLabel,
                                textColor = badgeTextColor,
                                backgroundColor = badgeBgColor
                            )
                        }

                        Text(
                            text = deadlineLine,
                            style = MonoMediumStyle.copy(fontSize = if (isCompact) 15.sp else 18.sp, lineHeight = if (isCompact) 20.sp else 24.sp),
                            color = if (snapshot.isDeadlineExpired) WarningAmber else MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (!isCompact) {
                            GoalPaceStrip(reqText = reqText, estFinishText = estFinishText)
                        }
                    }
                }

                if (isCompact) {
                    GoalPaceStrip(reqText = reqText, estFinishText = estFinishText)
                }
            }
        }
    }
}

@Composable
private fun GoalPaceStrip(
    reqText: String,
    estFinishText: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                Text("REQ PACE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Text(reqText, style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                Text("EST. FINISH", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Text(
                    text = estFinishText,
                    style = MonoSmallStyle,
                    color = TelemetryBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MilestoneCountdownCard(
    snapshot: HomeSnapshot,
    settings: SettingsEntity,
    milestones: List<MilestoneEntity>,
    onManageMilestones: () -> Unit
) {
    val primaryMilestone = milestones.firstOrNull { !it.isDefault && snapshot.completedCycles < it.targetCycleNumber }
        ?: milestones.firstOrNull { it.isDefault }

    val targetCycle = primaryMilestone?.targetCycleNumber ?: snapshot.milestoneCycleNumber
    val targetDateIso = primaryMilestone?.targetDateIso ?: settings.milestoneDateIso
    val todayIso = IstDateUtils.todayIstIso(timezoneId = settings.timezoneId)
    val delta = IstDateUtils.daysBetween(todayIso, targetDateIso)
    val status = when {
        snapshot.completedCycles >= targetCycle -> MilestoneStatus.DONE
        delta == 0 -> MilestoneStatus.DUE_TODAY
        delta > 0 -> MilestoneStatus.UPCOMING
        else -> MilestoneStatus.OVERDUE
    }

    val (statusLabel, textColor, bgColor, subtitle) = when (status) {
        MilestoneStatus.DONE -> Quad(
            "DONE",
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.primaryContainer,
            "Cycle $targetCycle completed (${milestones.count { snapshot.completedCycles >= it.targetCycleNumber }}/${milestones.size.coerceAtLeast(1)} milestones)"
        )
        MilestoneStatus.DUE_TODAY -> Quad(
            "DUE TODAY",
            WarningAmber,
            WarningAmber.copy(alpha = 0.14f),
            "Target date is today (${IstDateUtils.formatIsoShort(targetDateIso)})"
        )
        MilestoneStatus.UPCOMING -> Quad(
            "DUE IN ${delta}D",
            TelemetryBlue,
            TelemetryBlue.copy(alpha = 0.14f),
            "Target: ${IstDateUtils.formatIsoDisplay(targetDateIso)} · ${milestones.size.coerceAtLeast(1)} tracked"
        )
        MilestoneStatus.OVERDUE -> Quad(
            "OVERDUE ${kotlin.math.abs(delta)}D",
            WarningAmber,
            WarningAmber.copy(alpha = 0.14f),
            "Missed ${IstDateUtils.formatIsoDisplay(targetDateIso)} — complete Cycle $targetCycle"
        )
    }

    TerminalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_milestone_card"),
        onClick = onManageMilestones,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Flag,
                    contentDescription = "Milestone",
                    tint = textColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = primaryMilestone?.title ?: "Milestone: Cycle $targetCycle",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(text = statusLabel, textColor = textColor, backgroundColor = bgColor)
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
private fun ActiveTimerHeroCard(
    activeCycle: CycleEntity?,
    settings: SettingsEntity,
    nowMs: Long,
    onStartCycle: () -> Unit,
    onOpenStartCycleDialog: () -> Unit,
    onPauseCycle: () -> Unit,
    onResumeCycle: () -> Unit,
    onRequestFinishCycle: (CycleEntity) -> Unit,
    onOpenCyclesTab: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val accentBg = MaterialTheme.colorScheme.primaryContainer
    val onAccent = MaterialTheme.colorScheme.onPrimary

    TerminalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_timer_card"),
        borderColor = when {
            activeCycle?.isRunning == true -> accent
            activeCycle?.isPaused == true -> WarningAmber
            else -> MaterialTheme.colorScheme.outline
        }
    ) {
        if (activeCycle == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "ACTIVE TRAINING SESSION",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "00:00",
                        style = MonoLargeStyle.copy(fontSize = 34.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${settings.months.firstOrNull() ?: "May"}–${settings.months.lastOrNull() ?: "Nov"} dataset · 1-tap or custom config",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Timer,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onStartCycle,
                    modifier = Modifier
                        .weight(1.35f)
                        .height(52.dp)
                        .testTag("home_start_cycle_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("START CYCLE", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onOpenStartCycleDialog,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Text("Configure", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        } else {
            val totalMs = activeCycle.elapsedActiveMs(nowMs)
            val sessionMs = activeCycle.currentSegmentMs(nowMs)
            val progress = activeCycle.monthProgressList(settings.months)
            val doneMonths = progress.count { it.status == "COMPLETED" }
            val remainingMonths = progress.filter { it.status != "COMPLETED" && it.status != "SKIPPED" }.map { it.month }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (activeCycle.isRunning) accent else WarningAmber)
                        )
                        Text(
                            text = "CYCLE #${activeCycle.cycleNumber} · ${activeCycle.strategyName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Text(
                        text = "Replay: ${activeCycle.currentReplayMonth} (${IstDateUtils.formatIsoShort(activeCycle.currentReplayDateIso)}) · ${doneMonths}/${progress.size} done",
                        style = MaterialTheme.typography.bodySmall,
                        color = TelemetryBlue,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(
                    text = if (activeCycle.isRunning) "RUNNING" else "PAUSED",
                    textColor = if (activeCycle.isRunning) accent else WarningAmber,
                    backgroundColor = if (activeCycle.isRunning) accentBg else WarningAmber.copy(alpha = 0.14f)
                )
            }

            Spacer(Modifier.height(10.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = IstDateUtils.formatDurationHms(totalMs),
                    style = MonoLargeStyle.copy(fontSize = 36.sp, lineHeight = 42.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("active_cycle_timer_text")
                )
                Text(
                    text = "Cycle total · Session: ${IstDateUtils.formatDurationHms(sessionMs)} · Paused excl.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (remainingMonths.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Remaining: ${remainingMonths.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (activeCycle.isRunning) {
                    OutlinedButton(
                        onClick = onPauseCycle,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("home_pause_cycle_button"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        border = BorderStroke(1.dp, WarningAmber),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = WarningAmber)
                    ) {
                        Icon(Icons.Default.Pause, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("PAUSE", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                } else {
                    Button(
                        onClick = onResumeCycle,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("home_resume_cycle_button"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("RESUME", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Button(
                    onClick = { onRequestFinishCycle(activeCycle) },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("home_finish_cycle_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TelemetryBlue, contentColor = MaterialTheme.colorScheme.background)
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("FINISH", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Spacer(Modifier.height(8.dp))

            OutlinedButton(
                onClick = onOpenCyclesTab,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp)
            ) {
                Text(
                    text = "Open Active Cycle Workspace (${doneMonths}/${progress.size})",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DailyFocusCard(
    snapshot: HomeSnapshot,
    settings: SettingsEntity,
    nowMs: Long,
    onOpenDailyReview: () -> Unit
) {
    TerminalCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "TODAY (${IstDateUtils.formatIsoDisplay(IstDateUtils.todayIstIso(nowMs, settings.timezoneId))})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Target: ${settings.todayTargetCycles} cycle · ${settings.todayTargetMinutes}m",
                    style = MaterialTheme.typography.bodySmall,
                    color = TelemetryBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(
                text = "${snapshot.consecutiveTrainingDays}d STREAK",
                textColor = if (snapshot.consecutiveTrainingDays > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                backgroundColor = if (snapshot.consecutiveTrainingDays > 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCell(
                label = "Cycles",
                value = "${snapshot.todayCyclesDone}/${settings.todayTargetCycles}",
                modifier = Modifier.weight(1f)
            )
            MetricCell(
                label = "Training",
                value = IstDateUtils.formatDurationCompact(snapshot.todayTrainingMs),
                modifier = Modifier.weight(1f),
                valueColor = TelemetryBlue
            )
            MetricCell(
                label = "Trades",
                value = snapshot.todayTradesLogged.toString(),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (settings.currentObjectiveText.isNotBlank()) {
                    Text(
                        text = "Focus: ${settings.currentObjectiveText}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (snapshot.recentTopMistake != null) {
                    Text(
                        text = "Watch Out (Recent Top Mistake): ${snapshot.recentTopMistake}",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarningAmber
                    )
                }
                if (settings.motivationalNote.isNotBlank()) {
                    Text(
                        text = "\"${settings.motivationalNote}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (snapshot.hasDailyReviewToday) Icons.Default.CheckCircle else Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = if (snapshot.hasDailyReviewToday) MaterialTheme.colorScheme.primary else WarningAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (snapshot.hasDailyReviewToday) "Daily review completed today" else "Daily review pending today",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (snapshot.hasDailyReviewToday) MaterialTheme.colorScheme.primary else WarningAmber,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(
                        onClick = onOpenDailyReview,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (snapshot.hasDailyReviewToday) "View/Add" else "Complete",
                            color = TelemetryBlue,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PerformanceOverviewGrid(
    snapshot: HomeSnapshot,
    settings: SettingsEntity,
    filterActive: Boolean
) {
    val cur = settings.currencyCode
    val noTrades = snapshot.totalTradesCount == 0 && snapshot.totalNetPnlPaise == 0L

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isCompact = maxWidth < 380.dp
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader(
                title = if (filterActive) "Filtered Performance (15 Metrics)" else "Overall Performance (15 Metrics)",
                subtitle = if (snapshot.totalTradesCount == 0) "No closed trades logged" else "${snapshot.totalTradesCount} trades · ${snapshot.completedCycles} completed cycles"
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCell(
                    label = "Net P&L",
                    value = if (noTrades) FinanceUtils.formatInr(0L, currencyCode = cur) else FinanceUtils.formatInr(snapshot.totalNetPnlPaise, showSign = true, currencyCode = cur),
                    valueColor = if (noTrades) MaterialTheme.colorScheme.onSurfaceVariant else pnlColor(snapshot.totalNetPnlPaise),
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    label = "Win Rate",
                    value = FinanceUtils.formatPercent(snapshot.overallWinRate),
                    sublabel = "${snapshot.totalWins}W / ${snapshot.totalLosses}L / ${snapshot.totalBreakevens}B",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCell(
                    label = "Gross Profit",
                    value = FinanceUtils.formatInr(snapshot.totalGrossProfitPaise, currencyCode = cur),
                    valueColor = if (snapshot.totalGrossProfitPaise > 0) ProfitGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    label = "Gross Loss",
                    value = FinanceUtils.formatInr(snapshot.totalGrossLossPaise, currencyCode = cur),
                    valueColor = if (snapshot.totalGrossLossPaise > 0) LossRed else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }

            if (isCompact) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricCell(
                        label = "Profit Factor",
                        value = FinanceUtils.formatProfitFactor(snapshot.overallProfitFactor),
                        modifier = Modifier.weight(1f)
                    )
                    MetricCell(
                        label = "Average R",
                        value = FinanceUtils.formatRMultiple(snapshot.overallAvgR),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricCell(
                        label = "Expectancy",
                        value = snapshot.overallExpectancyPaise?.let { FinanceUtils.formatInr(it, showSign = true, currencyCode = cur) } ?: "N/A",
                        valueColor = snapshot.overallExpectancyPaise?.let { pnlColor(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCell(
                        label = "Max Drawdown",
                        value = FinanceUtils.formatInr(snapshot.overallMaxDrawdownPaise, currencyCode = cur),
                        valueColor = if (snapshot.overallMaxDrawdownPaise > 0) LossRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricCell(
                        label = "Profit Factor",
                        value = FinanceUtils.formatProfitFactor(snapshot.overallProfitFactor),
                        modifier = Modifier.weight(1f)
                    )
                    MetricCell(
                        label = "Average R",
                        value = FinanceUtils.formatRMultiple(snapshot.overallAvgR),
                        modifier = Modifier.weight(1f)
                    )
                    MetricCell(
                        label = "Expectancy",
                        value = snapshot.overallExpectancyPaise?.let { FinanceUtils.formatInr(it, showSign = true, currencyCode = cur) } ?: "N/A",
                        valueColor = snapshot.overallExpectancyPaise?.let { pnlColor(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricCell(
                        label = "Max Drawdown",
                        value = FinanceUtils.formatInr(snapshot.overallMaxDrawdownPaise, currencyCode = cur),
                        valueColor = if (snapshot.overallMaxDrawdownPaise > 0) LossRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCell(
                        label = "Rule Score",
                        value = FinanceUtils.formatScore(snapshot.averageRuleScore),
                        valueColor = TelemetryBlue,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (isCompact) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricCell(
                        label = "Rule Score",
                        value = FinanceUtils.formatScore(snapshot.averageRuleScore),
                        valueColor = TelemetryBlue,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCell(
                        label = "Rule Compliance",
                        value = snapshot.overallDisciplineCompliancePct?.let { String.format(Locale.US, "%.1f%%", it) } ?: "N/A",
                        valueColor = TelemetryBlue,
                        modifier = Modifier.weight(1f)
                    )
                }

                MetricCell(
                    label = "Backtest Hours",
                    value = String.format(Locale.US, "%.1fh", snapshot.totalTrainingMs / 3_600_000.0),
                    sublabel = IstDateUtils.formatDurationCompact(snapshot.totalTrainingMs),
                    valueColor = TelemetryBlue,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricCell(
                        label = "Rule Compliance",
                        value = snapshot.overallDisciplineCompliancePct?.let { String.format(Locale.US, "%.1f%%", it) } ?: "N/A",
                        valueColor = TelemetryBlue,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCell(
                        label = "Backtest Hours",
                        value = String.format(Locale.US, "%.1fh", snapshot.totalTrainingMs / 3_600_000.0),
                        sublabel = IstDateUtils.formatDurationCompact(snapshot.totalTrainingMs),
                        valueColor = TelemetryBlue,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MilestoneManagerDialog(
    milestones: List<MilestoneEntity>,
    completedCycles: Int,
    onSave: (MilestoneEntity) -> Unit,
    onDelete: (MilestoneEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var targetCycle by remember { mutableStateOf((completedCycles + 1).toString()) }
    var targetDate by remember { mutableStateOf("2026-12-05") }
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
