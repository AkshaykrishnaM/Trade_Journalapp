package com.example.domain

import com.example.data.local.BacktestSessionEntity
import com.example.data.local.ConfluenceRecord
import com.example.data.local.CycleEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.SettingsEntity
import com.example.data.local.TradeEntity
import com.example.data.local.WeeklyReviewEntity
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToLong

enum class PaceStatus { GOAL_MET, AHEAD, ON_TRACK, BEHIND, DEADLINE_PASSED }
enum class MilestoneStatus { DONE, DUE_TODAY, UPCOMING, OVERDUE }
enum class MistakeTrend { IMPROVING, WORSENING, FLAT, NA }
enum class SetupRankBy { EXPECTANCY, NET_PNL, PROFIT_FACTOR, AVG_R, WIN_RATE }

data class DashboardFilter(
    val cycleId: Long? = null,
    val month: String? = null,
    val instrument: String? = null,
    val strategy: String? = null,
    val dateFromIso: String? = null,
    val dateToIso: String? = null
) {
    val isActive: Boolean
        get() = cycleId != null || month != null || instrument != null || strategy != null ||
            !dateFromIso.isNullOrBlank() || !dateToIso.isNullOrBlank()
}

data class CycleMetrics(
    val cycle: CycleEntity,
    val tradeCount: Int,
    val wins: Int,
    val losses: Int,
    val breakevens: Int,
    val grossProfitPaise: Long,
    val grossLossPaise: Long,
    val feesPaise: Long,
    val netPnlPaise: Long,
    val maxDrawdownPaise: Long,
    val winRate: Double?,
    val profitFactor: Double?,
    val avgR: Double?,
    val expectancyPaise: Long?,
    val disciplineCompliancePct: Double?,
    val mistakesCount: Int,
    val bestSetup: String?,
    val worstSetup: String?,
    val usedManualSummary: Boolean,
    val pnlDeltaVsPreviousPaise: Long? = null,
    val ruleScoreDeltaVsPrevious: Int? = null
)

data class HomeSnapshot(
    val completedCycles: Int,
    val goalCycles: Int,
    val remainingCycles: Int,
    val completionFraction: Float,
    val daysLeft: Int,
    val hoursRemaining: Long,
    val isDeadlineExpired: Boolean,
    val requiredCyclesPerDay: Double?,
    val recentPaceCyclesPerDay: Double?,
    val estimatedCompletionDateIso: String?,
    val paceStatus: PaceStatus,
    val milestoneCycleNumber: Int,
    val milestoneStatus: MilestoneStatus,
    val milestoneDaysDelta: Int,
    val todayCyclesDone: Int,
    val todayTrainingMs: Long,
    val todayTradesLogged: Int,
    val consecutiveTrainingDays: Int,
    val recentTopMistake: String?,
    val hasDailyReviewToday: Boolean,
    val totalTradesCount: Int,
    val totalWins: Int,
    val totalLosses: Int,
    val totalBreakevens: Int,
    val totalGrossProfitPaise: Long,
    val totalGrossLossPaise: Long,
    val totalNetPnlPaise: Long,
    val overallWinRate: Double?,
    val overallProfitFactor: Double?,
    val overallAvgR: Double?,
    val overallExpectancyPaise: Long?,
    val overallMaxDrawdownPaise: Long,
    val averageRuleScore: Double?,
    val overallDisciplineCompliancePct: Double?,
    val totalTrainingMs: Long
)

data class MistakeStat(
    val tag: String,
    val count: Int,
    val percentOfTrades: Double,
    val per100Trades: Double,
    val associatedPnlPaise: Long,
    val avgR: Double?,
    val byCycle: Map<Int, Int>,
    val bySetup: Map<String, Int>,
    val trend: MistakeTrend,
    val mostRecentDateIso: String?
)

data class SetupStat(
    val setupName: String,
    val tradeCount: Int,
    val wins: Int,
    val losses: Int,
    val breakevens: Int,
    val winRate: Double?,
    val netPnlPaise: Long,
    val avgR: Double?,
    val profitFactor: Double?,
    val expectancyPaise: Long?,
    val maxDrawdownPaise: Long?,
    val mostFrequentMistake: String?,
    val ruleAdherencePct: Double,
    val avgQualityGrade: String?,
    val lowSampleWarning: Boolean
)

data class EquityPoint(
    val label: String,
    val cumulativePnlPaise: Long,
    val drawdownPaise: Long = 0L
)

data class MonthlyPerfStat(
    val month: String,
    val tradeCount: Int,
    val wins: Int,
    val winRate: Double?,
    val netPnlPaise: Long,
    val avgR: Double?
)

data class GroupPerfMetric(
    val label: String,
    val tradeCount: Int,
    val winRate: Double?,
    val avgR: Double?,
    val profitFactor: Double?,
    val netPnlPaise: Long
)

data class DisciplineAnalytics(
    val ruleCompliant: GroupPerfMetric,
    val ruleViolating: GroupPerfMetric,
    val aPlusSetups: GroupPerfMetric,
    val lowerQualitySetups: GroupPerfMetric,
    val plannedTrades: GroupPerfMetric,
    val impulsiveTrades: GroupPerfMetric,
    val firstTradeOfDay: GroupPerfMetric,
    val additionalTradesOfDay: GroupPerfMetric,
    val killSwitchRespected: GroupPerfMetric,
    val killSwitchViolated: GroupPerfMetric,
    val topConfluenceImpact: List<Pair<String, Pair<GroupPerfMetric, GroupPerfMetric>>>
)

data class BaselineComparisonRow(
    val title: String,
    val leftLabel: String,
    val rightLabel: String,
    val leftTrades: Int,
    val rightTrades: Int,
    val leftNetPnlPaise: Long,
    val rightNetPnlPaise: Long,
    val leftWinRate: Double?,
    val rightWinRate: Double?,
    val leftRuleScore: Double?,
    val rightRuleScore: Double?,
    val leftAvgR: Double?,
    val rightAvgR: Double?
)

