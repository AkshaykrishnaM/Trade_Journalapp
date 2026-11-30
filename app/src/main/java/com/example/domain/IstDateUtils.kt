package com.example.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Date and time helpers using java.time (API 26+) configurable to any ZoneId (default Asia/Kolkata).
 */
object IstDateUtils {
    val defaultZoneId: ZoneId = ZoneId.of("Asia/Kolkata")
    private val isoDateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val displayDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.US)
    private val shortDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM", Locale.US)
    private val monthShortFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM", Locale.US)

    fun zoneOf(timezoneId: String): ZoneId = try {
        ZoneId.of(timezoneId)
    } catch (_: Exception) {
        defaultZoneId
    }

    fun nowMs(): Long = System.currentTimeMillis()

    fun todayIstIso(nowMs: Long = System.currentTimeMillis(), timezoneId: String = "Asia/Kolkata"): String {
        val zdt = Instant.ofEpochMilli(nowMs).atZone(zoneOf(timezoneId))
        return zdt.toLocalDate().format(isoDateFormatter)
    }

    fun formatTimestampIst(
        epochMs: Long,
        pattern: String = "dd MMM yyyy, hh:mm a",
        timezoneId: String = "Asia/Kolkata"
    ): String {
        val zdt = Instant.ofEpochMilli(epochMs).atZone(zoneOf(timezoneId))
        return zdt.format(DateTimeFormatter.ofPattern(pattern, Locale.US))
    }

    fun formatIsoDisplay(isoDate: String): String {
        val ld = parseLocalDate(isoDate) ?: return isoDate
        return ld.format(displayDateFormatter)
    }

    fun formatIsoShort(isoDate: String): String {
        val ld = parseLocalDate(isoDate) ?: return isoDate
        return ld.format(shortDateFormatter)
    }

    fun monthShortFromIso(isoDate: String): String {
        val ld = parseLocalDate(isoDate) ?: return "May"
        return ld.format(monthShortFormatter)
    }

    fun parseLocalDate(isoDate: String): LocalDate? {
        return try {
            LocalDate.parse(isoDate.trim(), isoDateFormatter)
        } catch (_: Exception) {
            null
        }
    }

    fun isValidIsoDate(isoDate: String): Boolean = parseLocalDate(isoDate) != null

    fun parseIsoParts(isoDate: String): Triple<Int, Int, Int>? {
        val ld = parseLocalDate(isoDate) ?: return null
        return Triple(ld.year, ld.monthValue, ld.dayOfMonth)
    }

    fun toIsoDate(year: Int, monthOneBased: Int, day: Int): String {
        return try {
            LocalDate.of(year, monthOneBased.coerceIn(1, 12), day.coerceIn(1, 28)).format(isoDateFormatter)
        } catch (_: Exception) {
            String.format(Locale.US, "%04d-%02d-%02d", year, monthOneBased, day)
        }
    }

    /**
     * Signed calendar day difference: targetIso - baseIso.
     */
    fun daysBetween(baseIso: String, targetIso: String): Int {
        val base = parseLocalDate(baseIso) ?: return 0
        val target = parseLocalDate(targetIso) ?: return 0
        return ChronoUnit.DAYS.between(base, target).toInt()
    }

    /**
     * Hours remaining until end-of-day (23:59:59) of targetIso in the configured timezone.
     */
    fun hoursUntilEndOfDay(
        targetIso: String,
        nowMs: Long = System.currentTimeMillis(),
        timezoneId: String = "Asia/Kolkata"
    ): Long {
        val targetDate = parseLocalDate(targetIso) ?: return 0L
        val zone = zoneOf(timezoneId)
        val endOfDay = targetDate.plusDays(1).atStartOfDay(zone).minusSeconds(1)
        val nowZdt = Instant.ofEpochMilli(nowMs).atZone(zone)
        return ChronoUnit.HOURS.between(nowZdt, endOfDay)
    }

    fun addDays(isoDate: String, days: Long): String {
        val ld = parseLocalDate(isoDate) ?: return isoDate
        return ld.plusDays(days).format(isoDateFormatter)
    }

    fun currentWeekRangeIso(
        nowMs: Long = System.currentTimeMillis(),
        timezoneId: String = "Asia/Kolkata"
    ): Pair<String, String> {
        val today = Instant.ofEpochMilli(nowMs).atZone(zoneOf(timezoneId)).toLocalDate()
        val monday = today.minusDays(((today.dayOfWeek.value - 1).toLong()).coerceAtLeast(0L))
        val sunday = monday.plusDays(6)
        return monday.format(isoDateFormatter) to sunday.format(isoDateFormatter)
    }

    fun computeConsecutiveDays(datesDescOrAny: List<String>, todayIso: String): Int {
        val uniqueDates = datesDescOrAny.mapNotNull { parseLocalDate(it) }.toSortedSet(reverseOrder())
        if (uniqueDates.isEmpty()) return 0
        val today = parseLocalDate(todayIso) ?: return 0
        var cursor = if (today in uniqueDates) today else if (today.minusDays(1) in uniqueDates) today.minusDays(1) else return 0
        var streak = 0
        while (cursor in uniqueDates) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun formatDurationHms(durationMs: Long): String {
        val totalSeconds = (durationMs.coerceAtLeast(0L)) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatDurationCompact(durationMs: Long): String {
        val totalMinutes = (durationMs.coerceAtLeast(0L)) / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            durationMs < 60_000L -> "${(durationMs.coerceAtLeast(0L) / 1000L)}s"
            hours > 0 -> "${hours}h ${minutes}m"
            else -> "${minutes}m"
        }
    }
}
