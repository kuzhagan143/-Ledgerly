package com.example.data

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

enum class AccountType(val label: String, val isLiability: Boolean = false) {
    CASH("Cash"),
    SAVINGS("Savings Account"),
    CURRENT("Current Account"),
    BANK("Bank Account"),
    CREDIT_CARD("Credit Card", isLiability = true),
    WALLET("Wallet"),
    FIXED_DEPOSIT("Fixed Deposit"),
    OTHER("Other Account")
}

enum class CategoryType(val label: String) {
    EXPENSE("Expense"),
    INCOME("Income")
}

enum class TransactionType(val label: String) {
    INCOME("Income"),
    EXPENSE("Expense"),
    TRANSFER("Transfer")
}

enum class PaymentMethod(val label: String) {
    UPI("UPI"),
    BANK_TRANSFER("Bank Transfer"),
    DEBIT_CARD("Debit Card"),
    CREDIT_CARD("Credit Card"),
    CASH("Cash"),
    WALLET("Digital Wallet"),
    AUTO_DEBIT("Auto-Debit / ECS")
}

enum class BudgetPeriod(val label: String) {
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

enum class InvestmentType(val label: String) {
    STOCKS("Stocks"),
    MUTUAL_FUNDS("Mutual Funds"),
    ETFS("ETFs"),
    FIXED_DEPOSITS("Fixed Deposits"),
    BONDS("Bonds"),
    GOLD("Gold"),
    CRYPTO("Cryptocurrency"),
    OTHER("Other")
}

enum class InvestmentAction(val label: String) {
    BUY("Buy"),
    SELL("Sell"),
    VALUE_UPDATE("Value Update")
}

enum class LinkedEntityType {
    NONE, BILL, GOAL, DEBT, INVESTMENT
}

enum class ThemePreference(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System Default")
}

enum class AppThemePalette(val label: String, val tagline: String) {
    FOREST_PAPER("Forest & Warm Paper", "Emerald ink · Sans-serif"),
    WARM_LINEN("Warm Linen & Terracotta", "Terracotta ink · Serif headings")
}

enum class DateRangeFilter(val label: String) {
    THIS_MONTH("This Month"),
    LAST_MONTH("Last Month"),
    THIS_QUARTER("This Quarter"),
    THIS_YEAR("This Year"),
    ALL_TIME("All Time")
}

@Immutable
@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: String = AccountType.SAVINGS.name,
    val openingBalance: Double = 0.0,
    val currency: String = "INR",
    val institution: String = "",
    val colorHex: Long = 0xFF057A55,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val accountType: AccountType
        get() = AccountType.entries.firstOrNull { it.name == type } ?: AccountType.OTHER
}

@Immutable
@Entity(
    tableName = "categories",
    indices = [Index(value = ["type", "name"], name = "idx_categories_type_name")]
)
data class CategoryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: String = CategoryType.EXPENSE.name,
    val iconKey: String = "category",
    val colorHex: Long = 0xFF057A55,
    val subcategoriesCsv: String = "",
    val isDefault: Boolean = false
) {
    val categoryType: CategoryType
        get() = CategoryType.entries.firstOrNull { it.name == type } ?: CategoryType.EXPENSE

    val subcategories: List<String>
        get() = subcategoriesCsv.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
}

@Immutable
@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["dateMillis", "createdAt"], name = "idx_transactions_date_created"),
        Index(value = ["categoryId"], name = "idx_transactions_category_id"),
        Index(value = ["accountId"], name = "idx_transactions_account_id"),
        Index(value = ["toAccountId"], name = "idx_transactions_to_account_id")
    ]
)
data class TransactionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val type: String = TransactionType.EXPENSE.name,
    val amount: Double,
    val dateMillis: Long,
    val categoryId: String = "",
    val subcategory: String = "",
    val accountId: String,
    val toAccountId: String = "",
    val paymentMethod: String = PaymentMethod.UPI.name,
    val description: String = "",
    val notes: String = "",
    val linkedEntityType: String = LinkedEntityType.NONE.name,
    val linkedEntityId: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val txType: TransactionType
        get() = TransactionType.entries.firstOrNull { it.name == type } ?: TransactionType.EXPENSE

    val method: PaymentMethod
        get() = PaymentMethod.entries.firstOrNull { it.name == paymentMethod } ?: PaymentMethod.UPI

    val linkedType: LinkedEntityType
        get() = LinkedEntityType.entries.firstOrNull { it.name == linkedEntityType } ?: LinkedEntityType.NONE
}

