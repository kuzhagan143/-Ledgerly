package com.example.domain

import androidx.compose.runtime.Immutable
import com.example.data.*
import java.util.Calendar
import kotlin.math.ceil
import kotlin.math.max

@Immutable
data class AccountSummary(
    val account: AccountEntity,
    val currentBalance: Double,
    val totalIncome: Double,
    val totalExpense: Double,
    val transactionCount: Int
)

@Immutable
data class CategoryBreakdown(
    val category: CategoryEntity,
    val amount: Double,
    val percentage: Double,
    val transactionCount: Int
)

@Immutable
data class BudgetStatus(
    val budget: BudgetEntity,
    val category: CategoryEntity?,
    val actualSpent: Double,
    val remaining: Double,
    val utilizationPercent: Double,
    val isOverBudget: Boolean,
    val previousMonthSpent: Double
)

@Immutable
data class MonthlyCashFlowPoint(
    val monthKey: String,
    val shortLabel: String,
    val income: Double,
    val expense: Double,
    val netSavings: Double,
    val cumulativeNetWorth: Double
)

@Immutable
data class AnnualSummaryRow(
    val year: String,
    val income: Double,
    val expense: Double,
    val savings: Double,
    val savingsRate: Double
)

@Immutable
data class AssetAllocationSlice(
    val type: InvestmentType,
    val currentValue: Double,
    val percentage: Double,
    val colorHex: Long
)

@Immutable
data class FinanceNotification(
    val id: String,
    val title: String,
    val message: String,
    val severity: NotificationSeverity,
    val targetModule: String
)

enum class NotificationSeverity { INFO, WARNING, ALERT, SUCCESS }

@Immutable
data class FinancialSnapshot(
    val accountSummaries: List<AccountSummary>,
    val totalBalance: Double,
    val totalLiquidAssets: Double,
    val totalCreditCardDebt: Double,
    val totalIncome: Double,
    val totalExpenses: Double,
    val monthlySavings: Double,
    val savingsRatePercent: Double,
    val netWorth: Double,
    val totalOutstandingDebt: Double,
    val totalOriginalDebt: Double,
    val debtRepaidPercent: Double,
    val totalInvested: Double,
    val totalInvestmentValue: Double,
    val totalInvestmentPnL: Double,
    val totalInvestmentRoiPercent: Double,
    val expenseBreakdown: List<CategoryBreakdown>,
    val topSpendingCategories: List<CategoryBreakdown>,
    val categoryTotals: Map<String, Pair<Double, Int>>,
    val monthlySeries: List<MonthlyCashFlowPoint>,
    val annualReport: List<AnnualSummaryRow>,
    val budgetStatuses: List<BudgetStatus>,
    val overBudgetCount: Int,
    val assetAllocation: List<AssetAllocationSlice>,
    val upcomingBills: List<BillEntity>,
    val notifications: List<FinanceNotification>
) {
    companion object {
        val EMPTY = FinancialSnapshot(
            accountSummaries = emptyList(),
            totalBalance = 0.0,
            totalLiquidAssets = 0.0,
            totalCreditCardDebt = 0.0,
            totalIncome = 0.0,
            totalExpenses = 0.0,
            monthlySavings = 0.0,
            savingsRatePercent = 0.0,
            netWorth = 0.0,
            totalOutstandingDebt = 0.0,
            totalOriginalDebt = 0.0,
            debtRepaidPercent = 100.0,
            totalInvested = 0.0,
            totalInvestmentValue = 0.0,
            totalInvestmentPnL = 0.0,
            totalInvestmentRoiPercent = 0.0,
            expenseBreakdown = emptyList(),
            topSpendingCategories = emptyList(),
            categoryTotals = emptyMap(),
            monthlySeries = emptyList(),
            annualReport = emptyList(),
            budgetStatuses = emptyList(),
            overBudgetCount = 0,
            assetAllocation = emptyList(),
            upcomingBills = emptyList(),
            notifications = emptyList()
        )
    }
}

object FinancialCalculator {

    private class AccountAccumulator(val account: AccountEntity) {
        var balance: Double = account.openingBalance
        var income: Double = 0.0
        var expense: Double = 0.0
        var txCount: Int = 0
    }

