package com.example.domain

import com.example.data.*
import java.util.Calendar
import kotlin.math.ceil
import kotlin.math.max

data class AccountSummary(
    val account: AccountEntity,
    val currentBalance: Double,
    val totalIncome: Double,
    val totalExpense: Double,
    val transactionCount: Int
)

data class CategoryBreakdown(
    val category: CategoryEntity,
    val amount: Double,
    val percentage: Double,
    val transactionCount: Int
)

data class BudgetStatus(
    val budget: BudgetEntity,
    val category: CategoryEntity?,
    val actualSpent: Double,
    val remaining: Double,
    val utilizationPercent: Double,
    val isOverBudget: Boolean,
    val previousMonthSpent: Double
)

data class MonthlyCashFlowPoint(
    val monthKey: String,
    val shortLabel: String,
    val income: Double,
    val expense: Double,
    val netSavings: Double,
    val cumulativeNetWorth: Double
)

data class AnnualSummaryRow(
    val year: String,
    val income: Double,
    val expense: Double,
    val savings: Double,
    val savingsRate: Double
)

data class AssetAllocationSlice(
    val type: InvestmentType,
    val currentValue: Double,
    val percentage: Double,
    val colorHex: Long
)

data class FinanceNotification(
    val id: String,
    val title: String,
    val message: String,
    val severity: NotificationSeverity,
    val targetModule: String
)

enum class NotificationSeverity { INFO, WARNING, ALERT, SUCCESS }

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
    val assetAllocation: List<AssetAllocationSlice>,
    val upcomingBills: List<BillEntity>,
    val notifications: List<FinanceNotification>
)

object FinancialCalculator {

    private val assetColors = mapOf(
        InvestmentType.MUTUAL_FUNDS to 0xFF057A55L,
        InvestmentType.STOCKS to 0xFF2563EBL,
        InvestmentType.ETFS to 0xFF0D9488L,
        InvestmentType.FIXED_DEPOSITS to 0xFF0284C7L,
        InvestmentType.BONDS to 0xFF7C3AEDL,
        InvestmentType.GOLD to 0xFFD97706L,
        InvestmentType.CRYPTO to 0xFFE11D48L,
        InvestmentType.OTHER to 0xFF64748BL
    )

