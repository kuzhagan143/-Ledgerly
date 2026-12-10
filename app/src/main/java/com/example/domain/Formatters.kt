package com.example.domain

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

    private val currencySymbolMap = supportedCurrencies.associate { it.code to it.symbol }

    private val tlCalendar = ThreadLocal.withInitial { Calendar.getInstance() }
    private val tlUsIntFormat = ThreadLocal.withInitial {
        NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 0
        }
    }
    private val tlUsDecFormat = ThreadLocal.withInitial {
        NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
    }
    private val tlDdMmYyyy = ThreadLocal.withInitial { SimpleDateFormat("dd/MM/yyyy", Locale.US) }
    private val tlMmDdYyyy = ThreadLocal.withInitial { SimpleDateFormat("MM/dd/yyyy", Locale.US) }
    private val tlYyyyMmDd = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    private val tlShortDate = ThreadLocal.withInitial { SimpleDateFormat("dd MMM", Locale.US) }
    private val tlYyyyMm = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM", Locale.US) }
    private val tlMmmYyyy = ThreadLocal.withInitial { SimpleDateFormat("MMM yyyy", Locale.US) }
    private val tlMmm = ThreadLocal.withInitial { SimpleDateFormat("MMM", Locale.US) }

    fun symbolFor(currencyCode: String): String =
        currencySymbolMap[currencyCode] ?: "₹"

    fun formatMoney(amount: Double, currencyCode: String = "INR", showDecimals: Boolean = false): String {
        val symbol = symbolFor(currencyCode)
        val isNegative = amount < -0.004
        val absVal = abs(amount)
        val formatted = if (currencyCode == "INR") {
            formatIndianNumber(absVal, showDecimals)
        } else {
            val nf = (if (showDecimals) tlUsDecFormat else tlUsIntFormat).get()!!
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
        val longPart: Long
        val fracPart: String
        if (showDecimals) {
            val totalPaise = kotlin.math.round(value * 100.0).toLong()
            longPart = totalPaise / 100L
            val paise = (totalPaise % 100L).toInt()
            fracPart = if (paise < 10) ".0$paise" else ".$paise"
        } else {
            longPart = kotlin.math.round(value).toLong()
            fracPart = ""
        }
        val s = longPart.toString()
        if (s.length <= 3) return s + fracPart
        val last3 = s.substring(s.length - 3)
        val remainingEnd = s.length - 3
        val sb = StringBuilder(s.length + s.length / 2 + fracPart.length)
        var count = 0
        for (i in remainingEnd - 1 downTo 0) {
            sb.append(s[i])
            count++
            if (count == 2 && i != 0) {
                sb.append(',')
                count = 0
            }
        }
        sb.reverse()
        sb.append(',')
        sb.append(last3)
        sb.append(fracPart)
        return sb.toString()
    }

    fun formatDate(millis: Long, patternChoice: String = "DD/MM/YYYY"): String {
        val fmt = when (patternChoice) {
            "MM/DD/YYYY" -> tlMmDdYyyy.get()!!
            "YYYY-MM-DD" -> tlYyyyMmDd.get()!!
            else -> tlDdMmYyyy.get()!!
        }
        return fmt.format(Date(millis))
    }

    fun formatShortDate(millis: Long): String =
        tlShortDate.get()!!.format(Date(millis))

    fun formatShortMonth(millis: Long): String =
        tlMmm.get()!!.format(Date(millis))

    fun formatMonthLabel(monthKey: String): String {
        return runCatching {
            val date = tlYyyyMm.get()!!.parse(monthKey) ?: return monthKey
            tlMmmYyyy.get()!!.format(date)
        }.getOrDefault(monthKey)
    }

    fun monthKeyFromMillis(millis: Long): String {
        val cal = tlCalendar.get()!!
        cal.timeInMillis = millis
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        return buildMonthKey(year, month)
    }

    fun yearKeyFromMillis(millis: Long): String {
        val cal = tlCalendar.get()!!
        cal.timeInMillis = millis
        return cal.get(Calendar.YEAR).toString().padStart(4, '0')
    }

    fun buildMonthKey(year: Int, monthOneBased: Int): String {
        val y = year.toString().padStart(4, '0')
        val m = if (monthOneBased < 10) "0$monthOneBased" else monthOneBased.toString()
        return "$y-$m"
    }

    fun currentMonthKey(): String = monthKeyFromMillis(System.currentTimeMillis())

    fun previousMonthKey(monthKey: String): String {
        val parts = monthKey.split("-")
        if (parts.size != 2) return monthKey
        val year = parts[0].toIntOrNull() ?: return monthKey
        val month = parts[1].toIntOrNull() ?: return monthKey
        return if (month <= 1) {
            buildMonthKey(year - 1, 12)
        } else {
            buildMonthKey(year, month - 1)
        }
    }
}
