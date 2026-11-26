package com.example.util

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object FormatUtils {

    /**
     * Formula: कमाई = कुल Stitch × मशीन का रेट ÷ 1,00,000
     * Rounded to 2 decimal places (paise precision).
     */
    fun calculateEarnings(stitches: Long, ratePerLakh: Double): Double {
        if (stitches <= 0L || ratePerLakh <= 0.0) return 0.0
        val raw = (stitches.toDouble() * ratePerLakh) / 100_000.0
        return (raw * 100.0).roundToLong() / 100.0
    }

    /** Formats a positive/zero integer using Indian grouping (e.g. 1,50,000). */
    fun formatIndianInteger(value: Long): String {
        val negative = value < 0
        val digits = abs(value).toString()
        val formatted = if (digits.length <= 3) {
            digits
        } else {
            val lastThree = digits.takeLast(3)
            val remaining = digits.dropLast(3)
            val groupedRemaining = remaining.reversed().chunked(2).joinToString(",").reversed()
            "$groupedRemaining,$lastThree"
        }
        return if (negative) "-$formatted" else formatted
    }

    /** Formats rupee amounts with ₹ symbol and Indian grouping (e.g. ₹1,25,450 or ₹190.50). */
    fun formatRupees(amount: Double, alwaysShowDecimals: Boolean = false): String {
        val negative = amount < 0
        val absAmount = abs(amount)
        val roundedPaise = (absAmount * 100.0).roundToLong()
        val whole = roundedPaise / 100L
        val paise = (roundedPaise % 100L).toInt()

        val wholeFormatted = formatIndianInteger(whole)
        val suffix = when {
            alwaysShowDecimals || paise != 0 -> String.format(Locale.US, ".%02d", paise)
            else -> ""
        }
        val prefix = if (negative) "-₹" else "₹"
        return "$prefix$wholeFormatted$suffix"
    }

    /** Formats stitch rate per lakh cleanly (e.g. ₹190 or ₹195.50). */
    fun formatRate(ratePerLakh: Double): String {
        return formatRupees(ratePerLakh, alwaysShowDecimals = false)
    }

    /** Formats stitch count with Lakh hint when >= 1,00,000. */
    fun formatStitchesWithLakhHint(stitches: Long): String {
        val base = formatIndianInteger(stitches)
        return if (stitches >= 100_000L) {
            val lakhs = stitches / 100_000.0
            val lakhText = if (stitches % 100_000L == 0L) {
                "${stitches / 100_000L}"
            } else {
                String.format(Locale.US, "%.2f", lakhs).trimEnd('0').trimEnd('.')
            }
            "$base ($lakhText लाख)"
        } else {
            base
        }
    }
}
