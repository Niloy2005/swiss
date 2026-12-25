package app.swiss.feature.calculators.domain

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.pow

data class EmiResult(
    val monthlyEmi: Double,
    val totalInterest: Double,
    val totalPayment: Double,
)

data class SipResult(
    val invested: Double,
    val estimatedReturns: Double,
    val futureValue: Double,
)

data class TipSplitResult(
    val tip: Double,
    val total: Double,
    val perPerson: Double,
    val lastPersonPays: Double?,
)

object Finance {

    fun emi(principal: Double, annualRatePercent: Double, months: Int): EmiResult {
        if (principal <= 0.0 || months <= 0) return EmiResult(0.0, 0.0, 0.0)
        val r = annualRatePercent / 12.0 / 100.0
        val rawEmi = if (r == 0.0) {
            principal / months
        } else {
            val factor = (1.0 + r).pow(months)
            principal * r * factor / (factor - 1.0)
        }
        val rawTotal = rawEmi * months
        val rawInterest = rawTotal - principal
        return EmiResult(
            monthlyEmi = round2(rawEmi),
            totalInterest = round2(rawInterest),
            totalPayment = round2(rawTotal),
        )
    }

    fun sip(monthlyAmount: Double, annualReturnPercent: Double, years: Int): SipResult {
        if (monthlyAmount <= 0.0 || years <= 0) return SipResult(0.0, 0.0, 0.0)
        val n = years * 12
        val invested = monthlyAmount * n
        val i = annualReturnPercent / 12.0 / 100.0
        val rawFv = if (i == 0.0) {
            invested
        } else {
            monthlyAmount * (((1.0 + i).pow(n) - 1.0) / i) * (1.0 + i)
        }
        val fv = round2(rawFv)
        val inv = round2(invested)
        return SipResult(
            invested = inv,
            estimatedReturns = round2(fv - inv),
            futureValue = fv,
        )
    }

    fun tipSplit(bill: Double, tipPercent: Double, people: Int): TipSplitResult {
        if (bill <= 0.0 || people <= 0) return TipSplitResult(0.0, 0.0, 0.0, null)
        val tip = round2(bill * tipPercent / 100.0)
        val total = round2(bill + tip)
        val perPerson = BigDecimal.valueOf(total)
            .divide(BigDecimal.valueOf(people.toLong()), 2, RoundingMode.CEILING)
            .toDouble()
        val lastPerson = if (people > 1) {
            val rest = round2(total - perPerson * (people - 1))
            if (rest != perPerson) rest else null
        } else {
            null
        }
        return TipSplitResult(
            tip = tip,
            total = total,
            perPerson = perPerson,
            lastPersonPays = lastPerson,
        )
    }

    private fun round2(value: Double): Double =
        BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()
}
