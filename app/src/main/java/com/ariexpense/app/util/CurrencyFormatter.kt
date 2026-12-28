package com.ariexpense.app.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

/**
 * Strict Indian Rupee (INR) formatter using the Indian numbering system (en-IN).
 * Examples:
 *  - formatInr(504710.0) -> "₹5,04,710"
 *  - formatInr(142397.65, showDecimals = true) -> "₹1,42,397.65"
 *  - formatCompact(525000.0) -> "₹5.25 L"
 *  - formatCompact(19500.0) -> "₹19.5K"
 *  - formatCompact(12500000.0) -> "₹1.25 Cr"
 */
object CurrencyFormatter {
    private val inLocale = Locale("en", "IN")

    private fun buildIndianGrouped(absValue: Double, showDecimals: Boolean): String {
        val symbols = DecimalFormatSymbols(inLocale)
        val pattern = if (showDecimals) "##,##,##0.00" else "##,##,##0"
        val df = DecimalFormat(pattern, symbols)
        return df.format(absValue)
    }

    /**
     * Manually applies strict Indian numbering grouping (last 3 digits, then pairs of 2)
     * so formatting is consistent across all Android ROMs/ICU versions.
     */
    fun formatInr(
        amount: Double,
        showDecimals: Boolean = false,
        showSign: Boolean = false
    ): String {
        val sign = when {
            amount < -0.004 -> "-"
            showSign && amount > 0.004 -> "+"
            else -> ""
        }
        val absVal = abs(amount)
        val rounded = if (showDecimals) {
            String.format(Locale.US, "%.2f", absVal)
        } else {
            String.format(Locale.US, "%.0f", absVal)
        }
        val parts = rounded.split(".")
        val intPart = groupIndianDigits(parts[0])
        val decPart = if (parts.size > 1) ".${parts[1]}" else ""
        return "${sign}₹$intPart$decPart"
    }

    fun formatInrAuto(amount: Double, showSign: Boolean = false): String {
        val hasPaise = abs(amount - Math.rint(amount)) >= 0.01
        return formatInr(amount, showDecimals = hasPaise, showSign = showSign)
    }

    fun formatCompact(amount: Double, showSign: Boolean = false): String {
        val sign = when {
            amount < -0.004 -> "-"
            showSign && amount > 0.004 -> "+"
            else -> ""
        }
        val absVal = abs(amount)
        val formatted = when {
            absVal >= 1_00_00_000.0 -> {
                val cr = absVal / 1_00_00_000.0
                val text = if (cr >= 100) String.format(Locale.US, "%.0f", cr)
                else if (cr >= 10) String.format(Locale.US, "%.1f", cr)
                else String.format(Locale.US, "%.2f", cr)
                "${trimTrailingZero(text)} Cr"
            }
            absVal >= 1_00_000.0 -> {
                val lakhs = absVal / 1_00_000.0
                val text = if (lakhs >= 100) String.format(Locale.US, "%.0f", lakhs)
                else String.format(Locale.US, "%.2f", lakhs)
                "${trimTrailingZero(text)} L"
            }
            absVal >= 1_000.0 -> {
                val k = absVal / 1_000.0
                val text = if (k >= 100) String.format(Locale.US, "%.0f", k)
                else String.format(Locale.US, "%.1f", k)
                "${trimTrailingZero(text)}K"
            }
            else -> String.format(Locale.US, "%.0f", absVal)
        }
        return "${sign}₹$formatted"
    }

    private fun trimTrailingZero(value: String): String {
        return if (value.contains(".")) value.trimEnd('0').trimEnd('.') else value
    }

    private fun groupIndianDigits(digits: String): String {
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        var rest = digits.dropLast(3)
        val chunks = mutableListOf<String>()
        while (rest.length > 2) {
            chunks.add(0, rest.takeLast(2))
            rest = rest.dropLast(2)
        }
        if (rest.isNotEmpty()) {
            chunks.add(0, rest)
        }
        return chunks.joinToString(",") + "," + lastThree
    }

    // Keep unused helper referenced cleanly if needed in future exports
    @Suppress("unused")
    fun formatPlain(amount: Double): String = buildIndianGrouped(abs(amount), true)
}