    fun dateRangeBounds(filter: DateRangeFilter): Pair<Long, Long> {
        val now = Calendar.getInstance()
        val end = now.timeInMillis
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return when (filter) {
            DateRangeFilter.THIS_MONTH -> {
                start.set(Calendar.DAY_OF_MONTH, 1)
                start.timeInMillis to end
            }
            DateRangeFilter.LAST_MONTH -> {
                start.add(Calendar.MONTH, -1)
                start.set(Calendar.DAY_OF_MONTH, 1)
                val endCal = (start.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                    set(Calendar.HOUR_OF_DAY, 23)
                    set(Calendar.MINUTE, 59)
                    set(Calendar.SECOND, 59)
                }
                start.timeInMillis to endCal.timeInMillis
            }
            DateRangeFilter.THIS_QUARTER -> {
                val currentMonth = start.get(Calendar.MONTH)
                val quarterStartMonth = (currentMonth / 3) * 3
                start.set(Calendar.MONTH, quarterStartMonth)
                start.set(Calendar.DAY_OF_MONTH, 1)
                start.timeInMillis to end
            }
            DateRangeFilter.THIS_YEAR -> {
                start.set(Calendar.MONTH, Calendar.JANUARY)
                start.set(Calendar.DAY_OF_MONTH, 1)
                start.timeInMillis to end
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
        selectedBudgetMonth: String,
        settings: UserSettings
    ): FinancialSnapshot {
        val (rangeStart, rangeEnd) = dateRangeBounds(dateFilter)
        val rangeTxs = transactions.filter { it.dateMillis in rangeStart..rangeEnd }
        val categoryMap = categories.associateBy { it.id }

        // 1. Account balances (all-time accounting consistency)
        val accountSummaries = accounts.map { acc ->
            var balance = acc.openingBalance
            var accIncome = 0.0
            var accExpense = 0.0
            var txCount = 0

            transactions.forEach { tx ->
                when (tx.txType) {
                    TransactionType.INCOME -> if (tx.accountId == acc.id) {
                        balance += tx.amount
                        txCount++
                        if (tx.dateMillis in rangeStart..rangeEnd) accIncome += tx.amount
                    }
                    TransactionType.EXPENSE -> if (tx.accountId == acc.id) {
                        balance -= tx.amount
                        txCount++
                        if (tx.dateMillis in rangeStart..rangeEnd) accExpense += tx.amount
                    }
                    TransactionType.TRANSFER -> {
                        if (tx.accountId == acc.id) {
                            balance -= tx.amount
                            txCount++
                        }
                        if (tx.toAccountId == acc.id) {
                            balance += tx.amount
                            txCount++
                        }
                    }
                }
            }
            // Linked goal funding deductions (not counted as regular expenses)
            goalContributions.forEach { gc ->
                if (gc.accountId == acc.id) balance -= gc.amount
            }
            // Linked debt EMI payments (not counted as regular expenses)
            debtPayments.forEach { dp ->
                if (dp.accountId == acc.id) balance -= dp.amount
            }
            // Linked investment buys & sells (tracked separately from regular expenses)
            investmentLogs.forEach { il ->
                if (il.accountId == acc.id) {
                    when (il.action) {
                        InvestmentAction.BUY -> balance -= il.totalAmount
                        InvestmentAction.SELL -> balance += il.totalAmount
                        InvestmentAction.VALUE_UPDATE -> Unit
                    }
                }
            }
            AccountSummary(
                account = acc,
                currentBalance = balance,
                totalIncome = accIncome,
                totalExpense = accExpense,
                transactionCount = txCount
            )
        }

        val totalLiquidAssets = accountSummaries.filter { it.currentBalance > 0 }.sumOf { it.currentBalance }
        val totalCreditCardDebt = accountSummaries.filter { it.currentBalance < 0 }.sumOf { -it.currentBalance }
        val totalBalance = accountSummaries.sumOf { it.currentBalance }

        // 2. Period Income, Expenses & Savings (excluding transfers)
        val totalIncome = rangeTxs.filter { it.txType == TransactionType.INCOME }.sumOf { it.amount }
        val totalExpenses = rangeTxs.filter { it.txType == TransactionType.EXPENSE }.sumOf { it.amount }
        val monthlySavings = totalIncome - totalExpenses
        val savingsRate = if (totalIncome > 0.0) (monthlySavings / totalIncome) * 100.0 else 0.0

        // 3. Debts & Investments
        val totalOutstandingDebt = debts.sumOf { it.outstandingBalance }
        val totalOriginalDebt = debts.sumOf { it.originalAmount }
        val debtRepaidPercent = if (totalOriginalDebt > 0.0) {
            ((totalOriginalDebt - totalOutstandingDebt) / totalOriginalDebt * 100.0).coerceIn(0.0, 100.0)
        } else 100.0

        val totalInvested = investments.sumOf { it.totalInvested }
        val totalInvestmentValue = investments.sumOf { it.currentValue }
        val totalInvestmentPnL = totalInvestmentValue - totalInvested
        val totalInvestmentRoi = if (totalInvested > 0.0) (totalInvestmentPnL / totalInvested) * 100.0 else 0.0

        // 4. Net Worth = Total Assets - Total Liabilities
        val netWorth = totalBalance + totalInvestmentValue - totalOutstandingDebt

        // 5. Expense Breakdown & Category Totals
        val expenseTxsInRange = rangeTxs.filter { it.txType == TransactionType.EXPENSE }
        val expByCat = expenseTxsInRange.groupBy { it.categoryId }
        val expenseBreakdown = expByCat.mapNotNull { (catId, list) ->
            val cat = categoryMap[catId] ?: return@mapNotNull null
            val sum = list.sumOf { it.amount }
            val pct = if (totalExpenses > 0.0) (sum / totalExpenses) * 100.0 else 0.0
            CategoryBreakdown(cat, sum, pct, list.size)
        }.sortedByDescending { it.amount }

        val categoryTotals = transactions
            .filter { it.txType != TransactionType.TRANSFER && it.categoryId.isNotEmpty() }
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amount } to list.size }

        // 6. Monthly 6-Month Cash Flow & Net Worth Trajectory
        val monthKeys = (5 downTo 0).map { offset ->
            val c = Calendar.getInstance()
            c.add(Calendar.MONTH, -offset)
            "%04d-%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1)
        }
        val monthShortLabels = (5 downTo 0).map { offset ->
            val c = Calendar.getInstance()
            c.add(Calendar.MONTH, -offset)
            java.text.SimpleDateFormat("MMM", java.util.Locale.US).format(c.time)
        }

        val monthlyFlowRaw = monthKeys.mapIndexed { idx, mk ->
            val mTxs = transactions.filter { Formatters.monthKeyFromMillis(it.dateMillis) == mk }
            val inc = mTxs.filter { it.txType == TransactionType.INCOME }.sumOf { it.amount }
            val exp = mTxs.filter { it.txType == TransactionType.EXPENSE }.sumOf { it.amount }
            Triple(monthShortLabels[idx], inc, exp)
        }
        // Derive net worth timeline backward from current net worth for smooth accuracy
        val cumulativeNW = DoubleArray(monthKeys.size)
        var runningNw = netWorth
        for (i in monthKeys.indices.reversed()) {
            cumulativeNW[i] = runningNw
            val netMonth = monthlyFlowRaw[i].second - monthlyFlowRaw[i].third
            runningNw -= netMonth
        }
        val monthlySeries = monthKeys.mapIndexed { idx, mk ->
            val (label, inc, exp) = monthlyFlowRaw[idx]
            MonthlyCashFlowPoint(
                monthKey = mk,
                shortLabel = label,
                income = inc,
                expense = exp,
                netSavings = inc - exp,
                cumulativeNetWorth = cumulativeNW[idx]
            )
        }

        // 7. Annual Financial Report
        val annualReport = transactions
            .filter { it.txType != TransactionType.TRANSFER }
            .groupBy { Formatters.yearKeyFromMillis(it.dateMillis) }
            .map { (year, list) ->
                val inc = list.filter { it.txType == TransactionType.INCOME }.sumOf { it.amount }
                val exp = list.filter { it.txType == TransactionType.EXPENSE }.sumOf { it.amount }
                val sav = inc - exp
                val rate = if (inc > 0.0) (sav / inc) * 100.0 else 0.0
                AnnualSummaryRow(year, inc, exp, sav, rate)
            }
            .sortedByDescending { it.year }

        // 8. Budgets (actual spending strictly from EXPENSE transactions)
        val prevMonthKey = Formatters.previousMonthKey(selectedBudgetMonth)
        val budgetStatuses = budgets.map { bud ->
            val actual = transactions.filter { tx ->
                tx.txType == TransactionType.EXPENSE &&
                    tx.categoryId == bud.categoryId &&
                    if (bud.budgetPeriod == BudgetPeriod.MONTHLY) {
                        Formatters.monthKeyFromMillis(tx.dateMillis) == bud.monthKey
                    } else {
                        Formatters.yearKeyFromMillis(tx.dateMillis) == bud.monthKey
                    }
            }.sumOf { it.amount }

            val prevActual = if (bud.budgetPeriod == BudgetPeriod.MONTHLY) {
                transactions.filter { tx ->
                    tx.txType == TransactionType.EXPENSE &&
                        tx.categoryId == bud.categoryId &&
                        Formatters.monthKeyFromMillis(tx.dateMillis) == Formatters.previousMonthKey(bud.monthKey)
                }.sumOf { it.amount }
            } else 0.0

            val remaining = bud.limitAmount - actual
            val util = if (bud.limitAmount > 0.0) (actual / bud.limitAmount) * 100.0 else 0.0
            BudgetStatus(
                budget = bud,
                category = categoryMap[bud.categoryId],
                actualSpent = actual,
                remaining = remaining,
                utilizationPercent = util,
                isOverBudget = actual > bud.limitAmount,
                previousMonthSpent = prevActual
            )
        }

        // 9. Investment Allocation
        val assetAllocation = investments
            .groupBy { it.investmentType }
            .map { (type, list) ->
                val value = list.sumOf { it.currentValue }
                val pct = if (totalInvestmentValue > 0.0) (value / totalInvestmentValue) * 100.0 else 0.0
                AssetAllocationSlice(type, value, pct, assetColors[type] ?: 0xFF057A55L)
            }
            .sortedByDescending { it.currentValue }

        // 10. Upcoming Bills & Notifications
        val upcomingBills = bills.filter { !it.isPaid }.sortedBy { it.dueDateMillis }
        val notifications = mutableListOf<FinanceNotification>()
        val currMonth = Formatters.currentMonthKey()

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
