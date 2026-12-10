package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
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
    val accountOptions = remember(state.accounts) { listOf("") + state.accounts.map { it.id } }
    val categoryOptions = remember(state.categories) { listOf("") + state.categories.map { it.id } }
    val categoryLowerMap = remember(state.categories) { state.categories.associate { it.id to it.name.lowercase() } }
    val accountLowerMap = remember(state.accounts) { state.accounts.associate { it.id to it.name.lowercase() } }
    val dateBounds = remember(dateRange) { FinancialCalculator.dateRangeBounds(dateRange) }

    val filtered = remember(
        state.transactions, searchQuery, typeFilter, accountFilterId, categoryFilterId,
        dateBounds, categoryLowerMap, accountLowerMap
    ) {
        val (startMs, endMs) = dateBounds
        val q = searchQuery.trim().lowercase()
        state.transactions.filter { tx ->
            val matchDate = tx.dateMillis in startMs..endMs
            val matchType = typeFilter == null || tx.txType == typeFilter
            val matchAcc = accountFilterId.isEmpty() || tx.accountId == accountFilterId || tx.toAccountId == accountFilterId
            val matchCat = categoryFilterId.isEmpty() || tx.categoryId == categoryFilterId
            val matchQ = q.isEmpty() ||
                tx.description.contains(q, ignoreCase = true) ||
                tx.notes.contains(q, ignoreCase = true) ||
                (categoryLowerMap[tx.categoryId]?.contains(q) == true) ||
                (accountLowerMap[tx.accountId]?.contains(q) == true)
            matchDate && matchType && matchAcc && matchCat && matchQ
        }
    }

    val filteredIncome = remember(filtered) { filtered.filter { it.txType == TransactionType.INCOME }.sumOf { it.amount } }
    val filteredExpense = remember(filtered) { filtered.filter { it.txType == TransactionType.EXPENSE }.sumOf { it.amount } }
    val groupedByDate = remember(filtered, state.settings.dateFormat) {
        filtered.groupBy { Formatters.formatDate(it.dateMillis, state.settings.dateFormat) }.entries.toList()
    }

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
                CompactFilterPillStrip(
                    items = listOf<TransactionType?>(null) + TransactionType.entries,
                    selectedItem = typeFilter,
                    label = { it?.label ?: "All Types" },
                    tagForItem = { "tx_filter_${it?.name?.lowercase() ?: "all"}" },
                    onSelect = { typeFilter = if (typeFilter == it && it != null) null else it }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        SelectorField(
                            label = "Account",
                            selectedText = accountMap[accountFilterId]?.name ?: "All Accounts",
                            options = accountOptions,
                            optionLabel = { id -> if (id.isEmpty()) "All Accounts" else (accountMap[id]?.name ?: "") },
                            onSelect = { accountFilterId = it }
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        SelectorField(
                            label = "Category",
                            selectedText = categoryMap[categoryFilterId]?.name ?: "All Categories",
                            options = categoryOptions,
                            optionLabel = { id -> if (id.isEmpty()) "All Categories" else (categoryMap[id]?.name ?: "") },
                            onSelect = { categoryFilterId = it }
                        )
                    }
                }

                CompactFilterPillStrip(
                    items = DateRangeFilter.entries,
                    selectedItem = dateRange,
                    label = { it.label },
                    tagForItem = { "tx_date_filter_${it.name.lowercase()}" },
                    onSelect = { dateRange = it }
                )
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
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = "No transactions match",
                    description = "Adjust your filters or add a new income, expense, or transfer.",
                    actionLabel = "Add Transaction",
                    onAction = onAddTransaction
                )
            }
        } else {
            items(groupedByDate, key = { it.key }) { (dateLabel, dayTxs) ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${dayTxs.size} ${if (dayTxs.size == 1) "entry" else "entries"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    LedgerlyCard(contentPadding = PaddingValues(0.dp)) {
                        dayTxs.forEachIndexed { idx, tx ->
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
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onEditTransaction(tx) }
                                    .padding(horizontal = 14.dp, vertical = 11.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CategoryIconBadge(
                                        iconKey = if (tx.txType == TransactionType.TRANSFER) "payments" else (cat?.iconKey ?: "category"),
                                        colorHex = if (tx.txType == TransactionType.TRANSFER) 0xFF1D5B8C else (cat?.colorHex ?: 0xFF5C6560),
                                        sizeDp = 36
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            tx.description,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val detailLine = if (tx.txType == TransactionType.TRANSFER) {
                                            "${acc?.name ?: "Account"} → ${toAcc?.name ?: "Account"}"
                                        } else {
                                            val sub = if (tx.subcategory.isNotBlank()) " › ${tx.subcategory}" else ""
                                            "${cat?.name ?: tx.txType.label}$sub • ${acc?.name ?: ""}"
                                        }
                                        Text(
                                            "$detailLine • ${tx.method.label}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "$prefix${Formatters.formatMoney(tx.amount, currency)}",
                                        style = MonoTextStyles.rowAmount,
                                        color = amountColor
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    IconButton(
                                        onClick = { pendingDeleteId = tx.id },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (tx.notes.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        tx.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(start = 48.dp)
                                    )
                                }
                            }
                            if (idx < dayTxs.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.7.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.padding(start = 62.dp, end = 14.dp)
                                )
                            }
                        }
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
