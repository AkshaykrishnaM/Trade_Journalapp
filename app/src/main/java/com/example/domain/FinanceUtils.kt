package com.example.domain

import com.example.data.local.PartialFillRecord
import com.example.data.local.TradeEntity
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.abs

/**
 * Exact integer minor-unit (paise/cents) financial math, BigDecimal R/points conversions,
 * and configurable currency formatting (INR with Indian grouping by default).
 */
object FinanceUtils {

    private val hundred = BigDecimal(100)
    private val mc = MathContext.DECIMAL64

    fun currencySymbol(currencyCode: String): String = when (currencyCode.uppercase(Locale.US)) {
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        else -> "₹"
    }

    fun parseRupeesToPaise(input: String): Long? {
        val cleaned = input.trim()
            .replace(",", "")
            .replace("₹", "")
            .replace("$", "")
            .replace("€", "")
            .replace("£", "")
            .replace(" ", "")
        if (cleaned.isEmpty()) return null
        return try {
            val bd = BigDecimal(cleaned)
            bd.multiply(hundred).setScale(0, RoundingMode.HALF_UP).longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    fun parseDecimalOrNull(input: String): BigDecimal? {
        val cleaned = input.trim().replace(",", "").replace(" ", "")
        if (cleaned.isEmpty()) return null
        return try {
            BigDecimal(cleaned)
        } catch (_: Exception) {
            null
        }
    }

    fun paiseToEditableString(paise: Long): String {
        val negative = paise < 0
        val absPaise = abs(paise)
        val major = absPaise / 100L
        val minor = absPaise % 100L
        val sign = if (negative) "-" else ""
        return if (minor == 0L) {
            "$sign$major"
        } else {
            val dec = String.format(Locale.US, "%02d", minor).trimEnd('0')
            "$sign$major.$dec"
        }
    }

    fun formatInr(
        paise: Long,
        showSign: Boolean = false,
        alwaysShowDecimals: Boolean = false,
        currencyCode: String = "INR"
    ): String {
        val isNegative = paise < 0
        val absPaise = abs(paise)
        val whole = absPaise / 100L
        val frac = absPaise % 100L
        val sym = currencySymbol(currencyCode)

        val groupedWhole = if (currencyCode.equals("INR", ignoreCase = true)) {
            formatIndianGrouping(whole)
        } else {
            formatWesternGrouping(whole)
        }
        val decimals = when {
            alwaysShowDecimals || frac != 0L -> String.format(Locale.US, ".%02d", frac)
            else -> ""
        }

        val prefix = when {
            isNegative -> "-$sym"
            showSign && paise > 0L -> "+$sym"
            else -> sym
        }
        return "$prefix$groupedWhole$decimals"
    }

    fun formatMoneyOrDash(
        paise: Long?,
        showSign: Boolean = false,
        currencyCode: String = "INR"
    ): String = paise?.let { formatInr(it, showSign = showSign, currencyCode = currencyCode) } ?: "—"

    fun formatIndianGrouping(number: Long): String {
        val digits = abs(number).toString()
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        val remaining = digits.dropLast(3)
        val sb = StringBuilder()
        var count = 0
        for (i in remaining.length - 1 downTo 0) {
            sb.append(remaining[i])
            count++
            if (count == 2 && i != 0) {
                sb.append(',')
                count = 0
            }
        }
        return "${sb.reverse()},$lastThree"
    }

    fun formatWesternGrouping(number: Long): String {
        val digits = abs(number).toString()
        val sb = StringBuilder()
        var count = 0
        for (i in digits.length - 1 downTo 0) {
            sb.append(digits[i])
            count++
            if (count == 3 && i != 0) {
                sb.append(',')
                count = 0
            }
        }
        return sb.reverse().toString()
    }

    data class TradeCalculation(
        val grossProfitPaise: Long?,
        val grossLossPaise: Long?, // always non-negative magnitude when present
        val feesPaise: Long?,
        val netPnlPaise: Long?,
        val initialRiskPaise: Long?,
        val rMultiple: Double?,
        val plannedRr: Double?,
        val outcome: String, // WIN, LOSS, BREAKEVEN, OPEN, UNCLASSIFIED
        val outcomeProvenance: String
    )

    fun outcomeFromR(rMultiple: Double?): String = when {
        rMultiple == null || rMultiple.isNaN() || rMultiple.isInfinite() -> TradeEntity.OUTCOME_OPEN
        rMultiple > 0.0 -> TradeEntity.OUTCOME_WIN
        rMultiple < 0.0 -> TradeEntity.OUTCOME_LOSS
        else -> TradeEntity.OUTCOME_BREAKEVEN
    }

    fun calculateROnlyTrade(
        signedR: Double?,
        isDraftOrObservation: Boolean = false,
        plannedRr: Double? = null,
        explicitRiskPaise: Long? = null,
        feesPaise: Long? = null,
        convertRToActualMoney: Boolean = false
    ): TradeCalculation {
        if (isDraftOrObservation || signedR == null) {
            return TradeCalculation(
                grossProfitPaise = null,
                grossLossPaise = null,
                feesPaise = feesPaise,
                netPnlPaise = null,
                initialRiskPaise = explicitRiskPaise?.takeIf { it > 0L },
                rMultiple = signedR,
                plannedRr = plannedRr,
                outcome = TradeEntity.OUTCOME_OPEN,
                outcomeProvenance = TradeEntity.PROVENANCE_UNSPECIFIED
            )
        }
        val validRisk = explicitRiskPaise?.takeIf { it > 0L }
        val derivedNetPaise = if (convertRToActualMoney && validRisk != null) {
            BigDecimal.valueOf(validRisk)
                .multiply(BigDecimal.valueOf(signedR), mc)
                .subtract(BigDecimal.valueOf(feesPaise ?: 0L))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        } else null

        val gp = derivedNetPaise?.let { net ->
            val g = net + (feesPaise ?: 0L)
            if (g > 0L) g else 0L
        }
        val gl = derivedNetPaise?.let { net ->
            val g = net + (feesPaise ?: 0L)
            if (g < 0L) -g else 0L
        }

        return TradeCalculation(
            grossProfitPaise = gp,
            grossLossPaise = gl,
            feesPaise = feesPaise,
            netPnlPaise = derivedNetPaise,
            initialRiskPaise = validRisk,
            rMultiple = signedR,
            plannedRr = plannedRr,
            outcome = outcomeFromR(signedR),
            outcomeProvenance = TradeEntity.PROVENANCE_DERIVED_FROM_R
        )
    }

    fun calculatePointsBasedTrade(
        pointsNet: Double?,
        stopPoints: Double? = null,
        quantity: Long? = null,
        pointValueMultiplier: Double? = null,
        feesPaise: Long? = null,
        plannedRr: Double? = null
    ): TradeCalculation {
        if (pointsNet == null) {
            return TradeCalculation(
                grossProfitPaise = null,
                grossLossPaise = null,
                feesPaise = feesPaise,
                netPnlPaise = null,
                initialRiskPaise = null,
                rMultiple = null,
                plannedRr = plannedRr,
                outcome = TradeEntity.OUTCOME_OPEN,
                outcomeProvenance = TradeEntity.PROVENANCE_UNSPECIFIED
            )
        }
        val validStop = stopPoints?.takeIf { it > 0.0 }
        val validQty = quantity?.takeIf { it > 0L }
        val validMult = pointValueMultiplier?.takeIf { it > 0.0 }
        val safeFees = feesPaise?.coerceAtLeast(0L) ?: 0L

        val grossPaise = if (validQty != null && validMult != null) {
            BigDecimal.valueOf(pointsNet)
                .multiply(BigDecimal.valueOf(validQty), mc)
                .multiply(BigDecimal.valueOf(validMult), mc)
                .multiply(hundred, mc)
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        } else null

        val netPaise = grossPaise?.minus(safeFees)
        val initialRiskPaise = if (validStop != null && validQty != null && validMult != null) {
            BigDecimal.valueOf(validStop)
                .multiply(BigDecimal.valueOf(validQty), mc)
                .multiply(BigDecimal.valueOf(validMult), mc)
                .multiply(hundred, mc)
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        } else null

        val rMultiple = when {
            initialRiskPaise != null && initialRiskPaise > 0L && netPaise != null ->
                netPaise.toDouble() / initialRiskPaise.toDouble()
            validStop != null -> pointsNet / validStop
            else -> null
        }

        val outcome = when {
            netPaise != null -> when {
                netPaise > 0L -> TradeEntity.OUTCOME_WIN
                netPaise < 0L -> TradeEntity.OUTCOME_LOSS
                else -> TradeEntity.OUTCOME_BREAKEVEN
            }
            pointsNet > 0.0 -> TradeEntity.OUTCOME_WIN
            pointsNet < 0.0 -> TradeEntity.OUTCOME_LOSS
            else -> TradeEntity.OUTCOME_BREAKEVEN
        }

        val effectiveGross = grossPaise
        return TradeCalculation(
            grossProfitPaise = effectiveGross?.let { if (it > 0L) it else 0L },
            grossLossPaise = effectiveGross?.let { if (it < 0L) -it else 0L },
            feesPaise = if (netPaise != null) safeFees else feesPaise,
            netPnlPaise = netPaise,
            initialRiskPaise = initialRiskPaise,
            rMultiple = rMultiple,
            plannedRr = plannedRr,
            outcome = outcome,
            outcomeProvenance = TradeEntity.PROVENANCE_POINTS
        )
    }

    fun calculateTrade(
        direction: String,
        entryPaise: Long,
        stopPaise: Long,
        exitPaise: Long,
        quantity: Long,
        lotSize: Long = 1L,
        feesPaise: Long = 0L,
        targetPaise: Long? = null,
        partialFills: List<PartialFillRecord> = emptyList(),
        manualNetPnlPaise: Long? = null,
        manualRMultiple: Double? = null,
        manualOutcome: String? = null
    ): TradeCalculation {
        val safeQty = quantity.coerceAtLeast(0L)
        val safeLot = lotSize.coerceAtLeast(1L)
        val effectiveUnits = safeQty * safeLot
        val safeFees = feesPaise.coerceAtLeast(0L)

        val rawGrossDiff = if (partialFills.isNotEmpty()) {
            partialFills.sumOf { fill ->
                val units = fill.quantity.coerceAtLeast(0L) * safeLot
                if (direction == "SHORT") (entryPaise - fill.pricePaise) * units
                else (fill.pricePaise - entryPaise) * units
            }
        } else {
            if (direction == "SHORT") {
                (entryPaise - exitPaise) * effectiveUnits
            } else {
                (exitPaise - entryPaise) * effectiveUnits
            }
        }

        val autoNetPnl = rawGrossDiff - safeFees
        val netPnl = manualNetPnlPaise ?: autoNetPnl

        val effectiveGross = netPnl + safeFees
        val grossProfit = if (effectiveGross > 0L) effectiveGross else 0L
        val grossLoss = if (effectiveGross < 0L) -effectiveGross else 0L

        val riskPerUnit = if (direction == "SHORT") {
            stopPaise - entryPaise
        } else {
            entryPaise - stopPaise
        }
        val initialRisk = if (riskPerUnit > 0L && effectiveUnits > 0L) riskPerUnit * effectiveUnits else 0L

        val autoR = if (initialRisk > 0L) {
            netPnl.toDouble() / initialRisk.toDouble()
        } else {
            null
        }
        val rMultiple = manualRMultiple ?: autoR

        val plannedRr = if (targetPaise != null && riskPerUnit > 0L) {
            val rewardPerUnit = if (direction == "SHORT") {
                entryPaise - targetPaise
            } else {
                targetPaise - entryPaise
            }
            if (rewardPerUnit > 0L) rewardPerUnit.toDouble() / riskPerUnit.toDouble() else 0.0
        } else {
            null
        }

        val autoOutcome = when {
            netPnl > 0L -> TradeEntity.OUTCOME_WIN
            netPnl < 0L -> TradeEntity.OUTCOME_LOSS
            else -> TradeEntity.OUTCOME_BREAKEVEN
        }
        val outcome = manualOutcome ?: autoOutcome
        val provenance = if (manualNetPnlPaise != null || manualRMultiple != null || manualOutcome != null) {
            TradeEntity.PROVENANCE_MANUAL
        } else {
            TradeEntity.PROVENANCE_PRICES
        }

        return TradeCalculation(
            grossProfitPaise = grossProfit,
            grossLossPaise = grossLoss,
            feesPaise = safeFees,
            netPnlPaise = netPnl,
            initialRiskPaise = initialRisk,
            rMultiple = rMultiple,
            plannedRr = plannedRr,
            outcome = outcome,
            outcomeProvenance = provenance
        )
    }

    fun formatPercent(value: Double?): String {
        if (value == null || value.isNaN() || value.isInfinite()) return "N/A"
        return String.format(Locale.US, "%.1f%%", value * 100.0)
    }

    fun formatProfitFactor(value: Double?): String {
        if (value == null || value.isNaN()) return "N/A"
        if (value.isInfinite()) return "∞"
        return String.format(Locale.US, "%.2f", value)
    }

    fun formatRMultiple(value: Double?): String {
        if (value == null || value.isNaN() || value.isInfinite()) return "N/A"
        val sign = if (value > 0) "+" else ""
        return String.format(Locale.US, "%s%.2fR", sign, value)
    }

    fun formatScore(value: Double?): String {
        if (value == null || value.isNaN() || value.isInfinite()) return "N/A"
        return String.format(Locale.US, "%.1f/5", value)
    }

    fun escapeCsvCell(raw: String): String {
        val trimmedStart = raw.trimStart()
        val neutralized = if (
            trimmedStart.startsWith("=") ||
            trimmedStart.startsWith("+") ||
            trimmedStart.startsWith("-") ||
            trimmedStart.startsWith("@") ||
            raw.startsWith("\t") ||
            raw.startsWith("\r")
        ) {
            "'$raw"
        } else {
            raw
        }
        val escaped = neutralized.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
