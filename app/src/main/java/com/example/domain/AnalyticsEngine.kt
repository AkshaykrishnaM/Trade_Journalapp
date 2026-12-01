package com.example.domain

import com.example.data.local.BacktestSessionEntity
import com.example.data.local.ConfluenceRecord
import com.example.data.local.CycleEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.RuleEvaluationRecord
import com.example.data.local.SettingsEntity
import com.example.data.local.TradeEntity
import com.example.data.local.WeeklyReviewEntity
import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.random.Random

enum class PaceStatus { GOAL_MET, AHEAD, ON_TRACK, BEHIND, DEADLINE_PASSED }
enum class MilestoneStatus { DONE, DUE_TODAY, UPCOMING, OVERDUE }
enum class MistakeTrend { IMPROVING, WORSENING, FLAT, NA }
enum class SetupRankBy { AVG_R, TOTAL_R, WIN_RATE, PROFIT_FACTOR, NET_PNL }

@Serializable
data class DashboardFilter(
    val tradeMode: String? = null, // LIVE, PAPER, BACKTEST, or null for all
    val cycleId: Long? = null,
    val month: String? = null,
    val instrument: String? = null,
    val strategy: String? = null,
    val setupId: Long? = null,
    val setupName: String? = null,
    val outcome: String? = null,
    val reviewStatus: String? = null,
    val executionGrade: String? = null,
    val marketCondition: String? = null,
    val tag: String? = null,
    val confluence: String? = null,
    val searchText: String? = null,
    val dateFromIso: String? = null,
    val dateToIso: String? = null
) {
    val isActive: Boolean
        get() = tradeMode != null || cycleId != null || month != null || instrument != null ||
            strategy != null || setupId != null || setupName != null || outcome != null ||
            reviewStatus != null || executionGrade != null || marketCondition != null ||
            tag != null || confluence != null || !searchText.isNullOrBlank() ||
            !dateFromIso.isNullOrBlank() || !dateToIso.isNullOrBlank()
}

data class CycleMetrics(
    val cycle: CycleEntity,
    val tradeCount: Int,
    val closedCount: Int,
    val wins: Int,
    val losses: Int,
    val breakevens: Int,
    val openOrDraftCount: Int,
    val totalR: Double?,
    val avgR: Double?,
    val rProfitFactor: Double?,
    val maxDrawdownR: Double?,
    val grossProfitPaise: Long?,
    val grossLossPaise: Long?,
    val feesPaise: Long?,
    val netPnlPaise: Long?,
    val monetaryCoverageCount: Int,
    val maxDrawdownPaise: Long?,
    val winRate: Double?,
    val profitFactor: Double?,
    val expectancyPaise: Long?,
    val disciplineCompliancePct: Double?,
    val mistakesCount: Int,
    val bestSetup: String?,
    val worstSetup: String?,
    val usedManualSummary: Boolean,
    val rDeltaVsPrevious: Double? = null,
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
    val activeScope: String,
    val totalTradesCount: Int,
    val closedTradesCount: Int,
    val totalWins: Int,
    val totalLosses: Int,
    val totalBreakevens: Int,
    val openOrDraftTradesCount: Int,
    // R-first metrics
    val totalRealizedR: Double?,
    val overallAvgR: Double?,
    val overallRProfitFactor: Double?,
    val maxDrawdownR: Double?,
    val missingRCount: Int,
    val maxWinStreak: Int,
    val maxLossStreak: Int,
    val maeAvgR: Double?,
    val mfeAvgR: Double?,
    // Separate monetary coverage
    val monetaryCoveredCount: Int,
    val totalGrossProfitPaise: Long?,
    val totalGrossLossPaise: Long?,
    val totalNetPnlPaise: Long?,
    val overallWinRate: Double?,
    val overallProfitFactor: Double?,
    val overallExpectancyPaise: Long?,
    val overallMaxDrawdownPaise: Long?,
    val averageRuleScore: Double?,
    val overallDisciplineCompliancePct: Double?,
    val ruleAssessmentCoveragePct: Double?,
    val criticalViolationsCount: Int,
    val totalTrainingMs: Long
)

data class MistakeStat(
    val tag: String,
    val count: Int,
    val percentOfTrades: Double,
    val per100Trades: Double,
    val associatedR: Double?,
    val associatedPnlPaise: Long?,
    val avgR: Double?,
    val byCycle: Map<Int, Int>,
    val bySetup: Map<String, Int>,
    val trend: MistakeTrend,
    val mostRecentDateIso: String?
)

data class SetupStat(
    val setupId: Long?,
    val setupName: String,
    val tradeCount: Int,
    val closedCount: Int,
    val wins: Int,
    val losses: Int,
    val breakevens: Int,
    val winRate: Double?,
    val totalR: Double?,
    val avgR: Double?,
    val rProfitFactor: Double?,
    val maxDrawdownR: Double?,
    val missingRCount: Int,
    val monetaryCoverageCount: Int,
    val netPnlPaise: Long?,
    val profitFactor: Double?,
    val expectancyPaise: Long?,
    val maxDrawdownPaise: Long?,
    val mostFrequentMistake: String?,
    val ruleAdherencePct: Double?,
    val avgQualityGrade: String?,
    val lowSampleWarning: Boolean
)

data class RCurvePoint(
    val label: String,
    val cumulativeR: Double,
    val drawdownR: Double = 0.0
)

data class EquityPoint(
    val label: String,
    val cumulativePnlPaise: Long,
    val drawdownPaise: Long = 0L
)

data class RDistributionBin(
    val label: String,
    val count: Int,
    val isPositive: Boolean
)

data class CalendarHeatCell(
    val dateIso: String,
    val tradeCount: Int,
    val totalR: Double?,
    val netPnlPaise: Long?
)

