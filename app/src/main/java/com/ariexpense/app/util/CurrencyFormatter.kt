package com.ariexpense.app.util

import com.ariexpense.app.data.settings.NumberFormatStyle
import com.ariexpense.app.data.settings.SupportedCurrencies
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

data class CurrencyFormatConfig(
    val currencyCode: String = "INR",
    val numberFormatStyle: NumberFormatStyle = NumberFormatStyle.INDIAN_GROUPED
) {
    val symbol: String get() = SupportedCurrencies.find(currencyCode).symbol
}

/**
 * Currency formatter supporting strict Indian grouping (en-IN) as well as
 * global currencies and configurable NumberFormatStyle options.
 */
object CurrencyFormatter {
    private val inLocale = Locale("en", "IN")

    @Volatile
    var activeConfig: CurrencyFormatConfig = CurrencyFormatConfig()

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

    fun formatAmount(
        amount: Double,
        config: CurrencyFormatConfig = activeConfig,
        showDecimals: Boolean? = null,
        showSign: Boolean = false
    ): String {
        val sign = when {
            amount < -0.004 -> "-"
            showSign && amount > 0.004 -> "+"
            else -> ""
        }
        val absVal = abs(amount)
        val symbol = config.symbol
        val isInr = config.currencyCode.equals("INR", ignoreCase = true)
        val includeDecimals = when {
            config.numberFormatStyle == NumberFormatStyle.NO_DECIMALS -> false
            showDecimals != null -> showDecimals
            else -> true
        }

        val raw = if (includeDecimals) {
            String.format(Locale.US, "%.2f", absVal)
        } else {
            String.format(Locale.US, "%.0f", absVal)
        }
        val parts = raw.split(".")
        val intDigits = parts[0]
        val decDigits = if (parts.size > 1) parts[1] else ""

        val formattedNumber = when (config.numberFormatStyle) {
            NumberFormatStyle.INDIAN_GROUPED -> {
                val grouped = if (isInr) groupIndianDigits(intDigits) else groupWesternDigits(intDigits, ",")
                if (decDigits.isNotEmpty()) "$grouped.$decDigits" else grouped
            }
            NumberFormatStyle.NO_DECIMALS -> {
                if (isInr) groupIndianDigits(intDigits) else groupWesternDigits(intDigits, ",")
            }
            NumberFormatStyle.EUROPEAN -> {
                val grouped = groupWesternDigits(intDigits, ".")
                if (decDigits.isNotEmpty()) "$grouped,$decDigits" else grouped
            }
            NumberFormatStyle.PLAIN -> {
                if (decDigits.isNotEmpty()) "$intDigits.$decDigits" else intDigits
            }
        }
        return "$sign$symbol$formattedNumber"
    }

    fun formatAmountAuto(
        amount: Double,
        config: CurrencyFormatConfig = activeConfig,
        showSign: Boolean = false
    ): String {
        val hasFraction = abs(amount - Math.rint(amount)) >= 0.01
        val showDec = if (config.numberFormatStyle == NumberFormatStyle.NO_DECIMALS) false else hasFraction
        return formatAmount(amount, config = config, showDecimals = showDec, showSign = showSign)
    }

    fun formatCompactAmount(
        amount: Double,
        config: CurrencyFormatConfig = activeConfig,
        showSign: Boolean = false
    ): String {
        val isInr = config.currencyCode.equals("INR", ignoreCase = true)
        if (isInr) return formatCompact(amount, showSign = showSign)

        val sign = when {
            amount < -0.004 -> "-"
            showSign && amount > 0.004 -> "+"
            else -> ""
        }
        val absVal = abs(amount)
        val formatted = when {
            absVal >= 1_000_000_000.0 -> "${trimTrailingZero(String.format(Locale.US, "%.2f", absVal / 1_000_000_000.0))}B"
            absVal >= 1_000_000.0 -> "${trimTrailingZero(String.format(Locale.US, "%.2f", absVal / 1_000_000.0))}M"
            absVal >= 1_000.0 -> {
                val k = absVal / 1_000.0
                val text = if (k >= 100) String.format(Locale.US, "%.0f", k) else String.format(Locale.US, "%.1f", k)
                "${trimTrailingZero(text)}K"
            }
            else -> String.format(Locale.US, "%.0f", absVal)
        }
        return "$sign${config.symbol}$formatted"
    }

    fun samplePreview(currencyCode: String, style: NumberFormatStyle): String {
        val sample = when (style) {
            NumberFormatStyle.INDIAN_GROUPED -> 1234.56
            NumberFormatStyle.NO_DECIMALS -> 1235.0
            NumberFormatStyle.EUROPEAN -> 1234.56
            NumberFormatStyle.PLAIN -> 1234.56
        }
        return formatAmount(sample, CurrencyFormatConfig(currencyCode, style))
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

    private fun groupWesternDigits(digits: String, separator: String): String {
        if (digits.length <= 3) return digits
        val chunks = mutableListOf<String>()
        var rest = digits
        while (rest.length > 3) {
            chunks.add(0, rest.takeLast(3))
            rest = rest.dropLast(3)
        }
        if (rest.isNotEmpty()) chunks.add(0, rest)
        return chunks.joinToString(separator)
    }

    @Suppress("unused")
    fun formatPlain(amount: Double): String = buildIndianGrouped(abs(amount), true)
}
