package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.domain.FinancialCalculator
import com.example.domain.Formatters
import com.example.ui.LedgerlyUiState
import com.example.ui.components.*
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoTextStyles

@Composable
fun TransactionsScreen(
    state: LedgerlyUiState,
    onAddTransaction: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onExportCsv: () -> Unit,
    onImportCsv: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var accountFilterId by remember { mutableStateOf("") }
    var categoryFilterId by remember { mutableStateOf("") }
    var dateRange by remember { mutableStateOf(DateRangeFilter.ALL_TIME) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val currency = state.settings.currencyCode
    val financeColors = LocalFinanceColors.current
    val categoryMap = remember(state.categories) { state.categories.associateBy { it.id } }
    val accountMap = remember(state.accounts) { state.accounts.associateBy { it.id } }

    val filtered = remember(state.transactions, searchQuery, typeFilter, accountFilterId, categoryFilterId, dateRange) {
        val (startMs, endMs) = FinancialCalculator.dateRangeBounds(dateRange)
        val q = searchQuery.trim().lowercase()
        state.transactions.filter { tx ->
            val matchDate = tx.dateMillis in startMs..endMs
            val matchType = typeFilter == null || tx.txType == typeFilter
            val matchAcc = accountFilterId.isEmpty() || tx.accountId == accountFilterId || tx.toAccountId == accountFilterId
            val matchCat = categoryFilterId.isEmpty() || tx.categoryId == categoryFilterId
            val matchQ = q.isEmpty() ||
                tx.description.lowercase().contains(q) ||
                tx.notes.lowercase().contains(q) ||
                (categoryMap[tx.categoryId]?.name?.lowercase()?.contains(q) == true) ||
                (accountMap[tx.accountId]?.name?.lowercase()?.contains(q) == true)
            matchDate && matchType && matchAcc && matchCat && matchQ
        }
    }

    val filteredIncome = remember(filtered) { filtered.filter { it.txType == TransactionType.INCOME }.sumOf { it.amount } }
    val filteredExpense = remember(filtered) { filtered.filter { it.txType == TransactionType.EXPENSE }.sumOf { it.amount } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("transactions_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Search & CSV Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search description, category, notes...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search transactions") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("tx_search_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onImportCsv,
                        modifier = Modifier.weight(1f).testTag("csv_import_button")
                    ) {
                        Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import CSV")
                    }
                    OutlinedButton(
                        onClick = onExportCsv,
                        modifier = Modifier.weight(1f).testTag("csv_export_button")
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export CSV")
                    }
                }
            }
        }

        // Filter Chips: Type + Date
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = typeFilter == null,
                        onClick = { typeFilter = null },
                        label = { Text("All Types") }
                    )
                    TransactionType.entries.forEach { t ->
                        FilterChip(
                            selected = typeFilter == t,
                            onClick = { typeFilter = if (typeFilter == t) null else t },
                            label = { Text(t.label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        SelectorField(
                            label = "Account",
                            selectedText = accountMap[accountFilterId]?.name ?: "All Accounts",
                            options = listOf("") + state.accounts.map { it.id },
                            optionLabel = { id -> if (id.isEmpty()) "All Accounts" else (accountMap[id]?.name ?: "") },
                            onSelect = { accountFilterId = it }
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        SelectorField(
                            label = "Category",
                            selectedText = categoryMap[categoryFilterId]?.name ?: "All Categories",
                            options = listOf("") + state.categories.map { it.id },
                            optionLabel = { id -> if (id.isEmpty()) "All Categories" else (categoryMap[id]?.name ?: "") },
                            onSelect = { categoryFilterId = it }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DateRangeFilter.entries.forEach { df ->
                        FilterChip(
                            selected = dateRange == df,
                            onClick = { dateRange = df },
                            label = { Text(df.label) }
                        )
                    }
                }
            }
        }

        // Filtered Summary Banner
        item {
            LedgerlyCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Showing", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${filtered.size} entries", style = MaterialTheme.typography.titleSmall)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Income", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Formatters.formatCompactMoney(filteredIncome, currency), style = MonoTextStyles.rowAmount, color = financeColors.income)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Expense", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Formatters.formatCompactMoney(filteredExpense, currency), style = MonoTextStyles.rowAmount, color = financeColors.expense)
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.ReceiptLong,
                    title = "No transactions match",
                    description = "Adjust your filters or add a new income, expense, or transfer.",
                    actionLabel = "Add Transaction",
                    onAction = onAddTransaction
                )
            }
        } else {
            items(filtered, key = { it.id }) { tx ->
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
                LedgerlyCard(
                    onClick = { onEditTransaction(tx) },
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CategoryIconBadge(
                            iconKey = if (tx.txType == TransactionType.TRANSFER) "payments" else (cat?.iconKey ?: "category"),
                            colorHex = if (tx.txType == TransactionType.TRANSFER) 0xFF4F46E5 else (cat?.colorHex ?: 0xFF64748B)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.description, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val detailLine = if (tx.txType == TransactionType.TRANSFER) {
                                "${acc?.name ?: "Account"} → ${toAcc?.name ?: "Account"}"
                            } else {
                                val sub = if (tx.subcategory.isNotBlank()) " › ${tx.subcategory}" else ""
                                "${cat?.name ?: tx.txType.label}$sub • ${acc?.name ?: ""}"
                            }
                            Text(detailLine, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${Formatters.formatDate(tx.dateMillis, state.settings.dateFormat)} • ${tx.method.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "$prefix${Formatters.formatMoney(tx.amount, currency)}",
                                style = MonoTextStyles.rowAmount,
                                color = amountColor
                            )
                            IconButton(
                                onClick = { pendingDeleteId = tx.id },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    if (tx.notes.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            tx.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    pendingDeleteId?.let { id ->
        ConfirmDialog(
            title = "Delete Transaction?",
            message = "This will remove the transaction and immediately recalculate affected account balances and budgets.",
            onConfirm = {
                onDeleteTransaction(id)
                pendingDeleteId = null
            },
            onDismiss = { pendingDeleteId = null }
        )
    }
}
