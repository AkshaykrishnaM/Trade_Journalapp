package com.example.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.abs

/**
 * Exact integer minor-unit (paise/cents) financial math and configurable currency formatting.
 * Defaults to INR with Indian digit grouping (e.g. ₹12,34,567.89).
 */
object FinanceUtils {

    private val hundred = BigDecimal(100)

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
        val grossProfitPaise: Long,
        val grossLossPaise: Long, // always non-negative magnitude
        val feesPaise: Long,
        val netPnlPaise: Long,
        val initialRiskPaise: Long,
        val rMultiple: Double?,
        val plannedRr: Double?,
        val outcome: String // WIN, LOSS, BREAKEVEN
    )

    fun calculateTrade(
        direction: String,
        entryPaise: Long,
        stopPaise: Long,
        exitPaise: Long,
        quantity: Long,
        lotSize: Long = 1L,
        feesPaise: Long = 0L,
        targetPaise: Long? = null,
        manualNetPnlPaise: Long? = null,
        manualRMultiple: Double? = null,
        manualOutcome: String? = null
    ): TradeCalculation {
        val safeQty = quantity.coerceAtLeast(0L)
        val safeLot = lotSize.coerceAtLeast(1L)
        val effectiveUnits = safeQty * safeLot
        val safeFees = feesPaise.coerceAtLeast(0L)

        val rawGrossDiff = if (direction == "SHORT") {
            (entryPaise - exitPaise) * effectiveUnits
        } else {
            (exitPaise - entryPaise) * effectiveUnits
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
            netPnl > 0L -> "WIN"
            netPnl < 0L -> "LOSS"
            else -> "BREAKEVEN"
        }
        val outcome = manualOutcome ?: autoOutcome

        return TradeCalculation(
            grossProfitPaise = grossProfit,
            grossLossPaise = grossLoss,
            feesPaise = safeFees,
            netPnlPaise = netPnl,
            initialRiskPaise = initialRisk,
            rMultiple = rMultiple,
            plannedRr = plannedRr,
            outcome = outcome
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
