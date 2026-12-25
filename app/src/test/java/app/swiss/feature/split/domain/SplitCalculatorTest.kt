package app.swiss.feature.split.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitCalculatorTest {

    @Test
    fun equalSplitDistributesRemainderInListedOrder() {
        assertEquals(mapOf(1L to 3334L, 2L to 3333L, 3L to 3333L), SplitCalculator.equal(10000L, listOf(1L, 2L, 3L)))
        assertEquals(mapOf(1L to 3334L, 2L to 3334L, 3L to 3333L), SplitCalculator.equal(10001L, listOf(1L, 2L, 3L)))
        assertEquals(mapOf(1L to 0L, 2L to 0L), SplitCalculator.equal(0L, listOf(1L, 2L)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun equalSplitRejectsEmptyParticipants() {
        SplitCalculator.equal(1000L, emptyList())
    }

    @Test
    fun netBalancesAndSimplificationMatchWorkedExamples() {
        val a = 1L
        val b = 2L
        val c = 3L

        val e1 = SplitExpenseInput(
            paidByMemberId = a,
            amountMinor = 30000L,
            shares = listOf(SplitShareInput(a, 10000L), SplitShareInput(b, 10000L), SplitShareInput(c, 10000L)),
        )
        val net1 = SplitCalculator.netBalances(listOf(e1), emptyList())
        assertEquals(mapOf(a to 20000L, b to -10000L, c to -10000L), net1)
        assertEquals(
            listOf(SplitTransfer(b, a, 10000L), SplitTransfer(c, a, 10000L)),
            SplitCalculator.simplify(net1),
        )

        val e2 = SplitExpenseInput(
            paidByMemberId = b,
            amountMinor = 6000L,
            shares = listOf(SplitShareInput(b, 3000L), SplitShareInput(c, 3000L)),
        )
        val net2 = SplitCalculator.netBalances(listOf(e1, e2), emptyList())
        assertEquals(mapOf(a to 20000L, b to -7000L, c to -13000L), net2)
        assertEquals(
            listOf(SplitTransfer(c, a, 13000L), SplitTransfer(b, a, 7000L)),
            SplitCalculator.simplify(net2),
        )

        val settled = SplitCalculator.netBalances(
            listOf(e1, e2),
            listOf(SplitSettlementInput(fromMemberId = c, toMemberId = a, amountMinor = 13000L)),
        )
        assertEquals(mapOf(a to 7000L, b to -7000L, c to 0L), settled)
    }

    @Test
    fun customSplitValidationReportsRemaining() {
        val invalid = SplitCalculator.validateCustom(10000L, listOf(5000L, 4000L))
        assertEquals(1000L, invalid.remainingMinor)
        assertFalse(invalid.isValid)

        val valid = SplitCalculator.validateCustom(10000L, listOf(6000L, 4000L))
        assertEquals(0L, valid.remainingMinor)
        assertTrue(valid.isValid)
    }
}