data class MonthlyPerfStat(
    val month: String,
    val tradeCount: Int,
    val wins: Int,
    val winRate: Double?,
    val totalR: Double?,
    val avgR: Double?,
    val netPnlPaise: Long?
)

data class GroupPerfMetric(
    val label: String,
    val tradeCount: Int,
    val closedCount: Int,
    val wins: Int,
    val losses: Int,
    val winRate: Double?,
    val totalR: Double?,
    val avgR: Double?,
    val rProfitFactor: Double?,
    val profitFactor: Double?,
    val netPnlPaise: Long?
)

data class DisciplineAnalytics(
    val ruleCompliant: GroupPerfMetric,
    val ruleViolating: GroupPerfMetric,
    val unassessedOrNa: GroupPerfMetric,
    val compliantWins: Int,
    val compliantLosses: Int,
    val violatingWins: Int,
    val violatingLosses: Int,
    val criticalViolationsCount: Int,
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
    val leftTotalR: Double?,
    val rightTotalR: Double?,
    val leftNetPnlPaise: Long?,
    val rightNetPnlPaise: Long?,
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
    val datasetName: String,
    val observations: List<RepeatedReplayObservation>
)

data class MonteCarloResult(
    val eligible: Boolean,
    val sampleSize: Int,
    val minRequiredSample: Int = 15,
    val seed: Long,
    val iterations: Int,
    val tradesPerRun: Int,
    val p10TerminalR: Double? = null,
    val medianTerminalR: Double? = null,
    val p90TerminalR: Double? = null,
    val p95MaxDrawdownR: Double? = null,
    val medianCurveR: List<Double> = emptyList(),
    val p10CurveR: List<Double> = emptyList(),
    val p90CurveR: List<Double> = emptyList(),
    val caveat: String = "Bootstrap resampling with replacement assumes i.i.d. historical trades without slippage/regime correlation; hypothetical only."
)

object AnalyticsEngine {

    fun filterTrades(trades: List<TradeEntity>, filter: DashboardFilter): List<TradeEntity> {
        if (!filter.isActive) return trades
        val query = filter.searchText?.trim()?.lowercase().orEmpty()
        return trades.filter { t ->
            val matchMode = filter.tradeMode == null || t.tradeMode.equals(filter.tradeMode, ignoreCase = true)
            val matchCycle = filter.cycleId == null || t.cycleId == filter.cycleId
            val matchMonth = filter.month == null || t.historicalMonth.equals(filter.month, ignoreCase = true)
            val matchInst = filter.instrument == null || t.instrument.equals(filter.instrument, ignoreCase = true)
            val matchStrat = filter.strategy == null || t.strategyName.equals(filter.strategy, ignoreCase = true)
            val matchSetupId = filter.setupId == null || t.setupId == filter.setupId
            val matchSetupName = filter.setupName == null || t.setupName.equals(filter.setupName, ignoreCase = true)
            val matchOutcome = filter.outcome == null || t.outcome.equals(filter.outcome, ignoreCase = true)
            val matchReview = filter.reviewStatus == null || t.reviewStatus.equals(filter.reviewStatus, ignoreCase = true)
            val matchGrade = filter.executionGrade == null || t.setupGrade.equals(filter.executionGrade, ignoreCase = true)
            val matchCond = filter.marketCondition == null || t.marketCondition.equals(filter.marketCondition, ignoreCase = true)
            val matchTag = filter.tag == null || t.mistakeTags.any { it.equals(filter.tag, ignoreCase = true) }
            val matchConf = filter.confluence == null || t.confluences().any {
                it.name.equals(filter.confluence, ignoreCase = true) && it.state == ConfluenceRecord.STATE_PRESENT
            }
            val matchText = query.isEmpty() || listOf(
                t.instrument,
                t.setupName,
                t.strategyName,
                t.notes,
                t.lesson,
                t.entryModel,
                t.mistakeTags.joinToString(" ")
            ).any { it.lowercase().contains(query) }
            val matchFrom = filter.dateFromIso.isNullOrBlank() || t.historicalDateIso >= filter.dateFromIso
            val matchTo = filter.dateToIso.isNullOrBlank() || t.historicalDateIso <= filter.dateToIso

            matchMode && matchCycle && matchMonth && matchInst && matchStrat &&
                matchSetupId && matchSetupName && matchOutcome && matchReview &&
                matchGrade && matchCond && matchTag && matchConf && matchText &&
                matchFrom && matchTo
        }
    }

    private fun computeStreaks(orderedTrades: List<TradeEntity>): Pair<Int, Int> {
        var maxWin = 0
        var maxLoss = 0
        var curWin = 0
        var curLoss = 0
        for (t in orderedTrades) {
            when (t.outcome) {
                TradeEntity.OUTCOME_WIN -> {
                    curWin++
                    curLoss = 0
                    if (curWin > maxWin) maxWin = curWin
                }
                TradeEntity.OUTCOME_LOSS -> {
                    curLoss++
                    curWin = 0
                    if (curLoss > maxLoss) maxLoss = curLoss
                }
                else -> {
                    curWin = 0
                    curLoss = 0
                }
            }
        }
        return maxWin to maxLoss
    }

