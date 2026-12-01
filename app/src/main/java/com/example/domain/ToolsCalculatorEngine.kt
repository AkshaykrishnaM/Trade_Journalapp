package com.example.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Pure BigDecimal quantitative trading calculators for EdgePrinter Tools Suite.
 * All formulas reject invalid/zero-divisor/negative inputs cleanly and respect tick/lot increments.
 */
object ToolsCalculatorEngine {

    private val MC = MathContext(12, RoundingMode.HALF_UP)
    private val HUNDRED = BigDecimal(100)

    enum class InstrumentPositionType {
        LONG_OPTION,
        SHORT_OPTION_OR_FUTURES,
        CASH_EQUITY
    }

    data class PositionSizingInput(
        val riskBudgetModeFixed: Boolean,
        val fixedRiskAmount: BigDecimal?,
        val accountCapital: BigDecimal?,
        val riskPercent: BigDecimal?,
        val stopDistancePoints: BigDecimal?,
        val unitsPerLot: BigDecimal?,
        val moneyPerPointPerUnit: BigDecimal? = BigDecimal.ONE,
        val estimatedCostPerLot: BigDecimal = BigDecimal.ZERO,
        val instrumentType: InstrumentPositionType = InstrumentPositionType.CASH_EQUITY,
        val optionPremium: BigDecimal? = null,
        val marginPerLot: BigDecimal? = null,
        val targetRMultiple: BigDecimal = BigDecimal(2)
    )

    data class PositionSizingResult(
        val isValid: Boolean,
        val errorMessage: String? = null,
        val riskBudget: BigDecimal = BigDecimal.ZERO,
        val riskPerLot: BigDecimal = BigDecimal.ZERO,
        val maxLotsByRisk: Long = 0L,
        val maxLotsByCapital: Long? = null,
        val recommendedLots: Long = 0L,
        val totalQuantity: BigDecimal = BigDecimal.ZERO,
        val actualRiskAmount: BigDecimal = BigDecimal.ZERO,
        val unusedRiskBudget: BigDecimal = BigDecimal.ZERO,
        val estimatedTotalCost: BigDecimal = BigDecimal.ZERO,
        val capitalOrMarginRequired: BigDecimal? = null,
        val targetRewardAtR: BigDecimal = BigDecimal.ZERO,
        val capitalCapped: Boolean = false
    )

