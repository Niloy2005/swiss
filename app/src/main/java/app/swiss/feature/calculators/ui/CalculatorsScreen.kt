package app.swiss.feature.calculators.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.swiss.core.designsystem.SwissTheme
import app.swiss.core.designsystem.components.Hairline
import app.swiss.core.designsystem.components.InkButton
import app.swiss.core.designsystem.components.InkButtonStyle
import app.swiss.core.designsystem.components.InkCard
import app.swiss.core.designsystem.components.InkChip
import app.swiss.core.designsystem.components.InkDatePickerField
import app.swiss.core.designsystem.components.InkScaffold
import app.swiss.core.designsystem.components.InkTextField
import app.swiss.core.designsystem.components.SegmentedToggle
import app.swiss.core.settings.AppSettingsSnapshot
import app.swiss.feature.calculators.domain.DateCalc
import app.swiss.feature.calculators.domain.DateShiftOp
import app.swiss.feature.calculators.domain.DateUnit
import app.swiss.feature.calculators.domain.Finance
import app.swiss.feature.calculators.domain.UnitCategory
import app.swiss.feature.calculators.domain.UnitDef
import app.swiss.feature.calculators.domain.Units
import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private enum class CalcTab(val label: String) {
    EMI("EMI"),
    SIP("SIP"),
    TIP("Tip"),
    UNITS("Units"),
    DATE("Date"),
}

private enum class DateMode(val label: String) {
    BETWEEN("Between Dates"),
    SHIFT("Add / Subtract"),
}

@Composable
fun CalculatorsScreen(
    settings: AppSettingsSnapshot,
    clock: Clock,
    onBack: () -> Unit,
) {
    var tab by remember { mutableStateOf(CalcTab.EMI) }

    InkScaffold(
        title = "Calculators",
        onBack = onBack,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            SegmentedToggle(CalcTab.entries, tab, { it.label }, { tab = it })
            when (tab) {
                CalcTab.EMI -> EmiCalculatorSection(settings.currency.symbol)
                CalcTab.SIP -> SipCalculatorSection(settings.currency.symbol)
                CalcTab.TIP -> TipCalculatorSection(settings.currency.symbol)
                CalcTab.UNITS -> UnitConverterSection()
                CalcTab.DATE -> DateCalculatorSection(clock)
            }
        }
    }
}