    private class CategoryAccumulator {
        var amount: Double = 0.0
        var count: Int = 0
    }

    private data class CatPeriodKey(val categoryId: String, val periodKey: String)

    private val assetColors = mapOf(
        InvestmentType.MUTUAL_FUNDS to 0xFF0C5E44L,
        InvestmentType.STOCKS to 0xFF1D5B8CL,
        InvestmentType.ETFS to 0xFF0E7490L,
        InvestmentType.FIXED_DEPOSITS to 0xFF0284C7L,
        InvestmentType.BONDS to 0xFFB45309L,
        InvestmentType.GOLD to 0xFFD97706L,
        InvestmentType.CRYPTO to 0xFFC8333AL,
        InvestmentType.OTHER to 0xFF5C6560L
    )

    fun dateRangeBounds(filter: DateRangeFilter): Pair<Long, Long> {
        if (filter == DateRangeFilter.ALL_TIME) return 0L to Long.MAX_VALUE
        val cal = Calendar.getInstance()
        val end = cal.timeInMillis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        return when (filter) {
            DateRangeFilter.THIS_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.timeInMillis to end
            }
            DateRangeFilter.LAST_MONTH -> {
                cal.add(Calendar.MONTH, -1)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val startMs = cal.timeInMillis
                cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                startMs to cal.timeInMillis
            }
            DateRangeFilter.THIS_QUARTER -> {
                val currentMonth = cal.get(Calendar.MONTH)
                val quarterStartMonth = (currentMonth / 3) * 3
                cal.set(Calendar.MONTH, quarterStartMonth)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.timeInMillis to end
            }
            DateRangeFilter.THIS_YEAR -> {
                cal.set(Calendar.MONTH, Calendar.JANUARY)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.timeInMillis to end
            }
            DateRangeFilter.ALL_TIME -> 0L to Long.MAX_VALUE
        }
    }

    fun calculate(
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        bills: List<BillEntity>,
        budgets: List<BudgetEntity>,
        goals: List<GoalEntity>,
        goalContributions: List<GoalContributionEntity>,
        debts: List<DebtEntity>,
        debtPayments: List<DebtPaymentEntity>,
        investments: List<InvestmentEntity>,
        investmentLogs: List<InvestmentLogEntity>,
        dateFilter: DateRangeFilter,
        @Suppress("UNUSED_PARAMETER") selectedBudgetMonth: String,
        settings: UserSettings
    ): FinancialSnapshot {
        val (rangeStart, rangeEnd) = dateRangeBounds(dateFilter)
        val categoryMap = categories.associateBy { it.id }

        // Single-pass accumulators across accounts, period summaries, categories, and monthly/annual buckets
        val accMap = HashMap<String, AccountAccumulator>(accounts.size * 2 + 1)
        val accList = ArrayList<AccountAccumulator>(accounts.size)
        for (acc in accounts) {
            val accumulator = AccountAccumulator(acc)
            accMap[acc.id] = accumulator
            accList.add(accumulator)
        }

        var totalIncome = 0.0
        var totalExpenses = 0.0
        val rangeExpenseByCat = HashMap<String, CategoryAccumulator>()
        val allTimeCategoryTotals = HashMap<String, CategoryAccumulator>()
        val monthlyIncome = HashMap<String, Double>()
        val monthlyExpense = HashMap<String, Double>()
        val yearlyIncome = HashMap<String, Double>()
        val yearlyExpense = HashMap<String, Double>()
        val catMonthlyExpense = HashMap<CatPeriodKey, Double>()
        val catYearlyExpense = HashMap<CatPeriodKey, Double>()

        for (tx in transactions) {
            val type = tx.txType
            val inRange = tx.dateMillis in rangeStart..rangeEnd
            val monthKey = Formatters.monthKeyFromMillis(tx.dateMillis)
            val yearKey = monthKey.substring(0, 4)

            when (type) {
                TransactionType.INCOME -> {
                    accMap[tx.accountId]?.let { acc ->
                        acc.balance += tx.amount
                        acc.txCount++
                        if (inRange) acc.income += tx.amount
                    }
                    if (inRange) totalIncome += tx.amount
                    monthlyIncome[monthKey] = (monthlyIncome[monthKey] ?: 0.0) + tx.amount
                    yearlyIncome[yearKey] = (yearlyIncome[yearKey] ?: 0.0) + tx.amount
                    if (tx.categoryId.isNotEmpty()) {
                        val ca = allTimeCategoryTotals.getOrPut(tx.categoryId) { CategoryAccumulator() }
                        ca.amount += tx.amount
                        ca.count++
                    }
                }
                TransactionType.EXPENSE -> {
                    accMap[tx.accountId]?.let { acc ->
                        acc.balance -= tx.amount
                        acc.txCount++
                        if (inRange) acc.expense += tx.amount
                    }
                    if (inRange) {
                        totalExpenses += tx.amount
                        val rca = rangeExpenseByCat.getOrPut(tx.categoryId) { CategoryAccumulator() }
                        rca.amount += tx.amount
                        rca.count++
                    }
                    monthlyExpense[monthKey] = (monthlyExpense[monthKey] ?: 0.0) + tx.amount
                    yearlyExpense[yearKey] = (yearlyExpense[yearKey] ?: 0.0) + tx.amount
                    if (tx.categoryId.isNotEmpty()) {
                        val ca = allTimeCategoryTotals.getOrPut(tx.categoryId) { CategoryAccumulator() }
                        ca.amount += tx.amount
                        ca.count++
                        val mKey = CatPeriodKey(tx.categoryId, monthKey)
                        catMonthlyExpense[mKey] = (catMonthlyExpense[mKey] ?: 0.0) + tx.amount
                        val yKey = CatPeriodKey(tx.categoryId, yearKey)
                        catYearlyExpense[yKey] = (catYearlyExpense[yKey] ?: 0.0) + tx.amount
                    }
                }
                TransactionType.TRANSFER -> {
                    accMap[tx.accountId]?.let { acc ->
                        acc.balance -= tx.amount
                        acc.txCount++
                    }
                    if (tx.toAccountId.isNotEmpty()) {
                        accMap[tx.toAccountId]?.let { acc ->
                            acc.balance += tx.amount
                            acc.txCount++
                        }
                    }
                }
            }
        }

        for (gc in goalContributions) {
            if (gc.accountId.isNotEmpty()) {
                accMap[gc.accountId]?.let { it.balance -= gc.amount }
            }
        }
        for (dp in debtPayments) {
            if (dp.accountId.isNotEmpty()) {
                accMap[dp.accountId]?.let { it.balance -= dp.amount }
            }
        }
        for (il in investmentLogs) {
            if (il.accountId.isNotEmpty()) {
                accMap[il.accountId]?.let { acc ->
                    when (il.action) {
                        InvestmentAction.BUY -> acc.balance -= il.totalAmount
                        InvestmentAction.SELL -> acc.balance += il.totalAmount
                        InvestmentAction.VALUE_UPDATE -> Unit
                    }
                }
            }
        }

        var totalLiquidAssets = 0.0
        var totalCreditCardDebt = 0.0
        var totalBalance = 0.0
        val accountSummaries = accList.map { acc ->
            totalBalance += acc.balance
            if (acc.balance > 0) totalLiquidAssets += acc.balance
            else if (acc.balance < 0) totalCreditCardDebt += -acc.balance
            AccountSummary(
                account = acc.account,
                currentBalance = acc.balance,
                totalIncome = acc.income,
                totalExpense = acc.expense,
                transactionCount = acc.txCount
            )
        }

        val monthlySavings = totalIncome - totalExpenses
        val savingsRate = if (totalIncome > 0.0) (monthlySavings / totalIncome) * 100.0 else 0.0

        val totalOutstandingDebt = debts.sumOf { it.outstandingBalance }
        val totalOriginalDebt = debts.sumOf { it.originalAmount }
        val debtRepaidPercent = if (totalOriginalDebt > 0.0) {
            ((totalOriginalDebt - totalOutstandingDebt) / totalOriginalDebt * 100.0).coerceIn(0.0, 100.0)
        } else 100.0

        var totalInvested = 0.0
        var totalInvestmentValue = 0.0
        for (inv in investments) {
            totalInvested += inv.totalInvested
            totalInvestmentValue += inv.currentValue
        }
        val totalInvestmentPnL = totalInvestmentValue - totalInvested
        val totalInvestmentRoi = if (totalInvested > 0.0) (totalInvestmentPnL / totalInvested) * 100.0 else 0.0

        val netWorth = totalBalance + totalInvestmentValue - totalOutstandingDebt

        val expenseBreakdown = rangeExpenseByCat.entries.mapNotNull { (catId, ca) ->
            val cat = categoryMap[catId] ?: return@mapNotNull null
            val pct = if (totalExpenses > 0.0) (ca.amount / totalExpenses) * 100.0 else 0.0
            CategoryBreakdown(cat, ca.amount, pct, ca.count)
        }.sortedByDescending { it.amount }

        val categoryTotals = allTimeCategoryTotals.mapValues { (_, ca) -> ca.amount to ca.count }

        // Monthly 6-Month Cash Flow & Net Worth Trajectory using a single Calendar
        val monthKeys = ArrayList<String>(6)
        val monthShortLabels = ArrayList<String>(6)
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, -5)
        for (i in 0 until 6) {
            monthKeys.add(Formatters.buildMonthKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1))
            monthShortLabels.add(Formatters.formatShortMonth(cal.timeInMillis))
            cal.add(Calendar.MONTH, 1)
        }

        val cumulativeNW = DoubleArray(monthKeys.size)
        var runningNw = netWorth
        for (i in monthKeys.indices.reversed()) {
            cumulativeNW[i] = runningNw
            val mk = monthKeys[i]
            val netMonth = (monthlyIncome[mk] ?: 0.0) - (monthlyExpense[mk] ?: 0.0)
            runningNw -= netMonth
        }
        val monthlySeries = monthKeys.mapIndexed { idx, mk ->
            val inc = monthlyIncome[mk] ?: 0.0
            val exp = monthlyExpense[mk] ?: 0.0
            MonthlyCashFlowPoint(
                monthKey = mk,
                shortLabel = monthShortLabels[idx],
                income = inc,
                expense = exp,
                netSavings = inc - exp,
                cumulativeNetWorth = cumulativeNW[idx]
            )
        }

        val allYears = (yearlyIncome.keys + yearlyExpense.keys).sortedDescending()
        val annualReport = allYears.map { year ->
            val inc = yearlyIncome[year] ?: 0.0
            val exp = yearlyExpense[year] ?: 0.0
            val sav = inc - exp
            val rate = if (inc > 0.0) (sav / inc) * 100.0 else 0.0
            AnnualSummaryRow(year, inc, exp, sav, rate)
        }

        val currMonth = Formatters.currentMonthKey()
        var overBudgetCount = 0
        val budgetStatuses = budgets.map { bud ->
            val isMonthly = bud.budgetPeriod == BudgetPeriod.MONTHLY
            val actual = if (isMonthly) {
                catMonthlyExpense[CatPeriodKey(bud.categoryId, bud.monthKey)] ?: 0.0
            } else {
                catYearlyExpense[CatPeriodKey(bud.categoryId, bud.monthKey)] ?: 0.0
            }
            val prevActual = if (isMonthly) {
                catMonthlyExpense[CatPeriodKey(bud.categoryId, Formatters.previousMonthKey(bud.monthKey))] ?: 0.0
            } else 0.0

            val remaining = bud.limitAmount - actual
            val util = if (bud.limitAmount > 0.0) (actual / bud.limitAmount) * 100.0 else 0.0
            val isOver = actual > bud.limitAmount
            if (isOver && bud.monthKey == currMonth) overBudgetCount++

            BudgetStatus(
                budget = bud,
                category = categoryMap[bud.categoryId],
                actualSpent = actual,
                remaining = remaining,
                utilizationPercent = util,
                isOverBudget = isOver,
                previousMonthSpent = prevActual
            )
        }

        val assetAllocation = investments
            .groupBy { it.investmentType }
            .map { (type, list) ->
                val value = list.sumOf { it.currentValue }
                val pct = if (totalInvestmentValue > 0.0) (value / totalInvestmentValue) * 100.0 else 0.0
                AssetAllocationSlice(type, value, pct, assetColors[type] ?: 0xFF057A55L)
            }
            .sortedByDescending { it.currentValue }

        val upcomingBills = bills.filter { !it.isPaid }.sortedBy { it.dueDateMillis }
        val notifications = mutableListOf<FinanceNotification>()

        if (settings.overBudgetAlerts) {
            budgetStatuses
                .filter { it.budget.monthKey == currMonth && it.utilizationPercent >= 80.0 }
                .forEach { bs ->
                    val name = bs.category?.name ?: "Budget"
                    if (bs.isOverBudget) {
                        notifications += FinanceNotification(
                            id = "notif_over_${bs.budget.id}",
                            title = "$name Over Budget",
                            message = "Spent ${Formatters.formatMoney(bs.actualSpent, settings.currencyCode)} of ${Formatters.formatMoney(bs.budget.limitAmount, settings.currencyCode)} (${bs.utilizationPercent.toInt()}%)",
                            severity = NotificationSeverity.ALERT,
                            targetModule = "BUDGET"
                        )
                    } else {
                        notifications += FinanceNotification(
                            id = "notif_warn_${bs.budget.id}",
                            title = "$name Near Limit",
                            message = "${bs.utilizationPercent.toInt()}% of monthly limit used.",
                            severity = NotificationSeverity.WARNING,
                            targetModule = "BUDGET"
                        )
                    }
                }
        }
        if (settings.billReminders) {
            val nowMs = System.currentTimeMillis()
            val sevenDaysMs = 7L * 24 * 60 * 60 * 1000
            upcomingBills.filter { it.dueDateMillis - nowMs <= sevenDaysMs }.forEach { b ->
                val daysLeft = ceil((b.dueDateMillis - nowMs).toDouble() / (24 * 60 * 60 * 1000)).toInt()
                val timing = when {
                    daysLeft < 0 -> "Overdue by ${-daysLeft}d"
                    daysLeft == 0 -> "Due today"
                    else -> "Due in ${daysLeft}d"
                }
                notifications += FinanceNotification(
                    id = "notif_bill_${b.id}",
                    title = b.title,
                    message = "$timing • ${Formatters.formatMoney(b.amount, settings.currencyCode)}",
                    severity = if (daysLeft <= 1) NotificationSeverity.ALERT else NotificationSeverity.INFO,
                    targetModule = "DASHBOARD"
                )
            }
        }
        if (settings.goalMilestones) {
            goals.forEach { g ->
                val pct = if (g.targetAmount > 0) (g.savedAmount / g.targetAmount) * 100.0 else 0.0
                if (pct >= 75.0) {
                    notifications += FinanceNotification(
                        id = "notif_goal_${g.id}",
                        title = if (pct >= 100.0) "${g.name} Achieved!" else "${g.name} Milestone",
                        message = "${pct.toInt().coerceAtMost(100)}% saved towards your target.",
                        severity = NotificationSeverity.SUCCESS,
                        targetModule = "GOALS"
                    )
                }
            }
        }

        return FinancialSnapshot(
            accountSummaries = accountSummaries,
            totalBalance = totalBalance,
            totalLiquidAssets = totalLiquidAssets,
            totalCreditCardDebt = totalCreditCardDebt,
            totalIncome = totalIncome,
            totalExpenses = totalExpenses,
            monthlySavings = monthlySavings,
            savingsRatePercent = savingsRate,
            netWorth = netWorth,
            totalOutstandingDebt = totalOutstandingDebt,
            totalOriginalDebt = totalOriginalDebt,
            debtRepaidPercent = debtRepaidPercent,
            totalInvested = totalInvested,
            totalInvestmentValue = totalInvestmentValue,
            totalInvestmentPnL = totalInvestmentPnL,
            totalInvestmentRoiPercent = totalInvestmentRoi,
            expenseBreakdown = expenseBreakdown,
            topSpendingCategories = expenseBreakdown.take(5),
            categoryTotals = categoryTotals,
            monthlySeries = monthlySeries,
            annualReport = annualReport,
            budgetStatuses = budgetStatuses,
            overBudgetCount = overBudgetCount,
            assetAllocation = assetAllocation,
            upcomingBills = upcomingBills,
            notifications = notifications
        )
    }

    fun remainingInstallments(debt: DebtEntity): Int {
        if (debt.outstandingBalance <= 0.0 || debt.monthlyEmi <= 0.0) return 0
        return max(1, ceil(debt.outstandingBalance / debt.monthlyEmi).toInt())
    }
}
