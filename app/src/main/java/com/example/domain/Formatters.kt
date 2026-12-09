package com.example.domain

import java.text.DecimalFormat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

data class CurrencyOption(
    val code: String,
    val symbol: String,
    val label: String
)

object Formatters {
    val supportedCurrencies = listOf(
        CurrencyOption("INR", "₹", "Indian Rupee (₹)"),
        CurrencyOption("USD", "$", "US Dollar ($)"),
        CurrencyOption("EUR", "€", "Euro (€)"),
        CurrencyOption("GBP", "£", "British Pound (£)"),
        CurrencyOption("AED", "AED ", "UAE Dirham (AED)"),
        CurrencyOption("SGD", "S$", "Singapore Dollar (S$)"),
        CurrencyOption("JPY", "¥", "Japanese Yen (¥)")
    )

    fun symbolFor(currencyCode: String): String =
        supportedCurrencies.firstOrNull { it.code == currencyCode }?.symbol ?: "₹"

    fun formatMoney(amount: Double, currencyCode: String = "INR", showDecimals: Boolean = false): String {
        val symbol = symbolFor(currencyCode)
        val isNegative = amount < -0.004
        val absVal = abs(amount)
        val formatted = if (currencyCode == "INR") {
            formatIndianNumber(absVal, showDecimals)
        } else {
            val nf = NumberFormat.getNumberInstance(Locale.US)
            nf.minimumFractionDigits = if (showDecimals) 2 else 0
            nf.maximumFractionDigits = if (showDecimals) 2 else 0
            nf.format(absVal)
        }
        return if (isNegative) "-$symbol$formatted" else "$symbol$formatted"
    }

    fun formatCompactMoney(amount: Double, currencyCode: String = "INR"): String {
        val symbol = symbolFor(currencyCode)
        val sign = if (amount < 0) "-" else ""
        val absVal = abs(amount)
        return if (currencyCode == "INR") {
            when {
                absVal >= 10_000_000 -> "$sign$symbol${"%.2f".format(Locale.US, absVal / 10_000_000.0)}Cr"
                absVal >= 100_000 -> "$sign$symbol${"%.2f".format(Locale.US, absVal / 100_000.0)}L"
                absVal >= 1_000 -> "$sign$symbol${"%.1f".format(Locale.US, absVal / 1_000.0)}K"
                else -> "$sign$symbol${"%.0f".format(Locale.US, absVal)}"
            }
        } else {
            when {
                absVal >= 1_000_000 -> "$sign$symbol${"%.2f".format(Locale.US, absVal / 1_000_000.0)}M"
                absVal >= 1_000 -> "$sign$symbol${"%.1f".format(Locale.US, absVal / 1_000.0)}K"
                else -> "$sign$symbol${"%.0f".format(Locale.US, absVal)}"
            }
        }
    }

    private fun formatIndianNumber(value: Double, showDecimals: Boolean): String {
        val rounded = if (showDecimals) value else kotlin.math.round(value)
        val longPart = rounded.toLong()
        val fracPart = if (showDecimals) {
            val dec = DecimalFormat(".00").format(rounded - longPart)
            dec
        } else ""
        val s = longPart.toString()
        if (s.length <= 3) return s + fracPart
        val last3 = s.takeLast(3)
        val remaining = s.dropLast(3)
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
        return sb.reverse().toString() + "," + last3 + fracPart
    }

    fun formatDate(millis: Long, patternChoice: String = "DD/MM/YYYY"): String {
        val pattern = when (patternChoice) {
            "MM/DD/YYYY" -> "MM/dd/yyyy"
            "YYYY-MM-DD" -> "yyyy-MM-dd"
            else -> "dd/MM/yyyy"
        }
        return SimpleDateFormat(pattern, Locale.US).format(Date(millis))
    }

    fun formatShortDate(millis: Long): String =
        SimpleDateFormat("dd MMM", Locale.US).format(Date(millis))

    fun formatMonthLabel(monthKey: String): String {
        return runCatching {
            val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
            val date = sdf.parse(monthKey) ?: return monthKey
            SimpleDateFormat("MMM yyyy", Locale.US).format(date)
        }.getOrDefault(monthKey)
    }

    fun monthKeyFromMillis(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return "%04d-%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun yearKeyFromMillis(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return "%04d".format(cal.get(Calendar.YEAR))
    }

    fun currentMonthKey(): String = monthKeyFromMillis(System.currentTimeMillis())

    fun previousMonthKey(monthKey: String): String {
        val parts = monthKey.split("-")
        if (parts.size != 2) return monthKey
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, parts[0].toIntOrNull() ?: cal.get(Calendar.YEAR))
        cal.set(Calendar.MONTH, (parts[1].toIntOrNull() ?: 1) - 1)
        cal.add(Calendar.MONTH, -1)
        return "%04d-%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }
}
