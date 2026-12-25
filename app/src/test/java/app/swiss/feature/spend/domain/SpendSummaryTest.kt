package app.swiss.feature.spend.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneOffset

class SpendSummaryTest {
    private val zone = ZoneOffset.ofHours(6)
    private val jan2027 = YearMonth.of(2027, 1)

    @Test
    fun summarizesMonthlyTotalsBudgetAndLocalDates() {
        val txns = listOf(
            SpendTxnInput(25000L, SpendKind.EXPENSE, "Food", "Cash", LocalDateTime.of(2027, 1, 5, 12, 0).toInstant(zone).toEpochMilli()),
            SpendTxnInput(15000L, SpendKind.EXPENSE, "Transport", "Cash", LocalDateTime.of(2027, 1, 10, 9, 0).toInstant(zone).toEpochMilli()),
            SpendTxnInput(5000L, SpendKind.EXPENSE, "Food", "Cash", LocalDateTime.of(2027, 1, 31, 23, 30).toInstant(zone).toEpochMilli()),
            SpendTxnInput(100000L, SpendKind.INCOME, "Salary", "Bank", LocalDateTime.of(2027, 1, 1, 10, 0).toInstant(zone).toEpochMilli()),
        )

        val summary = SpendSummary.compute(txns, jan2027, zone, monthlyBudgetMinor = 50000L)
        assertEquals(45000L, summary.spentMinor)
        assertEquals(100000L, summary.incomeMinor)
        assertEquals(55000L, summary.netMinor)
        assertEquals(5000L, summary.budgetLeftMinor)
        assertEquals(listOf(NamedTotal("Food", 30000L), NamedTotal("Transport", 15000L)), summary.topCategories)
        assertEquals(5000L, summary.dailyExpenses[LocalDate.of(2027, 1, 31)])

        val overBudget = SpendSummary.compute(txns, jan2027, zone, monthlyBudgetMinor = 40000L)
        assertEquals(-5000L, overBudget.budgetLeftMinor)
    }
}
