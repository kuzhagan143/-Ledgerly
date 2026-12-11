package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import java.util.Calendar

@OptIn(ExperimentalFoundationApi::class)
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
    var csvMenuExpanded by remember { mutableStateOf(false) }

    val currency = state.settings.currencyCode
    val financeColors = LocalFinanceColors.current
    val categoryMap = remember(state.categories) { state.categories.associateBy { it.id } }
    val accountMap = remember(state.accounts) { state.accounts.associateBy { it.id } }
    val accountOptions = remember(state.accounts) { listOf("") + state.accounts.map { it.id } }
    val categoryOptions = remember(state.categories) { listOf("") + state.categories.map { it.id } }
    val categoryLowerMap = remember(state.categories) { state.categories.associate { it.id to it.name.lowercase() } }
    val accountLowerMap = remember(state.accounts) { state.accounts.associate { it.id to it.name.lowercase() } }
    val dateBounds = remember(dateRange) { FinancialCalculator.dateRangeBounds(dateRange) }
    val typeFilterItems = remember {
        listOf<TransactionType?>(null, TransactionType.EXPENSE, TransactionType.INCOME, TransactionType.TRANSFER)
    }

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
        val cal = Calendar.getInstance()
        val todayYear = cal.get(Calendar.YEAR)
        val todayDay = cal.get(Calendar.DAY_OF_YEAR)
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterdayYear = cal.get(Calendar.YEAR)
        val yesterdayDay = cal.get(Calendar.DAY_OF_YEAR)

        filtered.groupBy { tx ->
            cal.timeInMillis = tx.dateMillis
            val y = cal.get(Calendar.YEAR)
            val d = cal.get(Calendar.DAY_OF_YEAR)
            when {
                y == todayYear && d == todayDay -> "Today"
                y == yesterdayYear && d == yesterdayDay -> "Yesterday"
                else -> Formatters.formatDate(tx.dateMillis, state.settings.dateFormat)
            }
        }.entries.toList()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("transactions_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Search Pill Bar
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, financeColors.cardBorder)
            ) {
                TextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search merchant, note, or account",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search transactions",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_search_input")
                )
            }
        }

        // Type Filter Strip + Account/Category/CSV Compact Controls + Date Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactFilterPillStrip(
                    items = typeFilterItems,
                    selectedItem = typeFilter,
                    label = { it?.label ?: "All" },
                    tagForItem = { "tx_filter_${it?.name?.lowercase() ?: "all"}" },
                    onSelect = { typeFilter = if (typeFilter == it && it != null) null else it }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactFilterDropdownPill(
                        selectedLabel = accountMap[accountFilterId]?.name ?: "All accounts",
                        isFiltered = accountFilterId.isNotEmpty(),
                        options = accountOptions,
                        optionLabel = { id -> if (id.isEmpty()) "All accounts" else (accountMap[id]?.name ?: "") },
                        onSelect = { accountFilterId = it },
                        modifier = Modifier.weight(1f)
                    )
                    CompactFilterDropdownPill(
                        selectedLabel = categoryMap[categoryFilterId]?.name ?: "All categories",
                        isFiltered = categoryFilterId.isNotEmpty(),
                        options = categoryOptions,
                        optionLabel = { id -> if (id.isEmpty()) "All categories" else (categoryMap[id]?.name ?: "") },
                        onSelect = { categoryFilterId = it },
                        modifier = Modifier.weight(1f)
                    )
                    Box {
                        Surface(
                            onClick = { csvMenuExpanded = true },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.8.dp, financeColors.cardBorder),
                            modifier = Modifier.testTag("csv_menu_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreHoriz,
                                    contentDescription = "CSV options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "CSV",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = csvMenuExpanded,
                            onDismissRequest = { csvMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Import CSV") },
                                leadingIcon = { Icon(Icons.Default.FileUpload, contentDescription = null) },
                                onClick = {
                                    csvMenuExpanded = false
                                    onImportCsv()
                                },
                                modifier = Modifier.testTag("csv_import_button")
                            )
                            DropdownMenuItem(
                                text = { Text("Export CSV") },
                                leadingIcon = { Icon(Icons.Default.FileDownload, contentDescription = null) },
                                onClick = {
                                    csvMenuExpanded = false
                                    onExportCsv()
                                },
                                modifier = Modifier.testTag("csv_export_button")
                            )
                        }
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
                        Text(
                            "${filtered.size} ${if (filtered.size == 1) "entry" else "entries"}",
                            style = MaterialTheme.typography.titleSmall
                        )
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
                val dayIncome = dayTxs.filter { it.txType == TransactionType.INCOME }.sumOf { it.amount }
                val dayExpense = dayTxs.filter { it.txType == TransactionType.EXPENSE }.sumOf { it.amount }
                val dayTransfer = dayTxs.filter { it.txType == TransactionType.TRANSFER }.sumOf { it.amount }
                val dayNet = dayIncome - dayExpense
                val (daySummaryText, daySummaryColor) = when {
                    dayIncome == 0.0 && dayExpense == 0.0 && dayTransfer > 0.0 ->
                        "${Formatters.formatMoney(dayTransfer, currency)} moved" to MaterialTheme.colorScheme.onSurfaceVariant
                    dayNet > 0.0 ->
                        "+${Formatters.formatMoney(dayNet, currency)}" to financeColors.income
                    dayNet < 0.0 ->
                        "-${Formatters.formatMoney(-dayNet, currency)}" to financeColors.expense
                    else ->
                        Formatters.formatMoney(0.0, currency) to MaterialTheme.colorScheme.onSurfaceVariant
                }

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
                            text = daySummaryText,
                            style = MonoTextStyles.smallNumber,
                            color = daySummaryColor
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
                                    .combinedClickable(
                                        onClick = { onEditTransaction(tx) },
                                        onLongClick = { pendingDeleteId = tx.id }
                                    )
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CategoryIconBadge(
                                        iconKey = if (tx.txType == TransactionType.TRANSFER) "payments" else (cat?.iconKey ?: "category"),
                                        colorHex = if (tx.txType == TransactionType.TRANSFER) 0xFF1D5B8C else (cat?.colorHex ?: 0xFF5C6560),
                                        sizeDp = 40
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tx.description,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val detailLine = if (tx.txType == TransactionType.TRANSFER) {
                                            "${acc?.name ?: "Account"} → ${toAcc?.name ?: "Account"}"
                                        } else {
                                            val sub = if (tx.subcategory.isNotBlank()) " › ${tx.subcategory}" else ""
                                            val accLabel = acc?.name.orEmpty()
                                            if (accLabel.isNotBlank()) {
                                                "${cat?.name ?: tx.txType.label}$sub · $accLabel"
                                            } else {
                                                "${cat?.name ?: tx.txType.label}$sub"
                                            }
                                        }
                                        Text(
                                            text = detailLine,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "$prefix${Formatters.formatMoney(tx.amount, currency)}",
                                        style = MonoTextStyles.rowAmount,
                                        color = amountColor
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    IconButton(
                                        onClick = { pendingDeleteId = tx.id },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (tx.notes.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = tx.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(start = 52.dp)
                                    )
                                }
                            }
                            if (idx < dayTxs.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.7.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.padding(start = 66.dp, end = 14.dp)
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

@Composable
private fun <T> CompactFilterDropdownPill(
    selectedLabel: String,
    isFiltered: Boolean,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val financeColors = LocalFinanceColors.current

    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            shape = CircleShape,
            color = if (isFiltered) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
            border = if (isFiltered) null else BorderStroke(0.8.dp, financeColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isFiltered) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = selectedLabel,
                    tint = if (isFiltered) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { item ->
                DropdownMenuItem(
                    text = { Text(optionLabel(item)) },
                    onClick = {
                        onSelect(item)
                        expanded = false
                    }
                )
            }
        }
    }
}
