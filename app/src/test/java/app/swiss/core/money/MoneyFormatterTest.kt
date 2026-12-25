package app.swiss.core.money

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyFormatterTest {

    @Test
    fun formatsPositiveAmountWithCurrencyAndSeparators() {
        assertEquals("৳1,234.56", MoneyFormatter.format(123456L, CurrencyOption.BDT))
        assertEquals("$0.00", MoneyFormatter.format(0L, CurrencyOption.USD))
        assertEquals("€9.05", MoneyFormatter.format(905L, CurrencyOption.EUR))
    }

    @Test
    fun formatsNegativeAmountWithUnicodeMinus() {
        assertEquals("−৳50.00", MoneyFormatter.format(-5000L, CurrencyOption.BDT))
    }

    @Test
    fun masksAmountWhenHideAmountsEnabled() {
        assertEquals("••••", MoneyFormatter.format(123456L, CurrencyOption.BDT, hideAmounts = true))
        assertEquals("••••", MoneyFormatter.format(-5000L, CurrencyOption.USD, hideAmounts = true))
    }
}
