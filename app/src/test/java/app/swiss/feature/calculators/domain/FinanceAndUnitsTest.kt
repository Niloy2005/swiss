package app.swiss.feature.calculators.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FinanceAndUnitsTest {

    @Test
    fun emiAndZeroRateEmiMatchWorkedExamples() {
        val res = Finance.emi(100000.0, 12.0, 12)
        assertEquals(8884.88, res.monthlyEmi, 0.001)
        assertEquals(106618.55, res.totalPayment, 0.001)
        assertEquals(6618.55, res.totalInterest, 0.001)

        val zero = Finance.emi(12000.0, 0.0, 12)
        assertEquals(1000.0, zero.monthlyEmi, 0.001)
    }

    @Test
    fun sipAndTipSplitMatchWorkedExamples() {
        val sip = Finance.sip(1000.0, 12.0, 1)
        assertEquals(12809.33, sip.futureValue, 0.001)
        assertEquals(12000.0, sip.invested, 0.001)
        assertEquals(809.33, sip.estimatedReturns, 0.001)

        val evenTip = Finance.tipSplit(1000.0, 10.0, 4)
        assertEquals(100.0, evenTip.tip, 0.001)
        assertEquals(1100.0, evenTip.total, 0.001)
        assertEquals(275.0, evenTip.perPerson, 0.001)
        assertNull(evenTip.lastPersonPays)

        val unevenTip = Finance.tipSplit(100.0, 0.0, 3)
        assertEquals(33.34, unevenTip.perPerson, 0.001)
        assertEquals(33.32, unevenTip.lastPersonPays!!, 0.001)
    }

    @Test
    fun unitConversionsAreExact() {
        assertEquals(32.0, Units.convert(0.0, UnitDef.C, UnitDef.F), 1e-9)
        assertEquals(212.0, Units.convert(100.0, UnitDef.C, UnitDef.F), 1e-9)
        assertEquals(-40.0, Units.convert(-40.0, UnitDef.C, UnitDef.F), 1e-9)
        assertEquals(-273.15, Units.convert(0.0, UnitDef.K, UnitDef.C), 1e-9)
        assertEquals(1.609344, Units.convert(1.0, UnitDef.MI, UnitDef.KM), 1e-9)
        assertEquals(0.45359237, Units.convert(1.0, UnitDef.LB, UnitDef.KG), 1e-9)
        assertEquals(1024.0, Units.convert(1.0, UnitDef.GB, UnitDef.MB), 1e-9)
    }
}