    private fun computeRStats(ordered: List<TradeEntity>): RSummary {
        val validRs = ordered.filter { it.isClosed }.mapNotNull { it.rMultiple }
        if (validRs.isEmpty()) {
            return RSummary(
                totalR = null,
                avgR = null,
                rProfitFactor = null,
                maxDrawdownR = null,
                missingRCount = ordered.count { it.isClosed && it.rMultiple == null }
            )
        }
        var sumR = 0.0
        var posR = 0.0
        var negR = 0.0
        var peak = 0.0
        var maxDd = 0.0
        for (r in validRs) {
            sumR += r
            if (r > 0.0) posR += r else if (r < 0.0) negR += -r
            if (sumR > peak) peak = sumR
            val dd = peak - sumR
            if (dd > maxDd) maxDd = dd
        }
        val pfR = when {
            negR == 0.0 && posR > 0.0 -> Double.POSITIVE_INFINITY
            negR == 0.0 -> null
            else -> posR / negR
        }
        return RSummary(
            totalR = sumR,
            avgR = sumR / validRs.size.toDouble(),
            rProfitFactor = pfR,
            maxDrawdownR = maxDd,
            missingRCount = ordered.count { it.isClosed && it.rMultiple == null }
        )
    }

    private data class RSummary(
        val totalR: Double?,
        val avgR: Double?,
        val rProfitFactor: Double?,
        val maxDrawdownR: Double?,
        val missingRCount: Int
    )

