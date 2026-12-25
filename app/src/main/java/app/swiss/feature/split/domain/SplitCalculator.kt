package app.swiss.feature.split.domain

import kotlin.math.min

enum class SplitMode(val code: String, val label: String) {
    EQUAL("equal", "Equal"),
    CUSTOM("custom", "Custom");

    companion object {
        fun fromCode(code: String?): SplitMode =
            entries.firstOrNull { it.code == code } ?: EQUAL
    }
}

enum class SettlementMethod(val code: String, val label: String) {
    CASH("cash", "Cash"),
    BANK("bank", "Bank"),
    CARD("card", "Card");

    companion object {
        fun fromCode(code: String?): SettlementMethod =
            entries.firstOrNull { it.code == code } ?: CASH
    }
}

data class SplitShareInput(
    val memberId: Long,
    val shareMinor: Long,
)

data class SplitExpenseInput(
    val paidByMemberId: Long,
    val amountMinor: Long,
    val shares: List<SplitShareInput>,
)

data class SplitSettlementInput(
    val fromMemberId: Long,
    val toMemberId: Long,
    val amountMinor: Long,
)

data class SplitTransfer(
    val fromMemberId: Long,
    val toMemberId: Long,
    val amountMinor: Long,
)

data class CustomSplitValidation(
    val remainingMinor: Long,
    val isValid: Boolean,
)

object SplitCalculator {

    /**
     * Splits [totalMinor] equally among [participantIds].
     * Leftover minor units go 1 each to participants in listed order starting from index 0.
     */
    fun equal(totalMinor: Long, participantIds: List<Long>): Map<Long, Long> {
        require(participantIds.isNotEmpty()) { "Participants cannot be empty" }
        require(totalMinor >= 0L) { "Total cannot be negative" }
        val n = participantIds.size.toLong()
        val base = totalMinor / n
        val remainder = (totalMinor % n).toInt()
        val result = linkedMapOf<Long, Long>()
        participantIds.forEachIndexed { index, memberId ->
            result[memberId] = base + if (index < remainder) 1L else 0L
        }
        return result
    }

    fun validateCustom(totalMinor: Long, sharesMinor: List<Long>): CustomSplitValidation {
        val sum = sharesMinor.sum()
        val remaining = totalMinor - sum
        return CustomSplitValidation(
            remainingMinor = remaining,
            isValid = remaining == 0L && totalMinor > 0L && sharesMinor.all { it >= 0L },
        )
    }

    /**
     * Computes net balance per member (positive = owed money, negative = owes money).
     */
    fun netBalances(
        expenses: List<SplitExpenseInput>,
        settlements: List<SplitSettlementInput>,
    ): Map<Long, Long> {
        val net = linkedMapOf<Long, Long>()
        for (expense in expenses) {
            net[expense.paidByMemberId] = (net[expense.paidByMemberId] ?: 0L) + expense.amountMinor
            for (share in expense.shares) {
                net[share.memberId] = (net[share.memberId] ?: 0L) - share.shareMinor
            }
        }
        for (s in settlements) {
            net[s.fromMemberId] = (net[s.fromMemberId] ?: 0L) + s.amountMinor
            net[s.toMemberId] = (net[s.toMemberId] ?: 0L) - s.amountMinor
        }
        return net
    }

    /**
     * Greedy simplification: repeatedly pair largest creditor with largest debtor,
     * tie-breaking by memberId ascending. Produces at most n - 1 transfers.
     */
    fun simplify(netBalances: Map<Long, Long>): List<SplitTransfer> {
        val creditors = netBalances
            .filterValues { it > 0L }
            .map { it.key to it.value }
            .toMutableList()
        val debtors = netBalances
            .filterValues { it < 0L }
            .map { it.key to -it.value }
            .toMutableList()

        val transfers = mutableListOf<SplitTransfer>()

        while (creditors.isNotEmpty() && debtors.isNotEmpty()) {
            creditors.sortWith(compareByDescending<Pair<Long, Long>> { it.second }.thenBy { it.first })
            debtors.sortWith(compareByDescending<Pair<Long, Long>> { it.second }.thenBy { it.first })

            val (credId, credAmt) = creditors.removeAt(0)
            val (debtId, debtAmt) = debtors.removeAt(0)
            val paid = min(credAmt, debtAmt)
            if (paid > 0L) {
                transfers += SplitTransfer(fromMemberId = debtId, toMemberId = credId, amountMinor = paid)
            }
            if (credAmt > paid) creditors += credId to (credAmt - paid)
            if (debtAmt > paid) debtors += debtId to (debtAmt - paid)
        }
        return transfers
    }
}
