package com.example

import com.example.data.*
import com.example.domain.FinancialCalculator
import com.example.domain.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialCalculatorTest {

    @Test
    fun accountingInvariants_areMathematicallyConsistent() {
        val now = System.currentTimeMillis()
        val currMonth = Formatters.currentMonthKey()

        val accounts = listOf(
            AccountEntity("a1", "HDFC Savings", AccountType.SAVINGS.name, openingBalance = 100000.0),
            AccountEntity("a2", "ICICI Card", AccountType.CREDIT_CARD.name, openingBalance = -10000.0)
        )
        val categories = listOf(
            CategoryEntity("c_sal", "Salary", CategoryType.INCOME.name),
            CategoryEntity("c_food", "Food", CategoryType.EXPENSE.name)
        )
        val transactions = listOf(
            // Income +50,000 -> a1 = 150,000
            TransactionEntity("t1", TransactionType.INCOME.name, 50000.0, now, "c_sal", "", "a1"),
            // Expense -12,000 -> a1 = 138,000
            TransactionEntity("t2", TransactionType.EXPENSE.name, 12000.0, now, "c_food", "", "a1"),
            // Transfer 8,000 from a1 to a2 -> a1 = 130,000, a2 = -2,000 (not income or expense)
            TransactionEntity("t3", TransactionType.TRANSFER.name, 8000.0, now, "", "", "a1", "a2")
        )
        val budgets = listOf(
            BudgetEntity("b1", "c_food", 10000.0, BudgetPeriod.MONTHLY.name, currMonth)
        )
        val debts = listOf(
            DebtEntity("d1", "Car Loan", "HDFC", 500000.0, 200000.0, 8.5, 15000.0, now, now)
        )
        val debtPayments = listOf(
            DebtPaymentEntity("dp1", "d1", 15000.0, now, "a1", "EMI") // a1 = 115,000
        )
        val investments = listOf(
            InvestmentEntity("i1", "Nifty 50", InvestmentType.MUTUAL_FUNDS.name, now, 100.0, 1000.0, 125.0) // invested 100k, value 125k
        )
        val invLogs = listOf(
            InvestmentLogEntity("il1", "i1", InvestmentAction.BUY.name, 100.0, 100.0, 10000.0, now, "a1") // a1 = 105,000
        )

        val snap = FinancialCalculator.calculate(
            accounts = accounts,
            categories = categories,
            transactions = transactions,
            bills = emptyList(),
            budgets = budgets,
            goals = emptyList(),
            goalContributions = emptyList(),
            debts = debts,
            debtPayments = debtPayments,
            investments = investments,
            investmentLogs = invLogs,
            dateFilter = DateRangeFilter.THIS_MONTH,
            selectedBudgetMonth = currMonth,
            settings = UserSettings()
        )

        val a1 = snap.accountSummaries.first { it.account.id == "a1" }
        val a2 = snap.accountSummaries.first { it.account.id == "a2" }

        assertEquals(105000.0, a1.currentBalance, 0.01)
        assertEquals(-2000.0, a2.currentBalance, 0.01)
        assertEquals(103000.0, snap.totalBalance, 0.01)

        // Transfers, debt payments, and investments do not pollute Income or Expenses
        assertEquals(50000.0, snap.totalIncome, 0.01)
        assertEquals(12000.0, snap.totalExpenses, 0.01)
        assertEquals(38000.0, snap.monthlySavings, 0.01)

        // Budget spending reflects only Food expense (12,000 > 10,000 -> over budget)
        val foodBudget = snap.budgetStatuses.first()
        assertEquals(12000.0, foodBudget.actualSpent, 0.01)
        assertTrue(foodBudget.isOverBudget)
        assertEquals(120.0, foodBudget.utilizationPercent, 0.01)

        // Net Worth = totalBalance (103,000) + investments (125,000) - debts (200,000) = 28,000
        assertEquals(28000.0, snap.netWorth, 0.01)
        assertEquals(25.0, snap.totalInvestmentRoiPercent, 0.01)
    }

    @Test
    fun inrFormatting_usesIndianNumbering() {
        assertEquals("₹1,24,500", Formatters.formatMoney(124500.0, "INR"))
        assertEquals("₹12,45,678", Formatters.formatMoney(1245678.0, "INR"))
        assertEquals("₹1,24,500.50", Formatters.formatMoney(124500.5, "INR", showDecimals = true))
        assertEquals("₹13.00", Formatters.formatMoney(12.999, "INR", showDecimals = true))
        assertEquals("₹1.25L", Formatters.formatCompactMoney(125000.0, "INR"))
        assertEquals("$1,245", Formatters.formatMoney(1245.0, "USD"))
        assertEquals("2026-12", Formatters.previousMonthKey("2027-01"))
        assertEquals("2026-02", Formatters.previousMonthKey("2026-03"))
    }

    @Test
    fun singlePassCalculator_handlesBudgetsGoalsAndOverBudgetCount() {
        val now = System.currentTimeMillis()
        val currMonth = Formatters.currentMonthKey()
        val prevMonth = Formatters.previousMonthKey(currMonth)
        val currYear = Formatters.yearKeyFromMillis(now)

        val cal = java.util.Calendar.getInstance().apply {
            timeInMillis = now
            add(java.util.Calendar.MONTH, -1)
        }
        val prevMonthMs = cal.timeInMillis

        val accounts = listOf(AccountEntity("a1", "Main", AccountType.SAVINGS.name, openingBalance = 50000.0))
        val categories = listOf(CategoryEntity("c_food", "Food", CategoryType.EXPENSE.name))
        val transactions = listOf(
            TransactionEntity("t1", TransactionType.EXPENSE.name, 4000.0, now, "c_food", "", "a1"),
            TransactionEntity("t2", TransactionType.EXPENSE.name, 2500.0, prevMonthMs, "c_food", "", "a1")
        )
        val budgets = listOf(
            BudgetEntity("b_m", "c_food", 3000.0, BudgetPeriod.MONTHLY.name, currMonth),
            BudgetEntity("b_y", "c_food", 50000.0, BudgetPeriod.YEARLY.name, currYear)
        )
        val goalContribs = listOf(
            GoalContributionEntity("gc1", "g1", 5000.0, now, "a1")
        )

        val snap = FinancialCalculator.calculate(
            accounts = accounts,
            categories = categories,
            transactions = transactions,
            bills = emptyList(),
            budgets = budgets,
            goals = emptyList(),
            goalContributions = goalContribs,
            debts = emptyList(),
            debtPayments = emptyList(),
            investments = emptyList(),
            investmentLogs = emptyList(),
            dateFilter = DateRangeFilter.ALL_TIME,
            selectedBudgetMonth = currMonth,
            settings = UserSettings()
        )

        assertEquals(38500.0, snap.totalBalance, 0.01)
        assertEquals(1, snap.overBudgetCount)
        val monthlyStatus = snap.budgetStatuses.first { it.budget.id == "b_m" }
        assertEquals(4000.0, monthlyStatus.actualSpent, 0.01)
        assertEquals(2500.0, monthlyStatus.previousMonthSpent, 0.01)
        assertTrue(monthlyStatus.isOverBudget)

        val yearlyStatus = snap.budgetStatuses.first { it.budget.id == "b_y" }
        val expectedYearly = if (Formatters.yearKeyFromMillis(prevMonthMs) == currYear) 6500.0 else 4000.0
        assertEquals(expectedYearly, yearlyStatus.actualSpent, 0.01)
        assertEquals(prevMonth, Formatters.monthKeyFromMillis(prevMonthMs))
    }
}
