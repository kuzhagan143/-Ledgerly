package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.domain.Formatters
import com.example.ui.LedgerlyUiState
import com.example.ui.components.*
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoTextStyles
import java.util.UUID

@Composable
fun InvestmentsScreen(
    state: LedgerlyUiState,
    onAddInvestment: (InvestmentEntity, String) -> Unit,
    onUpdateMarketPrice: (InvestmentEntity, Double, String) -> Unit,
    onTradeInvestment: (InvestmentEntity, InvestmentAction, Double, Double, String, String) -> Unit,
    onDeleteInvestment: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val snap = state.snapshot
    val currency = state.settings.currencyCode
    val financeColors = LocalFinanceColors.current
    val assetSlices = remember(snap.assetAllocation) {
        snap.assetAllocation.map {
            DonutSlice(it.type.name, it.type.label, it.currentValue, it.percentage, Color(it.colorHex))
        }
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var updatingValueInv by remember { mutableStateOf<InvestmentEntity?>(null) }
    var tradingInv by remember { mutableStateOf<InvestmentEntity?>(null) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("investments_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Portfolio Summary Card
        item {
            LedgerlyCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Portfolio value", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    "Manual prices",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(Formatters.formatMoney(snap.totalInvestmentValue, currency), style = MonoTextStyles.heroAmount)
                    }
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("add_investment_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Total Invested", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Formatters.formatMoney(snap.totalInvested, currency), style = MonoTextStyles.rowAmount)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Profit / Loss", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val pnlColor = if (snap.totalInvestmentPnL >= 0) financeColors.income else financeColors.expense
                        val sign = if (snap.totalInvestmentPnL >= 0) "+" else ""
                        Text("$sign${Formatters.formatMoney(snap.totalInvestmentPnL, currency)}", style = MonoTextStyles.rowAmount, color = pnlColor)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("ROI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val roiColor = if (snap.totalInvestmentRoiPercent >= 0) financeColors.income else financeColors.expense
                        val sign = if (snap.totalInvestmentRoiPercent >= 0) "+" else ""
                        Text("$sign${"%.1f".format(snap.totalInvestmentRoiPercent)}%", style = MonoTextStyles.rowAmount, color = roiColor)
                    }
                }
            }
        }

        // Investment Allocation Chart
        if (snap.assetAllocation.isNotEmpty()) {
            item {
                LedgerlyCard {
                    SectionHeader(
                        title = "Asset Allocation",
                        subtitle = "Distribution by investment class"
                    )
                    Spacer(Modifier.height(12.dp))
                    InteractiveDonutChart(
                        slices = assetSlices,
                        totalLabel = "Portfolio",
                        currencyCode = currency
                    )
                }
            }
        }

        if (state.investments.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.CandlestickChart,
                    title = "No investments tracked yet",
                    description = "Add Stocks, Mutual Funds, ETFs, Gold, Bonds, Fixed Deposits, or Crypto and update values manually anytime.",
                    actionLabel = "Add Investment",
                    onAction = { showAddDialog = true }
                )
            }
        } else {
            items(state.investments, key = { it.id }) { inv ->
                val isGain = inv.profitLoss >= 0
                val pnlColor = if (isGain) financeColors.income else financeColors.expense
                val sign = if (isGain) "+" else ""
                val logs = remember(state.investmentLogs, inv.id) {
                    state.investmentLogs.filter { it.investmentId == inv.id }.take(3)
                }

                LedgerlyCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(iconForInvestmentType(inv.investmentType), contentDescription = inv.name, tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(inv.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${inv.investmentType.label} • ${"%.2f".format(inv.units)} units",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { pendingDeleteId = inv.id }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete investment", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Invested", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(Formatters.formatCompactMoney(inv.totalInvested, currency), style = MonoTextStyles.smallNumber)
                            Text("Avg ${Formatters.formatMoney(inv.purchasePrice, currency, true)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Current Value", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(Formatters.formatCompactMoney(inv.currentValue, currency), style = MonoTextStyles.rowAmount)
                            Text("Manual ${Formatters.formatMoney(inv.currentUnitPrice, currency, true)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("P&L / ROI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$sign${Formatters.formatCompactMoney(inv.profitLoss, currency)}", style = MonoTextStyles.smallNumber, color = pnlColor, fontWeight = FontWeight.Bold)
                            Text("$sign${"%.1f".format(inv.roiPercent)}%", style = MaterialTheme.typography.labelSmall, color = pnlColor)
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { updatingValueInv = inv },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Update Price")
                        }
                        FilledTonalButton(
                            onClick = { tradingInv = inv },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Buy / Sell")
                        }
                    }

                    if (logs.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(6.dp))
                        Text("History", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        logs.forEach { log ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${Formatters.formatShortDate(log.dateMillis)} • ${log.action.label} (${"%.2f".format(log.units)}u)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(Formatters.formatCompactMoney(log.totalAmount, currency), style = MonoTextStyles.smallNumber)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddInvestmentDialog(
            accounts = state.accounts,
            currencyCode = currency,
            onSave = { inv, accId ->
                onAddInvestment(inv, accId)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    updatingValueInv?.let { inv ->
        UpdateMarketValueDialog(
            investment = inv,
            currencyCode = currency,
            onConfirm = { price, note ->
                onUpdateMarketPrice(inv, price, note)
                updatingValueInv = null
            },
            onDismiss = { updatingValueInv = null }
        )
    }

    tradingInv?.let { inv ->
        TradeInvestmentDialog(
            investment = inv,
            accounts = state.accounts,
            currencyCode = currency,
            onConfirm = { action, units, price, accId, note ->
                onTradeInvestment(inv, action, units, price, accId, note)
                tradingInv = null
            },
            onDismiss = { tradingInv = null }
        )
    }

    pendingDeleteId?.let { id ->
        ConfirmDialog(
            title = "Delete Investment?",
            message = "Remove this holding and its history from your portfolio?",
            onConfirm = { onDeleteInvestment(id); pendingDeleteId = null },
            onDismiss = { pendingDeleteId = null }
        )
    }
}

@Composable
private fun AddInvestmentDialog(
    accounts: List<AccountEntity>,
    currencyCode: String,
    onSave: (InvestmentEntity, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(InvestmentType.MUTUAL_FUNDS) }
    var unitsText by remember { mutableStateOf("") }
    var buyPriceText by remember { mutableStateOf("") }
    var currentPriceText by remember { mutableStateOf("") }
    var accountId by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Investment") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Investment Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                SelectorField(
                    label = "Asset Class",
                    selectedText = type.label,
                    options = InvestmentType.entries,
                    optionLabel = { it.label },
                    onSelect = { type = it }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = unitsText,
                        onValueChange = { unitsText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Units / Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = buyPriceText,
                        onValueChange = { buyPriceText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Buy Price (${Formatters.symbolFor(currencyCode)})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = currentPriceText,
                    onValueChange = { currentPriceText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Current Manual Price (Optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SelectorField(
                    label = "Debit Funding Account (Optional)",
                    selectedText = accounts.firstOrNull { it.id == accountId }?.name ?: "Existing Holding (No Debit)",
                    options = listOf("") + accounts.map { it.id },
                    optionLabel = { id -> if (id.isEmpty()) "Existing Holding (No Debit)" else (accounts.firstOrNull { it.id == id }?.name ?: "") },
                    onSelect = { accountId = it }
                )
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val units = unitsText.toDoubleOrNull()
                val buy = buyPriceText.toDoubleOrNull()
                val cur = currentPriceText.toDoubleOrNull() ?: buy
                if (name.isBlank() || units == null || units <= 0.0 || buy == null || buy <= 0.0 || cur == null || cur < 0.0) {
                    error = "Enter a valid name, positive units, and buy price."
                } else {
                    onSave(
                        InvestmentEntity(
                            id = UUID.randomUUID().toString(),
                            name = name.trim(),
                            assetType = type.name,
                            purchaseDateMillis = System.currentTimeMillis(),
                            purchasePrice = buy,
                            units = units,
                            currentUnitPrice = cur
                        ),
                        accountId
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun UpdateMarketValueDialog(
    investment: InvestmentEntity,
    currencyCode: String,
    onConfirm: (Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    var priceText by remember { mutableStateOf(investment.currentUnitPrice.toString()) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manual Valuation — ${investment.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Enter the latest per-unit market price or NAV manually. Ledgerly does not fabricate live quotes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Current Price per Unit (${Formatters.symbolFor(currencyCode)})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val p = priceText.toDoubleOrNull()
                if (p == null || p < 0.0) error = "Enter a valid non-negative price."
                else onConfirm(p, note.trim())
            }) { Text("Update") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun TradeInvestmentDialog(
    investment: InvestmentEntity,
    accounts: List<AccountEntity>,
    currencyCode: String,
    onConfirm: (InvestmentAction, Double, Double, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var action by remember { mutableStateOf(InvestmentAction.BUY) }
    var unitsText by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf(investment.currentUnitPrice.toString()) }
    var accountId by remember { mutableStateOf(accounts.firstOrNull()?.id.orEmpty()) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buy / Sell — ${investment.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(InvestmentAction.BUY, InvestmentAction.SELL).forEachIndexed { idx, act ->
                        SegmentedButton(
                            selected = action == act,
                            onClick = { action = act },
                            shape = SegmentedButtonDefaults.itemShape(idx, 2)
                        ) { Text(act.label) }
                    }
                }
                OutlinedTextField(
                    value = unitsText,
                    onValueChange = { unitsText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Units (Held: ${"%.2f".format(investment.units)})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Price per Unit (${Formatters.symbolFor(currencyCode)})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SelectorField(
                    label = if (action == InvestmentAction.BUY) "Debit Account" else "Credit Account",
                    selectedText = accounts.firstOrNull { it.id == accountId }?.name ?: "Do not link account",
                    options = listOf("") + accounts.map { it.id },
                    optionLabel = { id -> if (id.isEmpty()) "Do not link account" else (accounts.firstOrNull { it.id == id }?.name ?: "") },
                    onSelect = { accountId = it }
                )
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val u = unitsText.toDoubleOrNull()
                val p = priceText.toDoubleOrNull()
                when {
                    u == null || u <= 0.0 || p == null || p <= 0.0 -> error = "Enter positive units and price."
                    action == InvestmentAction.SELL && u > investment.units -> error = "Cannot sell more units than currently held."
                    else -> onConfirm(action, u, p, accountId, note.trim())
                }
            }) { Text("Confirm ${action.label}") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