    fun computeCycleMetrics(cycle: CycleEntity, cycleTrades: List<TradeEntity>): CycleMetrics {
        if (cycleTrades.isNotEmpty()) {
            val ordered = cycleTrades.sortedWith(compareBy<TradeEntity> { it.historicalDateIso }.thenBy { it.createdAtMs })
            var wins = 0
            var losses = 0
            var breakevens = 0
            var openDrafts = 0
            var grossProfit = 0L
            var grossLoss = 0L
            var fees = 0L
            var netPnl = 0L
            var peakPnl = 0L
            var maxDdPnl = 0L
            var monetaryCount = 0
            var compSum = 0.0
            var compCount = 0
            var mistakeTotal = 0

            for (t in ordered) {
                when (t.outcome) {
                    TradeEntity.OUTCOME_WIN -> wins++
                    TradeEntity.OUTCOME_LOSS -> losses++
                    TradeEntity.OUTCOME_BREAKEVEN -> breakevens++
                    else -> openDrafts++
                }
                val tradeNet = t.netPnlPaise
                if (tradeNet != null && t.isClosed) {
                    monetaryCount++
                    grossProfit += (t.grossProfitPaise ?: if (tradeNet > 0L) tradeNet else 0L).coerceAtLeast(0L)
                    grossLoss += (t.grossLossPaise ?: if (tradeNet < 0L) -tradeNet else 0L).coerceAtLeast(0L)
                    fees += (t.feesPaise ?: 0L).coerceAtLeast(0L)
                    netPnl += tradeNet
                    if (netPnl > peakPnl) peakPnl = netPnl
                    val dd = peakPnl - netPnl
                    if (dd > maxDdPnl) maxDdPnl = dd
                }
                val (score, _) = t.weightedComplianceScoreOrNull()
                if (score != null) {
                    compSum += score
                    compCount++
                }
                mistakeTotal += t.mistakeTags.size
            }

            val closed = wins + losses + breakevens
            val winRate = if (closed > 0) wins.toDouble() / closed.toDouble() else null
            val rStats = computeRStats(ordered)
            val pf = when {
                monetaryCount == 0 -> null
                grossLoss == 0L && grossProfit > 0L -> Double.POSITIVE_INFINITY
                grossLoss == 0L -> null
                else -> grossProfit.toDouble() / grossLoss.toDouble()
            }
            val expectancy = if (monetaryCount > 0) netPnl / monetaryCount.toLong() else null
            val setupStats = computeSetupStats(ordered, SetupRankBy.AVG_R)
            val bestSetup = setupStats.maxByOrNull { it.avgR ?: Double.NEGATIVE_INFINITY }?.setupName
            val worstSetup = setupStats.minByOrNull { it.avgR ?: Double.POSITIVE_INFINITY }?.setupName

            return CycleMetrics(
                cycle = cycle,
                tradeCount = ordered.size,
                closedCount = closed,
                wins = wins,
                losses = losses,
                breakevens = breakevens,
                openOrDraftCount = openDrafts,
                totalR = rStats.totalR,
                avgR = rStats.avgR,
                rProfitFactor = rStats.rProfitFactor,
                maxDrawdownR = rStats.maxDrawdownR,
                grossProfitPaise = if (monetaryCount > 0) grossProfit else null,
                grossLossPaise = if (monetaryCount > 0) grossLoss else null,
                feesPaise = if (monetaryCount > 0) fees else null,
                netPnlPaise = if (monetaryCount > 0) netPnl else null,
                monetaryCoverageCount = monetaryCount,
                maxDrawdownPaise = if (monetaryCount > 0) maxDdPnl else null,
                winRate = winRate,
                profitFactor = pf,
                expectancyPaise = expectancy,
                disciplineCompliancePct = if (compCount > 0) (compSum / compCount.toDouble()) * 100.0 else null,
                mistakesCount = mistakeTotal + cycle.mistakeTags.size,
                bestSetup = bestSetup,
                worstSetup = worstSetup,
                usedManualSummary = false
            )
        } else if (cycle.manualSummaryUsed) {
            val total = (cycle.manualWins + cycle.manualLosses + cycle.manualBreakevens).coerceAtLeast(0)
            val winRate = if (total > 0) cycle.manualWins.toDouble() / total.toDouble() else null
            val grossProfit = when {
                cycle.manualGrossProfitPaise > 0L -> cycle.manualGrossProfitPaise
                cycle.manualNetPnlPaise > 0L -> cycle.manualNetPnlPaise
                else -> 0L
            }
            val grossLoss = when {
                cycle.manualGrossLossPaise > 0L -> cycle.manualGrossLossPaise
                cycle.manualNetPnlPaise < 0L -> -cycle.manualNetPnlPaise
                else -> 0L
            }
            val pf = when {
                total == 0 -> null
                grossLoss == 0L && grossProfit > 0L -> Double.POSITIVE_INFINITY
                grossLoss == 0L -> null
                else -> grossProfit.toDouble() / grossLoss.toDouble()
            }
            val expectancy = if (total > 0) cycle.manualNetPnlPaise / total.toLong() else null
            val hasMoney = cycle.manualNetPnlPaise != 0L || grossProfit > 0L || grossLoss > 0L
            return CycleMetrics(
                cycle = cycle,
                tradeCount = total,
                closedCount = total,
                wins = cycle.manualWins,
                losses = cycle.manualLosses,
                breakevens = cycle.manualBreakevens,
                openOrDraftCount = 0,
                totalR = if (cycle.manualAvgR != null && total > 0) cycle.manualAvgR * total else null,
                avgR = cycle.manualAvgR,
                rProfitFactor = null,
                maxDrawdownR = null,
                grossProfitPaise = if (hasMoney) grossProfit else null,
                grossLossPaise = if (hasMoney) grossLoss else null,
                feesPaise = if (hasMoney) cycle.manualFeesPaise else null,
                netPnlPaise = if (hasMoney) cycle.manualNetPnlPaise else null,
                monetaryCoverageCount = if (hasMoney) total else 0,
                maxDrawdownPaise = if (hasMoney) cycle.manualMaxDrawdownPaise.coerceAtLeast(0L) else null,
                winRate = winRate,
                profitFactor = pf,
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
                closedCount = 0,
                wins = 0,
                losses = 0,
                breakevens = 0,
                openOrDraftCount = 0,
                totalR = null,
                avgR = null,
                rProfitFactor = null,
                maxDrawdownR = null,
                grossProfitPaise = null,
                grossLossPaise = null,
                feesPaise = null,
                netPnlPaise = null,
                monetaryCoverageCount = 0,
                maxDrawdownPaise = null,
                winRate = null,
                profitFactor = null,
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
        val backtestTrades = trades.filter { it.tradeMode == TradeEntity.MODE_BACKTEST }
        val tradesByCycle = backtestTrades.groupBy { it.cycleId }
        val base = cyclesAsc.map { c -> computeCycleMetrics(c, tradesByCycle[c.id].orEmpty()) }
        return base.mapIndexed { idx, cm ->
            if (idx == 0) cm
            else {
                val prev = base[idx - 1]
                val rDelta = if (cm.avgR != null && prev.avgR != null) cm.avgR - prev.avgR else null
                val pnlDelta = if (cm.netPnlPaise != null && prev.netPnlPaise != null) cm.netPnlPaise - prev.netPnlPaise else null
                val scoreDelta = if (cm.cycle.ruleScore != null && prev.cycle.ruleScore != null) {
                    cm.cycle.ruleScore - prev.cycle.ruleScore
                } else null
                cm.copy(
                    rDeltaVsPrevious = rDelta,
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
        filter: DashboardFilter = DashboardFilter(tradeMode = settings.dashboardScope),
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

        val effectiveFilter = if (filter.tradeMode == null) filter.copy(tradeMode = settings.dashboardScope) else filter
        val scopedTrades = filterTrades(trades, effectiveFilter)
            .sortedWith(compareBy<TradeEntity> { it.historicalDateIso }.thenBy { it.createdAtMs })

        val wins = scopedTrades.count { it.outcome == TradeEntity.OUTCOME_WIN }
        val losses = scopedTrades.count { it.outcome == TradeEntity.OUTCOME_LOSS }
        val breakevens = scopedTrades.count { it.outcome == TradeEntity.OUTCOME_BREAKEVEN }
        val closedCount = wins + losses + breakevens
        val openOrDraft = scopedTrades.size - closedCount

        val rSummary = computeRStats(scopedTrades)
        val (maxWinStreak, maxLossStreak) = computeStreaks(scopedTrades.filter { it.isClosed })

        val maes = scopedTrades.mapNotNull { it.maeR }
        val mfes = scopedTrades.mapNotNull { it.mfeR }

        var gp = 0L
        var gl = 0L
        var net = 0L
        var peak = 0L
        var maxDd = 0L
        var moneyCount = 0
        for (t in scopedTrades) {
            val tNet = t.netPnlPaise
            if (tNet != null && t.isClosed) {
                moneyCount++
                gp += (t.grossProfitPaise ?: if (tNet > 0L) tNet else 0L).coerceAtLeast(0L)
                gl += (t.grossLossPaise ?: if (tNet < 0L) -tNet else 0L).coerceAtLeast(0L)
                net += tNet
                if (net > peak) peak = net
                val curDd = peak - net
                if (curDd > maxDd) maxDd = curDd
            }
        }

        val compScores = scopedTrades.map { it.weightedComplianceScoreOrNull() }
        val validScores = compScores.mapNotNull { it.first }
        val avgCompliancePct = if (validScores.isNotEmpty()) validScores.average() * 100.0 else null
        val avgCoveragePct = if (compScores.isNotEmpty()) compScores.map { it.second }.average() else null
        val critViolations = scopedTrades.count { it.hasCriticalViolation() }

        val recentTopMistake = scopedTrades.takeLast(25)
            .flatMap { it.mistakeTags }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key

        val winRate = if (closedCount > 0) wins.toDouble() / closedCount.toDouble() else null
        val pf = when {
            moneyCount == 0 -> null
            gl == 0L && gp > 0L -> Double.POSITIVE_INFINITY
            gl == 0L -> null
            else -> gp.toDouble() / gl.toDouble()
        }

        val ruleScores = cycles.filter { it.isCompleted }.mapNotNull { it.ruleScore }
        val avgRuleScore = if (ruleScores.isNotEmpty()) ruleScores.average() else null
        val totalTrainingMs = cycles.sumOf { it.elapsedActiveMs(nowMs) }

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
            activeScope = effectiveFilter.tradeMode ?: settings.dashboardScope,
            totalTradesCount = scopedTrades.size,
            closedTradesCount = closedCount,
            totalWins = wins,
            totalLosses = losses,
            totalBreakevens = breakevens,
            openOrDraftTradesCount = openOrDraft,
            totalRealizedR = rSummary.totalR,
            overallAvgR = rSummary.avgR,
            overallRProfitFactor = rSummary.rProfitFactor,
            maxDrawdownR = rSummary.maxDrawdownR,
            missingRCount = rSummary.missingRCount,
            maxWinStreak = maxWinStreak,
            maxLossStreak = maxLossStreak,
            maeAvgR = if (maes.isNotEmpty()) maes.average() else null,
            mfeAvgR = if (mfes.isNotEmpty()) mfes.average() else null,
            monetaryCoveredCount = moneyCount,
            totalGrossProfitPaise = if (moneyCount > 0) gp else null,
            totalGrossLossPaise = if (moneyCount > 0) gl else null,
            totalNetPnlPaise = if (moneyCount > 0) net else null,
            overallWinRate = winRate,
            overallProfitFactor = pf,
            overallExpectancyPaise = if (moneyCount > 0) net / moneyCount.toLong() else null,
            overallMaxDrawdownPaise = if (moneyCount > 0) maxDd else null,
            averageRuleScore = avgRuleScore,
            overallDisciplineCompliancePct = avgCompliancePct,
            ruleAssessmentCoveragePct = avgCoveragePct,
            criticalViolationsCount = critViolations,
            totalTrainingMs = totalTrainingMs
        )
    }

    fun evaluateTradeRuleViolations(
        settings: SettingsEntity,
        existingSameScopeTrades: List<TradeEntity>,
        editingTradeId: Long?,
        historicalDateIso: String,
        direction: String,
        entryPaise: Long?,
        stopPaise: Long?,
        targetPaise: Long?,
        plannedRr: Double? = null,
        secondTradeJustification: String = ""
    ): List<String> {
        val warnings = mutableListOf<String>()
        val sameDayOthers = existingSameScopeTrades.filter {
            it.historicalDateIso == historicalDateIso && it.id != editingTradeId
        }

        if (settings.maxTradesPerDay > 0 && sameDayOthers.size >= settings.maxTradesPerDay) {
            val suffix = if (secondTradeJustification.isNotBlank()) " (acknowledged)" else ""
            warnings.add(
                "Daily limit exceeded: ${sameDayOthers.size + 1} trades on $historicalDateIso (limit: ${settings.maxTradesPerDay})$suffix"
            )
        }

        val lossCountToday = sameDayOthers.count { it.outcome == TradeEntity.OUTCOME_LOSS }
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
                val calcPlannedRr = rewardPerUnit.toDouble() / riskPerUnit.toDouble()
                if (calcPlannedRr < settings.minPlannedRr) {
                    warnings.add(
                        "Planned R:R is ${String.format("%.2f", calcPlannedRr)} (below minimum 1:${String.format("%.1f", settings.minPlannedRr)})"
                    )
                }
            }
        } else if (plannedRr != null && settings.minPlannedRr > 0.0 && plannedRr < settings.minPlannedRr) {
            warnings.add(
                "Planned R:R is ${String.format("%.2f", plannedRr)} (below minimum 1:${String.format("%.1f", settings.minPlannedRr)})"
            )
        }
        return warnings
    }

    fun computeRCurve(cyclesAsc: List<CycleEntity>, trades: List<TradeEntity>): List<RCurvePoint> {
        val cycleOrder = cyclesAsc.mapIndexed { idx, c -> c.id to idx }.toMap()
        val ordered = trades.filter { it.isClosed && it.rMultiple != null }.sortedWith(
            compareBy<TradeEntity> { cycleOrder[it.cycleId] ?: Int.MAX_VALUE }
                .thenBy { it.historicalDateIso }
                .thenBy { it.createdAtMs }
        )
        var runR = 0.0
        var peakR = 0.0
        return ordered.mapIndexed { idx, trade ->
            runR += trade.rMultiple ?: 0.0
            if (runR > peakR) peakR = runR
            RCurvePoint("T${idx + 1}", runR, (peakR - runR).coerceAtLeast(0.0))
        }
    }

    fun computeEquityCurve(cyclesAsc: List<CycleEntity>, trades: List<TradeEntity>): List<EquityPoint> {
        val monetaryTrades = trades.filter { it.isClosed && it.netPnlPaise != null }
        val points = mutableListOf<EquityPoint>()
        var runningPnl = 0L
        var peak = 0L

        if (monetaryTrades.isNotEmpty()) {
            val cycleOrder = cyclesAsc.mapIndexed { idx, c -> c.id to idx }.toMap()
            val sortedTrades = monetaryTrades.sortedWith(
                compareBy<TradeEntity> { cycleOrder[it.cycleId] ?: Int.MAX_VALUE }
                    .thenBy { it.historicalDateIso }
                    .thenBy { it.createdAtMs }
            )
            sortedTrades.forEachIndexed { idx, trade ->
                runningPnl += trade.netPnlPaise ?: 0L
                if (runningPnl > peak) peak = runningPnl
                val dd = (peak - runningPnl).coerceAtLeast(0L)
                points.add(EquityPoint("T${idx + 1}", runningPnl, dd))
            }
        } else if (trades.isEmpty()) {
            val manualCycles = cyclesAsc.filter { it.isCompleted && it.manualSummaryUsed && it.manualNetPnlPaise != 0L }
            manualCycles.forEach { c ->
                runningPnl += c.manualNetPnlPaise
                if (runningPnl > peak) peak = runningPnl
                val dd = (peak - runningPnl).coerceAtLeast(0L)
                points.add(EquityPoint("C${c.cycleNumber}", runningPnl, dd))
            }
        }
        return points
    }

    fun computeRDistribution(trades: List<TradeEntity>): List<RDistributionBin> {
        val rs = trades.filter { it.isClosed }.mapNotNull { it.rMultiple }
        if (rs.isEmpty()) return emptyList()
        val buckets = listOf(
            "< -2R" to { r: Double -> r < -2.0 },
            "-2R..-1R" to { r: Double -> r >= -2.0 && r < -1.0 },
            "-1R..0R" to { r: Double -> r >= -1.0 && r < 0.0 },
            "0R" to { r: Double -> r == 0.0 },
            "0R..1R" to { r: Double -> r > 0.0 && r <= 1.0 },
            "1R..2R" to { r: Double -> r > 1.0 && r <= 2.0 },
            "2R..3R" to { r: Double -> r > 2.0 && r <= 3.0 },
            "> 3R" to { r: Double -> r > 3.0 }
        )
        return buckets.mapIndexed { idx, (label, pred) ->
            RDistributionBin(label = label, count = rs.count(pred), isPositive = idx >= 4)
        }
    }

    fun computeCalendarHeatmap(trades: List<TradeEntity>, useLoggedDate: Boolean): List<CalendarHeatCell> {
        if (trades.isEmpty()) return emptyList()
        return trades.groupBy { if (useLoggedDate) it.loggedDateIst else it.historicalDateIso }
            .entries
            .sortedBy { it.key }
            .map { (date, list) ->
                val rs = list.mapNotNull { it.rMultiple }
                val moneys = list.mapNotNull { it.netPnlPaise }
                CalendarHeatCell(
                    dateIso = date,
                    tradeCount = list.size,
                    totalR = if (rs.isNotEmpty()) rs.sum() else null,
                    netPnlPaise = if (moneys.isNotEmpty()) moneys.sum() else null
                )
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
            val moneys = affected.mapNotNull { it.netPnlPaise }
            val validRs = affected.mapNotNull { it.rMultiple }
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
                associatedR = if (validRs.isNotEmpty()) validRs.sum() else null,
                associatedPnlPaise = if (moneys.isNotEmpty()) moneys.sum() else null,
                avgR = if (validRs.isNotEmpty()) validRs.average() else null,
                byCycle = byCycle,
                bySetup = bySetup,
                trend = trend,
                mostRecentDateIso = mostRecent
            )
        }.sortedByDescending { it.count }
    }

    fun computeSetupStats(
        trades: List<TradeEntity>,
        rankBy: SetupRankBy = SetupRankBy.AVG_R
    ): List<SetupStat> {
        if (trades.isEmpty()) return emptyList()
        val grouped = trades.groupBy { (it.setupId) to it.setupName.ifBlank { "Unspecified" } }
        val stats = grouped.entries.map { (key, list) ->
            val ordered = list.sortedWith(compareBy<TradeEntity> { it.historicalDateIso }.thenBy { it.createdAtMs })
            val wins = ordered.count { it.outcome == TradeEntity.OUTCOME_WIN }
            val losses = ordered.count { it.outcome == TradeEntity.OUTCOME_LOSS }
            val breakevens = ordered.count { it.outcome == TradeEntity.OUTCOME_BREAKEVEN }
            val closed = wins + losses + breakevens
            val winRate = if (closed > 0) wins.toDouble() / closed.toDouble() else null
            val rStats = computeRStats(ordered)

            val moneyTrades = ordered.filter { it.isClosed && it.netPnlPaise != null }
            val gp = moneyTrades.sumOf { (it.grossProfitPaise ?: 0L).coerceAtLeast(0L) }
            val gl = moneyTrades.sumOf { (it.grossLossPaise ?: 0L).coerceAtLeast(0L) }
            val pf = when {
                moneyTrades.isEmpty() -> null
                gl == 0L && gp > 0L -> Double.POSITIVE_INFINITY
                gl == 0L -> null
                else -> gp.toDouble() / gl.toDouble()
            }
            val totalNet = if (moneyTrades.isNotEmpty()) moneyTrades.sumOf { it.netPnlPaise ?: 0L } else null
            val expectancy = if (moneyTrades.isNotEmpty()) totalNet!! / moneyTrades.size.toLong() else null
            val maxDd = if (moneyTrades.size >= 3) {
                var run = 0L; var peak = 0L; var dd = 0L
                for (t in moneyTrades) {
                    run += t.netPnlPaise ?: 0L
                    if (run > peak) peak = run
                    val cur = peak - run
                    if (cur > dd) dd = cur
                }
                dd
            } else null

            val topMistake = ordered.flatMap { it.mistakeTags }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
            val compScores = ordered.mapNotNull { it.weightedComplianceScoreOrNull().first }
            val ruleAdherence = if (compScores.isNotEmpty()) compScores.average() * 100.0 else null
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
                setupId = key.first,
                setupName = key.second,
                tradeCount = ordered.size,
                closedCount = closed,
                wins = wins,
                losses = losses,
                breakevens = breakevens,
                winRate = winRate,
                totalR = rStats.totalR,
                avgR = rStats.avgR,
                rProfitFactor = rStats.rProfitFactor,
                maxDrawdownR = rStats.maxDrawdownR,
                missingRCount = rStats.missingRCount,
                monetaryCoverageCount = moneyTrades.size,
                netPnlPaise = totalNet,
                profitFactor = pf,
                expectancyPaise = expectancy,
                maxDrawdownPaise = maxDd,
                mostFrequentMistake = topMistake,
                ruleAdherencePct = ruleAdherence,
                avgQualityGrade = avgGrade,
                lowSampleWarning = closed < 10
            )
        }

        return when (rankBy) {
            SetupRankBy.AVG_R -> stats.sortedByDescending { it.avgR ?: Double.NEGATIVE_INFINITY }
            SetupRankBy.TOTAL_R -> stats.sortedByDescending { it.totalR ?: Double.NEGATIVE_INFINITY }
            SetupRankBy.WIN_RATE -> stats.sortedByDescending { it.winRate ?: -1.0 }
            SetupRankBy.PROFIT_FACTOR -> stats.sortedByDescending {
                val pf = it.rProfitFactor ?: it.profitFactor
                when {
                    pf == null -> -1.0
                    pf.isInfinite() -> Double.MAX_VALUE
                    else -> pf
                }
            }
            SetupRankBy.NET_PNL -> stats.sortedByDescending { it.netPnlPaise ?: Long.MIN_VALUE }
        }
    }

