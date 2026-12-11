package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.domain.Formatters
import com.example.domain.NotificationSeverity
import com.example.ui.AppModule
import com.example.ui.LedgerlyUiState
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoTextStyles

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchSheet(
    state: LedgerlyUiState,
    onNavigate: (AppModule) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    val currency = state.settings.currencyCode

    val matchedTxs = remember(q, state.transactions) {
        if (q.isEmpty()) state.transactions.take(5)
        else state.transactions.filter {
            it.description.lowercase().contains(q) || it.notes.lowercase().contains(q)
        }.take(8)
    }
    val matchedAccounts = remember(q, state.snapshot.accountSummaries) {
        if (q.isEmpty()) emptyList()
        else state.snapshot.accountSummaries.filter {
            it.account.name.lowercase().contains(q) || it.account.institution.lowercase().contains(q)
        }
    }
    val matchedGoals = remember(q, state.goals) {
        if (q.isEmpty()) emptyList()
        else state.goals.filter { it.name.lowercase().contains(q) }
    }
    val matchedDebts = remember(q, state.debts) {
        if (q.isEmpty()) emptyList()
        else state.debts.filter { it.name.lowercase().contains(q) || it.lender.lowercase().contains(q) }
    }
    val matchedInvestments = remember(q, state.investments) {
        if (q.isEmpty()) emptyList()
        else state.investments.filter { it.name.lowercase().contains(q) || it.investmentType.label.lowercase().contains(q) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text("Quick search", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search transactions, accounts, goals, debts, investments...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (matchedAccounts.isNotEmpty()) {
                    item { Text("Accounts", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
                    items(matchedAccounts) { acc ->
                        SearchRow(
                            title = acc.account.name,
                            subtitle = acc.account.accountType.label,
                            trailing = Formatters.formatMoney(acc.currentBalance, currency),
                            onClick = { onNavigate(AppModule.ACCOUNTS); onDismiss() }
                        )
                    }
                }
                if (matchedTxs.isNotEmpty()) {
                    item {
                        Text(
                            if (q.isEmpty()) "Recent transactions" else "Transactions",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(matchedTxs) { tx ->
                        SearchRow(
                            title = tx.description,
                            subtitle = Formatters.formatDate(tx.dateMillis, state.settings.dateFormat),
                            trailing = Formatters.formatMoney(tx.amount, currency),
                            onClick = { onNavigate(AppModule.TRANSACTIONS); onDismiss() }
                        )
                    }
                }
                if (matchedGoals.isNotEmpty()) {
                    item { Text("Savings goals", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
                    items(matchedGoals) { g ->
                        SearchRow(
                            title = g.name,
                            subtitle = "Target ${Formatters.formatMoney(g.targetAmount, currency)}",
                            trailing = Formatters.formatMoney(g.savedAmount, currency),
                            onClick = { onNavigate(AppModule.GOALS); onDismiss() }
                        )
                    }
                }
                if (matchedDebts.isNotEmpty()) {
                    item { Text("Debts & loans", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
                    items(matchedDebts) { d ->
                        SearchRow(
                            title = d.name,
                            subtitle = d.lender,
                            trailing = Formatters.formatMoney(d.outstandingBalance, currency),
                            onClick = { onNavigate(AppModule.DEBTS); onDismiss() }
                        )
                    }
                }
                if (matchedInvestments.isNotEmpty()) {
                    item { Text("Investments", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
                    items(matchedInvestments) { inv ->
                        SearchRow(
                            title = inv.name,
                            subtitle = inv.investmentType.label,
                            trailing = Formatters.formatMoney(inv.currentValue, currency),
                            onClick = { onNavigate(AppModule.INVESTMENTS); onDismiss() }
                        )
                    }
                }
                if (q.isNotEmpty() && matchedTxs.isEmpty() && matchedAccounts.isEmpty() &&
                    matchedGoals.isEmpty() && matchedDebts.isEmpty() && matchedInvestments.isEmpty()
                ) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.SearchOff,
                            title = "No matches found",
                            description = "Try a different keyword for transactions, accounts, or holdings."
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchRow(title: String, subtitle: String, trailing: String, onClick: () -> Unit) {
    val financeColors = LocalFinanceColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = financeColors.surfaceLow,
        border = BorderStroke(0.8.dp, financeColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            Text(trailing, style = MonoTextStyles.rowAmount, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    state: LedgerlyUiState,
    onNavigate: (AppModule) -> Unit,
    onDismiss: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val items = state.snapshot.notifications

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text("Financial alerts & insights", style = MaterialTheme.typography.titleLarge)
            Text(
                "Real-time budget alerts, bill reminders, and goal milestones",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))

            if (items.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.NotificationsNone,
                    title = "You're all caught up",
                    description = "No over-budget alerts or urgent upcoming bills right now."
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(items, key = { it.id }) { n ->
                        val (tint, bg, icon) = when (n.severity) {
                            NotificationSeverity.ALERT -> Triple(financeColors.expense, financeColors.expenseBg, Icons.Default.ErrorOutline)
                            NotificationSeverity.WARNING -> Triple(financeColors.warning, financeColors.warningBg, Icons.Default.WarningAmber)
                            NotificationSeverity.SUCCESS -> Triple(financeColors.income, financeColors.incomeBg, Icons.Default.EmojiEvents)
                            NotificationSeverity.INFO -> Triple(financeColors.transfer, financeColors.transferBg, Icons.AutoMirrored.Filled.EventNote)
                        }
                        LedgerlyCard(
                            onClick = {
                                val mod = AppModule.entries.firstOrNull { it.name == n.targetModule } ?: AppModule.DASHBOARD
                                onNavigate(mod)
                                onDismiss()
                            },
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = n.title, tint = tint, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(n.title, style = MaterialTheme.typography.titleSmall)
                                    Text(n.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
