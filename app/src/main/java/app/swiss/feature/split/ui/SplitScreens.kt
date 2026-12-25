package app.swiss.feature.split.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import app.swiss.core.designsystem.components.SectionHeader
import app.swiss.core.designsystem.components.SegmentedToggle
import app.swiss.core.designsystem.components.SwipeToDeleteRow
import app.swiss.core.designsystem.icons.SwissIcons
import app.swiss.core.money.MoneyFormatter
import app.swiss.core.settings.AppSettingsSnapshot
import app.swiss.feature.split.data.SettlementEntity
import app.swiss.feature.split.data.SplitExpenseEntity
import app.swiss.feature.split.data.SplitRepository
import app.swiss.feature.split.domain.SettlementMethod
import app.swiss.feature.split.domain.SplitCalculator
import app.swiss.feature.split.domain.SplitExpenseInput
import app.swiss.feature.split.domain.SplitMode
import app.swiss.feature.split.domain.SplitSettlementInput
import app.swiss.feature.split.domain.SplitShareInput
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

@Composable
fun SplitGroupsScreen(
    repository: SplitRepository,
    clock: Clock,
    onOpenGroup: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val groups by repository.observeGroups().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    var newGroupName by remember { mutableStateOf("") }

    InkScaffold(
        title = "Group Split",
        onBack = onBack,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "create_group") {
                InkCard(modifier = Modifier.fillMaxWidth()) {
                    InkTextField(
                        value = newGroupName,
                        onValueChange = { newGroupName = it },
                        label = "New group",
                        placeholder = "e.g. Cox's Bazar Trip, Flatmates",
                    )
                    Spacer(Modifier.height(12.dp))
                    InkButton(
                        text = "Create group",
                        enabled = newGroupName.isNotBlank(),
                        onClick = {
                            val name = newGroupName.trim()
                            newGroupName = ""
                            scope.launch {
                                val id = repository.createGroup(name, clock.millis())
                                onOpenGroup(id)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (groups.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        icon = SwissIcons.Split,
                        title = "No split groups",
                        subtitle = "Create a group to track shared expenses and simplified balances.",
                    )
                }
            } else {
                items(groups, key = { it.id }) { group ->
                    SwipeToDeleteRow(onDelete = { scope.launch { repository.deleteGroup(group.id) } }) {
                        InkCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onOpenGroup(group.id) },
                        ) {
                            Text(group.name, style = SwissTheme.typography.title, color = SwissTheme.colors.ink)
                            Spacer(Modifier.height(2.dp))
                            Text("Tap to view expenses & balances", style = SwissTheme.typography.bodySmall, color = SwissTheme.colors.inkMuted)
                        }
                    }
                }
            }
        }
    }
}

private enum class SplitTab(val label: String) { EXPENSES("Expenses"), BALANCES("Balances"), MEMBERS("Members") }

