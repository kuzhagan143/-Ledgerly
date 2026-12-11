package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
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
    var expandedInvId by remember { mutableStateOf<String?>(null) }

    val totalIsGain = snap.totalInvestmentPnL >= 0.0
    val totalPnlSign = if (totalIsGain) "+" else ""
    val totalRoiSign = if (snap.totalInvestmentRoiPercent >= 0.0) "+" else ""

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("investments_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Total Portfolio Value Card
        item {
            LedgerlyCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Total portfolio value",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatMoney(snap.totalInvestmentValue, currency),
                            style = MonoTextStyles.heroAmount,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Surface(
                        color = if (snap.totalInvestmentRoiPercent >= 0.0) MaterialTheme.colorScheme.primaryContainer else financeColors.expenseBg,
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (snap.totalInvestmentRoiPercent >= 0.0) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                                contentDescription = null,
                                tint = if (snap.totalInvestmentRoiPercent >= 0.0) MaterialTheme.colorScheme.onPrimaryContainer else financeColors.expense,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "$totalRoiSign${"%.1f".format(snap.totalInvestmentRoiPercent)}%",
                                style = MonoTextStyles.smallNumber,
                                fontWeight = FontWeight.SemiBold,
                                color = if (snap.totalInvestmentRoiPercent >= 0.0) MaterialTheme.colorScheme.onPrimaryContainer else financeColors.expense
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(thickness = 0.7.dp, color = financeColors.cardBorder)
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Invested capital",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = Formatters.formatMoney(snap.totalInvested, currency),
                            style = MonoTextStyles.kpiAmount,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "Total gain",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "$totalPnlSign${Formatters.formatMoney(snap.totalInvestmentPnL, currency)}",
                            style = MonoTextStyles.kpiAmount,
                            color = if (totalIsGain) financeColors.income else financeColors.expense,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { showAddDialog = true },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_investment_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Holding", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Asset Allocation Donut Card
        if (snap.assetAllocation.isNotEmpty()) {
            item {
                val classCount = snap.assetAllocation.size
                LedgerlyCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Asset allocation",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$classCount ${if (classCount == 1) "asset class" else "asset classes"}",
                            style = MonoTextStyles.smallNumber,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
                    actionLabel = "Add Holding",
                    onAction = { showAddDialog = true }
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
                        text = "Holdings",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${state.investments.size} ${if (state.investments.size == 1) "position" else "positions"}",
                        style = MonoTextStyles.smallNumber,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                LedgerlyCard(contentPadding = PaddingValues(0.dp)) {
                    state.investments.forEachIndexed { index, inv ->
                        val isGain = inv.profitLoss >= 0
                        val pnlColor = if (isGain) financeColors.income else financeColors.expense
                        val sign = if (isGain) "+" else ""
                        val isExpanded = expandedInvId == inv.id
                        var menuExpanded by remember { mutableStateOf(false) }
                        val logs = remember(state.investmentLogs, inv.id) {
                            state.investmentLogs.filter { it.investmentId == inv.id }.take(3)
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedInvId = if (isExpanded) null else inv.id }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = iconForInvestmentType(inv.investmentType),
                                        contentDescription = inv.name,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = inv.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${inv.investmentType.label} · ${"%.2f".format(inv.units)} units",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = Formatters.formatMoney(inv.currentValue, currency),
                                        style = MonoTextStyles.rowAmount,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "$sign${"%.1f".format(inv.roiPercent)}% ($sign${Formatters.formatCompactMoney(inv.profitLoss, currency)})",
                                        style = MonoTextStyles.smallNumber,
                                        color = pnlColor
                                    )
                                }
                                Box {
                                    IconButton(
                                        onClick = { menuExpanded = true },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.MoreVert,
                                            contentDescription = "Holding actions",
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = menuExpanded,
                                        onDismissRequest = { menuExpanded = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Update Market Price") },
                                            leadingIcon = { Icon(Icons.Default.Edit, null, modifier = Modifier.size(18.dp)) },
                                            onClick = {
                                                menuExpanded = false
                                                updatingValueInv = inv
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Buy / Sell Trade") },
                                            leadingIcon = { Icon(Icons.Default.SwapHoriz, null, modifier = Modifier.size(18.dp)) },
                                            onClick = {
                                                menuExpanded = false
                                                tradingInv = inv
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Delete Holding", color = MaterialTheme.colorScheme.error) },
                                            leadingIcon = { Icon(Icons.Default.DeleteOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) },
                                            onClick = {
                                                menuExpanded = false
                                                pendingDeleteId = inv.id
                                            }
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = isExpanded) {
                                Column(modifier = Modifier.padding(top = 12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text("Invested", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(Formatters.formatCompactMoney(inv.totalInvested, currency), style = MonoTextStyles.smallNumber)
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("Avg buy", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(Formatters.formatMoney(inv.purchasePrice, currency, true), style = MonoTextStyles.smallNumber)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("Manual price", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(Formatters.formatMoney(inv.currentUnitPrice, currency, true), style = MonoTextStyles.smallNumber)
                                        }
                                    }

                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = { updatingValueInv = inv },
                                            shape = CircleShape,
                                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Update Price", style = MaterialTheme.typography.labelLarge)
                                        }
                                        FilledTonalButton(
                                            onClick = { tradingInv = inv },
                                            shape = CircleShape,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Buy / Sell", style = MaterialTheme.typography.labelLarge)
                                        }
                                        IconButton(
                                            onClick = { pendingDeleteId = inv.id },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = "Delete investment",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    if (logs.isNotEmpty()) {
                                        Spacer(Modifier.height(10.dp))
                                        HorizontalDivider(thickness = 0.7.dp, color = financeColors.cardBorder)
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Recent trades",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        logs.forEach { log ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 2.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "${Formatters.formatShortDate(log.dateMillis)} · ${log.action.label} (${"%.2f".format(log.units)}u)",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = Formatters.formatCompactMoney(log.totalAmount, currency),
                                                    style = MonoTextStyles.smallNumber
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (index < state.investments.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.7.dp,
                                color = financeColors.cardBorder,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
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
