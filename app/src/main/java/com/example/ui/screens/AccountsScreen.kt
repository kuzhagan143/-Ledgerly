package com.example.ui.screens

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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.domain.AccountSummary
import com.example.domain.Formatters
import com.example.ui.LedgerlyUiState
import com.example.ui.components.*
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoTextStyles
import java.util.UUID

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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("accounts_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Summary Hero Card
        item {
            LedgerlyCard {
                Text("NET ACCOUNT BALANCE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(
                    Formatters.formatMoney(state.snapshot.totalBalance, currency),
                    style = MonoTextStyles.heroAmount,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Liquid & Deposits", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Formatters.formatMoney(state.snapshot.totalLiquidAssets, currency), style = MonoTextStyles.rowAmount, color = financeColors.income)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Credit Card Dues", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Formatters.formatMoney(state.snapshot.totalCreditCardDebt, currency), style = MonoTextStyles.rowAmount, color = financeColors.expense)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            editingAccount = null
                            showAccountEditor = true
                        },
                        modifier = Modifier.weight(1f).testTag("add_account_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Account")
                    }
                    OutlinedButton(
                        onClick = onTransferFunds,
                        modifier = Modifier.weight(1f).testTag("transfer_funds_button")
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Transfer")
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
            items(state.snapshot.accountSummaries, key = { it.account.id }) { summary ->
                val acc = summary.account
                val tint = Color(acc.colorHex)
                LedgerlyCard(onClick = { inspectingAccount = summary }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tint.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(iconForAccountType(acc.accountType), contentDescription = acc.name, tint = tint)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(acc.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${acc.accountType.label}${if (acc.institution.isNotBlank()) " • ${acc.institution}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                Formatters.formatMoney(summary.currentBalance, acc.currency),
                                style = MonoTextStyles.kpiAmount,
                                color = if (summary.currentBalance < 0) financeColors.expense else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "${summary.transactionCount} txns",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column {
                                Text("Opening", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(Formatters.formatCompactMoney(acc.openingBalance, acc.currency), style = MonoTextStyles.smallNumber)
                            }
                            Column {
                                Text("Income", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(Formatters.formatCompactMoney(summary.totalIncome, acc.currency), style = MonoTextStyles.smallNumber, color = financeColors.income)
                            }
                            Column {
                                Text("Expense", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(Formatters.formatCompactMoney(summary.totalExpense, acc.currency), style = MonoTextStyles.smallNumber, color = financeColors.expense)
                            }
                        }
                        Row {
                            IconButton(onClick = { editingAccount = acc; showAccountEditor = true }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit account", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { pendingDeleteId = acc.id }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete account", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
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
        val accTxs = remember(summary, state.transactions) {
            state.transactions.filter { it.accountId == summary.account.id || it.toAccountId == summary.account.id }
        }
        ModalBottomSheet(onDismissRequest = { inspectingAccount = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(summary.account.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    "${summary.account.accountType.label} • Balance: ${Formatters.formatMoney(summary.currentBalance, summary.account.currency)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(12.dp))
                if (accTxs.isEmpty()) {
                    Text("No transactions recorded for this account yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(accTxs, key = { it.id }) { tx ->
                            val isInflow = tx.txType == TransactionType.INCOME ||
                                (tx.txType == TransactionType.TRANSFER && tx.toAccountId == summary.account.id)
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
                                        "${Formatters.formatDate(tx.dateMillis, state.settings.dateFormat)} • ${tx.txType.label}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    "${if (isInflow) "+" else "-"}${Formatters.formatMoney(tx.amount, summary.account.currency)}",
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
