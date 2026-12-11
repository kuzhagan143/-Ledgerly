package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.domain.AccountSummary
import com.example.domain.Formatters
import com.example.ui.LedgerlyUiState
import com.example.ui.components.*
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoTextStyles
import java.util.UUID

private enum class AccountGroup(val title: String) {
    CASH_AND_BANK("Cash & Bank"),
    CARDS("Cards"),
    WALLETS_AND_DEPOSITS("Wallets & Deposits"),
    OTHER("Other")
}

private fun accountGroupFor(type: AccountType): AccountGroup = when (type) {
    AccountType.CASH, AccountType.SAVINGS, AccountType.CURRENT, AccountType.BANK -> AccountGroup.CASH_AND_BANK
    AccountType.CREDIT_CARD -> AccountGroup.CARDS
    AccountType.WALLET, AccountType.FIXED_DEPOSIT -> AccountGroup.WALLETS_AND_DEPOSITS
    AccountType.OTHER -> AccountGroup.OTHER
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsScreen(
    state: LedgerlyUiState,
    onSaveAccount: (AccountEntity) -> Unit,
    onDeleteAccount: (String) -> Unit,
    onTransferFunds: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = state.settings.currencyCode
    val financeColors = LocalFinanceColors.current
    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var showAccountEditor by remember { mutableStateOf(false) }
    var inspectingAccount by remember { mutableStateOf<AccountSummary?>(null) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val groupedAccounts = remember(state.snapshot.accountSummaries) {
        val byGroup = state.snapshot.accountSummaries.groupBy { accountGroupFor(it.account.accountType) }
        AccountGroup.entries.mapNotNull { group ->
            val items = byGroup[group]
            if (items.isNullOrEmpty()) null else group to items
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("accounts_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Total Balance Summary Header Card
        item {
            LedgerlyCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Total liquid balance",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            Formatters.formatMoney(state.snapshot.totalBalance, currency),
                            style = MonoTextStyles.heroAmount,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            "${state.accounts.size} active",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(thickness = 0.7.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Cash & bank",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            Formatters.formatMoney(state.snapshot.totalLiquidAssets, currency),
                            style = MonoTextStyles.kpiAmount,
                            color = financeColors.income
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            "Card dues",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            Formatters.formatMoney(state.snapshot.totalCreditCardDebt, currency),
                            style = MonoTextStyles.kpiAmount,
                            color = financeColors.expense
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onTransferFunds,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("transfer_funds_button")
                    ) {
                        Icon(
                            Icons.Default.SwapHoriz,
                            contentDescription = null,
                            tint = financeColors.transfer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Transfer", color = MaterialTheme.colorScheme.onSurface)
                    }
                    Button(
                        onClick = {
                            editingAccount = null
                            showAccountEditor = true
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_account_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add account")
                    }
                }
            }
        }

        if (state.snapshot.accountSummaries.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.AccountBalance,
                    title = "No accounts yet",
                    description = "Add your bank accounts, wallets, credit cards, or cash to track balances.",
                    actionLabel = "Create Account",
                    onAction = { editingAccount = null; showAccountEditor = true }
                )
            }
        } else {
            items(groupedAccounts, key = { it.first.name }) { (group, groupItems) ->
                val groupSubtotal = remember(groupItems) { groupItems.sumOf { it.currentBalance } }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = group.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = Formatters.formatMoney(groupSubtotal, currency),
                            style = MonoTextStyles.smallNumber,
                            color = if (group == AccountGroup.CARDS && groupSubtotal < 0) {
                                financeColors.expense
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    LedgerlyCard(contentPadding = PaddingValues(0.dp)) {
                        groupItems.forEachIndexed { index, summary ->
                            AccountRowItem(
                                summary = summary,
                                onInspect = { inspectingAccount = summary },
                                onEdit = {
                                    editingAccount = summary.account
                                    showAccountEditor = true
                                },
                                onDelete = { pendingDeleteId = summary.account.id }
                            )
                            if (index < groupItems.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.7.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAccountEditor) {
        AccountEditorDialog(
            editing = editingAccount,
            defaultCurrency = currency,
            onSave = {
                onSaveAccount(it)
                showAccountEditor = false
            },
            onDismiss = { showAccountEditor = false }
        )
    }

    inspectingAccount?.let { summary ->
        val acc = summary.account
        val accTxs = remember(summary, state.transactions) {
            state.transactions.filter { it.accountId == acc.id || it.toAccountId == acc.id }
        }
        ModalBottomSheet(onDismissRequest = { inspectingAccount = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(acc.name, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${acc.accountType.label} · Balance: ${Formatters.formatMoney(summary.currentBalance, acc.currency)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (acc.accountType.isLiability || summary.currentBalance < 0) {
                                financeColors.expense
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                    Row {
                        IconButton(onClick = {
                            inspectingAccount = null
                            editingAccount = acc
                            showAccountEditor = true
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit account", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = {
                            inspectingAccount = null
                            pendingDeleteId = acc.id
                        }) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Delete account",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Opening", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Formatters.formatCompactMoney(acc.openingBalance, acc.currency), style = MonoTextStyles.smallNumber)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Income", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Formatters.formatCompactMoney(summary.totalIncome, acc.currency), style = MonoTextStyles.smallNumber, color = financeColors.income)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Expense", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Formatters.formatCompactMoney(summary.totalExpense, acc.currency), style = MonoTextStyles.smallNumber, color = financeColors.expense)
                    }
                }

                Spacer(Modifier.height(14.dp))
                if (accTxs.isEmpty()) {
                    Text("No transactions recorded for this account yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(accTxs, key = { it.id }) { tx ->
                            val isInflow = tx.txType == TransactionType.INCOME ||
                                (tx.txType == TransactionType.TRANSFER && tx.toAccountId == acc.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tx.description, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${Formatters.formatDate(tx.dateMillis, state.settings.dateFormat)} · ${tx.txType.label}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    "${if (isInflow) "+" else "-"}${Formatters.formatMoney(tx.amount, acc.currency)}",
                                    style = MonoTextStyles.rowAmount,
                                    color = if (isInflow) financeColors.income else financeColors.expense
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
            title = "Delete Account?",
            message = "Are you sure you want to remove this account?",
            onConfirm = {
                onDeleteAccount(id)
                pendingDeleteId = null
            },
            onDismiss = { pendingDeleteId = null }
        )
    }
}

@Composable
private fun AccountRowItem(
    summary: AccountSummary,
    onInspect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val acc = summary.account
    val financeColors = LocalFinanceColors.current
    val tint = Color(acc.colorHex)
    val isCardOrNegative = acc.accountType.isLiability || summary.currentBalance < 0
    val subtitle = remember(acc) {
        listOfNotNull(
            acc.accountType.label,
            acc.institution.takeIf { it.isNotBlank() },
            acc.notes.takeIf { it.isNotBlank() }
        ).joinToString(" · ")
    }
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onInspect)
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = iconForAccountType(acc.accountType),
                contentDescription = acc.name,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = acc.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = Formatters.formatMoney(summary.currentBalance, acc.currency),
                style = MonoTextStyles.rowAmount,
                color = if (isCardOrNegative) financeColors.expense else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${summary.transactionCount} txns",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Account actions",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Transactions") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    onClick = {
                        menuExpanded = false
                        onInspect()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Edit account") },
                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    onClick = {
                        menuExpanded = false
                        onEdit()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Delete account", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onDelete()
                    }
                )
            }
        }
    }
}

@Composable
private fun AccountEditorDialog(
    editing: AccountEntity?,
    defaultCurrency: String,
    onSave: (AccountEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(editing?.name.orEmpty()) }
    var type by remember { mutableStateOf(editing?.accountType ?: AccountType.SAVINGS) }
    var openingBalance by remember { mutableStateOf(editing?.openingBalance?.toString() ?: "0") }
    var institution by remember { mutableStateOf(editing?.institution.orEmpty()) }
    var currency by remember { mutableStateOf(editing?.currency ?: defaultCurrency) }
    var colorHex by remember { mutableLongStateOf(editing?.colorHex ?: 0xFF057A55) }
    var notes by remember { mutableStateOf(editing?.notes.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "Add Account" else "Edit Account") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Account Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SelectorField(
                    label = "Account Type",
                    selectedText = type.label,
                    options = AccountType.entries,
                    optionLabel = { it.label },
                    onSelect = { type = it }
                )
                OutlinedTextField(
                    value = openingBalance,
                    onValueChange = { openingBalance = it.filter { c -> c.isDigit() || c == '.' || c == '-' } },
                    label = { Text("Opening Balance (negative for card due)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = institution,
                        onValueChange = { institution = it },
                        label = { Text("Bank / Provider") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    Box(modifier = Modifier.weight(0.8f)) {
                        SelectorField(
                            label = "Currency",
                            selectedText = currency,
                            options = Formatters.supportedCurrencies,
                            optionLabel = { it.code },
                            onSelect = { currency = it.code }
                        )
                    }
                }
                Text("Accent Color", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(swatchColorChoices) { hex ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (colorHex == hex) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val bal = openingBalance.toDoubleOrNull()
                if (name.isBlank() || bal == null) {
                    error = "Enter a valid account name and opening balance."
                } else {
                    onSave(
                        AccountEntity(
                            id = editing?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            type = type.name,
                            openingBalance = bal,
                            currency = currency,
                            institution = institution.trim(),
                            colorHex = colorHex,
                            notes = notes.trim(),
                            createdAt = editing?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