    fun computeMonthlyPerformance(trades: List<TradeEntity>, monthsOrder: List<String>): List<MonthlyPerfStat> {
        if (trades.isEmpty()) return emptyList()
        val byMonth = trades.groupBy { it.historicalMonth.ifBlank { it.historicalDateIso.take(7) } }
        val orderedKeys = (monthsOrder + byMonth.keys).distinct()
        return orderedKeys.mapNotNull { month ->
            val list = byMonth[month] ?: return@mapNotNull null
            val wins = list.count { it.outcome == TradeEntity.OUTCOME_WIN }
            val closed = list.count { it.isClosed }
            val rs = list.filter { it.isClosed }.mapNotNull { it.rMultiple }
            val moneys = list.filter { it.isClosed }.mapNotNull { it.netPnlPaise }
            MonthlyPerfStat(
                month = month,
                tradeCount = list.size,
                wins = wins,
                winRate = if (closed > 0) wins.toDouble() / closed.toDouble() else null,
                totalR = if (rs.isNotEmpty()) rs.sum() else null,
                avgR = if (rs.isNotEmpty()) rs.average() else null,
                netPnlPaise = if (moneys.isNotEmpty()) moneys.sum() else null
            )
        }
    }

    private fun summarizeGroup(label: String, list: List<TradeEntity>): GroupPerfMetric {
        if (list.isEmpty()) {
            return GroupPerfMetric(label, 0, 0, 0, 0, null, null, null, null, null, null)
        }
        val wins = list.count { it.outcome == TradeEntity.OUTCOME_WIN }
        val losses = list.count { it.outcome == TradeEntity.OUTCOME_LOSS }
        val closed = list.count { it.isClosed }
        val rStats = computeRStats(list)
        val moneyTrades = list.filter { it.isClosed && it.netPnlPaise != null }
        val gp = moneyTrades.sumOf { (it.grossProfitPaise ?: 0L).coerceAtLeast(0L) }
        val gl = moneyTrades.sumOf { (it.grossLossPaise ?: 0L).coerceAtLeast(0L) }
        val pf = when {
            moneyTrades.isEmpty() -> null
            gl == 0L && gp > 0L -> Double.POSITIVE_INFINITY
            gl == 0L -> null
            else -> gp.toDouble() / gl.toDouble()
        }
        return GroupPerfMetric(
            label = label,
            tradeCount = list.size,
            closedCount = closed,
            wins = wins,
            losses = losses,
            winRate = if (closed > 0) wins.toDouble() / closed.toDouble() else null,
            totalR = rStats.totalR,
            avgR = rStats.avgR,
            rProfitFactor = rStats.rProfitFactor,
            profitFactor = pf,
            netPnlPaise = if (moneyTrades.isNotEmpty()) moneyTrades.sumOf { it.netPnlPaise ?: 0L } else null
        )
    }

