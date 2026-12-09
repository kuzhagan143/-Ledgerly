package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.domain.FinancialCalculator
import com.example.domain.Formatters
import com.example.ui.LedgerlyUiState
import com.example.ui.components.*
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoTextStyles
import java.util.UUID

@Composable
fun DebtsScreen(
    state: LedgerlyUiState,
    onSaveDebt: (DebtEntity) -> Unit,
    onDeleteDebt: (String) -> Unit,
    onRecordPayment: (DebtEntity, Double, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val snap = state.snapshot
    val currency = state.settings.currencyCode
    val financeColors = LocalFinanceColors.current
    var editingDebt by remember { mutableStateOf<DebtEntity?>(null) }
    var showDebtEditor by remember { mutableStateOf(false) }
    var payingDebt by remember { mutableStateOf<DebtEntity?>(null) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val totalMonthlyEmi = state.debts.filter { it.outstandingBalance > 0 }.sumOf { it.monthlyEmi }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("debts_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LedgerlyCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("TOTAL OUTSTANDING DEBT", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            Formatters.formatMoney(snap.totalOutstandingDebt, currency),
                            style = MonoTextStyles.heroAmount,
                            color = if (snap.totalOutstandingDebt > 0) financeColors.expense else financeColors.income
                        )
                        Text(
                            "Monthly EMIs: ${Formatters.formatMoney(totalMonthlyEmi, currency)} • ${snap.debtRepaidPercent.toInt()}% repaid",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { editingDebt = null; showDebtEditor = true },
                        modifier = Modifier.testTag("add_debt_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Debt")
                    }
                }
                Spacer(Modifier.height(12.dp))
                AnimatedFinanceProgressBar(
                    progress = (snap.debtRepaidPercent / 100.0).toFloat(),
                    color = financeColors.income
                )
            }
        }

        if (state.debts.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.CreditScore,
                    title = "Debt-free workspace",
                    description = "Track home loans, auto EMIs, education loans, or personal liabilities here.",
                    actionLabel = "Add Debt / Loan",
                    onAction = { editingDebt = null; showDebtEditor = true }
                )
            }
        } else {
            items(state.debts, key = { it.id }) { debt ->
                val repaid = (debt.originalAmount - debt.outstandingBalance).coerceAtLeast(0.0)
                val progress = if (debt.originalAmount > 0.0) (repaid / debt.originalAmount).coerceIn(0.0, 1.0) else 1.0
                val remainingEmis = FinancialCalculator.remainingInstallments(debt)
                val isPaidOff = debt.outstandingBalance <= 0.01
                val history = remember(state.debtPayments, debt.id) {
                    state.debtPayments.filter { it.debtId == debt.id }.take(3)
                }

                LedgerlyCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CategoryIconBadge(iconKey = "account_balance", colorHex = if (isPaidOff) 0xFF057A55 else 0xFFE11D48, sizeDp = 42)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(debt.name, style = MaterialTheme.typography.titleMedium)
                                if (isPaidOff) {
                                    Surface(color = financeColors.incomeBg, shape = RoundedCornerShape(6.dp)) {
                                        Text("PAID OFF", style = MaterialTheme.typography.labelSmall, color = financeColors.income, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                            }
                            Text(
                                "${debt.lender} • ${"%.2f".format(debt.interestRate)}% APR",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { editingDebt = debt; showDebtEditor = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit debt", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { pendingDeleteId = debt.id }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete debt", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Outstanding", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(Formatters.formatMoney(debt.outstandingBalance, currency), style = MonoTextStyles.kpiAmount, color = financeColors.expense)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Monthly EMI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(Formatters.formatMoney(debt.monthlyEmi, currency), style = MonoTextStyles.rowAmount)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Installments Left", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(if (isPaidOff) "0" else "$remainingEmis mo", style = MonoTextStyles.rowAmount)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    AnimatedFinanceProgressBar(progress = progress.toFloat(), color = financeColors.income)
                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${(progress * 100).toInt()}% paid of ${Formatters.formatCompactMoney(debt.originalAmount, currency)} • Ends ${Formatters.formatDate(debt.endDateMillis, state.settings.dateFormat)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        if (!isPaidOff) {
                            FilledTonalButton(onClick = { payingDebt = debt }) {
                                Text("Pay EMI")
                            }
                        }
                    }

                    if (history.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(6.dp))
                        Text("Recent Payments", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        history.forEach { p ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${Formatters.formatShortDate(p.dateMillis)} • ${p.note.ifBlank { "EMI Payment" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "-${Formatters.formatMoney(p.amount, currency)}",
                                    style = MonoTextStyles.smallNumber,
                                    color = financeColors.income,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDebtEditor) {
        DebtEditorDialog(
            editing = editingDebt,
            currencyCode = currency,
            onSave = { onSaveDebt(it); showDebtEditor = false },
            onDismiss = { showDebtEditor = false }
        )
    }

    payingDebt?.let { debt ->
        RecordDebtPaymentDialog(
            debt = debt,
            accounts = state.accounts,
            currencyCode = currency,
            onConfirm = { amt, accId, note ->
                onRecordPayment(debt, amt, accId, note)
                payingDebt = null
            },
            onDismiss = { payingDebt = null }
        )
    }

    pendingDeleteId?.let { id ->
        ConfirmDialog(
            title = "Delete Debt?",
            message = "Remove this debt record and its payment history?",
            onConfirm = { onDeleteDebt(id); pendingDeleteId = null },
            onDismiss = { pendingDeleteId = null }
        )
    }
}

@Composable
private fun DebtEditorDialog(
    editing: DebtEntity?,
    currencyCode: String,
    onSave: (DebtEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(editing?.name.orEmpty()) }
    var lender by remember { mutableStateOf(editing?.lender.orEmpty()) }
    var originalText by remember { mutableStateOf(editing?.originalAmount?.toString() ?: "") }
    var outstandingText by remember { mutableStateOf(editing?.outstandingBalance?.toString() ?: "") }
    var rateText by remember { mutableStateOf(editing?.interestRate?.toString() ?: "8.5") }
    var emiText by remember { mutableStateOf(editing?.monthlyEmi?.toString() ?: "") }
    var tenureMonths by remember { mutableStateOf("36") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "Add Debt / Loan" else "Edit Debt") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Loan / Debt Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = lender, onValueChange = { lender = it }, label = { Text("Lender / Bank") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = originalText,
                        onValueChange = { originalText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Original (${Formatters.symbolFor(currencyCode)})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = outstandingText,
                        onValueChange = { outstandingText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Outstanding") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Interest %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = emiText,
                        onValueChange = { emiText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Monthly EMI") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = tenureMonths,
                    onValueChange = { tenureMonths = it.filter { c -> c.isDigit() } },
                    label = { Text("Remaining Tenure (Months)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val orig = originalText.toDoubleOrNull()
                val out = outstandingText.toDoubleOrNull() ?: orig
                val emi = emiText.toDoubleOrNull() ?: 0.0
                val rate = rateText.toDoubleOrNull() ?: 0.0
                if (name.isBlank() || orig == null || orig <= 0.0 || out == null || out < 0.0) {
                    error = "Enter a valid loan name and amounts."
                } else {
                    val now = System.currentTimeMillis()
                    val months = (tenureMonths.toIntOrNull() ?: 36).coerceIn(1, 360)
                    onSave(
                        DebtEntity(
                            id = editing?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            lender = lender.trim().ifBlank { "Bank" },
                            originalAmount = orig,
                            outstandingBalance = out,
                            interestRate = rate,
                            monthlyEmi = emi,
                            startDateMillis = editing?.startDateMillis ?: now,
                            endDateMillis = editing?.endDateMillis ?: (now + months * 30L * 24 * 60 * 60 * 1000),
                            createdAt = editing?.createdAt ?: now
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun RecordDebtPaymentDialog(
    debt: DebtEntity,
    accounts: List<AccountEntity>,
    currencyCode: String,
    onConfirm: (Double, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var amountText by remember { mutableStateOf(if (debt.monthlyEmi > 0) debt.monthlyEmi.toString() else "") }
    var accountId by remember { mutableStateOf(accounts.firstOrNull()?.id.orEmpty()) }
    var note by remember { mutableStateOf("Monthly EMI") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Payment — ${debt.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Payment Amount (${Formatters.symbolFor(currencyCode)})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SelectorField(
                    label = "Pay From Account",
                    selectedText = accounts.firstOrNull { it.id == accountId }?.name ?: "External / Do not deduct",
                    options = listOf("") + accounts.map { it.id },
                    optionLabel = { id -> if (id.isEmpty()) "External / Do not deduct" else (accounts.firstOrNull { it.id == id }?.name ?: "") },
                    onSelect = { accountId = it }
                )
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountText.toDoubleOrNull()
                if (amt == null || amt <= 0.0) error = "Enter a positive payment amount."
                else onConfirm(amt, accountId, note.trim())
            }) { Text("Record Payment") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
