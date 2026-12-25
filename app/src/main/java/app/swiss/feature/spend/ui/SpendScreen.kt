package app.swiss.feature.spend.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.swiss.core.cards.StoryCardRenderer
import app.swiss.core.designsystem.SwissTheme
import app.swiss.core.designsystem.components.EmptyState
import app.swiss.core.designsystem.components.Hairline
import app.swiss.core.designsystem.components.InkButton
import app.swiss.core.designsystem.components.InkButtonStyle
import app.swiss.core.designsystem.components.InkCard
import app.swiss.core.designsystem.components.InkChip
import app.swiss.core.designsystem.components.InkDatePickerField
import app.swiss.core.designsystem.components.InkScaffold
import app.swiss.core.designsystem.components.InkTextField
import app.swiss.core.designsystem.components.ProgressBar
import app.swiss.core.designsystem.components.SectionHeader
import app.swiss.core.designsystem.components.SegmentedToggle
import app.swiss.core.designsystem.components.SwipeToDeleteRow
import app.swiss.core.designsystem.icons.SwissIcons
import app.swiss.core.money.MoneyFormatter
import app.swiss.core.settings.AppSettingsSnapshot
import app.swiss.feature.spend.data.AccountEntity
import app.swiss.feature.spend.data.CategoryEntity
import app.swiss.feature.spend.data.SpendRepository
import app.swiss.feature.spend.data.TransactionEntity
import app.swiss.feature.spend.domain.AccountType
import app.swiss.feature.spend.domain.SpendCsvExporter
import app.swiss.feature.spend.domain.SpendKind
import app.swiss.feature.spend.domain.SpendSummary
import app.swiss.feature.spend.domain.SpendTxnInput
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

private enum class SpendTab(val label: String) { OVERVIEW("Overview"), TRANSACTIONS("Transactions") }