    fun computeDisciplineAnalytics(trades: List<TradeEntity>): DisciplineAnalytics {
        val unassessed = mutableListOf<TradeEntity>()
        val compliant = mutableListOf<TradeEntity>()
        val violating = mutableListOf<TradeEntity>()

        for (t in trades) {
            val (score, _) = t.weightedComplianceScoreOrNull()
            when {
                score == null -> unassessed.add(t)
                t.ruleViolations.isEmpty() && !t.hasCriticalViolation() && score >= 0.99 -> compliant.add(t)
                else -> violating.add(t)
            }
        }

        val compliantWins = compliant.count { it.outcome == TradeEntity.OUTCOME_WIN }
        val compliantLosses = compliant.count { it.outcome == TradeEntity.OUTCOME_LOSS }
        val violatingWins = violating.count { it.outcome == TradeEntity.OUTCOME_WIN }
        val violatingLosses = violating.count { it.outcome == TradeEntity.OUTCOME_LOSS }
        val critCount = trades.count { it.hasCriticalViolation() }

        val aPlus = trades.filter { it.setupGrade == "A+" }
        val lower = trades.filter { it.setupGrade in listOf("A", "B", "C") }
        val planned = trades.filter { it.executionType == "PLANNED" }
        val impulsive = trades.filter { it.executionType == "IMPULSIVE" }

        val byDay = trades.groupBy { (it.tradeMode to it.cycleId) to it.historicalDateIso }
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
            unassessedOrNa = summarizeGroup("Unassessed / N/A", unassessed),
            compliantWins = compliantWins,
            compliantLosses = compliantLosses,
            violatingWins = violatingWins,
            violatingLosses = violatingLosses,
            criticalViolationsCount = critCount,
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
        val backtestTrades = trades.filter { it.tradeMode == TradeEntity.MODE_BACKTEST }
        val tradesByCycle = backtestTrades.groupBy { it.cycleId }
        val metrics = completed.map { computeCycleMetrics(it, tradesByCycle[it.id].orEmpty()) }

        fun aggregate(title: String, leftTitle: String, rightTitle: String, left: List<CycleMetrics>, right: List<CycleMetrics>): BaselineComparisonRow {
            fun side(list: List<CycleMetrics>): Triple<Int, Double?, Long?> {
                val closed = list.sumOf { it.closedCount }
                val wins = list.sumOf { it.wins }
                val wr = if (closed > 0) wins.toDouble() / closed.toDouble() else null
                val pnls = list.mapNotNull { it.netPnlPaise }
                return Triple(list.sumOf { it.tradeCount }, wr, if (pnls.isNotEmpty()) pnls.sum() else null)
            }
            val (lt, lwr, lpnl) = side(left)
            val (rt, rwr, rpnl) = side(right)
            val lTotalRs = left.mapNotNull { it.totalR }
            val rTotalRs = right.mapNotNull { it.totalR }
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
                leftTotalR = if (lTotalRs.isNotEmpty()) lTotalRs.sum() else null,
                rightTotalR = if (rTotalRs.isNotEmpty()) rTotalRs.sum() else null,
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
        val backtestWithCycle = trades.filter { it.tradeMode == TradeEntity.MODE_BACKTEST && it.cycleId != null }
        val grouped = backtestWithCycle.groupBy {
            Triple(it.historicalDateIso, it.instrument.uppercase(), it.datasetName.ifBlank { "Default" })
        }
        return grouped.entries.mapNotNull { (key, list) ->
            val distinctCycles = list.mapNotNull { it.cycleId }.distinct()
            if (distinctCycles.size < 2) return@mapNotNull null
            val obs = list.map { t ->
                RepeatedReplayObservation(cycleNumber = cycleNumById[t.cycleId] ?: 0, trade = t)
            }.sortedBy { it.cycleNumber }
            RepeatedReplayGroup(
                historicalDateIso = key.first,
                instrument = key.second,
                datasetName = key.third,
                observations = obs
            )
        }.sortedByDescending { it.observations.size }
    }

    /**
     * Deterministic, seeded bootstrap Monte Carlo over real closed realized R outcomes.
     * Strictly gated behind at least 15 closed R observations.
     */
    fun runMonteCarloBootstrap(
        rValues: List<Double>,
        seed: Long = 42L,
        iterations: Int = 250,
        tradesPerRun: Int = rValues.size.coerceIn(15, 100)
    ): MonteCarloResult {
        if (rValues.size < 15) {
            return MonteCarloResult(
                eligible = false,
                sampleSize = rValues.size,
                seed = seed,
                iterations = iterations,
                tradesPerRun = tradesPerRun
            )
        }
        val safeIterations = iterations.coerceIn(50, 1000)
        val safeTrades = tradesPerRun.coerceIn(10, 200)
        val rng = Random(seed)

        val terminalRs = DoubleArray(safeIterations)
        val maxDds = DoubleArray(safeIterations)
        val curvesByStep = Array(safeTrades) { DoubleArray(safeIterations) }

        for (iter in 0 until safeIterations) {
            var equity = 0.0
            var peak = 0.0
            var maxDd = 0.0
            for (step in 0 until safeTrades) {
                val r = rValues[rng.nextInt(rValues.size)]
                equity += r
                if (equity > peak) peak = equity
                val dd = peak - equity
                if (dd > maxDd) maxDd = dd
                curvesByStep[step][iter] = equity
            }
            terminalRs[iter] = equity
            maxDds[iter] = maxDd
        }

        terminalRs.sort()
        maxDds.sort()

        fun percentile(sorted: DoubleArray, p: Double): Double {
            if (sorted.isEmpty()) return 0.0
            val idx = ((sorted.size - 1) * p).toInt().coerceIn(0, sorted.lastIndex)
            return sorted[idx]
        }

        val p10Curve = MutableList(safeTrades) { 0.0 }
        val medCurve = MutableList(safeTrades) { 0.0 }
        val p90Curve = MutableList(safeTrades) { 0.0 }
        for (step in 0 until safeTrades) {
            curvesByStep[step].sort()
            p10Curve[step] = percentile(curvesByStep[step], 0.10)
            medCurve[step] = percentile(curvesByStep[step], 0.50)
            p90Curve[step] = percentile(curvesByStep[step], 0.90)
        }

        return MonteCarloResult(
            eligible = true,
            sampleSize = rValues.size,
            seed = seed,
            iterations = safeIterations,
            tradesPerRun = safeTrades,
            p10TerminalR = percentile(terminalRs, 0.10),
            medianTerminalR = percentile(terminalRs, 0.50),
            p90TerminalR = percentile(terminalRs, 0.90),
            p95MaxDrawdownR = percentile(maxDds, 0.95),
            medianCurveR = medCurve,
            p10CurveR = p10Curve,
            p90CurveR = p90Curve
        )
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
        val bestSetup = computeSetupStats(weekTrades, SetupRankBy.AVG_R).firstOrNull()?.setupName ?: "Insufficient data"
        val rStats = computeRStats(weekTrades)
        val totalCompleted = cycles.count { it.isCompleted }

        val summary = buildString {
            append("Week $weekStart to $weekEnd: Completed ${completedThisWeek.size} cycle(s) ")
            append("(${totalCompleted}/${settings.goalCycles} total goal) across ")
            append("${IstDateUtils.formatDurationCompact(weekTrainingMs)} of active replay time and ${weekTrades.size} logged trade(s). ")
            rStats.totalR?.let { tr ->
                append("Combined R: ${FinanceUtils.formatRMultiple(tr)}. ")
            }
            if (avgRule != null) {
                append("Average cycle rule score was ${String.format("%.1f", avgRule)}/5. ")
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
            weekTrades.isEmpty() && completedThisWeek.isEmpty() -> "Record pre-market plan or complete a focused training cycle."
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
