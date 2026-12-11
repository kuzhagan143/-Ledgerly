package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.domain.Formatters
import com.example.ui.AppModule
import com.example.ui.LedgerlyUiState
import com.example.ui.components.*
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
    val donutSlices = remember(snap.expenseBreakdown) {
        snap.expenseBreakdown.map {
            DonutSlice(
                id = it.category.id,
                label = it.category.name,
                value = it.amount,
                percentage = it.percentage,
                color = Color(it.category.colorHex)
            )
        }
    }
    val currMonth = remember { Formatters.currentMonthKey() }
    val activeBudgets = remember(snap.budgetStatuses, currMonth) {
        snap.budgetStatuses.filter { it.budget.monthKey == currMonth }.take(4)
    }
    val topBills = remember(snap.upcomingBills) { snap.upcomingBills.take(4) }
    val recentTransactions = remember(state.transactions) { state.transactions.take(6) }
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
            CompactFilterPillStrip(
                items = DateRangeFilter.entries,
                selectedItem = state.dateFilter,
                label = { it.label },
                tagForItem = { "date_filter_${it.name.lowercase()}" },
                onSelect = onDateFilterChange
            )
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

        // Charcoal-Ink Net Worth Hero Card
        item {
            val totalAssets = snap.totalBalance + snap.totalInvestmentValue
            val heroTrendColor = if (snap.savingsRatePercent >= 0) financeColors.mintAccent else Color(0xFFFB7185)
            val heroPillBg = if (financeColors.isDark) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                Color.White.copy(alpha = 0.10f)
            }
            val signPrefix = if (snap.savingsRatePercent >= 0) "+" else ""

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = financeColors.heroStart,
                border = BorderStroke(0.8.dp, financeColors.cardBorder.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(financeColors.heroStart, financeColors.heroEnd)))
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total net worth",
                            style = MaterialTheme.typography.labelLarge,
                            color = financeColors.heroMuted
                        )
                        Surface(
                            color = heroPillBg,
                            shape = CircleShape
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = if (snap.savingsRatePercent >= 0) {
                                        Icons.AutoMirrored.Filled.TrendingUp
                                    } else {
                                        Icons.AutoMirrored.Filled.TrendingDown
                                    },
                                    contentDescription = null,
                                    tint = heroTrendColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "$signPrefix${"%.1f".format(snap.savingsRatePercent)}% saved",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = heroTrendColor
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = Formatters.formatMoney(snap.netWorth, currency),
                        style = MonoTextStyles.heroAmount,
                        color = financeColors.heroOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Income ${Formatters.formatCompactMoney(snap.totalIncome, currency)} · Expense ${Formatters.formatCompactMoney(snap.totalExpenses, currency)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = financeColors.heroMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(thickness = 0.8.dp, color = Color.White.copy(alpha = 0.15f))
                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        HeroSubMetric(
                            label = "Assets",
                            value = Formatters.formatCompactMoney(totalAssets, currency),
                            textColor = financeColors.heroOnSurface,
                            labelColor = financeColors.heroMuted
                        )
                        HeroSubMetric(
                            label = "Cash",
                            value = Formatters.formatCompactMoney(snap.totalBalance, currency),
                            textColor = financeColors.heroOnSurface,
                            labelColor = financeColors.heroMuted
                        )
                        HeroSubMetric(
                            label = "Liabilities",
                            value = Formatters.formatCompactMoney(snap.totalOutstandingDebt, currency),
                            textColor = if (snap.totalOutstandingDebt > 0) Color(0xFFFB7185) else financeColors.heroOnSurface,
                            labelColor = financeColors.heroMuted
                        )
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

        // Wealth Shortcut Pills Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WealthShortcutPill(
                    label = "Goals",
                    value = "${state.goals.size} active",
                    icon = Icons.Default.Flag,
                    iconTint = financeColors.income,
                    onClick = { onNavigate(AppModule.GOALS) },
                    modifier = Modifier.weight(1f)
                )
                WealthShortcutPill(
                    label = "Debts",
                    value = Formatters.formatCompactMoney(snap.totalOutstandingDebt, currency),
                    icon = Icons.Default.CreditCard,
                    iconTint = financeColors.expense,
                    onClick = { onNavigate(AppModule.DEBTS) },
                    modifier = Modifier.weight(1f)
                )
                WealthShortcutPill(
                    label = "Portfolio",
                    value = Formatters.formatCompactMoney(snap.totalInvestmentValue, currency),
                    icon = Icons.Default.PieChart,
                    iconTint = financeColors.transfer,
                    onClick = { onNavigate(AppModule.INVESTMENTS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 2x2 KPI Summary Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        label = "Income",
                        value = Formatters.formatMoney(snap.totalIncome, currency),
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        tint = financeColors.income,
                        tintBg = financeColors.incomeBg,
                        subtext = state.dateFilter.label,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = { onNavigate(AppModule.TRANSACTIONS) }
                    )
                    KpiMetricCard(
                        label = "Expenses",
                        value = Formatters.formatMoney(snap.totalExpenses, currency),
                        icon = Icons.AutoMirrored.Filled.TrendingDown,
                        tint = financeColors.expense,
                        tintBg = financeColors.expenseBg,
                        subtext = state.dateFilter.label,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = { onNavigate(AppModule.TRANSACTIONS) }
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        label = "Net savings",
                        value = Formatters.formatMoney(snap.monthlySavings, currency),
                        icon = Icons.Default.Savings,
                        tint = if (snap.monthlySavings >= 0) financeColors.income else financeColors.expense,
                        tintBg = if (snap.monthlySavings >= 0) financeColors.incomeBg else financeColors.expenseBg,
                        subtext = "Rate ${"%.1f".format(snap.savingsRatePercent)}%",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = { onNavigate(AppModule.ANALYTICS) }
                    )
                    KpiMetricCard(
                        label = "Accounts",
                        value = Formatters.formatMoney(snap.totalBalance, currency),
                        icon = Icons.Default.AccountBalance,
                        tint = financeColors.transfer,
                        tintBg = financeColors.transferBg,
                        subtext = "${state.accounts.size} active",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = { onNavigate(AppModule.ACCOUNTS) }
                    )
                }
            }
        }

        // Spending by Category Donut Card
        item {
            LedgerlyCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Spending by category",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = state.dateFilter.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = Formatters.formatMoney(snap.totalExpenses, currency),
                            style = MonoTextStyles.rowAmount,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Categories",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onNavigate(AppModule.CATEGORIES) }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                InteractiveDonutChart(
                    slices = donutSlices,
                    totalLabel = "Expenses",
                    currencyCode = currency
                )
            }
        }

        // Cash Flow Trend Card
        item {
            LedgerlyCard {
                SectionHeader(
                    title = "Cash flow trend",
                    subtitle = "Income vs Expense",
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

        // Upcoming Bills
        item {
            LedgerlyCard {
                SectionHeader(
                    title = "Upcoming bills",
                    subtitle = "${snap.upcomingBills.size} pending scheduled payments",
                    actionLabel = "+ Add bill",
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
                    Column {
                        topBills.forEachIndexed { idx, bill ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val cat = categoryMap[bill.categoryId]
                                CategoryIconBadge(
                                    iconKey = cat?.iconKey ?: "receipt_long",
                                    colorHex = cat?.colorHex ?: 0xFF0C5E44,
                                    sizeDp = 38
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bill.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "Due ${Formatters.formatDate(bill.dueDateMillis, state.settings.dateFormat)} · ${bill.recurrence}",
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
                                        Text("Pay now", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            if (idx < topBills.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.7.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.padding(start = 50.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Budget Progress Overview
        item {
            LedgerlyCard {
                SectionHeader(
                    title = "Budget progress",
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
                    title = "Financial goals",
                    subtitle = "${state.goals.size} active savings targets",
                    actionLabel = "All goals",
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
                                        "${(pct * 100).toInt().coerceAtMost(100)}% · ${Formatters.formatCompactMoney(goal.savedAmount, currency)}",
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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LedgerlyCard(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onClick = { onNavigate(AppModule.DEBTS) },
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text("Debt overview", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        Formatters.formatCompactMoney(snap.totalOutstandingDebt, currency),
                        style = MonoTextStyles.kpiAmount,
                        color = financeColors.expense
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${snap.debtRepaidPercent.toInt()}% repaid · ${state.debts.size} loans",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                LedgerlyCard(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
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
                        "$sign${"%.1f".format(snap.totalInvestmentRoiPercent)}% return",
                        style = MaterialTheme.typography.bodySmall,
                        color = pnlColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Recent Transactions Grouped Card
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = "Recent transactions",
                    subtitle = "Latest activity across accounts",
                    actionLabel = "See All",
                    onAction = { onNavigate(AppModule.TRANSACTIONS) }
                )
                LedgerlyCard(contentPadding = PaddingValues(0.dp)) {
                    if (recentTransactions.isEmpty()) {
                        Text(
                            text = "No transactions recorded yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        recentTransactions.forEachIndexed { idx, tx ->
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
                                    .clickable { onEditTransaction(tx) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryIconBadge(
                                    iconKey = if (tx.txType == TransactionType.TRANSFER) "payments" else (cat?.iconKey ?: "category"),
                                    colorHex = if (tx.txType == TransactionType.TRANSFER) 0xFF1D5B8C else (cat?.colorHex ?: 0xFF5C6560),
                                    sizeDp = 40
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tx.description,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = if (tx.txType == TransactionType.TRANSFER) {
                                        "${acc?.name ?: "Account"} → ${toAcc?.name ?: "Account"}"
                                    } else {
                                        val accLabel = acc?.name.orEmpty()
                                        if (accLabel.isNotBlank()) {
                                            "${cat?.name ?: tx.txType.label} · $accLabel"
                                        } else {
                                            cat?.name ?: tx.txType.label
                                        }
                                    }
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "$prefix${Formatters.formatMoney(tx.amount, currency)}",
                                        style = MonoTextStyles.rowAmount,
                                        color = amountColor
                                    )
                                    Text(
                                        text = Formatters.formatShortDate(tx.dateMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (idx < recentTransactions.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.7.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.padding(start = 66.dp, end = 14.dp)
                                )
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
private fun HeroSubMetric(label: String, value: String, textColor: Color, labelColor: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = labelColor)
        Text(value, style = MonoTextStyles.rowAmount, color = textColor)
    }
}

@Composable
private fun WealthShortcutPill(
    label: String,
    value: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, LocalFinanceColors.current.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = MonoTextStyles.smallNumber,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HeroQuickPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.12f)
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
