package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class FinanceRepository(
    private val dao: LedgerlyDao,
    private val prefs: PreferencesStore
) {
    val accounts: Flow<List<AccountEntity>> = dao.observeAccounts()
    val categories: Flow<List<CategoryEntity>> = dao.observeCategories()
    val transactions: Flow<List<TransactionEntity>> = dao.observeTransactions()
    val bills: Flow<List<BillEntity>> = dao.observeBills()
    val budgets: Flow<List<BudgetEntity>> = dao.observeBudgets()
    val goals: Flow<List<GoalEntity>> = dao.observeGoals()
    val goalContributions: Flow<List<GoalContributionEntity>> = dao.observeGoalContributions()
    val debts: Flow<List<DebtEntity>> = dao.observeDebts()
    val debtPayments: Flow<List<DebtPaymentEntity>> = dao.observeDebtPayments()
    val investments: Flow<List<InvestmentEntity>> = dao.observeInvestments()
    val investmentLogs: Flow<List<InvestmentLogEntity>> = dao.observeInvestmentLogs()
    val settings: Flow<UserSettings> = prefs.settingsFlow

    suspend fun ensureInitialData() {
        val existingCategories = dao.getCategoriesOnce()
        if (existingCategories.isEmpty()) {
            dao.upsertCategories(DefaultCategories.all())
        }
    }

    suspend fun clearAllFinancialData(keepDefaultCategories: Boolean = true) {
        dao.clearTransactions()
        dao.clearBills()
        dao.clearBudgets()
        dao.clearGoalContributions()
        dao.clearGoals()
        dao.clearDebtPayments()
        dao.clearDebts()
        dao.clearInvestmentLogs()
        dao.clearInvestments()
        dao.clearAccounts()
        dao.clearCategories()
        if (keepDefaultCategories) {
            dao.upsertCategories(DefaultCategories.all())
        }
    }

    // Account CRUD
    suspend fun saveAccount(account: AccountEntity) = dao.upsertAccount(account)
    suspend fun deleteAccount(id: String) = dao.deleteAccount(id)

    // Category CRUD
    suspend fun saveCategory(category: CategoryEntity) = dao.upsertCategory(category)
    suspend fun deleteCategory(id: String) = dao.deleteCategory(id)

    // Transaction CRUD
    suspend fun saveTransaction(tx: TransactionEntity) = dao.upsertTransaction(tx)
    suspend fun deleteTransaction(id: String) = dao.deleteTransaction(id)

    // Bill CRUD & Pay
    suspend fun saveBill(bill: BillEntity) = dao.upsertBill(bill)
    suspend fun deleteBill(id: String) = dao.deleteBill(id)

    suspend fun payBill(bill: BillEntity) {
        dao.upsertBill(bill.copy(isPaid = true))
        dao.upsertTransaction(
            TransactionEntity(
                type = TransactionType.EXPENSE.name,
                amount = bill.amount,
                dateMillis = System.currentTimeMillis(),
                categoryId = bill.categoryId,
                accountId = bill.accountId,
                paymentMethod = PaymentMethod.BANK_TRANSFER.name,
                description = "Bill Paid: ${bill.title}",
                notes = "Paid from Upcoming Bills",
                linkedEntityType = LinkedEntityType.BILL.name,
                linkedEntityId = bill.id
            )
        )
    }

    // Budget CRUD
    suspend fun saveBudget(budget: BudgetEntity) = dao.upsertBudget(budget)
    suspend fun deleteBudget(id: String) = dao.deleteBudget(id)

    // Goal CRUD & Contributions
    suspend fun saveGoal(goal: GoalEntity) = dao.upsertGoal(goal)
    suspend fun deleteGoal(id: String) {
        dao.deleteContributionsForGoal(id)
        dao.deleteGoal(id)
    }

    suspend fun addGoalContribution(
        goal: GoalEntity,
        amount: Double,
        accountId: String,
        note: String
    ) {
        val contribution = GoalContributionEntity(
            goalId = goal.id,
            amount = amount,
            dateMillis = System.currentTimeMillis(),
            accountId = accountId,
            note = note
        )
        dao.upsertGoalContribution(contribution)
        dao.upsertGoal(goal.copy(savedAmount = goal.savedAmount + amount))
    }

    // Debt CRUD & Payments
    suspend fun saveDebt(debt: DebtEntity) = dao.upsertDebt(debt)
    suspend fun deleteDebt(id: String) {
        dao.deletePaymentsForDebt(id)
        dao.deleteDebt(id)
    }

    suspend fun recordDebtPayment(
        debt: DebtEntity,
        amount: Double,
        accountId: String,
        note: String
    ) {
        val payment = DebtPaymentEntity(
            debtId = debt.id,
            amount = amount,
            dateMillis = System.currentTimeMillis(),
            accountId = accountId,
            note = note
        )
        dao.upsertDebtPayment(payment)
        val newOutstanding = (debt.outstandingBalance - amount).coerceAtLeast(0.0)
        dao.upsertDebt(debt.copy(outstandingBalance = newOutstanding))
    }

    // Investment CRUD & Trades / Manual Market Value Updates
    suspend fun addInvestment(investment: InvestmentEntity, fundingAccountId: String) {
        dao.upsertInvestment(investment)
        dao.upsertInvestmentLog(
            InvestmentLogEntity(
                investmentId = investment.id,
                actionType = InvestmentAction.BUY.name,
                units = investment.units,
                pricePerUnit = investment.purchasePrice,
                totalAmount = investment.units * investment.purchasePrice,
                dateMillis = investment.purchaseDateMillis,
                accountId = fundingAccountId,
                note = "Initial purchase"
            )
        )
    }

    suspend fun saveInvestment(investment: InvestmentEntity) = dao.upsertInvestment(investment)

    suspend fun deleteInvestment(id: String) {
        dao.deleteLogsForInvestment(id)
        dao.deleteInvestment(id)
    }

    suspend fun updateInvestmentMarketPrice(
        investment: InvestmentEntity,
        newUnitPrice: Double,
        note: String
    ) {
        val updated = investment.copy(currentUnitPrice = newUnitPrice)
        dao.upsertInvestment(updated)
        dao.upsertInvestmentLog(
            InvestmentLogEntity(
                investmentId = investment.id,
                actionType = InvestmentAction.VALUE_UPDATE.name,
                units = investment.units,
                pricePerUnit = newUnitPrice,
                totalAmount = investment.units * newUnitPrice,
                dateMillis = System.currentTimeMillis(),
                accountId = "",
                note = note.ifBlank { "Manual market value update" }
            )
        )
    }

    suspend fun tradeInvestment(
        investment: InvestmentEntity,
        action: InvestmentAction,
        unitsDelta: Double,
        pricePerUnit: Double,
        accountId: String,
        note: String
    ) {
        val total = unitsDelta * pricePerUnit
        val updated = if (action == InvestmentAction.BUY) {
            val newUnits = investment.units + unitsDelta
            val newAvgCost = if (newUnits > 0.0) {
                ((investment.units * investment.purchasePrice) + total) / newUnits
            } else pricePerUnit
            investment.copy(
                units = newUnits,
                purchasePrice = newAvgCost,
                currentUnitPrice = pricePerUnit
            )
        } else {
            val remainingUnits = (investment.units - unitsDelta).coerceAtLeast(0.0)
            investment.copy(units = remainingUnits, currentUnitPrice = pricePerUnit)
        }
        dao.upsertInvestment(updated)
        dao.upsertInvestmentLog(
            InvestmentLogEntity(
                investmentId = investment.id,
                actionType = action.name,
                units = unitsDelta,
                pricePerUnit = pricePerUnit,
                totalAmount = total,
                dateMillis = System.currentTimeMillis(),
                accountId = accountId,
                note = note.ifBlank { "${action.label} $unitsDelta units" }
            )
        )
    }

    // Settings
    suspend fun updateSettings(transform: (UserSettings) -> UserSettings) = prefs.updateSettings(transform)

    // CSV Export & Import
    suspend fun exportTransactionsCsv(): String {
        val txs = dao.getTransactionsOnce().sortedByDescending { it.dateMillis }
        val cats = dao.getCategoriesOnce().associateBy { it.id }
        val accs = dao.getAccountsOnce().associateBy { it.id }
        val df = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("Date,Type,Amount,Category,Subcategory,Account,ToAccount,PaymentMethod,Description,Notes")
        txs.forEach { tx ->
            val fields = listOf(
                df.format(Date(tx.dateMillis)),
                tx.type,
                String.format(Locale.US, "%.2f", tx.amount),
                cats[tx.categoryId]?.name ?: "",
                tx.subcategory,
                accs[tx.accountId]?.name ?: "",
                accs[tx.toAccountId]?.name ?: "",
                tx.paymentMethod,
                tx.description,
                tx.notes
            ).map { escapeCsv(it) }
            sb.appendLine(fields.joinToString(","))
        }
        return sb.toString()
    }

    suspend fun importTransactionsCsv(csvContent: String): Int {
        val lines = csvContent.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size <= 1) return 0
        val cats = dao.getCategoriesOnce()
        val accs = dao.getAccountsOnce()
        val defaultAccountId = accs.firstOrNull()?.id ?: return 0
        val defaultExpCat = cats.firstOrNull { it.categoryType == CategoryType.EXPENSE }?.id ?: ""
        val defaultIncCat = cats.firstOrNull { it.categoryType == CategoryType.INCOME }?.id ?: ""
        val df = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val imported = mutableListOf<TransactionEntity>()

        for (i in 1 until lines.size) {
            val cols = parseCsvLine(lines[i])
            if (cols.size < 3) continue
            val dateMillis = runCatching { df.parse(cols[0])?.time }.getOrNull() ?: System.currentTimeMillis()
            val typeStr = cols[1].uppercase(Locale.US)
            val txType = TransactionType.entries.firstOrNull { it.name == typeStr } ?: TransactionType.EXPENSE
            val amount = cols[2].toDoubleOrNull() ?: continue
            if (amount <= 0.0) continue

            val catName = cols.getOrNull(3).orEmpty()
            val subcat = cols.getOrNull(4).orEmpty()
            val accName = cols.getOrNull(5).orEmpty()
            val toAccName = cols.getOrNull(6).orEmpty()
            val methodStr = cols.getOrNull(7).orEmpty().uppercase(Locale.US)
            val desc = cols.getOrNull(8).orEmpty().ifBlank { "Imported Transaction" }
            val notes = cols.getOrNull(9).orEmpty()

            val matchedAcc = accs.firstOrNull { it.name.equals(accName, ignoreCase = true) }?.id ?: defaultAccountId
            val matchedToAcc = accs.firstOrNull { it.name.equals(toAccName, ignoreCase = true) }?.id ?: ""
            val matchedCat = if (txType == TransactionType.TRANSFER) {
                ""
            } else {
                cats.firstOrNull { it.name.equals(catName, ignoreCase = true) }?.id
                    ?: if (txType == TransactionType.INCOME) defaultIncCat else defaultExpCat
            }
            val method = PaymentMethod.entries.firstOrNull { it.name == methodStr || it.label.equals(methodStr, true) }
                ?: PaymentMethod.BANK_TRANSFER

            imported += TransactionEntity(
                id = UUID.randomUUID().toString(),
                type = txType.name,
                amount = amount,
                dateMillis = dateMillis,
                categoryId = matchedCat,
                subcategory = subcat,
                accountId = matchedAcc,
                toAccountId = matchedToAcc,
                paymentMethod = method.name,
                description = desc,
                notes = notes
            )
        }
        if (imported.isNotEmpty()) {
            dao.upsertTransactions(imported)
        }
        return imported.size
    }

    // Full JSON Backup & Restore
    suspend fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("app", "Ledgerly")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val accArr = JSONArray()
        dao.getAccountsOnce().forEach { a ->
            accArr.put(JSONObject().apply {
                put("id", a.id); put("name", a.name); put("type", a.type)
                put("openingBalance", a.openingBalance); put("currency", a.currency)
                put("institution", a.institution); put("colorHex", a.colorHex); put("notes", a.notes)
                put("createdAt", a.createdAt)
            })
        }
        root.put("accounts", accArr)

        val catArr = JSONArray()
        dao.getCategoriesOnce().forEach { c ->
            catArr.put(JSONObject().apply {
                put("id", c.id); put("name", c.name); put("type", c.type)
                put("iconKey", c.iconKey); put("colorHex", c.colorHex)
                put("subcategoriesCsv", c.subcategoriesCsv); put("isDefault", c.isDefault)
            })
        }
        root.put("categories", catArr)

        val txArr = JSONArray()
        dao.getTransactionsOnce().forEach { t ->
            txArr.put(JSONObject().apply {
                put("id", t.id); put("type", t.type); put("amount", t.amount)
                put("dateMillis", t.dateMillis); put("categoryId", t.categoryId)
                put("subcategory", t.subcategory); put("accountId", t.accountId)
                put("toAccountId", t.toAccountId); put("paymentMethod", t.paymentMethod)
                put("description", t.description); put("notes", t.notes)
                put("linkedEntityType", t.linkedEntityType); put("linkedEntityId", t.linkedEntityId)
                put("createdAt", t.createdAt)
            })
        }
        root.put("transactions", txArr)

        val billArr = JSONArray()
        dao.getBillsOnce().forEach { b ->
            billArr.put(JSONObject().apply {
                put("id", b.id); put("title", b.title); put("amount", b.amount)
                put("dueDateMillis", b.dueDateMillis); put("categoryId", b.categoryId)
                put("accountId", b.accountId); put("recurrence", b.recurrence); put("isPaid", b.isPaid)
            })
        }
        root.put("bills", billArr)

        val budArr = JSONArray()
        dao.getBudgetsOnce().forEach { b ->
            budArr.put(JSONObject().apply {
                put("id", b.id); put("categoryId", b.categoryId); put("limitAmount", b.limitAmount)
                put("period", b.period); put("monthKey", b.monthKey)
            })
        }
        root.put("budgets", budArr)

        val goalArr = JSONArray()
        dao.getGoalsOnce().forEach { g ->
            goalArr.put(JSONObject().apply {
                put("id", g.id); put("name", g.name); put("description", g.description)
                put("targetAmount", g.targetAmount); put("savedAmount", g.savedAmount)
                put("targetDateMillis", g.targetDateMillis); put("iconKey", g.iconKey)
                put("colorHex", g.colorHex); put("createdAt", g.createdAt)
            })
        }
        root.put("goals", goalArr)

        val gcArr = JSONArray()
        dao.getGoalContributionsOnce().forEach { gc ->
            gcArr.put(JSONObject().apply {
                put("id", gc.id); put("goalId", gc.goalId); put("amount", gc.amount)
                put("dateMillis", gc.dateMillis); put("accountId", gc.accountId); put("note", gc.note)
            })
        }
        root.put("goalContributions", gcArr)

        val debtArr = JSONArray()
        dao.getDebtsOnce().forEach { d ->
            debtArr.put(JSONObject().apply {
                put("id", d.id); put("name", d.name); put("lender", d.lender)
                put("originalAmount", d.originalAmount); put("outstandingBalance", d.outstandingBalance)
                put("interestRate", d.interestRate); put("monthlyEmi", d.monthlyEmi)
                put("startDateMillis", d.startDateMillis); put("endDateMillis", d.endDateMillis)
                put("createdAt", d.createdAt)
            })
        }
        root.put("debts", debtArr)

        val dpArr = JSONArray()
        dao.getDebtPaymentsOnce().forEach { dp ->
            dpArr.put(JSONObject().apply {
                put("id", dp.id); put("debtId", dp.debtId); put("amount", dp.amount)
                put("dateMillis", dp.dateMillis); put("accountId", dp.accountId); put("note", dp.note)
            })
        }
        root.put("debtPayments", dpArr)

        val invArr = JSONArray()
        dao.getInvestmentsOnce().forEach { inv ->
            invArr.put(JSONObject().apply {
                put("id", inv.id); put("name", inv.name); put("assetType", inv.assetType)
                put("purchaseDateMillis", inv.purchaseDateMillis); put("purchasePrice", inv.purchasePrice)
                put("units", inv.units); put("currentUnitPrice", inv.currentUnitPrice)
                put("notes", inv.notes); put("createdAt", inv.createdAt)
            })
        }
        root.put("investments", invArr)

        val ilArr = JSONArray()
        dao.getInvestmentLogsOnce().forEach { il ->
            ilArr.put(JSONObject().apply {
                put("id", il.id); put("investmentId", il.investmentId); put("actionType", il.actionType)
                put("units", il.units); put("pricePerUnit", il.pricePerUnit); put("totalAmount", il.totalAmount)
                put("dateMillis", il.dateMillis); put("accountId", il.accountId); put("note", il.note)
            })
        }
        root.put("investmentLogs", ilArr)

        return root.toString(2)
    }

    suspend fun restoreBackupJson(jsonContent: String): Boolean {
        return runCatching {
            val root = JSONObject(jsonContent)
            if (root.optString("app") != "Ledgerly") return false
            clearAllFinancialData(keepDefaultCategories = false)

            root.optJSONArray("categories")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    CategoryEntity(
                        id = o.getString("id"), name = o.getString("name"), type = o.getString("type"),
                        iconKey = o.optString("iconKey", "category"), colorHex = o.optLong("colorHex", 0xFF057A55),
                        subcategoriesCsv = o.optString("subcategoriesCsv", ""), isDefault = o.optBoolean("isDefault", false)
                    )
                }
                dao.upsertCategories(list)
            }
            root.optJSONArray("accounts")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    AccountEntity(
                        id = o.getString("id"), name = o.getString("name"), type = o.getString("type"),
                        openingBalance = o.optDouble("openingBalance", 0.0), currency = o.optString("currency", "INR"),
                        institution = o.optString("institution", ""), colorHex = o.optLong("colorHex", 0xFF057A55),
                        notes = o.optString("notes", ""), createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                }
                dao.upsertAccounts(list)
            }
            root.optJSONArray("transactions")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    TransactionEntity(
                        id = o.getString("id"), type = o.getString("type"), amount = o.getDouble("amount"),
                        dateMillis = o.getLong("dateMillis"), categoryId = o.optString("categoryId", ""),
                        subcategory = o.optString("subcategory", ""), accountId = o.getString("accountId"),
                        toAccountId = o.optString("toAccountId", ""), paymentMethod = o.optString("paymentMethod", PaymentMethod.UPI.name),
                        description = o.optString("description", ""), notes = o.optString("notes", ""),
                        linkedEntityType = o.optString("linkedEntityType", LinkedEntityType.NONE.name),
                        linkedEntityId = o.optString("linkedEntityId", ""), createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                }
                dao.upsertTransactions(list)
            }
            root.optJSONArray("bills")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    BillEntity(
                        id = o.getString("id"), title = o.getString("title"), amount = o.getDouble("amount"),
                        dueDateMillis = o.getLong("dueDateMillis"), categoryId = o.optString("categoryId", ""),
                        accountId = o.optString("accountId", ""), recurrence = o.optString("recurrence", "Monthly"),
                        isPaid = o.optBoolean("isPaid", false)
                    )
                }
                dao.upsertBills(list)
            }
            root.optJSONArray("budgets")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    BudgetEntity(
                        id = o.getString("id"), categoryId = o.getString("categoryId"),
                        limitAmount = o.getDouble("limitAmount"), period = o.optString("period", BudgetPeriod.MONTHLY.name),
                        monthKey = o.getString("monthKey")
                    )
                }
                dao.upsertBudgets(list)
            }
            root.optJSONArray("goals")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    GoalEntity(
                        id = o.getString("id"), name = o.getString("name"), description = o.optString("description", ""),
                        targetAmount = o.getDouble("targetAmount"), savedAmount = o.optDouble("savedAmount", 0.0),
                        targetDateMillis = o.getLong("targetDateMillis"), iconKey = o.optString("iconKey", "savings"),
                        colorHex = o.optLong("colorHex", 0xFF057A55), createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                }
                dao.upsertGoals(list)
            }
            root.optJSONArray("goalContributions")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    GoalContributionEntity(
                        id = o.getString("id"), goalId = o.getString("goalId"), amount = o.getDouble("amount"),
                        dateMillis = o.getLong("dateMillis"), accountId = o.optString("accountId", ""),
                        note = o.optString("note", "")
                    )
                }
                dao.upsertGoalContributions(list)
            }
            root.optJSONArray("debts")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    DebtEntity(
                        id = o.getString("id"), name = o.getString("name"), lender = o.optString("lender", ""),
                        originalAmount = o.getDouble("originalAmount"), outstandingBalance = o.getDouble("outstandingBalance"),
                        interestRate = o.optDouble("interestRate", 0.0), monthlyEmi = o.optDouble("monthlyEmi", 0.0),
                        startDateMillis = o.getLong("startDateMillis"), endDateMillis = o.getLong("endDateMillis"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                }
                dao.upsertDebts(list)
            }
            root.optJSONArray("debtPayments")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    DebtPaymentEntity(
                        id = o.getString("id"), debtId = o.getString("debtId"), amount = o.getDouble("amount"),
                        dateMillis = o.getLong("dateMillis"), accountId = o.optString("accountId", ""),
                        note = o.optString("note", "")
                    )
                }
                dao.upsertDebtPayments(list)
            }
            root.optJSONArray("investments")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    InvestmentEntity(
                        id = o.getString("id"), name = o.getString("name"), assetType = o.optString("assetType", InvestmentType.OTHER.name),
                        purchaseDateMillis = o.getLong("purchaseDateMillis"), purchasePrice = o.getDouble("purchasePrice"),
                        units = o.getDouble("units"), currentUnitPrice = o.getDouble("currentUnitPrice"),
                        notes = o.optString("notes", ""), createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                }
                dao.upsertInvestments(list)
            }
            root.optJSONArray("investmentLogs")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    InvestmentLogEntity(
                        id = o.getString("id"), investmentId = o.getString("investmentId"),
                        actionType = o.optString("actionType", InvestmentAction.BUY.name),
                        units = o.getDouble("units"), pricePerUnit = o.getDouble("pricePerUnit"),
                        totalAmount = o.getDouble("totalAmount"), dateMillis = o.getLong("dateMillis"),
                        accountId = o.optString("accountId", ""), note = o.optString("note", "")
                    )
                }
                dao.upsertInvestmentLogs(list)
            }
            true
        }.getOrDefault(false)
    }

    private fun escapeCsv(value: String): String {
        return if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            "\"${value.replace("\"", "\"\"")}\""
        } else value
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            if (inQuotes) {
                if (c == '"' && i + 1 < line.length && line[i + 1] == '"') {
                    current.append('"')
                    i++
                } else if (c == '"') {
                    inQuotes = false
                } else {
                    current.append(c)
                }
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    ',' -> {
                        result += current.toString().trim()
                        current.clear()
                    }
                    else -> current.append(c)
                }
            }
            i++
        }
        result += current.toString().trim()
        return result
    }
}
