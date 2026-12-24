package com.example.finpulse.core.ui

import com.example.finpulse.core.model.Currency
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

object CurrencyFormatter {

    fun format(amountMinor: Long, currency: Currency, showPlusSign: Boolean = false): String {
        val isNegative = amountMinor < 0
        val absAmount = abs(amountMinor)
        val major = absAmount / 100
        val minor = absAmount % 100

        val symbols = DecimalFormatSymbols(Locale("ru", "RU")).apply {
            groupingSeparator = ' '
        }
        val majorFormatted = DecimalFormat("#,##0", symbols).format(major)

        val prefix = when {
            isNegative -> "-"
            showPlusSign && amountMinor > 0 -> "+"
            else -> ""
        }

        return if (minor == 0L) {
            "$prefix$majorFormatted ${currency.symbol}"
        } else {
            val minorFormatted = minor.toString().padStart(2, '0')
            "$prefix$majorFormatted,$minorFormatted ${currency.symbol}"
        }
    }
}