data class RepeatedReplayObservation(
    val cycleNumber: Int,
    val trade: TradeEntity
)

data class RepeatedReplayGroup(
    val historicalDateIso: String,
    val instrument: String,
    val observations: List<RepeatedReplayObservation>
)

object AnalyticsEngine {

    fun filterTrades(trades: List<TradeEntity>, filter: DashboardFilter): List<TradeEntity> {
        if (!filter.isActive) return trades
        return trades.filter { t ->
            val matchCycle = filter.cycleId == null || t.cycleId == filter.cycleId
            val matchMonth = filter.month == null || t.historicalMonth.equals(filter.month, ignoreCase = true)
            val matchInst = filter.instrument == null || t.instrument.equals(filter.instrument, ignoreCase = true)
            val matchStrat = filter.strategy == null || t.strategyName.equals(filter.strategy, ignoreCase = true)
            val matchFrom = filter.dateFromIso.isNullOrBlank() || t.historicalDateIso >= filter.dateFromIso
            val matchTo = filter.dateToIso.isNullOrBlank() || t.historicalDateIso <= filter.dateToIso
            matchCycle && matchMonth && matchInst && matchStrat && matchFrom && matchTo
        }
    }

    /**
     * Computes exact metrics for a single cycle.
     * Never double-counts: if logged trades exist for the cycle, uses trades strictly.
     * Uses manual finish-review fields ONLY when 0 trades were logged and manualSummaryUsed is true.
     */
    fun computeCycleMetrics(cycle: CycleEntity, cycleTrades: List<TradeEntity>): CycleMetrics {
        if (cycleTrades.isNotEmpty()) {
            val ordered = cycleTrades.sortedWith(compareBy<TradeEntity> { it.historicalDateIso }.thenBy { it.createdAtMs })
            var wins = 0
            var losses = 0
            var breakevens = 0
            var grossProfit = 0L
            var grossLoss = 0L
            var fees = 0L
            var netPnl = 0L
            var peak = 0L
            var maxDd = 0L
            val validRs = mutableListOf<Double>()
            var complianceSum = 0.0
            var mistakeTotal = 0

            for (t in ordered) {
                when (t.outcome) {
                    "WIN" -> wins++
                    "LOSS" -> losses++
                    else -> breakevens++
                }
                grossProfit += t.grossProfitPaise.coerceAtLeast(0L)
                grossLoss += t.grossLossPaise.coerceAtLeast(0L)
                fees += t.feesPaise.coerceAtLeast(0L)
                netPnl += t.netPnlPaise
                if (netPnl > peak) peak = netPnl
                val dd = peak - netPnl
                if (dd > maxDd) maxDd = dd
                t.rMultiple?.let { validRs.add(it) }
                complianceSum += t.ruleComplianceFraction()
                mistakeTotal += t.mistakeTags.size
            }

            val total = ordered.size
            val winRate = wins.toDouble() / total.toDouble()
            val pf = when {
                grossLoss == 0L && grossProfit > 0L -> Double.POSITIVE_INFINITY
                grossLoss == 0L -> null
                else -> grossProfit.toDouble() / grossLoss.toDouble()
            }
            val avgR = if (validRs.isNotEmpty()) validRs.average() else null
            val expectancy = netPnl / total.toLong()
            val setupStats = computeSetupStats(ordered)
            val bestSetup = setupStats.maxByOrNull { it.expectancyPaise ?: Long.MIN_VALUE }?.setupName
            val worstSetup = setupStats.minByOrNull { it.expectancyPaise ?: Long.MAX_VALUE }?.setupName

            return CycleMetrics(
                cycle = cycle,
                tradeCount = total,
                wins = wins,
                losses = losses,
                breakevens = breakevens,
                grossProfitPaise = grossProfit,
                grossLossPaise = grossLoss,
                feesPaise = fees,
                netPnlPaise = netPnl,
                maxDrawdownPaise = maxDd,
                winRate = winRate,
                profitFactor = pf,
                avgR = avgR,
                expectancyPaise = expectancy,
                disciplineCompliancePct = (complianceSum / total.toDouble()) * 100.0,
                mistakesCount = mistakeTotal + cycle.mistakeTags.size,
                bestSetup = bestSetup,
                worstSetup = worstSetup,
                usedManualSummary = false
            )
        } else if (cycle.manualSummaryUsed) {
            val total = (cycle.manualWins + cycle.manualLosses + cycle.manualBreakevens).coerceAtLeast(0)
            val winRate = if (total > 0) cycle.manualWins.toDouble() / total.toDouble() else null
            val grossProfit = if (cycle.manualGrossProfitPaise > 0L) {
                cycle.manualGrossProfitPaise
            } else if (cycle.manualNetPnlPaise > 0L) {
                cycle.manualNetPnlPaise
            } else 0L
            val grossLoss = if (cycle.manualGrossLossPaise > 0L) {
                cycle.manualGrossLossPaise
            } else if (cycle.manualNetPnlPaise < 0L) {
                -cycle.manualNetPnlPaise
            } else 0L
            val pf = when {
                total == 0 -> null
                grossLoss == 0L && grossProfit > 0L -> Double.POSITIVE_INFINITY
                grossLoss == 0L -> null
                else -> grossProfit.toDouble() / grossLoss.toDouble()
            }
            val expectancy = if (total > 0) cycle.manualNetPnlPaise / total.toLong() else null
            return CycleMetrics(
                cycle = cycle,
                tradeCount = total,
                wins = cycle.manualWins,
                losses = cycle.manualLosses,
                breakevens = cycle.manualBreakevens,
                grossProfitPaise = grossProfit,
                grossLossPaise = grossLoss,
                feesPaise = cycle.manualFeesPaise,
                netPnlPaise = cycle.manualNetPnlPaise,
                maxDrawdownPaise = cycle.manualMaxDrawdownPaise.coerceAtLeast(0L),
                winRate = winRate,
                profitFactor = pf,
                avgR = cycle.manualAvgR,
                expectancyPaise = expectancy,
                disciplineCompliancePct = null,
                mistakesCount = cycle.mistakeTags.size,
                bestSetup = cycle.bestSetup.ifBlank { null },
                worstSetup = cycle.worstSetup.ifBlank { null },
                usedManualSummary = true
            )
        } else {
            return CycleMetrics(
                cycle = cycle,
                tradeCount = 0,
                wins = 0,
                losses = 0,
                breakevens = 0,
                grossProfitPaise = 0L,
                grossLossPaise = 0L,
                feesPaise = 0L,
                netPnlPaise = 0L,
                maxDrawdownPaise = 0L,
                winRate = null,
                profitFactor = null,
                avgR = null,
                expectancyPaise = null,
                disciplineCompliancePct = null,
                mistakesCount = cycle.mistakeTags.size,
                bestSetup = null,
                worstSetup = null,
                usedManualSummary = false
            )
        }
    }

