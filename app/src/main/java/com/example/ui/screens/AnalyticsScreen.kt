package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DateRangeFilter
import com.example.domain.Formatters
import com.example.ui.LedgerlyUiState
import com.example.ui.components.*
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoTextStyles

@Composable
fun AnalyticsScreen(
    state: LedgerlyUiState,
    onDateFilterChange: (DateRangeFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val snap = state.snapshot
    val currency = state.settings.currencyCode
    val financeColors = LocalFinanceColors.current
    val avgMonthlyExpense = remember(snap.monthlySeries) {
        val nonZero = snap.monthlySeries.filter { it.expense > 0 }
        if (nonZero.isEmpty()) 0.0 else nonZero.sumOf { it.expense } / nonZero.size
    }
    val netWorthPoints = remember(snap.monthlySeries) {
        snap.monthlySeries.map { LineChartPoint(it.shortLabel, it.cumulativeNetWorth) }
    }
    val spendingPoints = remember(snap.monthlySeries) {
        snap.monthlySeries.map { LineChartPoint(it.shortLabel, it.expense) }
    }
    val cashFlowPoints = remember(snap.monthlySeries) {
        snap.monthlySeries.map { LineChartPoint(it.shortLabel, it.netSavings) }
    }
    val expenseSlices = remember(snap.expenseBreakdown) {
        snap.expenseBreakdown.map {
            DonutSlice(it.category.id, it.category.name, it.amount, it.percentage, Color(it.category.colorHex))
        }
    }
    val latestCashFlow = snap.monthlySeries.lastOrNull()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("analytics_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Period Filter Strip
        item {
            CompactFilterPillStrip(
                items = DateRangeFilter.entries,
                selectedItem = state.dateFilter,
                label = { it.label },
                tagForItem = { "analytics_filter_${it.name.lowercase()}" },
                onSelect = onDateFilterChange
            )
        }

        // 2-Column Equal-Height Income vs Expense KPI Pair + Wealth Context
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnalyticsFlowKpiCard(
                        label = "Income",
                        amount = Formatters.formatMoney(snap.totalIncome, currency),
                        sublabel = "Net ${Formatters.formatCompactMoney(snap.monthlySavings, currency)}",
                        icon = Icons.Default.SouthWest,
                        tint = financeColors.income,
                        tintBg = financeColors.incomeBg,
                        sublabelColor = if (snap.monthlySavings >= 0) financeColors.income else financeColors.expense,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    AnalyticsFlowKpiCard(
                        label = "Expense",
                        amount = Formatters.formatMoney(snap.totalExpenses, currency),
                        sublabel = "Avg ${Formatters.formatCompactMoney(avgMonthlyExpense, currency)}/mo",
                        icon = Icons.Default.NorthEast,
                        tint = financeColors.expense,
                        tintBg = financeColors.expenseBg,
                        sublabelColor = financeColors.expense,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        label = "Savings rate",
                        value = "${"%.1f".format(snap.savingsRatePercent)}%",
                        icon = Icons.Default.Percent,
                        tint = if (snap.savingsRatePercent >= 20.0) financeColors.income else financeColors.warning,
                        tintBg = if (snap.savingsRatePercent >= 20.0) financeColors.incomeBg else financeColors.warningBg,
                        subtext = "Target ≥ 20%",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    KpiMetricCard(
                        label = "Net worth",
                        value = Formatters.formatCompactMoney(snap.netWorth, currency),
                        icon = Icons.Default.AccountBalanceWallet,
                        tint = MaterialTheme.colorScheme.primary,
                        tintBg = MaterialTheme.colorScheme.primaryContainer,
                        subtext = "Assets − Liabilities",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }

        // Net Cash Flow Trend Line Chart Card
        item {
            val activeSurplus = latestCashFlow?.netSavings ?: snap.monthlySavings
            val activeMonthLabel = latestCashFlow?.let { Formatters.formatMonthLabel(it.monthKey) }
                ?: state.dateFilter.label

            LedgerlyCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Net cash flow trend",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Monthly net surplus trajectory",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = activeMonthLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = Formatters.formatMoney(activeSurplus, currency),
                            style = MonoTextStyles.rowAmount,
                            color = if (activeSurplus >= 0) financeColors.income else financeColors.expense
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                TrendLineChart(
                    points = cashFlowPoints,
                    lineColor = financeColors.transfer,
                    currencyCode = currency
                )

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(thickness = 0.7.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Savings rate",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${"%.1f".format(snap.savingsRatePercent)}%",
                        style = MonoTextStyles.rowAmount,
                        color = when {
                            snap.savingsRatePercent >= 20.0 -> financeColors.income
                            snap.savingsRatePercent >= 0.0 -> financeColors.warning
                            else -> financeColors.expense
                        }
                    )
                }
            }
        }

        // Top Spending Categories Breakdown List (outside header + single hairline-divided card)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Top spending categories",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = Formatters.formatMoney(snap.totalExpenses, currency),
                        style = MonoTextStyles.smallNumber,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                LedgerlyCard(contentPadding = PaddingValues(0.dp)) {
                    if (snap.topSpendingCategories.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No expenses recorded for this period",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        snap.topSpendingCategories.forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryIconBadge(
                                    iconKey = item.category.iconKey,
                                    colorHex = item.category.colorHex,
                                    sizeDp = 40
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.category.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${"%.1f".format(item.percentage)}% of spend · ${item.transactionCount} txns",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = Formatters.formatMoney(item.amount, currency),
                                    style = MonoTextStyles.rowAmount,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (idx < snap.topSpendingCategories.lastIndex) {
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

        // Category Expense Donut Breakdown
        item {
            LedgerlyCard {
                SectionHeader(
                    title = "Category expense breakdown",
                    subtitle = state.dateFilter.label
                )
                Spacer(Modifier.height(12.dp))
                InteractiveDonutChart(
                    slices = expenseSlices,
                    totalLabel = "Total spend",
                    currencyCode = currency
                )
            }
        }

        // Income vs Expenses Analysis
        item {
            LedgerlyCard {
                SectionHeader(
                    title = "Income vs expenses analysis",
                    subtitle = "Interactive 6-month side-by-side comparison"
                )
                Spacer(Modifier.height(12.dp))
                IncomeExpenseBarChart(points = snap.monthlySeries, currencyCode = currency)
            }
        }

        // Net Worth Growth Chart
        item {
            LedgerlyCard {
                SectionHeader(
                    title = "Net worth growth",
                    subtitle = "Cumulative wealth trajectory"
                )
                Spacer(Modifier.height(12.dp))
                TrendLineChart(
                    points = netWorthPoints,
                    lineColor = MaterialTheme.colorScheme.primary,
                    currencyCode = currency
                )
            }
        }

        // Spending Trends Chart
        item {
            LedgerlyCard {
                SectionHeader(
                    title = "Spending trends",
                    subtitle = "Monthly outflow trajectory"
                )
                Spacer(Modifier.height(12.dp))
                TrendLineChart(
                    points = spendingPoints,
                    lineColor = financeColors.expense,
                    currencyCode = currency
                )
            }
        }

        // Account-Wise Analysis
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = "Account-wise analysis",
                    subtitle = "Cash flow & balance distribution across accounts",
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                LedgerlyCard(contentPadding = PaddingValues(0.dp)) {
                    if (snap.accountSummaries.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No accounts added yet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        snap.accountSummaries.forEachIndexed { idx, acc ->
                            val tint = Color(acc.account.colorHex)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tint.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = iconForAccountType(acc.account.accountType),
                                        contentDescription = acc.account.name,
                                        tint = tint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = acc.account.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "In ${Formatters.formatCompactMoney(acc.totalIncome, acc.account.currency)} · Out ${Formatters.formatCompactMoney(acc.totalExpense, acc.account.currency)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = Formatters.formatMoney(acc.currentBalance, acc.account.currency),
                                    style = MonoTextStyles.rowAmount,
                                    color = if (acc.currentBalance < 0) financeColors.expense else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (idx < snap.accountSummaries.lastIndex) {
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

        // Annual Financial Reports
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = "Annual financial report",
                    subtitle = "Year-by-year income, expenses, and savings rate",
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                LedgerlyCard(contentPadding = PaddingValues(0.dp)) {
                    if (snap.annualReport.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No annual transactions recorded yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        snap.annualReport.forEachIndexed { idx, row ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("FY ${row.year}", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${"%.1f".format(row.savingsRate)}% savings rate",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (row.savings >= 0) financeColors.income else financeColors.expense,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("Income", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(Formatters.formatCompactMoney(row.income, currency), style = MonoTextStyles.smallNumber, color = financeColors.income)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Expenses", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(Formatters.formatCompactMoney(row.expense, currency), style = MonoTextStyles.smallNumber, color = financeColors.expense)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Net savings", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(Formatters.formatCompactMoney(row.savings, currency), style = MonoTextStyles.smallNumber)
                                    }
                                }
                            }
                            if (idx < snap.annualReport.lastIndex) {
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
}

@Composable
private fun AnalyticsFlowKpiCard(
    label: String,
    amount: String,
    sublabel: String,
    icon: ImageVector,
    tint: Color,
    tintBg: Color,
    sublabelColor: Color,
    modifier: Modifier = Modifier
) {
    LedgerlyCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(tintBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = amount,
            style = MonoTextStyles.kpiAmount,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = sublabel,
            style = MaterialTheme.typography.labelSmall,
            color = sublabelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
