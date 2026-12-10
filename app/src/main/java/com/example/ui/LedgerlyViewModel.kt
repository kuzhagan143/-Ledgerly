package com.example.ui

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.domain.FinancialCalculator
import com.example.domain.FinancialSnapshot
import com.example.domain.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AppModule(val title: String, val breadcrumb: String) {
    DASHBOARD("Dashboard", "Overview"),
    TRANSACTIONS("Transactions", "Ledger"),
    ACCOUNTS("Accounts", "Balances & Transfers"),
    BUDGET("Budget", "Spending Limits"),
    ANALYTICS("Analytics", "Reports & Trends"),
    GOALS("Goals", "Savings Targets"),
    DEBTS("Debts", "Loans & EMIs"),
    INVESTMENTS("Investments", "Portfolio"),
    CATEGORIES("Categories", "Classification"),
    SETTINGS("Settings", "Preferences & Data")
}

@Immutable
data class LedgerlyUiState(
    val isLoading: Boolean = true,
    val currentModule: AppModule = AppModule.DASHBOARD,
    val dateFilter: DateRangeFilter = DateRangeFilter.THIS_MONTH,
    val selectedBudgetMonth: String = Formatters.currentMonthKey(),
    val settings: UserSettings = UserSettings(),
    val isPinUnlocked: Boolean = true,
    val accounts: List<AccountEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val bills: List<BillEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val goalContributions: List<GoalContributionEntity> = emptyList(),
    val debts: List<DebtEntity> = emptyList(),
    val debtPayments: List<DebtPaymentEntity> = emptyList(),
    val investments: List<InvestmentEntity> = emptyList(),
    val investmentLogs: List<InvestmentLogEntity> = emptyList(),
    val snapshot: FinancialSnapshot = FinancialSnapshot.EMPTY
)

class LedgerlyViewModel(application: Application) : AndroidViewModel(application) {
    private val db = LedgerlyDatabase.getInstance(application)
    private val prefs = PreferencesStore(application)
    private val repo = FinanceRepository(db.dao(), prefs)

    private val _currentModule = MutableStateFlow(AppModule.DASHBOARD)
    private val _dateFilter = MutableStateFlow(DateRangeFilter.THIS_MONTH)
    private val _selectedBudgetMonth = MutableStateFlow(Formatters.currentMonthKey())
    private val _isLoading = MutableStateFlow(true)
    private val _isPinUnlocked = MutableStateFlow(false)
    private var pinInitialized = false

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private data class CoreDataBundle(
        val accounts: List<AccountEntity>,
        val categories: List<CategoryEntity>,
        val transactions: List<TransactionEntity>,
        val bills: List<BillEntity>,
        val budgets: List<BudgetEntity>
    )

    private data class WealthDataBundle(
        val goals: List<GoalEntity>,
        val goalContributions: List<GoalContributionEntity>,
        val debts: List<DebtEntity>,
        val debtPayments: List<DebtPaymentEntity>,
        val investments: List<InvestmentEntity>,
        val investmentLogs: List<InvestmentLogEntity>
    )

    private data class ComputedSnapshotBundle(
        val core: CoreDataBundle,
        val wealth: WealthDataBundle,
        val settings: UserSettings,
        val dateFilter: DateRangeFilter,
        val selectedBudgetMonth: String,
        val snapshot: FinancialSnapshot
    )

    private val coreFlow = combine(
        repo.accounts,
        repo.categories,
        repo.transactions,
        repo.bills,
        repo.budgets
    ) { accs, cats, txs, bills, buds ->
        CoreDataBundle(accs, cats, txs, bills, buds)
    }

    private val wealthFlow = combine(
        repo.goals,
        repo.goalContributions,
        repo.debts,
        repo.debtPayments,
        combine(repo.investments, repo.investmentLogs) { invs, logs -> invs to logs }
    ) { goals, gcs, debts, dps, invPair ->
        WealthDataBundle(goals, gcs, debts, dps, invPair.first, invPair.second)
    }

