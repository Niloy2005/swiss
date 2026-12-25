package app.swiss.core.money

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

enum class CurrencyOption(val code: String, val symbol: String, val label: String) {
    BDT("BDT", "৳", "BDT (৳)"),
    USD("USD", "$", "USD ($)"),
    EUR("EUR", "€", "EUR (€)"),
    GBP("GBP", "£", "GBP (£)"),
    JPY("JPY", "¥", "JPY (¥)");

    companion object {
        fun fromCode(code: String?): CurrencyOption =
            entries.firstOrNull { it.code == code } ?: BDT
    }
}

@JvmInline
value class Money(val minorUnits: Long)

object MoneyFormatter {
    private const val MINUS = "\u2212"
    private const val MASKED = "••••"

    fun format(
        minorUnits: Long,
        currency: CurrencyOption,
        hideAmounts: Boolean = false,
    ): String {
        if (hideAmounts) return MASKED
        val negative = minorUnits < 0L
        val absMinor = abs(minorUnits)
        val major = absMinor / 100L
        val minor = absMinor % 100L

        val symbols = DecimalFormatSymbols(Locale.US)
        val intPart = DecimalFormat("#,##0", symbols).format(major)
        val fracPart = minor.toString().padStart(2, '0')
        val prefix = if (negative) MINUS else ""
        return "$prefix${currency.symbol}$intPart.$fracPart"
    }

    fun format(
        money: Money,
        currency: CurrencyOption,
        hideAmounts: Boolean = false,
    ): String = format(money.minorUnits, currency, hideAmounts)
}
