package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("analytics_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Custom Date Range Filters
        item {
            CompactFilterPillStrip(
                items = DateRangeFilter.entries,
                selectedItem = state.dateFilter,
                label = { it.label },
                tagForItem = { "analytics_filter_${it.name.lowercase()}" },
                onSelect = onDateFilterChange
            )
        }

        // Analytics KPI Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        label = "Savings Rate",
                        value = "${"%.1f".format(snap.savingsRatePercent)}%",
                        icon = Icons.Default.Percent,
                        tint = if (snap.savingsRatePercent >= 20.0) financeColors.income else financeColors.warning,
                        tintBg = if (snap.savingsRatePercent >= 20.0) financeColors.incomeBg else financeColors.warningBg,
                        subtext = "Target ≥ 20%",
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        label = "Net Cash Flow",
                        value = Formatters.formatCompactMoney(snap.monthlySavings, currency),
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        tint = if (snap.monthlySavings >= 0) financeColors.income else financeColors.expense,
                        tintBg = if (snap.monthlySavings >= 0) financeColors.incomeBg else financeColors.expenseBg,
                        subtext = state.dateFilter.label,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        label = "Avg Monthly Spend",
                        value = Formatters.formatCompactMoney(avgMonthlyExpense, currency),
                        icon = Icons.AutoMirrored.Filled.ShowChart,
                        tint = financeColors.expense,
                        tintBg = financeColors.expenseBg,
                        subtext = "6-month average",
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        label = "Net Worth",
                        value = Formatters.formatCompactMoney(snap.netWorth, currency),
                        icon = Icons.Default.AccountBalanceWallet,
                        tint = MaterialTheme.colorScheme.primary,
                        tintBg = MaterialTheme.colorScheme.primaryContainer,
                        subtext = "Assets − Liabilities",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Income vs Expenses Analysis
        item {
            LedgerlyCard {
                SectionHeader(
                    title = "Income vs Expenses Analysis",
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
                    title = "Net Worth Growth",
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
                    title = "Spending Trends",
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

        // Monthly Cash Flow (Net Savings)
        item {
            LedgerlyCard {
                SectionHeader(
                    title = "Monthly Cash Flow",
                    subtitle = "Net monthly surplus after expenses"
                )
                Spacer(Modifier.height(12.dp))
                TrendLineChart(
                    points = cashFlowPoints,
                    lineColor = financeColors.transfer,
                    currencyCode = currency
                )
            }
        }

        // Category-Wise Breakdown & Top Spending Categories
        item {
            LedgerlyCard {
                SectionHeader(
                    title = "Category Expense Breakdown",
                    subtitle = state.dateFilter.label
                )
                Spacer(Modifier.height(12.dp))
                InteractiveDonutChart(
                    slices = expenseSlices,
                    totalLabel = "Total Spend",
                    currencyCode = currency
                )

                if (snap.topSpendingCategories.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(12.dp))
                    Text("Top Spending Categories", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        snap.topSpendingCategories.forEach { item ->
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${item.category.name} (${item.transactionCount} txns)", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "${Formatters.formatMoney(item.amount, currency)} (${"%.1f".format(item.percentage)}%)",
                                        style = MonoTextStyles.smallNumber,
                                        color = Color(item.category.colorHex)
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                AnimatedFinanceProgressBar(
                                    progress = (item.percentage / 100.0).toFloat(),
                                    color = Color(item.category.colorHex)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Account-Wise Analysis
        item {
            LedgerlyCard {
                SectionHeader(
                    title = "Account-Wise Analysis",
                    subtitle = "Cash flow & balance distribution across accounts"
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    snap.accountSummaries.forEach { acc ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(acc.account.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "In ${Formatters.formatCompactMoney(acc.totalIncome, acc.account.currency)} • Out ${Formatters.formatCompactMoney(acc.totalExpense, acc.account.currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                Formatters.formatMoney(acc.currentBalance, acc.account.currency),
                                style = MonoTextStyles.rowAmount,
                                color = if (acc.currentBalance < 0) financeColors.expense else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }

        // Annual Financial Reports
        item {
            LedgerlyCard {
                SectionHeader(
                    title = "Annual Financial Report",
                    subtitle = "Year-by-year income, expenses, and savings rate"
                )
                Spacer(Modifier.height(10.dp))
                if (snap.annualReport.isEmpty()) {
                    Text("No annual transactions recorded yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        snap.annualReport.forEach { row ->
                            Column(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("FY ${row.year}", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${"%.1f".format(row.savingsRate)}% savings rate",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (row.savings >= 0) financeColors.income else financeColors.expense,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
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
                                        Text("Net Savings", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(Formatters.formatCompactMoney(row.savings, currency), style = MonoTextStyles.smallNumber)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