    fun computeAllCycleMetricsWithDeltas(
        cyclesAsc: List<CycleEntity>,
        trades: List<TradeEntity>
    ): List<CycleMetrics> {
        val tradesByCycle = trades.groupBy { it.cycleId }
        val base = cyclesAsc.map { c -> computeCycleMetrics(c, tradesByCycle[c.id].orEmpty()) }
        return base.mapIndexed { idx, cm ->
            if (idx == 0) {
                cm
            } else {
                val prev = base[idx - 1]
                val pnlDelta = if (cm.tradeCount > 0 || cm.usedManualSummary) cm.netPnlPaise - prev.netPnlPaise else null
                val scoreDelta = if (cm.cycle.ruleScore != null && prev.cycle.ruleScore != null) {
                    cm.cycle.ruleScore - prev.cycle.ruleScore
                } else null
                cm.copy(
                    pnlDeltaVsPreviousPaise = pnlDelta,
                    ruleScoreDeltaVsPrevious = scoreDelta
                )
            }
        }
    }

    fun computeHomeSnapshot(
        settings: SettingsEntity,
        cycles: List<CycleEntity>,
        trades: List<TradeEntity>,
        sessions: List<BacktestSessionEntity> = emptyList(),
        journals: List<JournalEntryEntity> = emptyList(),
        filter: DashboardFilter = DashboardFilter(),
        nowMs: Long = System.currentTimeMillis()
    ): HomeSnapshot {
        val tz = settings.timezoneId.ifBlank { "Asia/Kolkata" }
        val todayIso = IstDateUtils.todayIstIso(nowMs, tz)
        val completedCyclesList = cycles.filter { it.isCompleted }
        val completedCount = completedCyclesList.size
        val goalCycles = settings.goalCycles.coerceAtLeast(1)

        val rawDaysToDeadline = IstDateUtils.daysBetween(todayIso, settings.goalDeadlineIso)
        val isDeadlineExpired = rawDaysToDeadline < 0
        val daysLeft = if (rawDaysToDeadline >= 0) rawDaysToDeadline + 1 else 0
        val hoursRemaining = IstDateUtils.hoursUntilEndOfDay(settings.goalDeadlineIso, nowMs, tz).coerceAtLeast(0L)
        val remainingCycles = (goalCycles - completedCount).coerceAtLeast(0)
        val completionFraction = (completedCount.toFloat() / goalCycles.toFloat()).coerceIn(0f, 1f)

        val requiredPerDay = when {
            remainingCycles == 0 -> 0.0
            daysLeft <= 0 -> null
            else -> remainingCycles.toDouble() / daysLeft.toDouble()
        }

        val elapsedGoalDays = max(1, IstDateUtils.daysBetween(settings.goalCreatedDateIso, todayIso) + 1)
        val recentPacePerDay = if (completedCount > 0) completedCount.toDouble() / elapsedGoalDays.toDouble() else null
        val estimatedCompletionDateIso = when {
            remainingCycles == 0 -> todayIso
            recentPacePerDay != null && recentPacePerDay > 0.0 -> {
                val estDaysNeeded = ceil(remainingCycles.toDouble() / recentPacePerDay).toLong().coerceIn(0L, 3650L)
                IstDateUtils.addDays(todayIso, estDaysNeeded)
            }
            else -> null
        }

        val paceStatus = when {
            completedCount >= goalCycles -> PaceStatus.GOAL_MET
            isDeadlineExpired -> PaceStatus.DEADLINE_PASSED
            else -> {
                val totalWindowDays = max(1, IstDateUtils.daysBetween(settings.goalCreatedDateIso, settings.goalDeadlineIso) + 1)
                val elapsedDays = IstDateUtils.daysBetween(settings.goalCreatedDateIso, todayIso).coerceIn(0, totalWindowDays)
                val expectedByNow = (goalCycles.toDouble() * elapsedDays.toDouble()) / totalWindowDays.toDouble()
                when {
                    completedCount >= expectedByNow + 1.0 -> PaceStatus.AHEAD
                    completedCount + 0.75 >= expectedByNow -> PaceStatus.ON_TRACK
                    else -> PaceStatus.BEHIND
                }
            }
        }

        val milestoneTarget = settings.milestoneCycleNumber.coerceAtLeast(1)
        val milestoneDelta = IstDateUtils.daysBetween(todayIso, settings.milestoneDateIso)
        val milestoneStatus = when {
            completedCount >= milestoneTarget -> MilestoneStatus.DONE
            milestoneDelta == 0 -> MilestoneStatus.DUE_TODAY
            milestoneDelta > 0 -> MilestoneStatus.UPCOMING
            else -> MilestoneStatus.OVERDUE
        }

        val todayCyclesDone = completedCyclesList.count { it.completedDateIst == todayIso }
        val todayTradesLogged = trades.count { it.loggedDateIst == todayIso }
        val todayTrainingMs = if (sessions.isNotEmpty()) {
            val openCycle = cycles.firstOrNull { it.isRunning }
            val savedToday = sessions.filter { it.dateLoggedIst == todayIso && it.endedAtMs != null }.sumOf { it.activeDurationMs }
            val liveSegment = openCycle?.currentSegmentMs(nowMs) ?: 0L
            savedToday + liveSegment
        } else {
            cycles.sumOf { cycle ->
                val startedIso = IstDateUtils.todayIstIso(cycle.startedAtMs, tz)
                val isToday = cycle.completedDateIst == todayIso || startedIso == todayIso || !cycle.isCompleted
                if (isToday) cycle.elapsedActiveMs(nowMs) else 0L
            }
        }

        val activeDates = buildList {
            completedCyclesList.mapNotNullTo(this) { it.completedDateIst }
            sessions.mapTo(this) { it.dateLoggedIst }
            trades.mapTo(this) { it.loggedDateIst }
            journals.mapTo(this) { it.dateIso }
        }
        val consecutiveTrainingDays = IstDateUtils.computeConsecutiveDays(activeDates, todayIso)
        val hasDailyReviewToday = journals.any { it.isDailyReview && it.dateIso == todayIso }

        // Filtered performance metrics
        val filteredTrades = filterTrades(trades, filter)
        val filteredCycles = if (filter.cycleId != null) {
            cycles.filter { it.id == filter.cycleId }
        } else if (!filter.strategy.isNullOrBlank()) {
            cycles.filter { it.strategyName.equals(filter.strategy, ignoreCase = true) }
        } else {
            cycles
        }

        val recentTopMistake = filteredTrades.take(25)
            .flatMap { it.mistakeTags }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key

        val (totalWins, totalLosses, totalBe, totalClosed, totalGrossProfit, totalGrossLoss, totalNetPnl, maxDd, avgR, expectancy, disciplinePct) =
            if (filter.isActive) {
                val ordered = filteredTrades.sortedWith(compareBy<TradeEntity> { it.historicalDateIso }.thenBy { it.createdAtMs })
                var wins = 0; var losses = 0; var be = 0
                var gp = 0L; var gl = 0L; var net = 0L; var peak = 0L; var dd = 0L
                val rs = mutableListOf<Double>()
                var compSum = 0.0
                for (t in ordered) {
                    when (t.outcome) { "WIN" -> wins++; "LOSS" -> losses++; else -> be++ }
                    gp += t.grossProfitPaise.coerceAtLeast(0L)
                    gl += t.grossLossPaise.coerceAtLeast(0L)
                    net += t.netPnlPaise
                    if (net > peak) peak = net
                    val curDd = peak - net
                    if (curDd > dd) dd = curDd
                    t.rMultiple?.let { rs.add(it) }
                    compSum += t.ruleComplianceFraction()
                }
                val n = ordered.size
                AggStats(
                    wins = wins, losses = losses, be = be, total = n, gp = gp, gl = gl, net = net, dd = dd,
                    avgR = if (rs.isNotEmpty()) rs.average() else null,
                    expectancy = if (n > 0) net / n.toLong() else null,
                    discipline = if (n > 0) (compSum / n) * 100.0 else null
                )
            } else {
                val tradesByCycle = filteredTrades.groupBy { it.cycleId }
                val allCycleMetrics = filteredCycles.map { c -> computeCycleMetrics(c, tradesByCycle[c.id].orEmpty()) }
                val knownIds = filteredCycles.map { it.id }.toSet()
                val orphans = filteredTrades.filter { it.cycleId !in knownIds }

                var wins = 0; var losses = 0; var be = 0; var total = 0
                var gp = 0L; var gl = 0L; var net = 0L
                val rs = mutableListOf<Double>()
                var compSum = 0.0; var compCount = 0

                for (cm in allCycleMetrics) {
                    wins += cm.wins; losses += cm.losses; be += cm.breakevens; total += cm.tradeCount
                    gp += cm.grossProfitPaise; gl += cm.grossLossPaise; net += cm.netPnlPaise
                    if (cm.usedManualSummary && cm.avgR != null) rs.add(cm.avgR)
                }
                for (t in filteredTrades) {
                    t.rMultiple?.let { rs.add(it) }
                    compSum += t.ruleComplianceFraction(); compCount++
                }
                for (t in orphans) {
                    when (t.outcome) { "WIN" -> wins++; "LOSS" -> losses++; else -> be++ }
                    total++; gp += t.grossProfitPaise; gl += t.grossLossPaise; net += t.netPnlPaise
                }
                val curve = computeEquityCurve(filteredCycles.sortedBy { it.cycleNumber }, filteredTrades)
                val maxDd = curve.maxOfOrNull { it.drawdownPaise } ?: allCycleMetrics.maxOfOrNull { it.maxDrawdownPaise } ?: 0L
                AggStats(
                    wins = wins, losses = losses, be = be, total = total, gp = gp, gl = gl, net = net, dd = maxDd,
                    avgR = if (rs.isNotEmpty()) rs.average() else null,
                    expectancy = if (total > 0) net / total.toLong() else null,
                    discipline = if (compCount > 0) (compSum / compCount) * 100.0 else null
                )
            }

        val overallWinRate = if (totalClosed > 0) totalWins.toDouble() / totalClosed.toDouble() else null
        val overallProfitFactor = when {
            totalClosed == 0 -> null
            totalGrossLoss == 0L && totalGrossProfit > 0L -> Double.POSITIVE_INFINITY
            totalGrossLoss == 0L -> null
            else -> totalGrossProfit.toDouble() / totalGrossLoss.toDouble()
        }

        val ruleScores = filteredCycles.filter { it.isCompleted }.mapNotNull { it.ruleScore }
        val avgRuleScore = if (ruleScores.isNotEmpty()) ruleScores.average() else null
        val totalTrainingMs = filteredCycles.sumOf { it.elapsedActiveMs(nowMs) }

        return HomeSnapshot(
            completedCycles = completedCount,
            goalCycles = goalCycles,
            remainingCycles = remainingCycles,
            completionFraction = completionFraction,
            daysLeft = daysLeft,
            hoursRemaining = hoursRemaining,
            isDeadlineExpired = isDeadlineExpired,
            requiredCyclesPerDay = requiredPerDay,
            recentPaceCyclesPerDay = recentPacePerDay,
            estimatedCompletionDateIso = estimatedCompletionDateIso,
            paceStatus = paceStatus,
            milestoneCycleNumber = milestoneTarget,
            milestoneStatus = milestoneStatus,
            milestoneDaysDelta = abs(milestoneDelta),
            todayCyclesDone = todayCyclesDone,
            todayTrainingMs = todayTrainingMs,
            todayTradesLogged = todayTradesLogged,
            consecutiveTrainingDays = consecutiveTrainingDays,
            recentTopMistake = recentTopMistake,
            hasDailyReviewToday = hasDailyReviewToday,
            totalTradesCount = totalClosed,
            totalWins = totalWins,
            totalLosses = totalLosses,
            totalBreakevens = totalBe,
            totalGrossProfitPaise = totalGrossProfit,
            totalGrossLossPaise = totalGrossLoss,
            totalNetPnlPaise = totalNetPnl,
            overallWinRate = overallWinRate,
            overallProfitFactor = overallProfitFactor,
            overallAvgR = avgR,
            overallExpectancyPaise = expectancy,
            overallMaxDrawdownPaise = maxDd,
            averageRuleScore = avgRuleScore,
            overallDisciplineCompliancePct = disciplinePct,
            totalTrainingMs = totalTrainingMs
        )
    }

