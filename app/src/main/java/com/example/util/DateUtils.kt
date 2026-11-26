package com.example.util

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

object DateUtils {

    private val hindiMonths = listOf(
        "जनवरी", "फ़रवरी", "मार्च", "अप्रैल", "मई", "जून",
        "जुलाई", "अगस्त", "सितंबर", "अक्टूबर", "नवंबर", "दिसंबर"
    )

    private val hindiWeekdays = mapOf(
        Calendar.SUNDAY to "रविवार",
        Calendar.MONDAY to "सोमवार",
        Calendar.TUESDAY to "मंगलवार",
        Calendar.WEDNESDAY to "बुधवार",
        Calendar.THURSDAY to "गुरुवार",
        Calendar.FRIDAY to "शुक्रवार",
        Calendar.SATURDAY to "शनिवार"
    )

    fun todayIso(): String = calendarToIso(Calendar.getInstance())

    fun yesterdayIso(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return calendarToIso(cal)
    }

    /** Returns ISO date (YYYY-MM-DD) for Monday of the current week. */
    fun startOfCurrentWeekIso(): String {
        val cal = Calendar.getInstance()
        cal.firstDayOfWeek = Calendar.MONDAY
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val diff = if (dayOfWeek == Calendar.SUNDAY) -6 else Calendar.MONDAY - dayOfWeek
        cal.add(Calendar.DAY_OF_YEAR, diff)
        return calendarToIso(cal)
    }

    /** Returns ISO date (YYYY-MM-DD) for Sunday of the current week. */
    fun endOfCurrentWeekIso(): String {
        val cal = parseIsoToCalendar(startOfCurrentWeekIso())
        cal.add(Calendar.DAY_OF_YEAR, 6)
        return calendarToIso(cal)
    }

    fun currentYearMonth(): String = todayIso().substring(0, 7)

    fun yearMonthOf(isoDate: String): String {
        return if (isoDate.length >= 7) isoDate.substring(0, 7) else currentYearMonth()
    }

    fun shiftYearMonth(yearMonth: String, deltaMonths: Int): String {
        val parts = yearMonth.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
        val monthZeroBased = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, monthZeroBased)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.add(Calendar.MONTH, deltaMonths)
        return String.format(
            Locale.US,
            "%04d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1
        )
    }

    fun formatHindiMonthYear(yearMonth: String): String {
        val parts = yearMonth.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: return yearMonth
        val monthIdx = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val monthName = hindiMonths.getOrElse(monthIdx) { "" }
        return "$monthName $year"
    }

    fun formatHindiDate(isoDate: String, includeRelativeTag: Boolean = true): String {
        val cal = parseIsoToCalendar(isoDate)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthName = hindiMonths.getOrElse(cal.get(Calendar.MONTH)) { "" }
        val year = cal.get(Calendar.YEAR)
        val base = "$day $monthName $year"
        if (!includeRelativeTag) return base
        return when (isoDate) {
            todayIso() -> "आज • $base"
            yesterdayIso() -> "कल • $base"
            else -> {
                val weekday = hindiWeekdays[cal.get(Calendar.DAY_OF_WEEK)].orEmpty()
                if (weekday.isNotEmpty()) "$weekday • $base" else base
            }
        }
    }

    fun formatShortHindiDate(isoDate: String): String {
        val cal = parseIsoToCalendar(isoDate)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthName = hindiMonths.getOrElse(cal.get(Calendar.MONTH)) { "" }
        val year = cal.get(Calendar.YEAR)
        return "$day $monthName $year"
    }

    fun isoToUtcMidnightMillis(isoDate: String): Long {
        val parts = isoDate.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val month = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val day = parts.getOrNull(2)?.toIntOrNull() ?: 1
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.clear()
        cal.set(year, month, day, 0, 0, 0)
        return cal.timeInMillis
    }

    fun utcMillisToIso(utcMillis: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = utcMillis
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun parseIsoToCalendar(isoDate: String): Calendar {
        val parts = isoDate.split("-")
        val cal = Calendar.getInstance()
        val year = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
        val month = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
        val day = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
        cal.set(year, month, day, 12, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }

    private fun calendarToIso(cal: Calendar): String {
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }
}