@Immutable
@Entity(
    tableName = "bills",
    indices = [Index(value = ["dueDateMillis"], name = "idx_bills_due_date")]
)
data class BillEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val amount: Double,
    val dueDateMillis: Long,
    val categoryId: String,
    val accountId: String,
    val recurrence: String = "Monthly",
    val isPaid: Boolean = false
)

@Immutable
@Entity(
    tableName = "budgets",
    indices = [
        Index(value = ["monthKey"], name = "idx_budgets_month_key"),
        Index(value = ["categoryId"], name = "idx_budgets_category_id")
    ]
)
data class BudgetEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val categoryId: String,
    val limitAmount: Double,
    val period: String = BudgetPeriod.MONTHLY.name,
    val monthKey: String
) {
    val budgetPeriod: BudgetPeriod
        get() = BudgetPeriod.entries.firstOrNull { it.name == period } ?: BudgetPeriod.MONTHLY
}

@Immutable
@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val targetAmount: Double,
    val savedAmount: Double = 0.0,
    val targetDateMillis: Long,
    val iconKey: String = "savings",
    val colorHex: Long = 0xFF057A55,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(
    tableName = "goal_contributions",
    indices = [Index(value = ["goalId"], name = "idx_goal_contributions_goal_id")]
)
data class GoalContributionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val goalId: String,
    val amount: Double,
    val dateMillis: Long = System.currentTimeMillis(),
    val accountId: String = "",
    val note: String = ""
)

@Immutable
@Entity(tableName = "debts")
data class DebtEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val lender: String,
    val originalAmount: Double,
    val outstandingBalance: Double,
    val interestRate: Double,
    val monthlyEmi: Double,
    val startDateMillis: Long,
    val endDateMillis: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(
    tableName = "debt_payments",
    indices = [Index(value = ["debtId"], name = "idx_debt_payments_debt_id")]
)
data class DebtPaymentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val debtId: String,
    val amount: Double,
    val dateMillis: Long = System.currentTimeMillis(),
    val accountId: String = "",
    val note: String = ""
)

@Immutable
@Entity(tableName = "investments")
data class InvestmentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val assetType: String = InvestmentType.MUTUAL_FUNDS.name,
    val purchaseDateMillis: Long,
    val purchasePrice: Double,
    val units: Double,
    val currentUnitPrice: Double,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val investmentType: InvestmentType
        get() = InvestmentType.entries.firstOrNull { it.name == assetType } ?: InvestmentType.OTHER

    val totalInvested: Double get() = purchasePrice * units
    val currentValue: Double get() = currentUnitPrice * units
    val profitLoss: Double get() = currentValue - totalInvested
    val roiPercent: Double get() = if (totalInvested > 0.0) (profitLoss / totalInvested) * 100.0 else 0.0
}

@Immutable
@Entity(
    tableName = "investment_logs",
    indices = [Index(value = ["investmentId"], name = "idx_investment_logs_investment_id")]
)
data class InvestmentLogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val investmentId: String,
    val actionType: String = InvestmentAction.BUY.name,
    val units: Double,
    val pricePerUnit: Double,
    val totalAmount: Double,
    val dateMillis: Long = System.currentTimeMillis(),
    val accountId: String = "",
    val note: String = ""
) {
    val action: InvestmentAction
        get() = InvestmentAction.entries.firstOrNull { it.name == actionType } ?: InvestmentAction.BUY
}

@Immutable
data class UserSettings(
    val userName: String = "My Profile",
    val userEmail: String = "",
    val profilePhotoUri: String = "",
    val currencyCode: String = "INR",
    val dateFormat: String = "DD/MM/YYYY",
    val language: String = "English (India)",
    val themeMode: ThemePreference = ThemePreference.LIGHT,
    val themePalette: AppThemePalette = AppThemePalette.FOREST_PAPER,
    val overBudgetAlerts: Boolean = true,
    val billReminders: Boolean = true,
    val goalMilestones: Boolean = true,
    val pinEnabled: Boolean = false,
    val pinCode: String = "",
    val isSignedIn: Boolean = true
)