    private data class AggStats(
        val wins: Int, val losses: Int, val be: Int, val total: Int,
        val gp: Long, val gl: Long, val net: Long, val dd: Long,
        val avgR: Double?, val expectancy: Long?, val discipline: Double?
    )

    fun evaluateTradeRuleViolations(
        settings: SettingsEntity,
        existingTradesInCycle: List<TradeEntity>,
        editingTradeId: Long?,
        historicalDateIso: String,
        direction: String,
        entryPaise: Long?,
        stopPaise: Long?,
        targetPaise: Long?,
        secondTradeJustification: String = ""
    ): List<String> {
        val warnings = mutableListOf<String>()
        val sameDayOthers = existingTradesInCycle.filter {
            it.historicalDateIso == historicalDateIso && it.id != editingTradeId
        }

        if (settings.maxTradesPerDay > 0 && sameDayOthers.size >= settings.maxTradesPerDay) {
            val suffix = if (secondTradeJustification.isNotBlank()) " (justified)" else ""
            warnings.add(
                "Daily limit exceeded: ${sameDayOthers.size + 1} trades on $historicalDateIso (limit: ${settings.maxTradesPerDay})$suffix"
            )
        }

        val lossCountToday = sameDayOthers.count { it.outcome == "LOSS" }
        val killThreshold = if (settings.stopAfterFirstLoss) 1 else settings.killSwitchMaxLosses.coerceAtLeast(1)
        if ((settings.stopAfterFirstLoss || settings.killSwitchMaxLosses > 0) && lossCountToday >= killThreshold) {
            warnings.add("Kill-switch triggered: $lossCountToday loss(es) already logged on $historicalDateIso")
        }

        if (entryPaise != null && stopPaise != null) {
            val riskPerUnit = if (direction == "SHORT") stopPaise - entryPaise else entryPaise - stopPaise
            if (riskPerUnit <= 0L) {
                warnings.add("Invalid stop-loss side (initial risk <= 0; R-multiple will be N/A)")
            } else if (targetPaise != null && settings.minPlannedRr > 0.0) {
                val rewardPerUnit = if (direction == "SHORT") entryPaise - targetPaise else targetPaise - entryPaise
                val plannedRr = rewardPerUnit.toDouble() / riskPerUnit.toDouble()
                if (plannedRr < settings.minPlannedRr) {
                    warnings.add(
                        "Planned R:R is ${String.format("%.2f", plannedRr)} (below minimum 1:${String.format("%.1f", settings.minPlannedRr)})"
                    )
                }
            }
        }
        return warnings
    }