    fun calculatePositionSize(input: PositionSizingInput): PositionSizingResult {
        val budget = if (input.riskBudgetModeFixed) {
            input.fixedRiskAmount
        } else {
            val cap = input.accountCapital
            val pct = input.riskPercent
            if (cap == null || pct == null || cap <= BigDecimal.ZERO || pct <= BigDecimal.ZERO || pct > HUNDRED) {
                null
            } else {
                cap.multiply(pct, MC).divide(HUNDRED, 2, RoundingMode.HALF_UP)
            }
        }
        if (budget == null || budget <= BigDecimal.ZERO) {
            return PositionSizingResult(false, "Enter a valid positive risk budget or capital & risk % (0–100%).")
        }

        val stopPts = input.stopDistancePoints
        val unitsPerLot = input.unitsPerLot
        val multiplier = input.moneyPerPointPerUnit ?: BigDecimal.ONE
        if (stopPts == null || stopPts <= BigDecimal.ZERO) {
            return PositionSizingResult(false, "Stop distance must be strictly greater than zero.")
        }
        if (unitsPerLot == null || unitsPerLot <= BigDecimal.ZERO) {
            return PositionSizingResult(false, "Units per lot must be strictly greater than zero.")
        }
        if (multiplier <= BigDecimal.ZERO) {
            return PositionSizingResult(false, "Money per point must be strictly greater than zero.")
        }
        if (input.estimatedCostPerLot < BigDecimal.ZERO) {
            return PositionSizingResult(false, "Estimated cost per lot cannot be negative.")
        }

        val riskPerLot = stopPts.multiply(unitsPerLot, MC)
            .multiply(multiplier, MC)
            .add(input.estimatedCostPerLot)
        if (riskPerLot <= BigDecimal.ZERO) {
            return PositionSizingResult(false, "Computed risk per lot must be positive.")
        }

        val maxByRisk = budget.divide(riskPerLot, 0, RoundingMode.DOWN).longValueExact().coerceAtLeast(0L)

        var maxByCapital: Long? = null
        var capitalPerLot: BigDecimal? = null
        val availableCap = input.accountCapital?.takeIf { it > BigDecimal.ZERO }

        when (input.instrumentType) {
            InstrumentPositionType.LONG_OPTION -> {
                val prem = input.optionPremium
                if (prem != null) {
                    if (prem <= BigDecimal.ZERO) {
                        return PositionSizingResult(false, "Option premium must be greater than zero.")
                    }
                    capitalPerLot = prem.multiply(unitsPerLot, MC).multiply(multiplier, MC)
                    if (availableCap != null && capitalPerLot > BigDecimal.ZERO) {
                        maxByCapital = availableCap.divide(capitalPerLot, 0, RoundingMode.DOWN).longValueExact()
                    }
                }
            }
            InstrumentPositionType.SHORT_OPTION_OR_FUTURES -> {
                val margin = input.marginPerLot
                if (margin != null) {
                    if (margin <= BigDecimal.ZERO) {
                        return PositionSizingResult(false, "User-entered margin per lot must be positive for futures/short options.")
                    }
                    capitalPerLot = margin
                    if (availableCap != null) {
                        maxByCapital = availableCap.divide(margin, 0, RoundingMode.DOWN).longValueExact()
                    }
                }
            }
            InstrumentPositionType.CASH_EQUITY -> {
                val unitMargin = input.marginPerLot
                if (unitMargin != null && unitMargin > BigDecimal.ZERO) {
                    capitalPerLot = unitMargin
                    if (availableCap != null) {
                        maxByCapital = availableCap.divide(unitMargin, 0, RoundingMode.DOWN).longValueExact()
                    }
                }
            }
        }

        val finalLots = if (maxByCapital != null) minOf(maxByRisk, maxByCapital) else maxByRisk
        val lotsBd = BigDecimal(finalLots)
        val totalQty = lotsBd.multiply(unitsPerLot, MC).stripTrailingZeros()
        val actualRisk = lotsBd.multiply(riskPerLot, MC).setScale(2, RoundingMode.HALF_UP)
        val unused = budget.subtract(actualRisk).coerceAtLeast(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
        val estCost = lotsBd.multiply(input.estimatedCostPerLot, MC).setScale(2, RoundingMode.HALF_UP)
        val reqCap = capitalPerLot?.multiply(lotsBd, MC)?.setScale(2, RoundingMode.HALF_UP)
        val targetReward = lotsBd.multiply(stopPts, MC)
            .multiply(unitsPerLot, MC)
            .multiply(multiplier, MC)
            .multiply(input.targetRMultiple.coerceAtLeast(BigDecimal.ZERO), MC)
            .setScale(2, RoundingMode.HALF_UP)

        return PositionSizingResult(
            isValid = true,
            riskBudget = budget.setScale(2, RoundingMode.HALF_UP),
            riskPerLot = riskPerLot.setScale(2, RoundingMode.HALF_UP),
            maxLotsByRisk = maxByRisk,
            maxLotsByCapital = maxByCapital,
            recommendedLots = finalLots,
            totalQuantity = totalQty,
            actualRiskAmount = actualRisk,
            unusedRiskBudget = unused,
            estimatedTotalCost = estCost,
            capitalOrMarginRequired = reqCap,
            targetRewardAtR = targetReward,
            capitalCapped = maxByCapital != null && maxByCapital < maxByRisk
        )
    }

    data class TargetLevel(
        val rMultiple: BigDecimal,
        val targetPointsDistance: BigDecimal,
        val rawTargetPrice: BigDecimal?,
        val roundedTargetPrice: BigDecimal?,
        val effectiveRrAfterRounding: BigDecimal?
    )

    data class PreTradePointsResult(
        val isValid: Boolean,
        val errorMessage: String? = null,
        val effectiveStopPoints: BigDecimal = BigDecimal.ZERO,
        val stopPrice: BigDecimal? = null,
        val targets: List<TargetLevel> = emptyList()
    )

    fun roundToTick(value: BigDecimal, tickSize: BigDecimal): BigDecimal {
        if (tickSize <= BigDecimal.ZERO) return value
        val steps = value.divide(tickSize, 0, RoundingMode.HALF_UP)
        return steps.multiply(tickSize).stripTrailingZeros()
    }

    fun calculatePreTradePoints(
        isBuy: Boolean,
        entryPrice: BigDecimal?,
        stopPoints: BigDecimal?,
        stopPriceOverride: BigDecimal?,
        targetPriceReverse: BigDecimal?,
        tickSize: BigDecimal,
        rMultiples: List<BigDecimal> = listOf(
            BigDecimal("1"), BigDecimal("1.5"), BigDecimal("2"),
            BigDecimal("2.5"), BigDecimal("3"), BigDecimal("4"), BigDecimal("5")
        )
    ): PreTradePointsResult {
        if (tickSize <= BigDecimal.ZERO) {
            return PreTradePointsResult(false, "Tick size must be strictly positive.")
        }

        val resolvedStopPts: BigDecimal? = when {
            stopPoints != null -> stopPoints
            entryPrice != null && stopPriceOverride != null -> {
                if (isBuy) entryPrice.subtract(stopPriceOverride) else stopPriceOverride.subtract(entryPrice)
            }
            else -> null
        }

        if (resolvedStopPts == null || resolvedStopPts <= BigDecimal.ZERO) {
            return PreTradePointsResult(
                false,
                "Provide positive stop distance points (or valid directional Entry & Stop prices)."
            )
        }

        val roundedEntry = entryPrice?.let { roundToTick(it, tickSize) }
        val rawStopPrice = roundedEntry?.let { e ->
            if (isBuy) e.subtract(resolvedStopPts) else e.add(resolvedStopPts)
        }
        val roundedStopPrice = rawStopPrice?.let { roundToTick(it, tickSize) }
        val actualRiskDist = if (roundedEntry != null && roundedStopPrice != null) {
            (if (isBuy) roundedEntry.subtract(roundedStopPrice) else roundedStopPrice.subtract(roundedEntry))
                .takeIf { it > BigDecimal.ZERO } ?: resolvedStopPts
        } else resolvedStopPts

        val dynamicMultiples = if (roundedEntry != null && targetPriceReverse != null) {
            val revDist = if (isBuy) targetPriceReverse.subtract(roundedEntry) else roundedEntry.subtract(targetPriceReverse)
            if (revDist > BigDecimal.ZERO && actualRiskDist > BigDecimal.ZERO) {
                val revR = revDist.divide(actualRiskDist, 2, RoundingMode.HALF_UP)
                (listOf(revR) + rMultiples).distinct()
            } else rMultiples
        } else rMultiples

        val levels = dynamicMultiples.map { r ->
            val ptsDist = resolvedStopPts.multiply(r, MC).stripTrailingZeros()
            val rawTarget = roundedEntry?.let { e -> if (isBuy) e.add(ptsDist) else e.subtract(ptsDist) }
            val roundedTarget = rawTarget?.let { roundToTick(it, tickSize) }
            val effRr = if (roundedEntry != null && roundedTarget != null && actualRiskDist > BigDecimal.ZERO) {
                val rew = if (isBuy) roundedTarget.subtract(roundedEntry) else roundedEntry.subtract(roundedTarget)
                rew.divide(actualRiskDist, 2, RoundingMode.HALF_UP)
            } else null
            TargetLevel(
                rMultiple = r,
                targetPointsDistance = ptsDist,
                rawTargetPrice = rawTarget,
                roundedTargetPrice = roundedTarget,
                effectiveRrAfterRounding = effRr
            )
        }

        return PreTradePointsResult(
            isValid = true,
            effectiveStopPoints = actualRiskDist.stripTrailingZeros(),
            stopPrice = roundedStopPrice,
            targets = levels
        )
    }

    /**
     * Reverse lot sizing: given risk budget, stop points, units/lot, multiplier -> max lots + max stop points.
     */
    fun calculateMaxStopPoints(
        riskBudget: BigDecimal,
        lots: Long,
        unitsPerLot: BigDecimal,
        multiplier: BigDecimal = BigDecimal.ONE
    ): BigDecimal? {
        if (riskBudget <= BigDecimal.ZERO || lots <= 0L || unitsPerLot <= BigDecimal.ZERO || multiplier <= BigDecimal.ZERO) {
            return null
        }
        val denom = BigDecimal(lots).multiply(unitsPerLot, MC).multiply(multiplier, MC)
        if (denom <= BigDecimal.ZERO) return null
        return riskBudget.divide(denom, 4, RoundingMode.DOWN).stripTrailingZeros()
    }

    fun pointsToMoney(points: BigDecimal, quantity: BigDecimal, multiplier: BigDecimal): BigDecimal? {
        if (quantity <= BigDecimal.ZERO || multiplier <= BigDecimal.ZERO) return null
        return points.multiply(quantity, MC).multiply(multiplier, MC).setScale(2, RoundingMode.HALF_UP)
    }

    fun moneyToPoints(money: BigDecimal, quantity: BigDecimal, multiplier: BigDecimal): BigDecimal? {
        val denom = quantity.multiply(multiplier, MC)
        if (denom <= BigDecimal.ZERO) return null
        return money.divide(denom, 4, RoundingMode.HALF_UP).stripTrailingZeros()
    }

    fun costAdjustedBreakeven(
        isBuy: Boolean,
        entryPrice: BigDecimal,
        totalFeesAndSlippage: BigDecimal,
        quantity: BigDecimal,
        multiplier: BigDecimal = BigDecimal.ONE
    ): BigDecimal? {
        if (entryPrice <= BigDecimal.ZERO || totalFeesAndSlippage < BigDecimal.ZERO || quantity <= BigDecimal.ZERO || multiplier <= BigDecimal.ZERO) {
            return null
        }
        val costPerPointUnit = totalFeesAndSlippage.divide(quantity.multiply(multiplier, MC), 6, RoundingMode.HALF_UP)
        return if (isBuy) entryPrice.add(costPerPointUnit).setScale(4, RoundingMode.HALF_UP)
        else entryPrice.subtract(costPerPointUnit).setScale(4, RoundingMode.HALF_UP)
    }

    /** Quantity-weighted average entry across legs. */
    fun weightedAverageEntry(legs: List<Pair<BigDecimal, BigDecimal>>): Pair<BigDecimal, BigDecimal>? {
        val valid = legs.filter { it.first > BigDecimal.ZERO && it.second > BigDecimal.ZERO }
        if (valid.isEmpty()) return null
        var totalQty = BigDecimal.ZERO
        var totalNotional = BigDecimal.ZERO
        for ((price, qty) in valid) {
            totalQty = totalQty.add(qty)
            totalNotional = totalNotional.add(price.multiply(qty, MC))
        }
        if (totalQty <= BigDecimal.ZERO) return null
        return totalNotional.divide(totalQty, 4, RoundingMode.HALF_UP).stripTrailingZeros() to totalQty.stripTrailingZeros()
    }

    data class PartialExitLeg(
        val exitPrice: BigDecimal,
        val quantity: BigDecimal
    )

    data class PartialExitResult(
        val isValid: Boolean,
        val errorMessage: String? = null,
        val totalExitedQty: BigDecimal = BigDecimal.ZERO,
        val weightedAvgExit: BigDecimal = BigDecimal.ZERO,
        val realizedMoneyPnl: BigDecimal = BigDecimal.ZERO,
        val realizedR: BigDecimal? = null
    )

    fun calculatePartialExits(
        isBuy: Boolean,
        entryPrice: BigDecimal,
        stopPrice: BigDecimal?,
        initialTotalQty: BigDecimal,
        multiplier: BigDecimal,
        feesTotal: BigDecimal,
        exits: List<PartialExitLeg>
    ): PartialExitResult {
        if (entryPrice <= BigDecimal.ZERO || initialTotalQty <= BigDecimal.ZERO || multiplier <= BigDecimal.ZERO || feesTotal < BigDecimal.ZERO) {
            return PartialExitResult(false, "Entry, initial quantity, multiplier must be positive and fees non-negative.")
        }
        val validExits = exits.filter { it.exitPrice > BigDecimal.ZERO && it.quantity > BigDecimal.ZERO }
        if (validExits.isEmpty()) return PartialExitResult(false, "Add at least one valid partial exit leg.")
        val exitedQty = validExits.fold(BigDecimal.ZERO) { acc, l -> acc.add(l.quantity) }
        if (exitedQty > initialTotalQty) {
            return PartialExitResult(false, "Exited quantity ($exitedQty) exceeds initial position ($initialTotalQty).")
        }
        var gross = BigDecimal.ZERO
        var weightedExitSum = BigDecimal.ZERO
        for (leg in validExits) {
            val diff = if (isBuy) leg.exitPrice.subtract(entryPrice) else entryPrice.subtract(leg.exitPrice)
            gross = gross.add(diff.multiply(leg.quantity, MC).multiply(multiplier, MC))
            weightedExitSum = weightedExitSum.add(leg.exitPrice.multiply(leg.quantity, MC))
        }
        val net = gross.subtract(feesTotal).setScale(2, RoundingMode.HALF_UP)
        val avgExit = weightedExitSum.divide(exitedQty, 4, RoundingMode.HALF_UP).stripTrailingZeros()
        val initialRisk = stopPrice?.let { stop ->
            val riskPts = if (isBuy) entryPrice.subtract(stop) else stop.subtract(entryPrice)
            if (riskPts > BigDecimal.ZERO) riskPts.multiply(initialTotalQty, MC).multiply(multiplier, MC) else null
        }
        val realizedR = initialRisk?.takeIf { it > BigDecimal.ZERO }?.let { risk ->
            net.divide(risk, 2, RoundingMode.HALF_UP)
        }
        return PartialExitResult(
            isValid = true,
            totalExitedQty = exitedQty.stripTrailingZeros(),
            weightedAvgExit = avgExit,
            realizedMoneyPnl = net,
            realizedR = realizedR
        )
    }

    /** Expectancy in R: (W% * AvgWinR) - (L% * AvgLossR) */
    fun calculateExpectancyR(winRateFraction: BigDecimal, avgWinR: BigDecimal, avgLossR: BigDecimal): BigDecimal? {
        if (winRateFraction < BigDecimal.ZERO || winRateFraction > BigDecimal.ONE || avgWinR < BigDecimal.ZERO || avgLossR < BigDecimal.ZERO) {
            return null
        }
        val lossFraction = BigDecimal.ONE.subtract(winRateFraction)
        return winRateFraction.multiply(avgWinR, MC)
            .subtract(lossFraction.multiply(avgLossR, MC))
            .setScale(3, RoundingMode.HALF_UP)
    }

    /** Drawdown recovery % required to return to peak: dd / (1 - dd). Input in percent (0 < ddPct < 100). */
    fun calculateDrawdownRecoveryPct(drawdownPct: BigDecimal): BigDecimal? {
        if (drawdownPct <= BigDecimal.ZERO || drawdownPct >= HUNDRED) return null
        val frac = drawdownPct.divide(HUNDRED, 6, RoundingMode.HALF_UP)
        return frac.divide(BigDecimal.ONE.subtract(frac), 6, RoundingMode.HALF_UP)
            .multiply(HUNDRED)
            .setScale(2, RoundingMode.HALF_UP)
    }

    /** Hypothetical compounding simulator (strictly marked hypothetical in UI). */
    fun calculateHypotheticalCompounding(
        startingCapital: BigDecimal,
        returnPerPeriodPct: BigDecimal,
        periods: Int
    ): List<Pair<Int, BigDecimal>>? {
        if (startingCapital <= BigDecimal.ZERO || periods !in 1..200) return null
        val rate = returnPerPeriodPct.divide(HUNDRED, 8, RoundingMode.HALF_UP)
        if (rate <= BigDecimal("-1")) return null
        val factor = BigDecimal.ONE.add(rate)
        var equity = startingCapital
        return (1..periods).map { step ->
            equity = equity.multiply(factor, MC).setScale(2, RoundingMode.HALF_UP)
            step to equity
        }
    }

    /**
     * Safe arithmetic expression parser for custom calculator presets.
     * Supports +, -, *, /, parentheses (), decimals, and variables (a, b, c, d).
     * Never uses reflection or arbitrary code execution.
     */
    fun evaluateSafeFormula(
        expression: String,
        variables: Map<String, BigDecimal>
    ): Result<BigDecimal> {
        val clean = expression.replace("\\s+".toRegex(), "")
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Formula is empty."))
        return try {
            val parser = SafeExprParser(clean, variables)
            val result = parser.parseExpression()
            if (parser.pos != clean.length) {
                Result.failure(IllegalArgumentException("Unexpected token near '${clean.substring(parser.pos)}'"))
            } else {
                Result.success(result.setScale(4, RoundingMode.HALF_UP).stripTrailingZeros())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private class SafeExprParser(
        private val input: String,
        private val vars: Map<String, BigDecimal>
    ) {
        var pos = 0

        fun parseExpression(): BigDecimal {
            var left = parseTerm()
            while (pos < input.length) {
                when (input[pos]) {
                    '+' -> { pos++; left = left.add(parseTerm(), MC) }
                    '-' -> { pos++; left = left.subtract(parseTerm(), MC) }
                    else -> break
                }
            }
            return left
        }

        private fun parseTerm(): BigDecimal {
            var left = parseFactor()
            while (pos < input.length) {
                when (input[pos]) {
                    '*' -> { pos++; left = left.multiply(parseFactor(), MC) }
                    '/' -> {
                        pos++
                        val right = parseFactor()
                        if (right.compareTo(BigDecimal.ZERO) == 0) throw ArithmeticException("Division by zero")
                        left = left.divide(right, MC)
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseFactor(): BigDecimal {
            if (pos >= input.length) throw IllegalArgumentException("Unexpected end of formula")
            return when (val ch = input[pos]) {
                '+' -> { pos++; parseFactor() }
                '-' -> { pos++; parseFactor().negate() }
                '(' -> {
                    pos++
                    val inside = parseExpression()
                    if (pos >= input.length || input[pos] != ')') {
                        throw IllegalArgumentException("Missing closing parenthesis")
                    }
                    pos++
                    inside
                }
                in '0'..'9', '.' -> {
                    val start = pos
                    while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
                    BigDecimal(input.substring(start, pos))
                }
                in 'a'..'z', in 'A'..'Z' -> {
                    val start = pos
                    while (pos < input.length && (input[pos].isLetterOrDigit() || input[pos] == '_')) pos++
                    val name = input.substring(start, pos).lowercase()
                    vars[name] ?: throw IllegalArgumentException("Unknown or empty variable '$name'")
                }
                else -> throw IllegalArgumentException("Invalid character '$ch'")
            }
        }
    }
}