@Composable
fun SpendScreen(
    repository: SpendRepository,
    settings: AppSettingsSnapshot,
    clock: Clock,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onManageAccounts: () -> Unit,
    onManageCategories: () -> Unit,
    onBack: () -> Unit,
) {
    LaunchedEffect(Unit) { repository.ensureSeeded() }

    val accounts by repository.observeAccounts().collectAsStateWithLifecycle(initialValue = emptyList())
    val categories by repository.observeCategories().collectAsStateWithLifecycle(initialValue = emptyList())
    val txns by repository.observeTransactions().collectAsStateWithLifecycle(initialValue = emptyList())

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val zone = ZoneId.systemDefault()
    val colors = SwissTheme.colors

    var tab by remember { mutableStateOf(SpendTab.OVERVIEW) }
    var month by remember { mutableStateOf(YearMonth.now(clock)) }
    var searchQuery by remember { mutableStateOf("") }
    var kindFilter by remember { mutableStateOf<SpendKind?>(null) }

    val accountNames = remember(accounts) { accounts.associate { it.id to it.name } }
    val categoryNames = remember(categories) { categories.associate { it.id to it.name } }

    val inputs = remember(txns, accountNames, categoryNames) {
        txns.map { t ->
            SpendTxnInput(
                amountMinor = t.amountMinor,
                kind = SpendKind.fromCode(t.kindCode),
                categoryName = categoryNames[t.categoryId] ?: "Other",
                accountName = accountNames[t.accountId] ?: "Cash",
                occurredAtMillis = t.occurredAt,
                note = t.note,
            )
        }
    }
    val summary = remember(inputs, month, settings.monthlyBudgetMinor) {
        SpendSummary.compute(inputs, month, zone, settings.monthlyBudgetMinor)
    }

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            val csv = SpendCsvExporter.toCsv(inputs, settings.currency, zone)
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
            }.onSuccess {
                scope.launch { snackbarHostState.showSnackbar("CSV exported") }
            }.onFailure {
                scope.launch { snackbarHostState.showSnackbar("Export failed") }
            }
        }
    }

    val monthLabel = remember(month) {
        month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US))
    }

    InkScaffold(
        title = "Spend",
        onBack = onBack,
        floatingAction = {
            InkButton(text = "+ Add", onClick = onAdd, style = InkButtonStyle.FILLED)
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
            ) {
                SegmentedToggle(
                    options = SpendTab.entries,
                    selected = tab,
                    labelOf = { it.label },
                    onSelect = { tab = it },
                )
                Spacer(Modifier.height(14.dp))

                if (tab == SpendTab.OVERVIEW) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        item(key = "month_nav") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                InkButton("‹", onClick = { month = month.minusMonths(1) }, style = InkButtonStyle.OUTLINE)
                                Text(monthLabel, style = SwissTheme.typography.title, color = colors.ink)
                                InkButton("›", onClick = { month = month.plusMonths(1) }, style = InkButtonStyle.OUTLINE)
                            }
                        }

                        item(key = "totals") {
                            InkCard(modifier = Modifier.fillMaxWidth()) {
                                Text("SPENT", style = SwissTheme.typography.label, color = colors.inkMuted)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = MoneyFormatter.format(summary.spentMinor, settings.currency, settings.hideAmounts),
                                    style = SwissTheme.typography.numeralLarge,
                                    color = colors.ink,
                                )
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column {
                                        Text("INCOME", style = SwissTheme.typography.label, color = colors.inkMuted)
                                        Text(
                                            text = "+${MoneyFormatter.format(summary.incomeMinor, settings.currency, settings.hideAmounts)}",
                                            style = SwissTheme.typography.numeral,
                                            color = colors.ink,
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("NET", style = SwissTheme.typography.label, color = colors.inkMuted)
                                        Text(
                                            text = MoneyFormatter.format(summary.netMinor, settings.currency, settings.hideAmounts),
                                            style = SwissTheme.typography.numeral,
                                            color = colors.ink,
                                        )
                                    }
                                }
                                val left = summary.budgetLeftMinor
                                if (left != null && settings.monthlyBudgetMinor > 0L) {
                                    Spacer(Modifier.height(14.dp))
                                    Hairline()
                                    Spacer(Modifier.height(12.dp))
                                    val ratio = summary.spentMinor.toFloat() / settings.monthlyBudgetMinor.toFloat()
                                    ProgressBar(progress = ratio)
                                    Spacer(Modifier.height(6.dp))
                                    val budgetText = if (left >= 0L) {
                                        "${MoneyFormatter.format(left, settings.currency, settings.hideAmounts)} left of ${MoneyFormatter.format(settings.monthlyBudgetMinor, settings.currency, settings.hideAmounts)}"
                                    } else {
                                        "${MoneyFormatter.format(abs(left), settings.currency, settings.hideAmounts)} over budget"
                                    }
                                    Text(budgetText, style = SwissTheme.typography.bodySmall, color = colors.inkMuted)
                                }
                            }
                        }

                        item(key = "wave_chart") {
                            InkCard(modifier = Modifier.fillMaxWidth()) {
                                Text("DAILY SPEND", style = SwissTheme.typography.label, color = colors.inkMuted)
                                Spacer(Modifier.height(10.dp))
                                DailyWaveChart(
                                    month = month,
                                    dailyExpenses = summary.dailyExpenses,
                                    today = LocalDate.now(clock),
                                )
                            }
                        }

                        if (summary.topCategories.isNotEmpty()) {
                            item(key = "top_cats") {
                                InkCard(modifier = Modifier.fillMaxWidth()) {
                                    SectionHeader(title = "Top categories")
                                    Spacer(Modifier.height(12.dp))
                                    val maxVal = summary.topCategories.maxOf { it.totalMinor }.coerceAtLeast(1L)
                                    summary.topCategories.forEach { cat ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(cat.name, style = SwissTheme.typography.body, color = colors.ink)
                                            Text(
                                                MoneyFormatter.format(cat.totalMinor, settings.currency, settings.hideAmounts),
                                                style = SwissTheme.typography.numeral,
                                                color = colors.ink,
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        ProgressBar(progress = cat.totalMinor.toFloat() / maxVal.toFloat())
                                        Spacer(Modifier.height(10.dp))
                                    }
                                }
                            }
                        }

                        item(key = "actions") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                InkButton("Accounts", onClick = onManageAccounts, style = InkButtonStyle.OUTLINE, modifier = Modifier.weight(1f))
                                InkButton("Categories", onClick = onManageCategories, style = InkButtonStyle.OUTLINE, modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                InkButton(
                                    text = "Export CSV",
                                    onClick = { csvLauncher.launch("swiss-spend-$month.csv") },
                                    style = InkButtonStyle.OUTLINE,
                                    modifier = Modifier.weight(1f),
                                )
                                InkButton(
                                    text = "Receipt Card",
                                    onClick = {
                                        val maxCat = summary.topCategories.maxOfOrNull { it.totalMinor }?.coerceAtLeast(1L) ?: 1L
                                        val budgetRatio = if (settings.monthlyBudgetMinor > 0L) {
                                            summary.spentMinor.toFloat() / settings.monthlyBudgetMinor.toFloat()
                                        } else null
                                        val left = summary.budgetLeftMinor
                                        val budgetLbl = if (left != null && settings.monthlyBudgetMinor > 0L) {
                                            if (left >= 0L) "${MoneyFormatter.format(left, settings.currency, settings.hideAmounts)} left"
                                            else "${MoneyFormatter.format(abs(left), settings.currency, settings.hideAmounts)} over budget"
                                        } else null
                                        StoryCardRenderer.shareSpendReceipt(
                                            context = context,
                                            colors = colors,
                                            monthLabel = monthLabel,
                                            spentText = MoneyFormatter.format(summary.spentMinor, settings.currency, settings.hideAmounts),
                                            incomeText = "+${MoneyFormatter.format(summary.incomeMinor, settings.currency, settings.hideAmounts)}",
                                            netText = MoneyFormatter.format(summary.netMinor, settings.currency, settings.hideAmounts),
                                            budgetRatio = budgetRatio,
                                            budgetLabel = budgetLbl,
                                            topCategories = summary.topCategories.map {
                                                it.name to MoneyFormatter.format(it.totalMinor, settings.currency, settings.hideAmounts)
                                            },
                                            categoryRatios = summary.topCategories.map { it.totalMinor.toFloat() / maxCat.toFloat() },
                                        )
                                    },
                                    style = InkButtonStyle.OUTLINE,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            InkButton(
                                text = "Share Text Receipt",
                                onClick = {
                                    val receipt = buildString {
                                        appendLine("Swiss Spend Receipt · $monthLabel")
                                        appendLine("Spent: ${MoneyFormatter.format(summary.spentMinor, settings.currency, settings.hideAmounts)}")
                                        appendLine("Income: ${MoneyFormatter.format(summary.incomeMinor, settings.currency, settings.hideAmounts)}")
                                        appendLine("Net: ${MoneyFormatter.format(summary.netMinor, settings.currency, settings.hideAmounts)}")
                                        if (summary.topCategories.isNotEmpty()) {
                                            appendLine("\nTop Categories:")
                                            summary.topCategories.forEach {
                                                appendLine("- ${it.name}: ${MoneyFormatter.format(it.totalMinor, settings.currency, settings.hideAmounts)}")
                                            }
                                        }
                                    }
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, receipt)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share receipt"))
                                },
                                style = InkButtonStyle.TEXT,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                } else {
                    InkTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = "Filter",
                        placeholder = "Search note, category, account",
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InkChip("All", selected = kindFilter == null, onClick = { kindFilter = null })
                        InkChip("Expenses", selected = kindFilter == SpendKind.EXPENSE, onClick = { kindFilter = SpendKind.EXPENSE })
                        InkChip("Income", selected = kindFilter == SpendKind.INCOME, onClick = { kindFilter = SpendKind.INCOME })
                    }
                    Spacer(Modifier.height(12.dp))

                    val filtered = remember(txns, searchQuery, kindFilter, accountNames, categoryNames) {
                        val q = searchQuery.trim().lowercase(Locale.US)
                        txns.filter { t ->
                            val matchesKind = kindFilter == null || SpendKind.fromCode(t.kindCode) == kindFilter
                            val cat = categoryNames[t.categoryId].orEmpty()
                            val acc = accountNames[t.accountId].orEmpty()
                            val matchesQ = q.isEmpty() ||
                                t.note.orEmpty().lowercase(Locale.US).contains(q) ||
                                cat.lowercase(Locale.US).contains(q) ||
                                acc.lowercase(Locale.US).contains(q)
                            matchesKind && matchesQ
                        }
                    }

                    if (filtered.isEmpty()) {
                        EmptyState(
                            icon = SwissIcons.Spend,
                            title = "No transactions",
                            subtitle = "Tap + Add to log an expense or income.",
                            actionLabel = "Add transaction",
                            onAction = onAdd,
                        )
                    } else {
                        val fmt = remember { DateTimeFormatter.ofPattern("d MMM · HH:mm", Locale.US) }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(filtered, key = { it.id }) { txn ->
                                val kind = SpendKind.fromCode(txn.kindCode)
                                val sign = if (kind == SpendKind.INCOME) "+" else "\u2212"
                                val amountText = if (settings.hideAmounts) "••••" else "$sign${MoneyFormatter.format(txn.amountMinor, settings.currency, false)}"
                                SwipeToDeleteRow(
                                    onDelete = {
                                        scope.launch {
                                            repository.deleteTransaction(txn.id)
                                            val res = snackbarHostState.showSnackbar(
                                                message = "Transaction deleted",
                                                actionLabel = "Undo",
                                                duration = SnackbarDuration.Short,
                                            )
                                            if (res == SnackbarResult.ActionPerformed) {
                                                repository.saveTransaction(txn)
                                            }
                                        }
                                    },
                                ) {
                                    InkCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { onEdit(txn.id) },
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = txn.note?.takeIf { it.isNotBlank() } ?: (categoryNames[txn.categoryId] ?: "Transaction"),
                                                    style = SwissTheme.typography.title,
                                                    color = colors.ink,
                                                )
                                                Text(
                                                    text = "${categoryNames[txn.categoryId] ?: "Other"} · ${accountNames[txn.accountId] ?: "Cash"} · ${Instant.ofEpochMilli(txn.occurredAt).atZone(zone).format(fmt)}",
                                                    style = SwissTheme.typography.bodySmall,
                                                    color = colors.inkMuted,
                                                )
                                            }
                                            Text(
                                                text = amountText,
                                                style = SwissTheme.typography.numeral,
                                                color = colors.ink,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun DailyWaveChart(
    month: YearMonth,
    dailyExpenses: Map<LocalDate, Long>,
    today: LocalDate,
) {
    val colors = SwissTheme.colors
    val days = month.lengthOfMonth()
    val values = (1..days).map { day -> dailyExpenses[month.atDay(day)] ?: 0L }
    val maxVal = values.maxOrNull()?.coerceAtLeast(1L) ?: 1L

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp),
    ) {
        val w = size.width
        val h = size.height
        val baseY = h - 8.dp.toPx()
        val topPad = 8.dp.toPx()
        val usableH = (baseY - topPad).coerceAtLeast(1f)

        drawLine(
            color = colors.hairline,
            start = Offset(0f, baseY),
            end = Offset(w, baseY),
            strokeWidth = 1.dp.toPx(),
        )

        if (days <= 1) return@Canvas
        val stepX = w / (days - 1).toFloat()
        val points = values.mapIndexed { idx, v ->
            val x = idx * stepX
            val y = baseY - (v.toFloat() / maxVal.toFloat()) * usableH
            Offset(x, y)
        }

        val path = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.lastIndex) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val midX = (p0.x + p1.x) / 2f
                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }
        drawPath(
            path = path,
            color = colors.ink,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
        )

        if (YearMonth.from(today) == month) {
            val todayPoint = points[(today.dayOfMonth - 1).coerceIn(0, points.lastIndex)]
            drawCircle(color = colors.ink, radius = 4.dp.toPx(), center = todayPoint)
        }
    }
}