    fun computeEquityCurve(cyclesAsc: List<CycleEntity>, trades: List<TradeEntity>): List<EquityPoint> {
        val points = mutableListOf<EquityPoint>()
        var runningPnl = 0L
        var peak = 0L

        if (trades.isNotEmpty()) {
            val cycleOrder = cyclesAsc.mapIndexed { idx, c -> c.id to idx }.toMap()
            val sortedTrades = trades.sortedWith(
                compareBy<TradeEntity> { cycleOrder[it.cycleId] ?: Int.MAX_VALUE }
                    .thenBy { it.historicalDateIso }
                    .thenBy { it.createdAtMs }
            )
            sortedTrades.forEachIndexed { idx, trade ->
                runningPnl += trade.netPnlPaise
                if (runningPnl > peak) peak = runningPnl
                val dd = (peak - runningPnl).coerceAtLeast(0L)
                points.add(EquityPoint("T${idx + 1}", runningPnl, dd))
            }
        } else {
            val manualCycles = cyclesAsc.filter { it.isCompleted && it.manualSummaryUsed }
            manualCycles.forEach { c ->
                runningPnl += c.manualNetPnlPaise
                if (runningPnl > peak) peak = runningPnl
                val dd = (peak - runningPnl).coerceAtLeast(0L)
                points.add(EquityPoint("C${c.cycleNumber}", runningPnl, dd))
            }
        }
        return points
    }

    fun computeSingleCycleEquityCurve(cycleTrades: List<TradeEntity>): List<EquityPoint> {
        val ordered = cycleTrades.sortedWith(compareBy<TradeEntity> { it.historicalDateIso }.thenBy { it.createdAtMs })
        var running = 0L
        var peak = 0L
        return ordered.mapIndexed { idx, t ->
            running += t.netPnlPaise
            if (running > peak) peak = running
            EquityPoint("T${idx + 1}", running, (peak - running).coerceAtLeast(0L))
        }
    }

