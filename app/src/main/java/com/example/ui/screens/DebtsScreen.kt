package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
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

    val activeDebtsCount = remember(state.debts) { state.debts.count { it.outstandingBalance > 0.01 } }
    val totalMonthlyEmi = remember(state.debts) { state.debts.filter { it.outstandingBalance > 0.01 }.sumOf { it.monthlyEmi } }
    val totalLent = 0.0

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("debts_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Total Owed vs Lent Summary Pair
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LedgerlyCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Total owed",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(financeColors.expenseBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.ArrowUpward,
                                    contentDescription = "Total owed",
                                    tint = financeColors.expense,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = Formatters.formatMoney(snap.totalOutstandingDebt, currency),
                            style = MonoTextStyles.kpiAmount,
                            color = if (snap.totalOutstandingDebt > 0.01) financeColors.expense else financeColors.income,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "$activeDebtsCount active · ${snap.debtRepaidPercent.toInt()}% repaid",
                            style = MonoTextStyles.smallNumber,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    LedgerlyCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Total lent",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(financeColors.incomeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.ArrowDownward,
                                    contentDescription = "Total lent",
                                    tint = financeColors.income,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = Formatters.formatMoney(totalLent, currency),
                            style = MonoTextStyles.kpiAmount,
                            color = financeColors.income,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Receivables",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Button(
                    onClick = { editingDebt = null; showDebtEditor = true },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_debt_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Debt", style = MaterialTheme.typography.labelLarge)
                }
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
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Loans & EMIs",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${Formatters.formatMoney(totalMonthlyEmi, currency)} / mo",
                        style = MonoTextStyles.smallNumber,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(state.debts, key = { it.id }) { debt ->
                val repaid = (debt.originalAmount - debt.outstandingBalance).coerceAtLeast(0.0)
                val progress = if (debt.originalAmount > 0.0) (repaid / debt.originalAmount).coerceIn(0.0, 1.0) else 1.0
                val remainingEmis = FinancialCalculator.remainingInstallments(debt)
                val isPaidOff = debt.outstandingBalance <= 0.01
                val history = remember(state.debtPayments, debt.id) {
                    state.debtPayments.filter { it.debtId == debt.id }.take(3)
                }

                LedgerlyCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isPaidOff) financeColors.incomeBg else financeColors.expenseBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPaidOff) Icons.Default.CreditScore else Icons.Default.AccountBalance,
                                contentDescription = debt.name,
                                tint = if (isPaidOff) financeColors.income else financeColors.expense,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = debt.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isPaidOff) {
                                    Surface(color = financeColors.incomeBg, shape = CircleShape) {
                                        Text(
                                            text = "Paid off",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = financeColors.income,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${"%.2f".format(debt.interestRate)}% p.a. · ${if (isPaidOff) "Settled" else "$remainingEmis mo remaining"}",
                                style = MonoTextStyles.smallNumber,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = Formatters.formatMoney(debt.outstandingBalance, currency),
                                style = MonoTextStyles.rowAmount,
                                color = if (isPaidOff) financeColors.income else financeColors.expense
                            )
                            Text(
                                text = "of ${Formatters.formatCompactMoney(debt.originalAmount, currency)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    AnimatedFinanceProgressBar(
                        progress = progress.toFloat(),
                        color = financeColors.income
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${debt.lender} · ${(progress * 100).toInt()}% repaid",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Ends ${Formatters.formatDate(debt.endDateMillis, state.settings.dateFormat)}",
                            style = MonoTextStyles.smallNumber,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(thickness = 0.7.dp, color = financeColors.cardBorder)
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Minimum due",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${Formatters.formatMoney(debt.monthlyEmi, currency)} / mo",
                                style = MonoTextStyles.rowAmount,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = { editingDebt = debt; showDebtEditor = true },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "Edit debt",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { pendingDeleteId = debt.id },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "Delete debt",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                            if (!isPaidOff) {
                                FilledTonalButton(
                                    onClick = { payingDebt = debt },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text("Log Payment", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    if (history.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(thickness = 0.7.dp, color = financeColors.cardBorder)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Recent payments",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        history.forEach { p ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${Formatters.formatShortDate(p.dateMillis)} · ${p.note.ifBlank { "EMI Payment" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "-${Formatters.formatMoney(p.amount, currency)}",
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