@Composable
fun SplitGroupDetailScreen(
    groupId: Long,
    repository: SplitRepository,
    settings: AppSettingsSnapshot,
    clock: Clock,
    onAddExpense: () -> Unit,
    onEditExpense: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val members by repository.observeMembers(groupId).collectAsStateWithLifecycle(initialValue = emptyList())
    val expenses by repository.observeExpenses(groupId).collectAsStateWithLifecycle(initialValue = emptyList())
    val allShares by repository.observeAllShares().collectAsStateWithLifecycle(initialValue = emptyList())
    val settlements by repository.observeSettlements(groupId).collectAsStateWithLifecycle(initialValue = emptyList())

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = SwissTheme.colors

    var groupName by remember { mutableStateOf("Group") }
    var tab by remember { mutableStateOf(SplitTab.EXPENSES) }
    var newMemberName by remember { mutableStateOf("") }
    var settleMethod by remember { mutableStateOf(SettlementMethod.BANK) }

    LaunchedEffect(groupId) {
        groupName = repository.getGroupById(groupId)?.name ?: "Group"
    }

    val memberNames = remember(members) { members.associate { it.id to it.name } }
    val sharesByExpense = remember(allShares) { allShares.groupBy { it.expenseId } }

    val netBalances = remember(expenses, sharesByExpense, settlements) {
        val expInputs = expenses.map { e ->
            SplitExpenseInput(
                paidByMemberId = e.paidByMemberId,
                amountMinor = e.amountMinor,
                shares = sharesByExpense[e.id].orEmpty().map { SplitShareInput(it.memberId, it.shareMinor) },
            )
        }
        val settleInputs = settlements.map { s ->
            SplitSettlementInput(s.fromMemberId, s.toMemberId, s.amountMinor)
        }
        SplitCalculator.netBalances(expInputs, settleInputs)
    }
    val transfers = remember(netBalances) { SplitCalculator.simplify(netBalances) }

    InkScaffold(
        title = groupName,
        onBack = onBack,
        floatingAction = {
            if (tab == SplitTab.EXPENSES && members.isNotEmpty()) {
                InkButton(text = "+ Expense", onClick = onAddExpense, style = InkButtonStyle.FILLED)
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
        ) {
            SegmentedToggle(
                options = SplitTab.entries,
                selected = tab,
                labelOf = { it.label },
                onSelect = { tab = it },
            )
            Spacer(Modifier.height(14.dp))

            when (tab) {
                SplitTab.EXPENSES -> {
                    if (expenses.isEmpty()) {
                        EmptyState(
                            icon = SwissIcons.Split,
                            title = "No expenses yet",
                            subtitle = "Add members first, then log shared expenses.",
                            actionLabel = "Add expense",
                            onAction = onAddExpense,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(expenses, key = { it.id }) { exp ->
                                SwipeToDeleteRow(onDelete = { scope.launch { repository.deleteExpense(exp.id) } }) {
                                    InkCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { onEditExpense(exp.id) },
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(exp.title, style = SwissTheme.typography.title, color = colors.ink)
                                                Text(
                                                    "Paid by ${memberNames[exp.paidByMemberId] ?: "?"} · ${SplitMode.fromCode(exp.modeCode).label}",
                                                    style = SwissTheme.typography.bodySmall,
                                                    color = colors.inkMuted,
                                                )
                                            }
                                            Text(
                                                MoneyFormatter.format(exp.amountMinor, settings.currency, settings.hideAmounts),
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

                SplitTab.BALANCES -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        item(key = "member_nets") {
                            InkCard(modifier = Modifier.fillMaxWidth()) {
                                SectionHeader(title = "Net balances")
                                Spacer(Modifier.height(10.dp))
                                members.forEach { m ->
                                    val net = netBalances[m.id] ?: 0L
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(m.name, style = SwissTheme.typography.body, color = colors.ink)
                                        val label = when {
                                            net > 0L -> "+${MoneyFormatter.format(net, settings.currency, settings.hideAmounts)}"
                                            net < 0L -> MoneyFormatter.format(net, settings.currency, settings.hideAmounts)
                                            else -> "Settled"
                                        }
                                        Text(label, style = SwissTheme.typography.numeral, color = colors.ink)
                                    }
                                }
                            }
                        }

                        item(key = "transfers") {
                            InkCard(modifier = Modifier.fillMaxWidth()) {
                                SectionHeader(title = "Simplified settlements")
                                Spacer(Modifier.height(10.dp))
                                if (transfers.isEmpty()) {
                                    Text("Everyone is settled up.", style = SwissTheme.typography.bodySmall, color = colors.inkMuted)
                                } else {
                                    SegmentedToggle(
                                        options = SettlementMethod.entries,
                                        selected = settleMethod,
                                        labelOf = { it.label },
                                        onSelect = { settleMethod = it },
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    transfers.forEach { t ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    "${memberNames[t.fromMemberId] ?: "?"} pays ${memberNames[t.toMemberId] ?: "?"}",
                                                    style = SwissTheme.typography.body,
                                                    color = colors.ink,
                                                )
                                                Text(
                                                    MoneyFormatter.format(t.amountMinor, settings.currency, settings.hideAmounts),
                                                    style = SwissTheme.typography.numeral,
                                                    color = colors.inkMuted,
                                                )
                                            }
                                            InkButton(
                                                text = "Settle",
                                                style = InkButtonStyle.OUTLINE,
                                                onClick = {
                                                    scope.launch {
                                                        repository.recordSettlement(
                                                            SettlementEntity(
                                                                groupId = groupId,
                                                                fromMemberId = t.fromMemberId,
                                                                toMemberId = t.toMemberId,
                                                                amountMinor = t.amountMinor,
                                                                methodCode = settleMethod.code,
                                                                occurredAt = clock.millis(),
                                                            ),
                                                        )
                                                    }
                                                },
                                            )
                                        }
                                        Hairline()
                                    }
                                }
                            }
                        }

                        item(key = "share") {
                            InkButton(
                                text = "Share summary",
                                style = InkButtonStyle.OUTLINE,
                                onClick = {
                                    val totalSpent = expenses.sumOf { it.amountMinor }
                                    val text = buildString {
                                        appendLine("$groupName · Split Summary")
                                        appendLine("Total spent: ${MoneyFormatter.format(totalSpent, settings.currency, false)}")
                                        appendLine("\nSettlements:")
                                        if (transfers.isEmpty()) {
                                            appendLine("All settled!")
                                        } else {
                                            transfers.forEach { t ->
                                                appendLine("- ${memberNames[t.fromMemberId]} pays ${memberNames[t.toMemberId]} ${MoneyFormatter.format(t.amountMinor, settings.currency, false)}")
                                            }
                                        }
                                    }
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, text)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share split summary"))
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                SplitTab.MEMBERS -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item(key = "add_member") {
                            InkCard(modifier = Modifier.fillMaxWidth()) {
                                InkTextField(
                                    value = newMemberName,
                                    onValueChange = { newMemberName = it },
                                    label = "Add member",
                                    placeholder = "Friend's name",
                                )
                                Spacer(Modifier.height(10.dp))
                                InkButton(
                                    text = "Add",
                                    enabled = newMemberName.isNotBlank(),
                                    onClick = {
                                        val name = newMemberName.trim()
                                        newMemberName = ""
                                        scope.launch { repository.addMember(groupId, name) }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        items(members, key = { it.id }) { member ->
                            val used = expenses.any { it.paidByMemberId == member.id } ||
                                allShares.any { it.memberId == member.id && expenses.any { e -> e.id == it.expenseId } }
                            val canRemove = !member.isMe && !used && (netBalances[member.id] ?: 0L) == 0L
                            InkCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (member.isMe) "${member.name} (You)" else member.name,
                                        style = SwissTheme.typography.title,
                                        color = colors.ink,
                                    )
                                    if (canRemove) {
                                        InkButton(
                                            text = "Remove",
                                            style = InkButtonStyle.TEXT,
                                            onClick = { scope.launch { repository.removeMember(member.id) } },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SplitExpenseEditScreen(
    groupId: Long,
    expenseId: Long?,
    repository: SplitRepository,
    settings: AppSettingsSnapshot,
    clock: Clock,
    onBack: () -> Unit,
) {
    val members by repository.observeMembers(groupId).collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val colors = SwissTheme.colors

    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var paidById by remember { mutableStateOf<Long?>(null) }
    var mode by remember { mutableStateOf(SplitMode.EQUAL) }
    var selectedDate by remember { mutableStateOf(LocalDate.now(clock)) }
    val selectedParticipants = remember { mutableStateMapOf<Long, Boolean>() }
    val customAmounts = remember { mutableStateMapOf<Long, String>() }

    LaunchedEffect(members) {
        if (paidById == null && members.isNotEmpty()) paidById = members.first().id
        members.forEach { m ->
            if (m.id !in selectedParticipants) selectedParticipants[m.id] = true
        }
    }

    LaunchedEffect(expenseId) {
        if (expenseId != null) {
            val exp = repository.getExpenseById(expenseId)
            val shares = repository.getSharesForExpense(expenseId)
            if (exp != null) {
                title = exp.title
                amountText = String.format(Locale.US, "%.2f", exp.amountMinor / 100.0)
                paidById = exp.paidByMemberId
                mode = SplitMode.fromCode(exp.modeCode)
                selectedDate = Instant.ofEpochMilli(exp.occurredAt).atZone(ZoneId.systemDefault()).toLocalDate()
                selectedParticipants.keys.forEach { selectedParticipants[it] = false }
                shares.forEach { s ->
                    selectedParticipants[s.memberId] = true
                    customAmounts[s.memberId] = String.format(Locale.US, "%.2f", s.shareMinor / 100.0)
                }
            }
        }
    }

    val totalMinor = amountText.toDoubleOrNull()?.takeIf { it > 0.0 }?.let { (it * 100.0).roundToLong() } ?: 0L
    val activeIds = members.map { it.id }.filter { selectedParticipants[it] == true }

    val customSharesMap = activeIds.associateWith { id ->
        customAmounts[id]?.toDoubleOrNull()?.let { (it * 100.0).roundToLong() } ?: 0L
    }
    val customValidation = SplitCalculator.validateCustom(totalMinor, customSharesMap.values.toList())
    val canSave = title.isNotBlank() && totalMinor > 0L && paidById != null && activeIds.isNotEmpty() &&
        (mode == SplitMode.EQUAL || customValidation.isValid)

    InkScaffold(
        title = if (expenseId == null) "Add Split Expense" else "Edit Split Expense",
        onBack = onBack,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            InkTextField(value = title, onValueChange = { title = it }, label = "Title", placeholder = "e.g. Dinner, Cab")
            InkTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = "Total amount",
                placeholder = "0.00",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            InkDatePickerField(
                label = "Date",
                selectedDate = selectedDate,
                onDateSelected = { selectedDate = it },
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("PAID BY", style = SwissTheme.typography.label, color = colors.inkMuted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(members, key = { it.id }) { m ->
                        InkChip(m.name, selected = paidById == m.id, onClick = { paidById = m.id })
                    }
                }
            }
            SegmentedToggle(
                options = SplitMode.entries,
                selected = mode,
                labelOf = { it.label },
                onSelect = { mode = it },
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("PARTICIPANTS", style = SwissTheme.typography.label, color = colors.inkMuted)
                members.forEach { m ->
                    val included = selectedParticipants[m.id] == true
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        InkChip(
                            label = m.name,
                            selected = included,
                            onClick = { selectedParticipants[m.id] = !included },
                        )
                        if (mode == SplitMode.CUSTOM && included) {
                            InkTextField(
                                value = customAmounts[m.id].orEmpty(),
                                onValueChange = { customAmounts[m.id] = it },
                                label = "Share",
                                placeholder = "0.00",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth(0.55f),
                            )
                        }
                    }
                }
            }

            if (mode == SplitMode.CUSTOM && totalMinor > 0L) {
                val remText = when {
                    customValidation.remainingMinor == 0L -> "Balanced (0 remaining)"
                    customValidation.remainingMinor > 0L -> "Remaining ${MoneyFormatter.format(customValidation.remainingMinor, settings.currency, false)}"
                    else -> "Over by ${MoneyFormatter.format(abs(customValidation.remainingMinor), settings.currency, false)}"
                }
                Text(remText, style = SwissTheme.typography.numeral, color = colors.ink)
            }

            InkButton(
                text = "Save expense",
                enabled = canSave,
                onClick = {
                    val payer = paidById ?: return@InkButton
                    val shares = if (mode == SplitMode.EQUAL) {
                        SplitCalculator.equal(totalMinor, activeIds)
                    } else {
                        customSharesMap
                    }
                    scope.launch {
                        val occurredMillis = if (selectedDate == LocalDate.now(clock) && expenseId == null) {
                            clock.millis()
                        } else {
                            selectedDate.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        }
                        repository.saveExpense(
                            SplitExpenseEntity(
                                id = expenseId ?: 0L,
                                groupId = groupId,
                                title = title.trim(),
                                amountMinor = totalMinor,
                                paidByMemberId = payer,
                                modeCode = mode.code,
                                occurredAt = occurredMillis,
                            ),
                            shares,
                        )
                        onBack()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