    fun computeMistakeStats(cyclesAsc: List<CycleEntity>, trades: List<TradeEntity>): List<MistakeStat> {
        if (trades.isEmpty()) return emptyList()
        val totalTrades = trades.size
        val cycleNumById = cyclesAsc.associate { it.id to it.cycleNumber }
        val cycleIdsOrdered = cyclesAsc.map { it.id }
        val midIndex = ceil(cycleIdsOrdered.size / 2.0).toInt()
        val firstHalfIds = cycleIdsOrdered.take(midIndex).toSet()
        val secondHalfIds = cycleIdsOrdered.drop(midIndex).toSet()

        val tagToTrades = LinkedHashMap<String, MutableList<TradeEntity>>()
        for (trade in trades) {
            for (tag in trade.mistakeTags) {
                tagToTrades.getOrPut(tag) { mutableListOf() }.add(trade)
            }
        }

        val firstHalfTradeCount = trades.count { it.cycleId in firstHalfIds }
        val secondHalfTradeCount = trades.count { it.cycleId in secondHalfIds }

        return tagToTrades.entries.map { (tag, affected) ->
            val pct = affected.size.toDouble() / totalTrades.toDouble()
            val per100 = pct * 100.0
            val pnl = affected.sumOf { it.netPnlPaise }
            val validRs = affected.mapNotNull { it.rMultiple }
            val avgR = if (validRs.isNotEmpty()) validRs.average() else null
            val byCycle = affected.groupingBy { cycleNumById[it.cycleId] ?: 0 }.eachCount()
            val bySetup = affected.groupingBy { it.setupName.ifBlank { "Unspecified" } }.eachCount()
            val mostRecent = affected.maxByOrNull { it.createdAtMs }?.loggedDateIst
            val trend = if (cycleIdsOrdered.size >= 2 && firstHalfTradeCount > 0 && secondHalfTradeCount > 0) {
                val r1 = affected.count { it.cycleId in firstHalfIds }.toDouble() / firstHalfTradeCount
                val r2 = affected.count { it.cycleId in secondHalfIds }.toDouble() / secondHalfTradeCount
                when {
                    r2 < r1 - 0.03 -> MistakeTrend.IMPROVING
                    r2 > r1 + 0.03 -> MistakeTrend.WORSENING
                    else -> MistakeTrend.FLAT
                }
            } else {
                MistakeTrend.NA
            }
            MistakeStat(
                tag = tag,
                count = affected.size,
                percentOfTrades = pct,
                per100Trades = per100,
                associatedPnlPaise = pnl,
                avgR = avgR,
                byCycle = byCycle,
                bySetup = bySetup,
                trend = trend,
                mostRecentDateIso = mostRecent
            )
        }.sortedByDescending { it.count }
    }

    fun computeSetupStats(
        trades: List<TradeEntity>,
        rankBy: SetupRankBy = SetupRankBy.EXPECTANCY
    ): List<SetupStat> {
        if (trades.isEmpty()) return emptyList()
        val grouped = trades.groupBy { it.setupName.ifBlank { "Unspecified" } }
        val stats = grouped.entries.map { (name, list) ->
            val ordered = list.sortedWith(compareBy<TradeEntity> { it.historicalDateIso }.thenBy { it.createdAtMs })
            val count = ordered.size
            val wins = ordered.count { it.outcome == "WIN" }
            val losses = ordered.count { it.outcome == "LOSS" }
            val breakevens = ordered.count { it.outcome == "BREAKEVEN" }
            val winRate = wins.toDouble() / count.toDouble()
            val validRs = ordered.mapNotNull { it.rMultiple }
            val avgR = if (validRs.isNotEmpty()) validRs.average() else null
            val grossProfit = ordered.sumOf { it.grossProfitPaise }
            val grossLoss = ordered.sumOf { it.grossLossPaise }
            val pf = when {
                grossLoss == 0L && grossProfit > 0L -> Double.POSITIVE_INFINITY
                grossLoss == 0L -> null
                else -> grossProfit.toDouble() / grossLoss.toDouble()
            }
            val totalNet = ordered.sumOf { it.netPnlPaise }
            val expectancy = totalNet / count.toLong()

            val maxDd = if (count >= 3) {
                var run = 0L; var peak = 0L; var dd = 0L
                for (t in ordered) {
                    run += t.netPnlPaise
                    if (run > peak) peak = run
                    val cur = peak - run
                    if (cur > dd) dd = cur
                }
                dd
            } else null

            val topMistake = ordered.flatMap { it.mistakeTags }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
            val ruleAdherence = ordered.map { it.ruleComplianceFraction() * 100.0 }.average()
            val gradeScores = ordered.mapNotNull {
                when (it.setupGrade) {
                    "A+" -> 4.0
                    "A" -> 3.0
                    "B" -> 2.0
                    "C" -> 1.0
                    else -> null
                }
            }
            val avgGrade = if (gradeScores.isNotEmpty()) {
                val avg = gradeScores.average()
                when {
                    avg >= 3.5 -> "A+"
                    avg >= 2.5 -> "A"
                    avg >= 1.5 -> "B"
                    else -> "C"
                }
            } else null

            SetupStat(
                setupName = name,
                tradeCount = count,
                wins = wins,
                losses = losses,
                breakevens = breakevens,
                winRate = winRate,
                netPnlPaise = totalNet,
                avgR = avgR,
                profitFactor = pf,
                expectancyPaise = expectancy,
                maxDrawdownPaise = maxDd,
                mostFrequentMistake = topMistake,
                ruleAdherencePct = ruleAdherence,
                avgQualityGrade = avgGrade,
                lowSampleWarning = count < 10
            )
        }

        return when (rankBy) {
            SetupRankBy.EXPECTANCY -> stats.sortedByDescending { it.expectancyPaise ?: Long.MIN_VALUE }
            SetupRankBy.NET_PNL -> stats.sortedByDescending { it.netPnlPaise }
            SetupRankBy.PROFIT_FACTOR -> stats.sortedByDescending {
                val pf = it.profitFactor
                when {
                    pf == null -> -1.0
                    pf.isInfinite() -> Double.MAX_VALUE
                    else -> pf
                }
            }
            SetupRankBy.AVG_R -> stats.sortedByDescending { it.avgR ?: Double.NEGATIVE_INFINITY }
            SetupRankBy.WIN_RATE -> stats.sortedByDescending { it.winRate ?: -1.0 }
        }
    }