@Composable
fun TxnEditScreen(
    txnId: Long?,
    repository: SpendRepository,
    clock: Clock,
    onBack: () -> Unit,
) {
    LaunchedEffect(Unit) { repository.ensureSeeded() }
    val accounts by repository.observeAccounts().collectAsStateWithLifecycle(initialValue = emptyList())
    val categories by repository.observeCategories().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()

    var existing by remember { mutableStateOf<TransactionEntity?>(null) }
    var kind by remember { mutableStateOf(SpendKind.EXPENSE) }
    var amountText by remember { mutableStateOf("") }
    var selectedAccountId by remember { mutableStateOf<Long?>(null) }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var selectedDate by remember { mutableStateOf(LocalDate.now(clock)) }
    var note by remember { mutableStateOf("") }

    LaunchedEffect(txnId) {
        if (txnId != null) {
            existing = repository.getTransactionById(txnId)
            existing?.let {
                kind = SpendKind.fromCode(it.kindCode)
                amountText = String.format(Locale.US, "%.2f", it.amountMinor / 100.0)
                selectedAccountId = it.accountId
                selectedCategoryId = it.categoryId
                selectedDate = Instant.ofEpochMilli(it.occurredAt).atZone(ZoneId.systemDefault()).toLocalDate()
                note = it.note.orEmpty()
            }
        }
    }

    val activeAccounts = remember(accounts) { accounts.filter { !it.archived } }
    val activeCategories = remember(categories, kind) {
        categories.filter { !it.archived && SpendKind.fromCode(it.kindCode) == kind }
    }

    LaunchedEffect(activeAccounts) {
        if (selectedAccountId == null && activeAccounts.isNotEmpty()) {
            selectedAccountId = activeAccounts.first().id
        }
    }
    LaunchedEffect(activeCategories) {
        if (activeCategories.none { it.id == selectedCategoryId } && activeCategories.isNotEmpty()) {
            selectedCategoryId = activeCategories.first().id
        }
    }

    val minorUnits = remember(amountText) {
        amountText.toDoubleOrNull()?.takeIf { it > 0.0 }?.let { (it * 100.0).roundToLong() }
    }

    InkScaffold(
        title = if (txnId == null) "Log Transaction" else "Edit Transaction",
        onBack = onBack,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            SegmentedToggle(
                options = SpendKind.entries,
                selected = kind,
                labelOf = { it.label },
                onSelect = { kind = it },
            )
            InkTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = "Amount",
                placeholder = "0.00",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ACCOUNT", style = SwissTheme.typography.label, color = SwissTheme.colors.inkMuted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(activeAccounts, key = { it.id }) { acc ->
                        InkChip(acc.name, selected = selectedAccountId == acc.id, onClick = { selectedAccountId = acc.id })
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("CATEGORY", style = SwissTheme.typography.label, color = SwissTheme.colors.inkMuted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(activeCategories, key = { it.id }) { cat ->
                        InkChip(cat.name, selected = selectedCategoryId == cat.id, onClick = { selectedCategoryId = cat.id })
                    }
                }
            }
            InkDatePickerField(
                label = "Date",
                selectedDate = selectedDate,
                onDateSelected = { selectedDate = it },
            )
            InkTextField(
                value = note,
                onValueChange = { note = it },
                label = "Note",
                placeholder = "Optional description",
            )
            InkButton(
                text = "Save transaction",
                enabled = minorUnits != null && selectedAccountId != null && selectedCategoryId != null,
                onClick = {
                    val amt = minorUnits ?: return@InkButton
                    val accId = selectedAccountId ?: return@InkButton
                    val catId = selectedCategoryId ?: return@InkButton
                    scope.launch {
                        val zone = ZoneId.systemDefault()
                        val occurredMillis = if (selectedDate == LocalDate.now(clock) && existing == null) {
                            clock.millis()
                        } else {
                            selectedDate.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
                        }
                        val base = existing ?: TransactionEntity(
                            amountMinor = amt,
                            kindCode = kind.code,
                            accountId = accId,
                            categoryId = catId,
                            occurredAt = occurredMillis,
                        )
                        repository.saveTransaction(
                            base.copy(
                                amountMinor = amt,
                                kindCode = kind.code,
                                accountId = accId,
                                categoryId = catId,
                                occurredAt = occurredMillis,
                                note = note.trim().takeIf { it.isNotEmpty() },
                            ),
                        )
                        onBack()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun SpendManageScreen(
    isAccounts: Boolean,
    repository: SpendRepository,
    onBack: () -> Unit,
) {
    val accounts by repository.observeAccounts().collectAsStateWithLifecycle(initialValue = emptyList())
    val categories by repository.observeCategories().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    var newName by remember { mutableStateOf("") }
    var selectedAccountType by remember { mutableStateOf(AccountType.BANK) }
    var selectedCatKind by remember { mutableStateOf(SpendKind.EXPENSE) }

    InkScaffold(
        title = if (isAccounts) "Accounts" else "Categories",
        onBack = onBack,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "add_form") {
                InkCard(modifier = Modifier.fillMaxWidth()) {
                    InkTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = if (isAccounts) "New account" else "New category",
                        placeholder = if (isAccounts) "e.g. bKash, City Bank, Visa" else "e.g. Coffee, Books",
                    )
                    Spacer(Modifier.height(12.dp))
                    if (isAccounts) {
                        SegmentedToggle(
                            options = AccountType.entries,
                            selected = selectedAccountType,
                            labelOf = { it.label },
                            onSelect = { selectedAccountType = it },
                        )
                    } else {
                        SegmentedToggle(
                            options = SpendKind.entries,
                            selected = selectedCatKind,
                            labelOf = { it.label },
                            onSelect = { selectedCatKind = it },
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    InkButton(
                        text = "Add",
                        enabled = newName.isNotBlank(),
                        onClick = {
                            val name = newName.trim()
                            newName = ""
                            scope.launch {
                                if (isAccounts) {
                                    repository.saveAccount(AccountEntity(name = name, typeCode = selectedAccountType.code))
                                } else {
                                    repository.saveCategory(CategoryEntity(name = name, kindCode = selectedCatKind.code))
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (isAccounts) {
                items(accounts.filter { !it.archived }, key = { it.id }) { acc ->
                    InkCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(acc.name, style = SwissTheme.typography.title, color = SwissTheme.colors.ink)
                                Text(AccountType.fromCode(acc.typeCode).label, style = SwissTheme.typography.bodySmall, color = SwissTheme.colors.inkMuted)
                            }
                            InkButton(
                                text = "Remove",
                                style = InkButtonStyle.TEXT,
                                onClick = { scope.launch { repository.archiveOrDeleteAccount(acc) } },
                            )
                        }
                    }
                }
            } else {
                items(categories.filter { !it.archived }, key = { it.id }) { cat ->
                    InkCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(cat.name, style = SwissTheme.typography.title, color = SwissTheme.colors.ink)
                                Text(SpendKind.fromCode(cat.kindCode).label, style = SwissTheme.typography.bodySmall, color = SwissTheme.colors.inkMuted)
                            }
                            InkButton(
                                text = "Remove",
                                style = InkButtonStyle.TEXT,
                                onClick = { scope.launch { repository.archiveOrDeleteCategory(cat) } },
                            )
                        }
                    }
                }
            }
        }
    }
}
