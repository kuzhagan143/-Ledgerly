package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.*
import com.example.domain.Formatters
import com.example.ui.AppModule
import com.example.ui.LedgerlyUiState
import com.example.ui.components.*
import com.example.ui.theme.DeepEmeraldHeroEnd
import com.example.ui.theme.DeepEmeraldHeroStart
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoTextStyles
import java.util.UUID

@Composable
fun DashboardScreen(
    state: LedgerlyUiState,
    onDateFilterChange: (DateRangeFilter) -> Unit,
    onNavigate: (AppModule) -> Unit,
    onQuickAddTransaction: (TransactionType) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onPayBill: (BillEntity) -> Unit,
    onSaveBill: (BillEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val snap = state.snapshot
    val currency = state.settings.currencyCode
    val financeColors = LocalFinanceColors.current
    val categoryMap = remember(state.categories) { state.categories.associateBy { it.id } }
    val accountMap = remember(state.accounts) { state.accounts.associateBy { it.id } }
    var showAddBillDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Date Range Filter Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DateRangeFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = state.dateFilter == filter,
                        onClick = { onDateFilterChange(filter) },
                        label = { Text(filter.label) },
                        modifier = Modifier.testTag("date_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        // Getting Started Prompt when workspace has no accounts yet
        if (state.accounts.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.AccountBalanceWallet,
                    title = "Welcome to Ledgerly",
                    description = "Start by adding your first bank account, wallet, credit card, or cash account to track balances and transactions.",
                    actionLabel = "Add Your First Account",
                    onAction = { onNavigate(AppModule.ACCOUNTS) }
                )
            }
        }

        // Net Worth & Balance Editorial Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(listOf(DeepEmeraldHeroStart, DeepEmeraldHeroEnd))
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_finance_hero_1796827262507),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.16f)
                )
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "TOTAL NET WORTH",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = Formatters.formatMoney(snap.netWorth, currency),
                                style = MonoTextStyles.heroAmount,
                                color = Color.White
                            )
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "${"%.1f".format(snap.savingsRatePercent)}% saved",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        HeroSubMetric("Liquid Balance", Formatters.formatCompactMoney(snap.totalBalance, currency))
                        HeroSubMetric("Investments", Formatters.formatCompactMoney(snap.totalInvestmentValue, currency))
                        HeroSubMetric("Debts", Formatters.formatCompactMoney(snap.totalOutstandingDebt, currency))
                    }

                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroQuickPill(
                            label = "Expense",
                            icon = Icons.Default.RemoveCircleOutline,
                            onClick = { onQuickAddTransaction(TransactionType.EXPENSE) },
                            modifier = Modifier.weight(1f)
                        )
                        HeroQuickPill(
                            label = "Income",
                            icon = Icons.Default.AddCircleOutline,
                            onClick = { onQuickAddTransaction(TransactionType.INCOME) },
                            modifier = Modifier.weight(1f)
                        )
                        HeroQuickPill(
                            label = "Transfer",
                            icon = Icons.Default.SwapHoriz,
                            onClick = { onQuickAddTransaction(TransactionType.TRANSFER) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 2x2 KPI Summary Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        label = "Total Income",
                        value = Formatters.formatMoney(snap.totalIncome, currency),
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        tint = financeColors.income,
                        tintBg = financeColors.incomeBg,
                        subtext = state.dateFilter.label,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(AppModule.TRANSACTIONS) }
                    )
                    KpiMetricCard(
                        label = "Total Expenses",
                        value = Formatters.formatMoney(snap.totalExpenses, currency),
                        icon = Icons.AutoMirrored.Filled.TrendingDown,
                        tint = financeColors.expense,
                        tintBg = financeColors.expenseBg,
                        subtext = state.dateFilter.label,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(AppModule.TRANSACTIONS) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        label = "Period Savings",
                        value = Formatters.formatMoney(snap.monthlySavings, currency),
                        icon = Icons.Default.Savings,
                        tint = if (snap.monthlySavings >= 0) financeColors.income else financeColors.expense,
                        tintBg = if (snap.monthlySavings >= 0) financeColors.incomeBg else financeColors.expenseBg,
                        subtext = "Rate ${"%.1f".format(snap.savingsRatePercent)}%",
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(AppModule.ANALYTICS) }
                    )
                    KpiMetricCard(
                        label = "Account Balance",
                        value = Formatters.formatMoney(snap.totalBalance, currency),
                        icon = Icons.Default.AccountBalance,
                        tint = financeColors.transfer,
                        tintBg = financeColors.transferBg,
                        subtext = "${state.accounts.size} active accounts",
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(AppModule.ACCOUNTS) }
                    )
                }
            }
        }

        // Income vs Expenses Chart
        item {
            LedgerlyCard {
                SectionHeader(
                    title = "Income vs Expenses",
                    subtitle = "6-month cash flow performance",
                    actionLabel = "Analytics",
                    onAction = { onNavigate(AppModule.ANALYTICS) }
                )
                Spacer(Modifier.height(12.dp))
                IncomeExpenseBarChart(
                    points = snap.monthlySeries,
                    currencyCode = currency
                )
            }
        }

        // Expense Breakdown by Category Donut
        item {
            LedgerlyCard {
                SectionHeader(
                    title = "Expense Breakdown",
                    subtitle = "By category • ${state.dateFilter.label}",
                    actionLabel = "Categories",
                    onAction = { onNavigate(AppModule.CATEGORIES) }
                )
                Spacer(Modifier.height(12.dp))
                InteractiveDonutChart(
                    slices = snap.expenseBreakdown.map {
                        DonutSlice(
                            id = it.category.id,
                            label = it.category.name,
                            value = it.amount,
                            percentage = it.percentage,
                            color = Color(it.category.colorHex)
                        )
                    },
                    totalLabel = "Expenses",
                    currencyCode = currency
                )
            }
        }

        // Upcoming Bills
        item {
            LedgerlyCard {
                SectionHeader(
                    title = "Upcoming Bills",
                    subtitle = "${snap.upcomingBills.size} pending scheduled payments",
                    actionLabel = "+ Add Bill",
                    onAction = { showAddBillDialog = true }
                )
                Spacer(Modifier.height(10.dp))
                if (snap.upcomingBills.isEmpty()) {
                    Text(
                        "All upcoming bills are paid!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        snap.upcomingBills.take(4).forEach { bill ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val cat = categoryMap[bill.categoryId]
                                CategoryIconBadge(
                                    iconKey = cat?.iconKey ?: "receipt_long",
                                    colorHex = cat?.colorHex ?: 0xFF057A55,
                                    sizeDp = 38
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bill.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "Due ${Formatters.formatDate(bill.dueDateMillis, state.settings.dateFormat)} • ${bill.recurrence}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(Formatters.formatMoney(bill.amount, currency), style = MonoTextStyles.rowAmount)
                                    TextButton(
                                        onClick = { onPayBill(bill) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text("Pay Now", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Budget Progress Overview
        item {
            val currMonth = Formatters.currentMonthKey()
            val activeBudgets = snap.budgetStatuses.filter { it.budget.monthKey == currMonth }.take(4)
            LedgerlyCard {
                SectionHeader(
                    title = "Budget Progress",
                    subtitle = Formatters.formatMonthLabel(currMonth),
                    actionLabel = "Manage",
                    onAction = { onNavigate(AppModule.BUDGET) }
                )
                Spacer(Modifier.height(12.dp))
                if (activeBudgets.isEmpty()) {
                    Text(
                        "No budgets set for this month yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        activeBudgets.forEach { bs ->
                            val barColor = when {
                                bs.isOverBudget -> financeColors.expense
                                bs.utilizationPercent >= 80.0 -> financeColors.warning
                                else -> financeColors.income
                            }
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(bs.category?.name ?: "Category", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${Formatters.formatCompactMoney(bs.actualSpent, currency)} / ${Formatters.formatCompactMoney(bs.budget.limitAmount, currency)}",
                                        style = MonoTextStyles.smallNumber,
                                        color = barColor
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                AnimatedFinanceProgressBar(
                                    progress = (bs.utilizationPercent / 100.0).toFloat(),
                                    color = barColor
                                )
                            }
                        }
                    }
                }
            }
        }

        // Financial Goals Progress
        item {
            LedgerlyCard {
                SectionHeader(
                    title = "Financial Goals",
                    subtitle = "${state.goals.size} active savings targets",
                    actionLabel = "All Goals",
                    onAction = { onNavigate(AppModule.GOALS) }
                )
                Spacer(Modifier.height(12.dp))
                if (state.goals.isEmpty()) {
                    Text("Start a savings goal to track milestones.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        state.goals.take(3).forEach { goal ->
                            val pct = if (goal.targetAmount > 0) (goal.savedAmount / goal.targetAmount).toFloat() else 0f
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(goal.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${(pct * 100).toInt().coerceAtMost(100)}% • ${Formatters.formatCompactMoney(goal.savedAmount, currency)}",
                                        style = MonoTextStyles.smallNumber,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                AnimatedFinanceProgressBar(progress = pct, color = Color(goal.colorHex))
                            }
                        }
                    }
                }
            }
        }

        // Debt Overview & Investment Portfolio Summary side by side
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LedgerlyCard(
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(AppModule.DEBTS) },
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text("Debt Overview", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        Formatters.formatCompactMoney(snap.totalOutstandingDebt, currency),
                        style = MonoTextStyles.kpiAmount,
                        color = financeColors.expense
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${snap.debtRepaidPercent.toInt()}% repaid • ${state.debts.size} loans",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                LedgerlyCard(
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(AppModule.INVESTMENTS) },
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text("Investments", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        Formatters.formatCompactMoney(snap.totalInvestmentValue, currency),
                        style = MonoTextStyles.kpiAmount,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    val pnlColor = if (snap.totalInvestmentPnL >= 0) financeColors.income else financeColors.expense
                    val sign = if (snap.totalInvestmentRoiPercent >= 0) "+" else ""
                    Text(
                        "$sign${"%.1f".format(snap.totalInvestmentRoiPercent)}% ROI",
                        style = MaterialTheme.typography.bodySmall,
                        color = pnlColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Recent Transactions
        item {
            LedgerlyCard {
                SectionHeader(
                    title = "Recent Transactions",
                    subtitle = "Latest activity across accounts",
                    actionLabel = "See All",
                    onAction = { onNavigate(AppModule.TRANSACTIONS) }
                )
                Spacer(Modifier.height(8.dp))
                val recent = state.transactions.take(6)
                if (recent.isEmpty()) {
                    Text("No transactions recorded yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        recent.forEach { tx ->
                            val cat = categoryMap[tx.categoryId]
                            val acc = accountMap[tx.accountId]
                            val toAcc = accountMap[tx.toAccountId]
                            val amountColor = when (tx.txType) {
                                TransactionType.INCOME -> financeColors.income
                                TransactionType.EXPENSE -> financeColors.expense
                                TransactionType.TRANSFER -> financeColors.transfer
                            }
                            val prefix = when (tx.txType) {
                                TransactionType.INCOME -> "+"
                                TransactionType.EXPENSE -> "-"
                                TransactionType.TRANSFER -> ""
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onEditTransaction(tx) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryIconBadge(
                                    iconKey = if (tx.txType == TransactionType.TRANSFER) "payments" else (cat?.iconKey ?: "category"),
                                    colorHex = if (tx.txType == TransactionType.TRANSFER) 0xFF4F46E5 else (cat?.colorHex ?: 0xFF64748B),
                                    sizeDp = 38
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tx.description, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val sub = if (tx.txType == TransactionType.TRANSFER) {
                                        "${acc?.name ?: "Account"} → ${toAcc?.name ?: "Account"}"
                                    } else {
                                        "${cat?.name ?: tx.txType.label} • ${acc?.name ?: ""}"
                                    }
                                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "$prefix${Formatters.formatMoney(tx.amount, currency)}",
                                        style = MonoTextStyles.rowAmount,
                                        color = amountColor
                                    )
                                    Text(
                                        Formatters.formatShortDate(tx.dateMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddBillDialog) {
        AddBillDialog(
            accounts = state.accounts,
            categories = state.categories.filter { it.categoryType == CategoryType.EXPENSE },
            currencyCode = currency,
            onSave = {
                onSaveBill(it)
                showAddBillDialog = false
            },
            onDismiss = { showAddBillDialog = false }
        )
    }
}

@Composable
private fun HeroSubMetric(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
        Text(value, style = MonoTextStyles.rowAmount, color = Color.White)
    }
}

@Composable
private fun HeroQuickPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.16f)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1)
        }
    }
}

@Composable
private fun AddBillDialog(
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    currencyCode: String,
    onSave: (BillEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var daysUntilDue by remember { mutableStateOf("5") }
    var accountId by remember { mutableStateOf(accounts.firstOrNull()?.id.orEmpty()) }
    var categoryId by remember { mutableStateOf(categories.firstOrNull()?.id.orEmpty()) }
    var recurrence by remember { mutableStateOf("Monthly") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Upcoming Bill") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Bill Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Amount (${Formatters.symbolFor(currencyCode)})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = daysUntilDue,
                    onValueChange = { daysUntilDue = it.filter { c -> c.isDigit() } },
                    label = { Text("Due in (days)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SelectorField(
                    label = "Pay From Account",
                    selectedText = accounts.firstOrNull { it.id == accountId }?.name ?: "Select Account",
                    options = accounts,
                    optionLabel = { it.name },
                    onSelect = { accountId = it.id }
                )
                SelectorField(
                    label = "Category",
                    selectedText = categories.firstOrNull { it.id == categoryId }?.name ?: "Select Category",
                    options = categories,
                    optionLabel = { it.name },
                    onSelect = { categoryId = it.id }
                )
                SelectorField(
                    label = "Recurrence",
                    selectedText = recurrence,
                    options = listOf("Monthly", "Quarterly", "Yearly", "One-time"),
                    optionLabel = { it },
                    onSelect = { recurrence = it }
                )
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountText.toDoubleOrNull()
                if (title.isBlank() || amt == null || amt <= 0.0) {
                    error = "Enter a valid title and positive amount."
                } else {
                    val days = (daysUntilDue.toIntOrNull() ?: 5).coerceIn(0, 365)
                    val dueMs = System.currentTimeMillis() + days * 24L * 60 * 60 * 1000
                    onSave(
                        BillEntity(
                            id = UUID.randomUUID().toString(),
                            title = title.trim(),
                            amount = amt,
                            dueDateMillis = dueMs,
                            categoryId = categoryId,
                            accountId = accountId,
                            recurrence = recurrence,
                            isPaid = false
                        )
                    )
                }
            }) { Text("Save Bill") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