    fun computeMonthlyPerformance(trades: List<TradeEntity>, monthsOrder: List<String>): List<MonthlyPerfStat> {
        if (trades.isEmpty()) return emptyList()
        val byMonth = trades.groupBy { it.historicalMonth }
        val orderedKeys = (monthsOrder + byMonth.keys).distinct()
        return orderedKeys.mapNotNull { month ->
            val list = byMonth[month] ?: return@mapNotNull null
            val wins = list.count { it.outcome == "WIN" }
            val rs = list.mapNotNull { it.rMultiple }
            MonthlyPerfStat(
                month = month,
                tradeCount = list.size,
                wins = wins,
                winRate = wins.toDouble() / list.size.toDouble(),
                netPnlPaise = list.sumOf { it.netPnlPaise },
                avgR = if (rs.isNotEmpty()) rs.average() else null
            )
        }
    }

    private fun summarizeGroup(label: String, list: List<TradeEntity>): GroupPerfMetric {
        if (list.isEmpty()) return GroupPerfMetric(label, 0, null, null, null, 0L)
        val wins = list.count { it.outcome == "WIN" }
        val gp = list.sumOf { it.grossProfitPaise }
        val gl = list.sumOf { it.grossLossPaise }
        val pf = when {
            gl == 0L && gp > 0L -> Double.POSITIVE_INFINITY
            gl == 0L -> null
            else -> gp.toDouble() / gl.toDouble()
        }
        val rs = list.mapNotNull { it.rMultiple }
        return GroupPerfMetric(
            label = label,
            tradeCount = list.size,
            winRate = wins.toDouble() / list.size.toDouble(),
            avgR = if (rs.isNotEmpty()) rs.average() else null,
            profitFactor = pf,
            netPnlPaise = list.sumOf { it.netPnlPaise }
        )
    }

    fun computeDisciplineAnalytics(trades: List<TradeEntity>): DisciplineAnalytics {
        val compliant = trades.filter { it.ruleViolations.isEmpty() && it.ruleComplianceFraction() >= 0.99 }
        val violating = trades.filter { it.ruleViolations.isNotEmpty() || it.ruleComplianceFraction() < 0.99 }

        val aPlus = trades.filter { it.setupGrade == "A+" }
        val lower = trades.filter { it.setupGrade in listOf("A", "B", "C") }

        val planned = trades.filter { it.executionType == "PLANNED" }
        val impulsive = trades.filter { it.executionType == "IMPULSIVE" }

        val byDay = trades.groupBy { it.cycleId to it.historicalDateIso }
        val firstTrades = mutableListOf<TradeEntity>()
        val additionalTrades = mutableListOf<TradeEntity>()
        byDay.values.forEach { dayList ->
            val sorted = dayList.sortedBy { it.createdAtMs }
            sorted.firstOrNull()?.let { firstTrades.add(it) }
            if (sorted.size > 1) additionalTrades.addAll(sorted.drop(1))
        }

        val killRespected = trades.filter { it.ruleRespectedKillSwitch }
        val killViolated = trades.filter { !it.ruleRespectedKillSwitch }

        val confNames = trades.flatMap { it.confluences() }
            .filter { it.state == ConfluenceRecord.STATE_PRESENT }
            .groupingBy { it.name }
            .eachCount()
            .entries.sortedByDescending { it.value }
            .take(5)
            .map { it.key }

        val confImpacts = confNames.map { name ->
            val withConf = trades.filter { t ->
                t.confluences().any { it.name == name && it.state == ConfluenceRecord.STATE_PRESENT }
            }
            val withoutConf = trades.filter { t ->
                t.confluences().none { it.name == name && it.state == ConfluenceRecord.STATE_PRESENT }
            }
            name to (summarizeGroup("With $name", withConf) to summarizeGroup("Without $name", withoutConf))
        }

        return DisciplineAnalytics(
            ruleCompliant = summarizeGroup("Rule-Compliant", compliant),
            ruleViolating = summarizeGroup("Rule-Violating", violating),
            aPlusSetups = summarizeGroup("A+ Setups", aPlus),
            lowerQualitySetups = summarizeGroup("A / B / C Setups", lower),
            plannedTrades = summarizeGroup("Planned", planned),
            impulsiveTrades = summarizeGroup("Impulsive", impulsive),
            firstTradeOfDay = summarizeGroup("1st Trade of Day", firstTrades),
            additionalTradesOfDay = summarizeGroup("Additional Same-Day", additionalTrades),
            killSwitchRespected = summarizeGroup("Kill-Switch Respected", killRespected),
            killSwitchViolated = summarizeGroup("Kill-Switch Violated", killViolated),
            topConfluenceImpact = confImpacts
        )
    }

