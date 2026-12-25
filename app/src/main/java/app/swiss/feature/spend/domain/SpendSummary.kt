package app.swiss.feature.spend.domain

import app.swiss.core.money.CurrencyOption
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class SpendKind(val code: String, val label: String) {
    EXPENSE("expense", "Expense"),
    INCOME("income", "Income");

    companion object {
        fun fromCode(code: String?): SpendKind =
            entries.firstOrNull { it.code == code } ?: EXPENSE
    }
}

enum class AccountType(val code: String, val label: String) {
    CASH("cash", "Cash"),
    BANK("bank", "Bank"),
    CARD("card", "Card");

    companion object {
        fun fromCode(code: String?): AccountType =
            entries.firstOrNull { it.code == code } ?: CASH
    }
}

data class SpendTxnInput(
    val amountMinor: Long,
    val kind: SpendKind,
    val categoryName: String,
    val accountName: String,
    val occurredAtMillis: Long,
    val note: String? = null,
)

data class NamedTotal(
    val name: String,
    val totalMinor: Long,
)

data class SpendMonthSummary(
    val spentMinor: Long,
    val incomeMinor: Long,
    val netMinor: Long,
    val budgetLeftMinor: Long?,
    val topCategories: List<NamedTotal>,
    val byAccount: List<NamedTotal>,
    val dailyExpenses: Map<LocalDate, Long>,
)

object SpendSummary {

    fun compute(
        transactions: List<SpendTxnInput>,
        month: YearMonth,
        zone: ZoneId,
        monthlyBudgetMinor: Long = 0L,
    ): SpendMonthSummary {
        var spent = 0L
        var income = 0L
        val catMap = linkedMapOf<String, Long>()
        val accMap = linkedMapOf<String, Long>()
        val dailyMap = linkedMapOf<LocalDate, Long>()

        for (txn in transactions) {
            val localDate = Instant.ofEpochMilli(txn.occurredAtMillis).atZone(zone).toLocalDate()
            if (YearMonth.from(localDate) != month) continue

            if (txn.kind == SpendKind.EXPENSE) {
                spent += txn.amountMinor
                catMap[txn.categoryName] = (catMap[txn.categoryName] ?: 0L) + txn.amountMinor
                accMap[txn.accountName] = (accMap[txn.accountName] ?: 0L) - txn.amountMinor
                dailyMap[localDate] = (dailyMap[localDate] ?: 0L) + txn.amountMinor
            } else {
                income += txn.amountMinor
                accMap[txn.accountName] = (accMap[txn.accountName] ?: 0L) + txn.amountMinor
            }
        }

        val topCategories = catMap.entries
            .map { NamedTotal(it.key, it.value) }
            .sortedWith(compareByDescending<NamedTotal> { it.totalMinor }.thenBy { it.name })
            .take(5)

        val byAccount = accMap.entries
            .map { NamedTotal(it.key, it.value) }
            .sortedBy { it.name }

        val budgetLeft = if (monthlyBudgetMinor > 0L) monthlyBudgetMinor - spent else null

        return SpendMonthSummary(
            spentMinor = spent,
            incomeMinor = income,
            netMinor = income - spent,
            budgetLeftMinor = budgetLeft,
            topCategories = topCategories,
            byAccount = byAccount,
            dailyExpenses = dailyMap,
        )
    }
}

object SpendCsvExporter {
    fun toCsv(
        transactions: List<SpendTxnInput>,
        currency: CurrencyOption,
        zone: ZoneId,
    ): String {
        val sb = StringBuilder()
        sb.appendLine("date,kind,amount,currency,account,category,note")
        val fmt = DateTimeFormatter.ISO_LOCAL_DATE_TIME
        for (txn in transactions) {
            val ldt = Instant.ofEpochMilli(txn.occurredAtMillis).atZone(zone).toLocalDateTime()
            val major = txn.amountMinor / 100L
            val minor = (txn.amountMinor % 100L).toString().padStart(2, '0')
            val amountStr = String.format(Locale.US, "%d.%s", major, minor)
            sb.append(csvEscape(ldt.format(fmt))).append(',')
            sb.append(csvEscape(txn.kind.code)).append(',')
            sb.append(amountStr).append(',')
            sb.append(csvEscape(currency.code)).append(',')
            sb.append(csvEscape(txn.accountName)).append(',')
            sb.append(csvEscape(txn.categoryName)).append(',')
            sb.appendLine(csvEscape(txn.note.orEmpty()))
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}
