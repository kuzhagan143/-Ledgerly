package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.domain.Formatters
import com.example.ui.LedgerlyUiState
import com.example.ui.components.*
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoTextStyles
import java.util.Calendar
import java.util.UUID

@Composable
fun BudgetScreen(
    state: LedgerlyUiState,
    onSelectMonth: (String) -> Unit,
    onSaveBudget: (BudgetEntity) -> Unit,
    onDeleteBudget: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = state.settings.currencyCode
    val financeColors = LocalFinanceColors.current
    var periodTab by remember { mutableStateOf(BudgetPeriod.MONTHLY) }
    var editingBudget by remember { mutableStateOf<BudgetEntity?>(null) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val selectedYear = state.selectedBudgetMonth.take(4)
    val activeKey = if (periodTab == BudgetPeriod.MONTHLY) state.selectedBudgetMonth else selectedYear

    val visibleBudgets = remember(state.snapshot.budgetStatuses, periodTab, activeKey) {
        state.snapshot.budgetStatuses.filter {
            it.budget.budgetPeriod == periodTab && it.budget.monthKey == activeKey
        }.sortedByDescending { it.utilizationPercent }
    }

    val totalLimit = visibleBudgets.sumOf { it.budget.limitAmount }
    val totalSpent = visibleBudgets.sumOf { it.actualSpent }
    val totalRemaining = totalLimit - totalSpent
    val overallUtil = if (totalLimit > 0.0) (totalSpent / totalLimit) * 100.0 else 0.0
    val overCount = visibleBudgets.count { it.isOverBudget }

    // Budget history grouped by monthKey
    val historyByMonth = remember(state.snapshot.budgetStatuses) {
        state.snapshot.budgetStatuses
            .filter { it.budget.budgetPeriod == BudgetPeriod.MONTHLY }
            .groupBy { it.budget.monthKey }
            .map { (mk, list) ->
                Triple(mk, list.sumOf { it.budget.limitAmount }, list.sumOf { it.actualSpent })
            }
            .sortedByDescending { it.first }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("budget_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Period Toggle + Month Navigator
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    BudgetPeriod.entries.forEachIndexed { idx, p ->
                        SegmentedButton(
                            selected = periodTab == p,
                            onClick = { periodTab = p },
                            shape = SegmentedButtonDefaults.itemShape(idx, BudgetPeriod.entries.size)
                        ) {
                            Text("${p.label} Budgets")
                        }
                    }
                }

                if (periodTab == BudgetPeriod.MONTHLY) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onSelectMonth(Formatters.previousMonthKey(state.selectedBudgetMonth)) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                        }
                        Text(
                            Formatters.formatMonthLabel(state.selectedBudgetMonth),
                            style = MaterialTheme.typography.titleMedium
                        )
                        IconButton(onClick = { onSelectMonth(nextMonthKey(state.selectedBudgetMonth)) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                        }
                    }
                }
            }
        }

        // Overall Budget Summary Card
        item {
            LedgerlyCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            if (periodTab == BudgetPeriod.MONTHLY) "MONTHLY BUDGET UTILIZATION" else "YEARLY BUDGET ($selectedYear)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${Formatters.formatMoney(totalSpent, currency)} / ${Formatters.formatMoney(totalLimit, currency)}",
                            style = MonoTextStyles.kpiAmount
                        )
                    }
                    Button(
                        onClick = { editingBudget = null; showBudgetDialog = true },
                        modifier = Modifier.testTag("add_budget_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New")
                    }
                }

                Spacer(Modifier.height(12.dp))
                val overallColor = when {
                    overallUtil > 100.0 -> financeColors.expense
                    overallUtil >= 80.0 -> financeColors.warning
                    else -> financeColors.income
                }
                AnimatedFinanceProgressBar(
                    progress = (overallUtil / 100.0).toFloat(),
                    color = overallColor
                )
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "${"%.1f".format(overallUtil)}% used",
                        style = MaterialTheme.typography.labelMedium,
                        color = overallColor,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (totalRemaining >= 0) "${Formatters.formatMoney(totalRemaining, currency)} remaining"
                        else "${Formatters.formatMoney(-totalRemaining, currency)} over limit",
                        style = MonoTextStyles.smallNumber,
                        color = if (totalRemaining >= 0) financeColors.income else financeColors.expense
                    )
                }

                if (overCount > 0) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(financeColors.expenseBg)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = financeColors.expense, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "$overCount ${if (overCount == 1) "category has" else "categories have"} exceeded the spending limit.",
                            style = MaterialTheme.typography.bodySmall,
                            color = financeColors.expense,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Category Budgets List
        if (visibleBudgets.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.PieChartOutline,
                    title = "No budgets for this period",
                    description = "Create category spending limits to get real-time utilization tracking and alerts.",
                    actionLabel = "Create Budget",
                    onAction = { editingBudget = null; showBudgetDialog = true }
                )
            }
        } else {
            items(visibleBudgets, key = { it.budget.id }) { bs ->
                val cat = bs.category
                val barColor = when {
                    bs.isOverBudget -> financeColors.expense
                    bs.utilizationPercent >= 80.0 -> financeColors.warning
                    else -> financeColors.income
                }
                LedgerlyCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CategoryIconBadge(
                            iconKey = cat?.iconKey ?: "category",
                            colorHex = cat?.colorHex ?: 0xFF057A55
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(cat?.name ?: "Category", style = MaterialTheme.typography.titleMedium)
                                if (bs.isOverBudget) {
                                    Surface(color = financeColors.expenseBg, shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            "OVER",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = financeColors.expense,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                "${Formatters.formatMoney(bs.actualSpent, currency)} spent of ${Formatters.formatMoney(bs.budget.limitAmount, currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { editingBudget = bs.budget; showBudgetDialog = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit budget", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { pendingDeleteId = bs.budget.id }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete budget", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    AnimatedFinanceProgressBar(
                        progress = (bs.utilizationPercent / 100.0).toFloat(),
                        color = barColor
                    )
                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "${bs.utilizationPercent.toInt()}% utilized",
                            style = MonoTextStyles.smallNumber,
                            color = barColor
                        )
                        Text(
                            if (bs.remaining >= 0) "${Formatters.formatMoney(bs.remaining, currency)} left"
                            else "${Formatters.formatMoney(-bs.remaining, currency)} over",
                            style = MonoTextStyles.smallNumber,
                            color = if (bs.remaining >= 0) MaterialTheme.colorScheme.onSurfaceVariant else financeColors.expense
                        )
                    }

                    if (periodTab == BudgetPeriod.MONTHLY && bs.previousMonthSpent > 0.0) {
                        Spacer(Modifier.height(6.dp))
                        val diff = bs.actualSpent - bs.previousMonthSpent
                        val diffSign = if (diff >= 0) "+" else "-"
                        Text(
                            "vs prev month (${Formatters.formatCompactMoney(bs.previousMonthSpent, currency)}): $diffSign${Formatters.formatCompactMoney(kotlin.math.abs(diff), currency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Budget History Comparison
        if (historyByMonth.isNotEmpty()) {
            item {
                LedgerlyCard {
                    SectionHeader(
                        title = "Monthly Budget History",
                        subtitle = "Planned limits vs actual spending"
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        historyByMonth.take(6).forEach { (mk, limit, spent) ->
                            val ratio = if (limit > 0) (spent / limit).toFloat() else 0f
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(Formatters.formatMonthLabel(mk), style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${Formatters.formatCompactMoney(spent, currency)} / ${Formatters.formatCompactMoney(limit, currency)}",
                                        style = MonoTextStyles.smallNumber,
                                        color = if (spent > limit) financeColors.expense else financeColors.income
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                AnimatedFinanceProgressBar(
                                    progress = ratio,
                                    color = if (spent > limit) financeColors.expense else financeColors.income
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBudgetDialog) {
        BudgetEditorDialog(
            editing = editingBudget,
            expenseCategories = state.categories.filter { it.categoryType == CategoryType.EXPENSE },
            defaultPeriod = periodTab,
            defaultMonthKey = activeKey,
            currencyCode = currency,
            onSave = {
                onSaveBudget(it)
                showBudgetDialog = false
            },
            onDismiss = { showBudgetDialog = false }
        )
    }

    pendingDeleteId?.let { id ->
        ConfirmDialog(
            title = "Delete Budget?",
            message = "Remove this spending limit? Your transactions will not be affected.",
            onConfirm = {
                onDeleteBudget(id)
                pendingDeleteId = null
            },
            onDismiss = { pendingDeleteId = null }
        )
    }
}

private fun nextMonthKey(monthKey: String): String {
    val parts = monthKey.split("-")
    if (parts.size != 2) return monthKey
    val cal = Calendar.getInstance()
    cal.set(Calendar.YEAR, parts[0].toIntOrNull() ?: cal.get(Calendar.YEAR))
    cal.set(Calendar.MONTH, (parts[1].toIntOrNull() ?: 1) - 1)
    cal.add(Calendar.MONTH, 1)
    return "%04d-%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
}

@Composable
private fun BudgetEditorDialog(
    editing: BudgetEntity?,
    expenseCategories: List<CategoryEntity>,
    defaultPeriod: BudgetPeriod,
    defaultMonthKey: String,
    currencyCode: String,
    onSave: (BudgetEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var categoryId by remember { mutableStateOf(editing?.categoryId ?: expenseCategories.firstOrNull()?.id.orEmpty()) }
    var period by remember { mutableStateOf(editing?.budgetPeriod ?: defaultPeriod) }
    var limitText by remember { mutableStateOf(editing?.limitAmount?.toString() ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "Create Budget" else "Edit Budget") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SelectorField(
                    label = "Expense Category",
                    selectedText = expenseCategories.firstOrNull { it.id == categoryId }?.name ?: "Select Category",
                    options = expenseCategories,
                    optionLabel = { it.name },
                    onSelect = { categoryId = it.id }
                )
                SelectorField(
                    label = "Period",
                    selectedText = period.label,
                    options = BudgetPeriod.entries,
                    optionLabel = { it.label },
                    onSelect = { period = it }
                )
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Spending Limit (${Formatters.symbolFor(currencyCode)})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val lim = limitText.toDoubleOrNull()
                if (categoryId.isBlank() || lim == null || lim <= 0.0) {
                    error = "Select a category and enter a positive spending limit."
                } else {
                    val key = if (period == BudgetPeriod.MONTHLY) {
                        if (defaultMonthKey.length == 7) defaultMonthKey else Formatters.currentMonthKey()
                    } else {
                        defaultMonthKey.take(4)
                    }
                    onSave(
                        BudgetEntity(
                            id = editing?.id ?: UUID.randomUUID().toString(),
                            categoryId = categoryId,
                            limitAmount = lim,
                            period = period.name,
                            monthKey = editing?.monthKey ?: key
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