    fun computeBaselineComparisons(
        cyclesAsc: List<CycleEntity>,
        trades: List<TradeEntity>
    ): List<BaselineComparisonRow> {
        val completed = cyclesAsc.filter { it.isCompleted }
        if (completed.size < 2) return emptyList()
        val tradesByCycle = trades.groupBy { it.cycleId }
        val metrics = completed.map { computeCycleMetrics(it, tradesByCycle[it.id].orEmpty()) }

        fun aggregate(title: String, leftTitle: String, rightTitle: String, left: List<CycleMetrics>, right: List<CycleMetrics>): BaselineComparisonRow {
            fun side(list: List<CycleMetrics>): Triple<Int, Long, Double?> {
                val tCount = list.sumOf { it.tradeCount }
                val wins = list.sumOf { it.wins }
                val pnl = list.sumOf { it.netPnlPaise }
                val wr = if (tCount > 0) wins.toDouble() / tCount.toDouble() else null
                return Triple(tCount, pnl, wr)
            }
            val (lt, lpnl, lwr) = side(left)
            val (rt, rpnl, rwr) = side(right)
            val lScores = left.mapNotNull { it.cycle.ruleScore }
            val rScores = right.mapNotNull { it.cycle.ruleScore }
            val lRs = left.mapNotNull { it.avgR }
            val rRs = right.mapNotNull { it.avgR }
            return BaselineComparisonRow(
                title = title,
                leftLabel = leftTitle,
                rightLabel = rightTitle,
                leftTrades = lt,
                rightTrades = rt,
                leftNetPnlPaise = lpnl,
                rightNetPnlPaise = rpnl,
                leftWinRate = lwr,
                rightWinRate = rwr,
                leftRuleScore = if (lScores.isNotEmpty()) lScores.average() else null,
                rightRuleScore = if (rScores.isNotEmpty()) rScores.average() else null,
                leftAvgR = if (lRs.isNotEmpty()) lRs.average() else null,
                rightAvgR = if (rRs.isNotEmpty()) rRs.average() else null
            )
        }

        val rows = mutableListOf<BaselineComparisonRow>()
        rows += aggregate(
            "Cycle 1 vs Latest Cycle",
            "Cycle #${metrics.first().cycle.cycleNumber}",
            "Cycle #${metrics.last().cycle.cycleNumber}",
            listOf(metrics.first()),
            listOf(metrics.last())
        )
        if (metrics.size >= 4) {
            val mid = metrics.size / 2
            rows += aggregate(
                "First Half vs Second Half",
                "First $mid Cycles",
                "Last ${metrics.size - mid} Cycles",
                metrics.take(mid),
                metrics.drop(mid)
            )
        }
        if (metrics.size >= 6) {
            rows += aggregate(
                "First 5 vs Latest 5 Cycles",
                "First 5 Cycles",
                "Latest 5 Cycles",
                metrics.take(5),
                metrics.takeLast(5)
            )
        }
        return rows
    }

    fun computeRepeatedReplayGroups(
        cyclesAsc: List<CycleEntity>,
        trades: List<TradeEntity>
    ): List<RepeatedReplayGroup> {
        val cycleNumById = cyclesAsc.associate { it.id to it.cycleNumber }
        val grouped = trades.groupBy { it.historicalDateIso to it.instrument.uppercase() }
        return grouped.entries.mapNotNull { (key, list) ->
            val distinctCycles = list.map { it.cycleId }.distinct()
            if (distinctCycles.size < 2) return@mapNotNull null
            val obs = list.map { t ->
                RepeatedReplayObservation(cycleNumber = cycleNumById[t.cycleId] ?: 0, trade = t)
            }.sortedBy { it.cycleNumber }
            RepeatedReplayGroup(
                historicalDateIso = key.first,
                instrument = key.second,
                observations = obs
            )
        }.sortedByDescending { it.observations.size }
    }

    fun generateRuleBasedWeeklyReview(
        settings: SettingsEntity,
        cycles: List<CycleEntity>,
        trades: List<TradeEntity>,
        sessions: List<BacktestSessionEntity>,
        nowMs: Long = System.currentTimeMillis()
    ): WeeklyReviewEntity {
        val tz = settings.timezoneId.ifBlank { "Asia/Kolkata" }
        val (weekStart, weekEnd) = IstDateUtils.currentWeekRangeIso(nowMs, tz)
        val completedThisWeek = cycles.filter {
            it.isCompleted && (it.completedDateIst ?: "") in weekStart..weekEnd
        }
        val weekTrades = trades.filter { it.loggedDateIst in weekStart..weekEnd }
        val weekTrainingMs = if (sessions.isNotEmpty()) {
            sessions.filter { it.dateLoggedIst in weekStart..weekEnd }.sumOf { it.activeDurationMs }
        } else {
            completedThisWeek.sumOf { it.elapsedActiveMs(nowMs) }
        }
        val scores = completedThisWeek.mapNotNull { it.ruleScore }
        val avgRule = if (scores.isNotEmpty()) scores.average() else null
        val topMistake = weekTrades.flatMap { it.mistakeTags }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: "None logged"
        val bestSetup = computeSetupStats(weekTrades, SetupRankBy.EXPECTANCY).firstOrNull()?.setupName ?: "Insufficient data"
        val totalCompleted = cycles.count { it.isCompleted }

        val summary = buildString {
            append("Week $weekStart to $weekEnd: Completed ${completedThisWeek.size} cycle(s) ")
            append("(${totalCompleted}/${settings.goalCycles} total goal) across ")
            append("${IstDateUtils.formatDurationCompact(weekTrainingMs)} of active replay time and ${weekTrades.size} logged trade(s). ")
            if (avgRule != null) {
                append("Average rule score was ${String.format("%.1f", avgRule)}/5. ")
            }
            if (topMistake != "None logged") {
                append("Most frequent mistake tag: $topMistake.")
            } else {
                append("No recurring mistake tags logged this week.")
            }
        }

        val nextFocus = when {
            topMistake != "None logged" -> "Eliminate '$topMistake' before adding volume; review rule checklist prior to entry."
            weekTrades.any { it.setupGrade in listOf("B", "C") } -> "Filter out B/C-grade setups and prioritize '$bestSetup'."
            completedThisWeek.isEmpty() -> "Complete at least 1 structured replay cycle and review daily prompts."
            else -> "Maintain rule discipline and expand sample size on '$bestSetup'."
        }

        return WeeklyReviewEntity(
            weekStartIso = weekStart,
            weekEndIso = weekEnd,
            generatedAtMs = nowMs,
            cyclesCompleted = completedThisWeek.size,
            trainingMs = weekTrainingMs,
            tradesCount = weekTrades.size,
            avgRuleScore = avgRule,
            topMistake = topMistake,
            bestSetup = bestSetup,
            summaryText = summary,
            nextWeekFocus = nextFocus
        )
    }
}