@Composable
private fun EmiCalculatorSection(symbol: String) {
    val context = LocalContext.current
    var principal by remember { mutableStateOf("100000") }
    var rate by remember { mutableStateOf("12") }
    var tenure by remember { mutableStateOf("12") }
    var inYears by remember { mutableStateOf(false) }

    val months = remember(tenure, inYears) {
        val raw = tenure.toDoubleOrNull() ?: 0.0
        if (inYears) (raw * 12.0).toInt() else raw.toInt()
    }
    val res = remember(principal, rate, months) {
        Finance.emi(principal.toDoubleOrNull() ?: 0.0, rate.toDoubleOrNull() ?: 0.0, months)
    }

    InkCard(modifier = Modifier.fillMaxWidth()) {
        InkTextField(principal, { principal = it }, "Principal ($symbol)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        Spacer(Modifier.height(12.dp))
        InkTextField(rate, { rate = it }, "Annual interest (%)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        Spacer(Modifier.height(12.dp))
        InkTextField(tenure, { tenure = it }, if (inYears) "Tenure (Years)" else "Tenure (Months)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        Spacer(Modifier.height(12.dp))
        SegmentedToggle(
            options = listOf(false, true),
            selected = inYears,
            labelOf = { if (it) "Years" else "Months" },
            onSelect = { targetYears ->
                if (targetYears != inYears) {
                    val v = tenure.toDoubleOrNull() ?: 0.0
                    tenure = if (targetYears) String.format(Locale.US, "%.2f", v / 12.0) else (v * 12.0).toInt().toString()
                    inYears = targetYears
                }
            },
        )
    }

    ResultCard(
        primaryLabel = "Monthly EMI",
        primaryValue = "$symbol${String.format(Locale.US, "%,.2f", res.monthlyEmi)}",
        rows = listOf(
            "Total interest" to "$symbol${String.format(Locale.US, "%,.2f", res.totalInterest)}",
            "Total payment" to "$symbol${String.format(Locale.US, "%,.2f", res.totalPayment)}",
        ),
        onShare = {
            shareText(context, "EMI Summary\nEMI: $symbol${res.monthlyEmi}\nInterest: $symbol${res.totalInterest}\nTotal: $symbol${res.totalPayment}")
        },
    )
}

@Composable
private fun SipCalculatorSection(symbol: String) {
    val context = LocalContext.current
    var monthly by remember { mutableStateOf("1000") }
    var rate by remember { mutableStateOf("12") }
    var years by remember { mutableStateOf("5") }

    val res = remember(monthly, rate, years) {
        Finance.sip(monthly.toDoubleOrNull() ?: 0.0, rate.toDoubleOrNull() ?: 0.0, years.toIntOrNull() ?: 0)
    }

    InkCard(modifier = Modifier.fillMaxWidth()) {
        InkTextField(monthly, { monthly = it }, "Monthly investment ($symbol)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        Spacer(Modifier.height(12.dp))
        InkTextField(rate, { rate = it }, "Expected annual return (%)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        Spacer(Modifier.height(12.dp))
        InkTextField(years, { years = it.filter(Char::isDigit).take(2) }, "Years", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
    }

    ResultCard(
        primaryLabel = "Future value",
        primaryValue = "$symbol${String.format(Locale.US, "%,.2f", res.futureValue)}",
        rows = listOf(
            "Invested" to "$symbol${String.format(Locale.US, "%,.2f", res.invested)}",
            "Estimated returns" to "$symbol${String.format(Locale.US, "%,.2f", res.estimatedReturns)}",
        ),
        onShare = {
            shareText(context, "SIP Summary\nFuture value: $symbol${res.futureValue}\nInvested: $symbol${res.invested}\nReturns: $symbol${res.estimatedReturns}")
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TipCalculatorSection(symbol: String) {
    val context = LocalContext.current
    var bill by remember { mutableStateOf("1000") }
    var tipPercent by remember { mutableStateOf("10") }
    var people by remember { mutableStateOf(2) }

    val res = remember(bill, tipPercent, people) {
        Finance.tipSplit(bill.toDoubleOrNull() ?: 0.0, tipPercent.toDoubleOrNull() ?: 0.0, people)
    }

    InkCard(modifier = Modifier.fillMaxWidth()) {
        InkTextField(bill, { bill = it }, "Bill ($symbol)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        Spacer(Modifier.height(12.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(0, 5, 10, 15, 20).forEach { pct ->
                InkChip("$pct%", selected = tipPercent == pct.toString(), onClick = { tipPercent = pct.toString() })
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("People: $people", style = SwissTheme.typography.title, color = SwissTheme.colors.ink)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InkButton("−", onClick = { if (people > 1) people-- }, style = InkButtonStyle.OUTLINE)
                InkButton("+", onClick = { people++ }, style = InkButtonStyle.OUTLINE)
            }
        }
    }

    val extraRows = buildList {
        add("Tip" to "$symbol${String.format(Locale.US, "%,.2f", res.tip)}")
        add("Total" to "$symbol${String.format(Locale.US, "%,.2f", res.total)}")
        res.lastPersonPays?.let { last ->
            add("Last person pays" to "$symbol${String.format(Locale.US, "%,.2f", last)}")
        }
    }

    ResultCard(
        primaryLabel = "Per person",
        primaryValue = "$symbol${String.format(Locale.US, "%,.2f", res.perPerson)}",
        rows = extraRows,
        onShare = {
            shareText(context, "Tip & Split\nBill: $symbol$bill · Tip: $symbol${res.tip}\nTotal: $symbol${res.total}\nPer person ($people): $symbol${res.perPerson}")
        },
    )
}

@Composable
private fun UnitConverterSection() {
    val context = LocalContext.current
    var category by remember { mutableStateOf(UnitCategory.LENGTH) }
    val units = remember(category) { UnitDef.forCategory(category) }
    var fromUnit by remember(category) { mutableStateOf(units.first()) }
    var toUnit by remember(category) { mutableStateOf(units.getOrElse(1) { units.first() }) }
    var inputText by remember { mutableStateOf("1") }

    val converted = remember(inputText, fromUnit, toUnit) {
        val v = inputText.toDoubleOrNull() ?: return@remember "—"
        val out = Units.convert(v, fromUnit, toUnit)
        String.format(Locale.US, "%.6f", out).trimEnd('0').trimEnd('.')
    }

    SegmentedToggle(UnitCategory.entries, category, { it.label }, { category = it })
    InkCard(modifier = Modifier.fillMaxWidth()) {
        InkTextField(
            value = inputText,
            onValueChange = { inputText = it },
            label = "From (${fromUnit.symbol})",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(units) { u ->
                InkChip(u.symbol, selected = fromUnit == u, onClick = { fromUnit = u })
            }
        }
        Spacer(Modifier.height(14.dp))
        InkButton(
            text = "Swap ⇅",
            style = InkButtonStyle.OUTLINE,
            onClick = {
                val tmp = fromUnit
                fromUnit = toUnit
                toUnit = tmp
            },
        )
        Spacer(Modifier.height(14.dp))
        Text("TO (${toUnit.symbol})", style = SwissTheme.typography.label, color = SwissTheme.colors.inkMuted)
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(units) { u ->
                InkChip(u.symbol, selected = toUnit == u, onClick = { toUnit = u })
            }
        }
    }

    ResultCard(
        primaryLabel = "${fromUnit.label} → ${toUnit.label}",
        primaryValue = "$converted ${toUnit.symbol}",
        rows = emptyList(),
        onShare = { shareText(context, "$inputText ${fromUnit.symbol} = $converted ${toUnit.symbol}") },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DateCalculatorSection(clock: Clock) {
    val context = LocalContext.current
    val today = remember(clock) { LocalDate.now(clock) }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.US) }

    var mode by remember { mutableStateOf(DateMode.BETWEEN) }
    var startDate by remember { mutableStateOf(today) }
    var endDate by remember { mutableStateOf(today.plusDays(30)) }

    var baseDate by remember { mutableStateOf(today) }
    var shiftOp by remember { mutableStateOf(DateShiftOp.ADD) }
    var shiftAmountText by remember { mutableStateOf("30") }
    var shiftUnit by remember { mutableStateOf(DateUnit.DAYS) }

    SegmentedToggle(DateMode.entries, mode, { it.label }, { mode = it })

    if (mode == DateMode.BETWEEN) {
        val diff = remember(startDate, endDate) { DateCalc.between(startDate, endDate) }
        InkCard(modifier = Modifier.fillMaxWidth()) {
            InkDatePickerField(
                label = "Start date",
                selectedDate = startDate,
                onDateSelected = { startDate = it },
            )
            Spacer(Modifier.height(14.dp))
            InkDatePickerField(
                label = "End date",
                selectedDate = endDate,
                onDateSelected = { endDate = it },
            )
        }

        val weeksLabel = "${diff.weeks} wk · ${diff.remainingDays} d"
        val ymdLabel = "${diff.years}y · ${diff.months}m · ${diff.days}d"
        val primaryTitle = if (diff.isReversed) "Total days (end before start)" else "Total days"
        val rows = listOf(
            "Weeks + days" to weeksLabel,
            "Years · Months · Days" to ymdLabel,
            "Weekdays (Mon–Fri)" to "${diff.weekdays}",
        )

        ResultCard(
            primaryLabel = primaryTitle,
            primaryValue = "${diff.totalDays} days",
            rows = rows,
            onShare = {
                val summary = buildString {
                    appendLine("Date Duration")
                    appendLine("From: ${startDate.format(dateFmt)}")
                    appendLine("To: ${endDate.format(dateFmt)}")
                    appendLine("Total: ${diff.totalDays} days ($weeksLabel)")
                    appendLine("Breakdown: $ymdLabel")
                    append("Weekdays (Mon–Fri): ${diff.weekdays}")
                }
                shareText(context, summary)
            },
        )
    } else {
        val amount = shiftAmountText.toLongOrNull() ?: 0L
        val shifted = remember(baseDate, shiftOp, amount, shiftUnit) {
            DateCalc.shift(baseDate, shiftOp, amount, shiftUnit)
        }

        InkCard(modifier = Modifier.fillMaxWidth()) {
            InkDatePickerField(
                label = "Base date",
                selectedDate = baseDate,
                onDateSelected = { baseDate = it },
            )
            Spacer(Modifier.height(14.dp))
            SegmentedToggle(DateShiftOp.entries, shiftOp, { it.label }, { shiftOp = it })
            Spacer(Modifier.height(14.dp))
            InkTextField(
                value = shiftAmountText,
                onValueChange = { shiftAmountText = it.filter(Char::isDigit).take(5) },
                label = "Amount",
                placeholder = "0",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            Spacer(Modifier.height(14.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DateUnit.entries.forEach { u ->
                    InkChip(u.label, selected = shiftUnit == u, onClick = { shiftUnit = u })
                }
            }
        }

        val dowName = shifted.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.US)
        val formattedResult = shifted.resultDate.format(dateFmt)
        ResultCard(
            primaryLabel = "Resulting date",
            primaryValue = formattedResult,
            rows = listOf("Day of week" to dowName),
            onShare = {
                shareText(
                    context,
                    "${baseDate.format(dateFmt)} ${shiftOp.label} $amount ${shiftUnit.label} = $formattedResult ($dowName)",
                )
            },
        )
    }
}

@Composable
private fun ResultCard(
    primaryLabel: String,
    primaryValue: String,
    rows: List<Pair<String, String>>,
    onShare: () -> Unit,
) {
    val colors = SwissTheme.colors
    InkCard(modifier = Modifier.fillMaxWidth()) {
        Text(primaryLabel.uppercase(), style = SwissTheme.typography.label, color = colors.inkMuted)
        Spacer(Modifier.height(4.dp))
        Text(primaryValue, style = SwissTheme.typography.numeralLarge, color = colors.ink)
        if (rows.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Hairline()
            Spacer(Modifier.height(10.dp))
            rows.forEach { (k, v) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(k, style = SwissTheme.typography.bodySmall, color = colors.inkMuted)
                    Text(v, style = SwissTheme.typography.numeral, color = colors.ink)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        InkButton("Share summary", onClick = onShare, style = InkButtonStyle.OUTLINE, modifier = Modifier.fillMaxWidth())
    }
}

private fun shareText(context: android.content.Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share calculation"))
}
