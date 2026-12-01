package com.example

import com.example.data.local.BacktestSessionEntity
import com.example.data.local.ConfluenceRecord
import com.example.data.local.CycleEntity
import com.example.data.local.JsonListCodec
import com.example.data.local.SettingsEntity
import com.example.data.local.TradeEntity
import com.example.domain.AnalyticsEngine
import com.example.domain.DashboardFilter
import com.example.domain.FinanceUtils
import com.example.domain.IstDateUtils
import com.example.domain.MilestoneStatus
import com.example.domain.MistakeTrend
import com.example.domain.PaceStatus
import com.example.domain.SetupRankBy
import com.example.domain.ToolsCalculatorEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class DomainLogicTest {

    private fun makeTrade(
        id: Long = 1L,
        cycleId: Long = 1L,
        histDate: String = "2026-05-05",
        month: String = "May",
        loggedDate: String = "2026-11-30",
        createdAtMs: Long = 1000L * id,
        instrument: String = "NIFTY",
        direction: String = "LONG",
        entryPaise: Long = 10000L,
        stopPaise: Long = 9500L,
        exitPaise: Long = 11000L,
        qty: Long = 10L,
        lotSize: Long = 1L,
        feesPaise: Long = 0L,
        setupName: String = "ORB Breakout",
        setupGrade: String = "A+",
        strategyName: String = "Order Flow & Price Action",
        executionType: String = "PLANNED",
        mistakes: List<String> = emptyList(),
        ruleViolations: List<String> = emptyList(),
        ruleFollowedPlan: Boolean = true,
        ruleRespectedKillSwitch: Boolean = true,
        confluences: List<ConfluenceRecord> = emptyList()
    ): TradeEntity {
        val calc = FinanceUtils.calculateTrade(
            direction = direction,
            entryPaise = entryPaise,
            stopPaise = stopPaise,
            exitPaise = exitPaise,
            quantity = qty,
            lotSize = lotSize,
            feesPaise = feesPaise
        )
        return TradeEntity(
            id = id,
            cycleId = cycleId,
            historicalDateIso = histDate,
            historicalMonth = month,
            loggedDateIst = loggedDate,
            createdAtMs = createdAtMs,
            instrument = instrument,
            direction = direction,
            entryPaise = entryPaise,
            stopPaise = stopPaise,
            exitPaise = exitPaise,
            quantity = qty,
            lotSize = lotSize,
            feesPaise = feesPaise,
            grossProfitPaise = calc.grossProfitPaise,
            grossLossPaise = calc.grossLossPaise,
            netPnlPaise = calc.netPnlPaise,
            initialRiskPaise = calc.initialRiskPaise,
            rMultiple = calc.rMultiple,
            plannedRr = calc.plannedRr,
            outcome = calc.outcome,
            setupName = setupName,
            setupGrade = setupGrade,
            strategyName = strategyName,
            executionType = executionType,
            mistakeTagsJson = JsonListCodec.encodeStringList(mistakes),
            ruleViolationsJson = JsonListCodec.encodeStringList(ruleViolations),
            ruleFollowedPlan = ruleFollowedPlan,
            ruleRespectedKillSwitch = ruleRespectedKillSwitch,
            confluenceJson = TradeEntity.encodeConfluences(confluences)
        )
    }

    @Test
    fun `indian digit grouping and configurable currency formatting are exact`() {
        assertEquals(123456789L, FinanceUtils.parseRupeesToPaise("12,34,567.89"))
        assertEquals("₹12,34,567.89", FinanceUtils.formatInr(123456789L))
        assertEquals("-₹5,000", FinanceUtils.formatInr(-500000L))
        assertEquals("+₹1,25,000", FinanceUtils.formatInr(12500000L, showSign = true))
        assertEquals("$1,234,567.89", FinanceUtils.formatInr(123456789L, currencyCode = "USD"))
        assertEquals("€1,000", FinanceUtils.formatInr(100000L, currencyCode = "EUR"))
    }

    @Test
    fun `trade calculation handles long, short, lot sizes, fees, r-multiple, and invalid stops`() {
        val longCalc = FinanceUtils.calculateTrade(
            direction = "LONG",
            entryPaise = 10000L,
            stopPaise = 9500L,
            exitPaise = 11500L,
            quantity = 2L,
            lotSize = 5L,
            feesPaise = 500L,
            targetPaise = 11000L
        )
        assertEquals(15000L, longCalc.grossProfitPaise)
        assertEquals(0L, longCalc.grossLossPaise)
        assertEquals(14500L, longCalc.netPnlPaise)
        assertEquals(5000L, longCalc.initialRiskPaise)
        assertEquals("WIN", longCalc.outcome)
        assertEquals(2.9, longCalc.rMultiple!!, 0.0001)
        assertEquals(2.0, longCalc.plannedRr!!, 0.0001)

        val shortLoss = FinanceUtils.calculateTrade(
            direction = "SHORT",
            entryPaise = 20000L,
            stopPaise = 20500L,
            exitPaise = 20500L,
            quantity = 4L,
            lotSize = 1L,
            feesPaise = 100L
        )
        assertEquals(0L, shortLoss.grossProfitPaise)
        assertEquals(2000L, shortLoss.grossLossPaise)
        assertEquals(-2100L, shortLoss.netPnlPaise)
        assertEquals("LOSS", shortLoss.outcome)
        assertEquals(-1.05, shortLoss.rMultiple!!, 0.0001)

        val zeroRisk = FinanceUtils.calculateTrade(
            direction = "LONG",
            entryPaise = 10000L,
            stopPaise = 10000L,
            exitPaise = 10000L,
            quantity = 10L,
            feesPaise = 0L
        )
        assertNull(zeroRisk.rMultiple)
        assertEquals("BREAKEVEN", zeroRisk.outcome)
        assertEquals("N/A", FinanceUtils.formatRMultiple(zeroRisk.rMultiple))
        assertEquals("∞", FinanceUtils.formatProfitFactor(Double.POSITIVE_INFINITY))
        assertEquals("N/A", FinanceUtils.formatProfitFactor(null))
    }

    @Test
    fun `csv escaping neutralizes formula injection and sha256 matches known digest`() {
        assertEquals("\"'=SUM(A1:A2)\"", FinanceUtils.escapeCsvCell("=SUM(A1:A2)"))
        assertEquals("\"'+1+1\"", FinanceUtils.escapeCsvCell("+1+1"))
        assertEquals("\"'-cmd\"", FinanceUtils.escapeCsvCell("-cmd"))
        assertEquals("\"'@cmd\"", FinanceUtils.escapeCsvCell("@cmd"))
        assertEquals("\"'\tcmd\"", FinanceUtils.escapeCsvCell("\tcmd"))
        assertEquals("\"\"\"quoted\"\"\"", FinanceUtils.escapeCsvCell("\"quoted\""))
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            FinanceUtils.sha256Hex("abc".toByteArray(Charsets.UTF_8))
        )
    }

    @Test
    fun `timer persistence excludes paused intervals and resumes cleanly from timestamps`() {
        val base = 1_700_000_000_000L
        val runningCycle = CycleEntity(
            id = 1L,
            cycleNumber = 1,
            status = CycleEntity.STATUS_ACTIVE,
            startedAtMs = base,
            activeSegmentStartMs = base + 120_000L,
            accumulatedActiveMs = 60_000L,
            pausedTotalMs = 60_000L
        )
        val now = base + 150_000L
        assertEquals(90_000L, runningCycle.elapsedActiveMs(now))
        assertEquals(30_000L, runningCycle.currentSegmentMs(now))
        assertEquals(60_000L, runningCycle.elapsedPausedMs(now))

        val pausedCycle = runningCycle.copy(
            status = CycleEntity.STATUS_PAUSED,
            activeSegmentStartMs = null,
            accumulatedActiveMs = 90_000L,
            lastPausedAtMs = now
        )
        assertEquals(90_000L, pausedCycle.elapsedActiveMs(now + 500_000L))
        assertEquals(0L, pausedCycle.currentSegmentMs(now + 500_000L))
        assertEquals(560_000L, pausedCycle.elapsedPausedMs(now + 500_000L))
    }

    @Test
    fun `cycle metrics never double-count trades vs manual summary and compute drawdown`() {
        val cycleWithTrades = CycleEntity(
            id = 1L,
            cycleNumber = 1,
            status = CycleEntity.STATUS_COMPLETED,
            startedAtMs = 1000L,
            activeSegmentStartMs = null,
            accumulatedActiveMs = 60_000L,
            manualSummaryUsed = true,
            manualWins = 99,
            manualNetPnlPaise = 999999L
        )
        val t1 = makeTrade(id = 1L, cycleId = 1L, histDate = "2026-05-05", exitPaise = 11000L)
        val t2 = makeTrade(id = 2L, cycleId = 1L, histDate = "2026-05-06", exitPaise = 9500L)
        val t3 = makeTrade(id = 3L, cycleId = 1L, histDate = "2026-05-07", exitPaise = 9200L)

        val metrics = AnalyticsEngine.computeCycleMetrics(cycleWithTrades, listOf(t1, t2, t3))
        assertEquals(3, metrics.tradeCount)
        assertEquals(1, metrics.wins)
        assertEquals(2, metrics.losses)
        assertEquals(-3000L, metrics.netPnlPaise)
        assertEquals(13000L, metrics.maxDrawdownPaise)
        assertFalse(metrics.usedManualSummary)

        val manualOnlyCycle = cycleWithTrades.copy(id = 2L, cycleNumber = 2, manualWins = 4, manualLosses = 1, manualNetPnlPaise = 25000L)
        val manualMetrics = AnalyticsEngine.computeCycleMetrics(manualOnlyCycle, emptyList())
        assertTrue(manualMetrics.usedManualSummary)
        assertEquals(5, manualMetrics.tradeCount)
        assertEquals(0.8, manualMetrics.winRate!!, 0.0001)
        assertEquals(25000L, manualMetrics.netPnlPaise)
    }

    @Test
    fun `rule compliance fraction and rule violation warnings work accurately`() {
        val trade = makeTrade(ruleFollowedPlan = false, ruleRespectedKillSwitch = false)
        assertEquals(9.0 / 11.0, trade.ruleComplianceFraction(), 0.0001)

        val settings = SettingsEntity(maxTradesPerDay = 1, stopAfterFirstLoss = true, minPlannedRr = 2.0)
        val existingLossSameDay = makeTrade(id = 10L, cycleId = 1L, histDate = "2026-05-10", exitPaise = 9500L)
        val warnings = AnalyticsEngine.evaluateTradeRuleViolations(
            settings = settings,
            existingSameScopeTrades = listOf(existingLossSameDay),
            editingTradeId = null,
            historicalDateIso = "2026-05-10",
            direction = "LONG",
            entryPaise = 10000L,
            stopPaise = 9500L,
            targetPaise = 10500L
        )
        assertEquals(3, warnings.size)
        assertTrue(warnings.any { it.contains("Daily limit exceeded") })
        assertTrue(warnings.any { it.contains("Kill-switch triggered") })
        assertTrue(warnings.any { it.contains("below minimum") })
    }

    @Test
    fun `goal pace, expired deadline, and milestone statuses handle edge cases safely`() {
        val settings = SettingsEntity(
            goalCycles = 20,
            goalDeadlineIso = "2026-12-15",
            goalCreatedDateIso = "2026-11-30",
            milestoneCycleNumber = 1,
            milestoneDateIso = "2026-12-01"
        )
        val nov30Ms = 1796020200000L
        val snapshot = AnalyticsEngine.computeHomeSnapshot(settings, emptyList(), emptyList(), nowMs = nov30Ms)
        assertEquals(0, snapshot.completedCycles)
        assertEquals(20, snapshot.remainingCycles)
        assertEquals(MilestoneStatus.UPCOMING, snapshot.milestoneStatus)
        assertFalse(snapshot.isDeadlineExpired)
        assertNotNull(snapshot.requiredCyclesPerDay)

        val dec20Ms = nov30Ms + 20L * 86_400_000L
        val expiredSnapshot = AnalyticsEngine.computeHomeSnapshot(settings, emptyList(), emptyList(), nowMs = dec20Ms)
        assertTrue(expiredSnapshot.isDeadlineExpired)
        assertEquals(0, expiredSnapshot.daysLeft)
        assertNull(expiredSnapshot.requiredCyclesPerDay)
        assertEquals(PaceStatus.DEADLINE_PASSED, expiredSnapshot.paceStatus)
        assertEquals(MilestoneStatus.OVERDUE, expiredSnapshot.milestoneStatus)

        val twentyCycles = (1..20).map { n ->
            CycleEntity(
                id = n.toLong(),
                cycleNumber = n,
                status = CycleEntity.STATUS_COMPLETED,
                startedAtMs = 1000L,
                activeSegmentStartMs = null,
                completedAtMs = dec20Ms,
                completedDateIst = "2026-12-20"
            )
        }
        val metSnapshot = AnalyticsEngine.computeHomeSnapshot(settings, twentyCycles, emptyList(), nowMs = dec20Ms)
        assertEquals(PaceStatus.GOAL_MET, metSnapshot.paceStatus)
        assertEquals(MilestoneStatus.DONE, metSnapshot.milestoneStatus)
        assertEquals(0, metSnapshot.remainingCycles)
    }

    @Test
    fun `filters, setup sample warnings, mistake trends, and repeated replay grouping work accurately`() {
        val c1 = CycleEntity(id = 1L, cycleNumber = 1, status = CycleEntity.STATUS_COMPLETED, startedAtMs = 1000L, activeSegmentStartMs = null, ruleScore = 3)
        val c2 = CycleEntity(id = 2L, cycleNumber = 2, status = CycleEntity.STATUS_COMPLETED, startedAtMs = 2000L, activeSegmentStartMs = null, ruleScore = 5)

        val t1 = makeTrade(
            id = 1L, cycleId = 1L, histDate = "2026-05-05", month = "May",
            setupName = "ORB Breakout", mistakes = listOf("FOMO Entry"), exitPaise = 9500L,
            confluences = listOf(ConfluenceRecord("Delta Divergence", ConfluenceRecord.STATE_PRESENT))
        )
        val t2 = makeTrade(
            id = 2L, cycleId = 2L, histDate = "2026-05-05", month = "May",
            setupName = "ORB Breakout", mistakes = emptyList(), exitPaise = 11500L,
            confluences = listOf(ConfluenceRecord("Delta Divergence", ConfluenceRecord.STATE_PRESENT))
        )
        val t3 = makeTrade(
            id = 3L, cycleId = 2L, histDate = "2026-06-12", month = "Jun",
            instrument = "BANKNIFTY", setupName = "VWAP Pullback", setupGrade = "B",
            executionType = "IMPULSIVE", exitPaise = 10500L
        )

        val filtered = AnalyticsEngine.filterTrades(
            listOf(t1, t2, t3),
            DashboardFilter(month = "May", instrument = "NIFTY")
        )
        assertEquals(2, filtered.size)

        val setupStats = AnalyticsEngine.computeSetupStats(listOf(t1, t2, t3), SetupRankBy.NET_PNL)
        assertEquals("ORB Breakout", setupStats.first().setupName)
        assertTrue(setupStats.all { it.lowSampleWarning })

        val mistakeStats = AnalyticsEngine.computeMistakeStats(listOf(c1, c2), listOf(t1, t2, t3))
        assertEquals(1, mistakeStats.size)
        assertEquals("FOMO Entry", mistakeStats.first().tag)
        assertEquals(MistakeTrend.IMPROVING, mistakeStats.first().trend)

        val replays = AnalyticsEngine.computeRepeatedReplayGroups(listOf(c1, c2), listOf(t1, t2, t3))
        assertEquals(1, replays.size)
        assertEquals("2026-05-05", replays.first().historicalDateIso)
        assertEquals(2, replays.first().observations.size)

        val discipline = AnalyticsEngine.computeDisciplineAnalytics(listOf(t1, t2, t3))
        assertEquals(2, discipline.plannedTrades.tradeCount)
        assertEquals(1, discipline.impulsiveTrades.tradeCount)
    }

    @Test
    fun `ist date utilities, streak calculation, and offline weekly review report work deterministically`() {
        val dates = listOf("2026-11-28", "2026-11-29", "2026-11-30", "2026-11-25")
        assertEquals(3, IstDateUtils.computeConsecutiveDays(dates, "2026-11-30"))
        assertEquals(0, IstDateUtils.computeConsecutiveDays(dates, "2026-12-03"))

        val nowMs = 1796020200000L
        val (weekStart, weekEnd) = IstDateUtils.currentWeekRangeIso(nowMs, "Asia/Kolkata")
        assertEquals("2026-11-30", weekStart)
        assertEquals("2026-12-06", weekEnd)

        val c1 = CycleEntity(
            id = 1L, cycleNumber = 1, status = CycleEntity.STATUS_COMPLETED,
            startedAtMs = nowMs - 3600_000L, activeSegmentStartMs = null,
            accumulatedActiveMs = 1800_000L, completedAtMs = nowMs, completedDateIst = "2026-11-30",
            ruleScore = 4
        )
        val review = AnalyticsEngine.generateRuleBasedWeeklyReview(
            settings = SettingsEntity(),
            cycles = listOf(c1),
            trades = listOf(makeTrade(loggedDate = "2026-11-30", mistakes = listOf("Late Entry"))),
            sessions = listOf(BacktestSessionEntity(cycleId = 1L, startedAtMs = nowMs - 1800_000L, endedAtMs = nowMs, activeDurationMs = 1800_000L, dateLoggedIst = "2026-11-30")),
            nowMs = nowMs
        )
        assertEquals(1, review.cyclesCompleted)
        assertEquals(1, review.tradesCount)
        assertEquals("Late Entry", review.topMistake)
        assertTrue(review.summaryText.contains("Week 2026-11-30 to 2026-12-06"))
    }

    @Test
    fun `r-first capture modes preserve null monetary totals when money is omitted`() {
        val rOnly = FinanceUtils.calculateROnlyTrade(
            signedR = 2.5,
            isDraftOrObservation = false,
            plannedRr = 2.0,
            explicitRiskPaise = null,
            feesPaise = null,
            convertRToActualMoney = false
        )
        assertEquals(2.5, rOnly.rMultiple!!, 0.0001)
        assertEquals(TradeEntity.OUTCOME_WIN, rOnly.outcome)
        assertNull(rOnly.netPnlPaise)
        assertEquals("—", FinanceUtils.formatMoneyOrDash(rOnly.netPnlPaise))

        val rTrade = TradeEntity(
            id = 50L,
            tradeMode = TradeEntity.MODE_LIVE,
            entryMode = TradeEntity.ENTRY_R_ONLY,
            historicalDateIso = "2026-11-30",
            historicalMonth = "Nov",
            loggedDateIst = "2026-11-30",
            createdAtMs = 1_764_500_000_000L,
            rMultiple = 2.5,
            outcome = TradeEntity.OUTCOME_WIN,
            netPnlPaise = null
        )
        val snap = AnalyticsEngine.computeHomeSnapshot(SettingsEntity(), emptyList(), listOf(rTrade))
        assertEquals(2.5, snap.totalRealizedR!!, 0.0001)
        assertEquals(0, snap.monetaryCoveredCount)
        assertNull(snap.totalNetPnlPaise)
        assertNull(snap.overallMaxDrawdownPaise)
    }

    @Test
    fun `monte carlo bootstrap gates strictly at 15 closed R observations`() {
        val tooFew = AnalyticsEngine.runMonteCarloBootstrap(List(14) { 1.0 })
        assertFalse(tooFew.eligible)

        val eligible = AnalyticsEngine.runMonteCarloBootstrap(
            rValues = listOf(2.0, -1.0, 1.5, -1.0, 3.0, -1.0, 0.5, 2.0, -1.0, 1.0, 2.5, -1.0, 1.2, -1.0, 1.8),
            seed = 42L,
            iterations = 100
        )
        assertTrue(eligible.eligible)
        assertEquals(15, eligible.sampleSize)
        assertTrue(eligible.p90TerminalR!! >= eligible.medianTerminalR!!)
        assertTrue(eligible.medianTerminalR!! >= eligible.p10TerminalR!!)
    }

    @Test
    fun `tools calculator engine handles position sizing, tick rounding, partial exits, and safe formulas`() {
        val sizing = ToolsCalculatorEngine.calculatePositionSize(
            ToolsCalculatorEngine.PositionSizingInput(
                riskBudgetModeFixed = false,
                fixedRiskAmount = null,
                accountCapital = BigDecimal("100000"),
                riskPercent = BigDecimal("1"),
                stopDistancePoints = BigDecimal("20"),
                unitsPerLot = BigDecimal("25"),
                moneyPerPointPerUnit = BigDecimal.ONE,
                estimatedCostPerLot = BigDecimal.ZERO,
                instrumentType = ToolsCalculatorEngine.InstrumentPositionType.CASH_EQUITY,
                targetRMultiple = BigDecimal("2")
            )
        )
        assertTrue(sizing.isValid)
        assertEquals(0, BigDecimal("1000.00").compareTo(sizing.riskBudget))
        assertEquals(2L, sizing.recommendedLots)
        assertEquals(0, BigDecimal("50").compareTo(sizing.totalQuantity))
        assertEquals(0, BigDecimal("2000.00").compareTo(sizing.targetRewardAtR))

        val pointsPlan = ToolsCalculatorEngine.calculatePreTradePoints(
            isBuy = true,
            entryPrice = BigDecimal("100.03"),
            stopPoints = BigDecimal("5"),
            stopPriceOverride = null,
            targetPriceReverse = null,
            tickSize = BigDecimal("0.05")
        )
        assertTrue(pointsPlan.isValid)
        assertEquals(0, BigDecimal("95.05").compareTo(pointsPlan.stopPrice!!))

        val partial = ToolsCalculatorEngine.calculatePartialExits(
            isBuy = true,
            entryPrice = BigDecimal("100"),
            stopPrice = BigDecimal("90"),
            initialTotalQty = BigDecimal("10"),
            multiplier = BigDecimal.ONE,
            feesTotal = BigDecimal.ZERO,
            exits = listOf(
                ToolsCalculatorEngine.PartialExitLeg(BigDecimal("110"), BigDecimal("5")),
                ToolsCalculatorEngine.PartialExitLeg(BigDecimal("120"), BigDecimal("5"))
            )
        )
        assertTrue(partial.isValid)
        assertEquals(0, BigDecimal("150.00").compareTo(partial.realizedMoneyPnl))
        assertEquals(0, BigDecimal("1.50").compareTo(partial.realizedR!!))

        val formulaOk = ToolsCalculatorEngine.evaluateSafeFormula(
            expression = "(a - b) * c / 2",
            variables = mapOf("a" to BigDecimal("120"), "b" to BigDecimal("100"), "c" to BigDecimal("10"))
        )
        assertTrue(formulaOk.isSuccess)
        assertEquals(0, BigDecimal("100").compareTo(formulaOk.getOrThrow()))

        val divZero = ToolsCalculatorEngine.evaluateSafeFormula(
            expression = "a / b",
            variables = mapOf("a" to BigDecimal("10"), "b" to BigDecimal.ZERO)
        )
        assertTrue(divZero.isFailure)
    }
}
