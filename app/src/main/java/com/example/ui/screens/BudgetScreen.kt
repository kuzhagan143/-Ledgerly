package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.domain.Formatters
import com.example.ui.LedgerlyUiState
import com.example.ui.components.*
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoTextStyles
import java.util.Calendar
import java.util.UUID
import kotlin.math.abs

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
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Period Pill Toggle
        item {
            CompactFilterPillStrip(
                items = BudgetPeriod.entries,
                selectedItem = periodTab,
                label = { "${it.label} Budgets" },
                tagForItem = { "budget_period_${it.name.lowercase()}" },
                onSelect = { periodTab = it }
            )
        }

        // Monthly Budget Utilization Summary Card
        item {
            val overallColor = when {
                overallUtil >= 100.0 -> financeColors.expense
                overallUtil >= 80.0 -> financeColors.warning
                else -> financeColors.income
            }
            val overallBg = when {
                overallUtil >= 100.0 -> financeColors.expenseBg
                overallUtil >= 80.0 -> financeColors.warningBg
                else -> financeColors.incomeBg
            }
            val periodTitle = if (periodTab == BudgetPeriod.MONTHLY) {
                "${Formatters.formatMonthLabel(state.selectedBudgetMonth)} budget"
            } else {
                "$selectedYear budget"
            }

            LedgerlyCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = periodTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${Formatters.formatMoney(totalSpent, currency)} / ${Formatters.formatMoney(totalLimit, currency)}",
                            style = MonoTextStyles.kpiAmount,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = overallBg
                    ) {
                        Text(
                            text = "${overallUtil.toInt()}% used",
                            style = MonoTextStyles.smallNumber,
                            fontWeight = FontWeight.SemiBold,
                            color = overallColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                AnimatedFinanceProgressBar(
                    progress = (overallUtil / 100.0).toFloat(),
                    color = overallColor
                )

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(thickness = 0.7.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (totalRemaining >= 0) "Remaining allowance" else "Over limit by",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatMoney(abs(totalRemaining), currency),
                        style = MonoTextStyles.rowAmount,
                        color = if (totalRemaining >= 0) financeColors.income else financeColors.expense
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (periodTab == BudgetPeriod.MONTHLY) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                IconButton(
                                    onClick = { onSelectMonth(Formatters.previousMonthKey(state.selectedBudgetMonth)) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Previous month",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = Formatters.formatMonthLabel(state.selectedBudgetMonth),
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                IconButton(
                                    onClick = { onSelectMonth(nextMonthKey(state.selectedBudgetMonth)) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Next month",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Annual allocation ($selectedYear)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = { editingBudget = null; showBudgetDialog = true },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("add_budget_button")
                    ) {
                        Text("+ Set Budget")
                    }
                }

                if (overCount > 0) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(financeColors.expenseBg)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = financeColors.expense,
                            modifier = Modifier.size(18.dp)
                        )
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

        // Category Limit Cards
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
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Category limits",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${visibleBudgets.size} categories",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(visibleBudgets, key = { it.budget.id }) { bs ->
                val cat = bs.category
                val barColor = when {
                    bs.isOverBudget -> financeColors.expense
                    bs.utilizationPercent >= 80.0 -> financeColors.warning
                    else -> financeColors.income
                }
                val badgeBg = when {
                    bs.isOverBudget -> financeColors.expenseBg
                    bs.utilizationPercent >= 80.0 -> financeColors.warningBg
                    else -> financeColors.incomeBg
                }
                var menuExpanded by remember { mutableStateOf(false) }

                LedgerlyCard(
                    onClick = { editingBudget = bs.budget; showBudgetDialog = true }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CategoryIconBadge(
                            iconKey = cat?.iconKey ?: "category",
                            colorHex = cat?.colorHex ?: 0xFF057A55,
                            sizeDp = 36
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cat?.name ?: "Category",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${Formatters.formatMoney(bs.actualSpent, currency)} / ${Formatters.formatMoney(bs.budget.limitAmount, currency)}",
                                style = MonoTextStyles.smallNumber,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = badgeBg,
                            shape = CircleShape
                        ) {
                            Text(
                                text = if (bs.isOverBudget) {
                                    "Over budget"
                                } else {
                                    "${Formatters.formatCompactMoney(bs.remaining, currency)} left"
                                },
                                style = if (bs.isOverBudget) MaterialTheme.typography.labelSmall else MonoTextStyles.smallNumber,
                                fontWeight = FontWeight.SemiBold,
                                color = barColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    Icons.Default.MoreVert,
                                    contentDescription = "Budget options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Edit budget") },
                                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        menuExpanded = false
                                        editingBudget = bs.budget
                                        showBudgetDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete budget", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        pendingDeleteId = bs.budget.id
                                    }
                                )
                            }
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                bs.isOverBudget -> "Exceeded by ${Formatters.formatMoney(-bs.remaining, currency)}"
                                bs.utilizationPercent >= 80.0 -> "Nearing limit"
                                else -> "On track"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (bs.isOverBudget) financeColors.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (bs.isOverBudget) FontWeight.Medium else FontWeight.Normal
                        )
                        Text(
                            text = "${bs.utilizationPercent.toInt()}%",
                            style = MonoTextStyles.smallNumber,
                            color = barColor
                        )
                    }

                    if (periodTab == BudgetPeriod.MONTHLY && bs.previousMonthSpent > 0.0) {
                        Spacer(Modifier.height(6.dp))
                        val diff = bs.actualSpent - bs.previousMonthSpent
                        val diffSign = if (diff >= 0) "+" else "-"
                        Text(
                            "vs prev month (${Formatters.formatCompactMoney(bs.previousMonthSpent, currency)}): $diffSign${Formatters.formatCompactMoney(abs(diff), currency)}",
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
                        title = "Monthly budget history",
                        subtitle = "Planned limits vs actual spending"
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        historyByMonth.take(6).forEachIndexed { idx, (mk, limit, spent) ->
                            val ratio = if (limit > 0) (spent / limit).toFloat() else 0f
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(Formatters.formatMonthLabel(mk), style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${Formatters.formatCompactMoney(spent, currency)} / ${Formatters.formatCompactMoney(limit, currency)}",
                                        style = MonoTextStyles.smallNumber,
                                        color = if (spent > limit) financeColors.expense else financeColors.income
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                AnimatedFinanceProgressBar(
                                    progress = ratio,
                                    color = if (spent > limit) financeColors.expense else financeColors.income
                                )
                            }
                            if (idx < historyByMonth.take(6).lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.7.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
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