    // Runs heavy financial aggregation on Dispatchers.Default and never re-runs on tab navigation
    private val computedDataFlow: Flow<ComputedSnapshotBundle> = combine(
        coreFlow,
        wealthFlow,
        repo.settings,
        _dateFilter,
        _selectedBudgetMonth
    ) { core, wealth, settings, filter, bMonth ->
        val snapshot = FinancialCalculator.calculate(
            accounts = core.accounts,
            categories = core.categories,
            transactions = core.transactions,
            bills = core.bills,
            budgets = core.budgets,
            goals = wealth.goals,
            goalContributions = wealth.goalContributions,
            debts = wealth.debts,
            debtPayments = wealth.debtPayments,
            investments = wealth.investments,
            investmentLogs = wealth.investmentLogs,
            dateFilter = filter,
            selectedBudgetMonth = bMonth,
            settings = settings
        )
        ComputedSnapshotBundle(core, wealth, settings, filter, bMonth, snapshot)
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<LedgerlyUiState> = combine(
        computedDataFlow,
        _currentModule,
        _isLoading,
        _isPinUnlocked
    ) { computed, mod, loading, unlocked ->
        val effectiveUnlocked = if (!computed.settings.pinEnabled || computed.settings.pinCode.isBlank()) true else unlocked
        LedgerlyUiState(
            isLoading = loading,
            currentModule = mod,
            dateFilter = computed.dateFilter,
            selectedBudgetMonth = computed.selectedBudgetMonth,
            settings = computed.settings,
            isPinUnlocked = effectiveUnlocked,
            accounts = computed.core.accounts,
            categories = computed.core.categories,
            transactions = computed.core.transactions,
            bills = computed.core.bills,
            budgets = computed.core.budgets,
            goals = computed.wealth.goals,
            goalContributions = computed.wealth.goalContributions,
            debts = computed.wealth.debts,
            debtPayments = computed.wealth.debtPayments,
            investments = computed.wealth.investments,
            investmentLogs = computed.wealth.investmentLogs,
            snapshot = computed.snapshot
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LedgerlyUiState()
    )

    init {
        viewModelScope.launch {
            repo.ensureInitialData()
            val settings = repo.settings.first()
            if (!pinInitialized) {
                _isPinUnlocked.value = !settings.pinEnabled || settings.pinCode.isBlank()
                pinInitialized = true
            }
            _isLoading.value = false
        }
    }

    private fun notify(msg: String) {
        _snackbarEvents.tryEmit(msg)
    }

    fun selectModule(module: AppModule) {
        _currentModule.value = module
    }

    fun setDateFilter(filter: DateRangeFilter) {
        _dateFilter.value = filter
    }

    fun setBudgetMonth(monthKey: String) {
        _selectedBudgetMonth.value = monthKey
    }

    fun unlockWithPin(pin: String): Boolean {
        val expected = uiState.value.settings.pinCode
        return if (pin == expected) {
            _isPinUnlocked.value = true
            true
        } else {
            false
        }
    }

    // Accounts
    fun saveAccount(account: AccountEntity) = viewModelScope.launch {
        repo.saveAccount(account)
        notify("Account \"${account.name}\" saved")
    }

    fun deleteAccount(id: String) = viewModelScope.launch {
        repo.deleteAccount(id)
        notify("Account deleted")
    }

    // Categories
    fun saveCategory(category: CategoryEntity) = viewModelScope.launch {
        repo.saveCategory(category)
        notify("Category \"${category.name}\" saved")
    }

    fun deleteCategory(id: String) = viewModelScope.launch {
        repo.deleteCategory(id)
        notify("Category deleted")
    }

    // Transactions
    fun saveTransaction(tx: TransactionEntity) = viewModelScope.launch {
        repo.saveTransaction(tx)
        notify(
            when (tx.txType) {
                TransactionType.INCOME -> "Income recorded"
                TransactionType.EXPENSE -> "Expense recorded"
                TransactionType.TRANSFER -> "Transfer completed"
            }
        )
    }

    fun deleteTransaction(id: String) = viewModelScope.launch {
        repo.deleteTransaction(id)
        notify("Transaction deleted")
    }

    // Bills
    fun saveBill(bill: BillEntity) = viewModelScope.launch {
        repo.saveBill(bill)
        notify("Bill \"${bill.title}\" saved")
    }

    fun payBill(bill: BillEntity) = viewModelScope.launch {
        repo.payBill(bill)
        notify("Paid ${bill.title} and recorded expense")
    }

    fun deleteBill(id: String) = viewModelScope.launch {
        repo.deleteBill(id)
        notify("Bill removed")
    }

    // Budgets
    fun saveBudget(budget: BudgetEntity) = viewModelScope.launch {
        repo.saveBudget(budget)
        notify("Budget saved")
    }

    fun deleteBudget(id: String) = viewModelScope.launch {
        repo.deleteBudget(id)
        notify("Budget deleted")
    }

    // Goals
    fun saveGoal(goal: GoalEntity) = viewModelScope.launch {
        repo.saveGoal(goal)
        notify("Goal \"${goal.name}\" saved")
    }

    fun deleteGoal(id: String) = viewModelScope.launch {
        repo.deleteGoal(id)
        notify("Goal deleted")
    }

    fun addGoalContribution(goal: GoalEntity, amount: Double, accountId: String, note: String) =
        viewModelScope.launch {
            repo.addGoalContribution(goal, amount, accountId, note)
            notify("Added ${Formatters.formatMoney(amount, uiState.value.settings.currencyCode)} to ${goal.name}")
        }

    // Debts
    fun saveDebt(debt: DebtEntity) = viewModelScope.launch {
        repo.saveDebt(debt)
        notify("Debt \"${debt.name}\" saved")
    }

    fun deleteDebt(id: String) = viewModelScope.launch {
        repo.deleteDebt(id)
        notify("Debt removed")
    }

    fun recordDebtPayment(debt: DebtEntity, amount: Double, accountId: String, note: String) =
        viewModelScope.launch {
            repo.recordDebtPayment(debt, amount, accountId, note)
            notify("Payment of ${Formatters.formatMoney(amount, uiState.value.settings.currencyCode)} recorded")
        }

    // Investments
    fun addInvestment(investment: InvestmentEntity, fundingAccountId: String) = viewModelScope.launch {
        repo.addInvestment(investment, fundingAccountId)
        notify("Investment \"${investment.name}\" added")
    }

    fun saveInvestment(investment: InvestmentEntity) = viewModelScope.launch {
        repo.saveInvestment(investment)
        notify("Investment updated")
    }

    fun deleteInvestment(id: String) = viewModelScope.launch {
        repo.deleteInvestment(id)
        notify("Investment removed")
    }

    fun updateInvestmentMarketPrice(investment: InvestmentEntity, newUnitPrice: Double, note: String) =
        viewModelScope.launch {
            repo.updateInvestmentMarketPrice(investment, newUnitPrice, note)
            notify("Updated market value for ${investment.name}")
        }

    fun tradeInvestment(
        investment: InvestmentEntity,
        action: InvestmentAction,
        unitsDelta: Double,
        pricePerUnit: Double,
        accountId: String,
        note: String
    ) = viewModelScope.launch {
        repo.tradeInvestment(investment, action, unitsDelta, pricePerUnit, accountId, note)
        notify("${action.label} order recorded for ${investment.name}")
    }

    // Settings & Profile
    fun updateSettings(message: String? = null, transform: (UserSettings) -> UserSettings) =
        viewModelScope.launch {
            repo.updateSettings(transform)
            if (message != null) notify(message)
        }

    fun signOut() = viewModelScope.launch {
        repo.updateSettings { it.copy(isSignedIn = false) }
        notify("Signed out of Ledgerly")
    }

    fun signIn(name: String, email: String) = viewModelScope.launch {
        repo.updateSettings {
            it.copy(
                userName = name.ifBlank { it.userName },
                userEmail = email.ifBlank { it.userEmail },
                isSignedIn = true
            )
        }
        _isPinUnlocked.value = true
        notify("Welcome back, ${name.ifBlank { "there" }}")
    }

    fun clearAllData() = viewModelScope.launch {
        repo.clearAllFinancialData(keepDefaultCategories = true)
        notify("Workspace reset to a clean slate")
    }

    // Portability
    suspend fun generateCsvExport(): String = repo.exportTransactionsCsv()
    suspend fun generateJsonBackup(): String = repo.exportBackupJson()

    fun importCsv(csvContent: String) = viewModelScope.launch {
        val count = repo.importTransactionsCsv(csvContent)
        if (count > 0) notify("Imported $count transactions from CSV")
        else notify("No valid transactions found in CSV file")
    }

    fun restoreJsonBackup(jsonContent: String) = viewModelScope.launch {
        val ok = repo.restoreBackupJson(jsonContent)
        if (ok) notify("Backup restored successfully")
        else notify("Invalid Ledgerly backup file")
    }
}
