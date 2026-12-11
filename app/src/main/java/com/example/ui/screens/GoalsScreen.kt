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
fun GoalsScreen(
    state: LedgerlyUiState,
    onSaveGoal: (GoalEntity) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onAddContribution: (GoalEntity, Double, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = state.settings.currencyCode
    val financeColors = LocalFinanceColors.current
    var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var showGoalEditor by remember { mutableStateOf(false) }
    var contributingGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val totalSaved = remember(state.goals) { state.goals.sumOf { it.savedAmount } }
    val totalTarget = remember(state.goals) { state.goals.sumOf { it.targetAmount } }
    val fundedRatio = if (totalTarget > 0.0) (totalSaved / totalTarget).coerceIn(0.0, 1.0) else 0.0
    val fundedPercent = if (totalTarget > 0.0) ((totalSaved / totalTarget) * 100.0).toInt().coerceAtLeast(0) else 0
    val goalCountLabel = if (state.goals.size == 1) "1 goal" else "${state.goals.size} goals"

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("goals_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Total Saved KPI Summary Card
        item {
            LedgerlyCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Total saved across $goalCountLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatMoney(totalSaved, currency),
                            style = MonoTextStyles.heroAmount,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Surface(
                        color = financeColors.incomeBg,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "$fundedPercent% funded",
                            style = MonoTextStyles.smallNumber,
                            color = financeColors.income,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                AnimatedFinanceProgressBar(
                    progress = fundedRatio.toFloat(),
                    color = financeColors.income
                )

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(thickness = 0.7.dp, color = financeColors.cardBorder)
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Combined target",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = Formatters.formatMoney(totalTarget, currency),
                            style = MonoTextStyles.rowAmount,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Button(
                        onClick = { editingGoal = null; showGoalEditor = true },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("add_goal_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New Goal", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        if (state.goals.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Flag,
                    title = "Set your first financial goal",
                    description = "Save intentionally for an Emergency Fund, Home, Vacation, or Retirement.",
                    actionLabel = "Create Goal",
                    onAction = { editingGoal = null; showGoalEditor = true }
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
                        text = "Active goals",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${state.goals.size} active",
                        style = MonoTextStyles.smallNumber,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(state.goals, key = { it.id }) { goal ->
                val pct = if (goal.targetAmount > 0.0) (goal.savedAmount / goal.targetAmount).coerceIn(0.0, 1.0) else 0.0
                val pctInt = if (goal.targetAmount > 0.0) ((goal.savedAmount / goal.targetAmount) * 100.0).toInt().coerceAtLeast(0) else 0
                val remaining = (goal.targetAmount - goal.savedAmount).coerceAtLeast(0.0)
                val isComplete = goal.savedAmount >= goal.targetAmount && goal.targetAmount > 0.0
                val accentColor = if (isComplete) financeColors.income else Color(goal.colorHex)
                val logs = remember(state.goalContributions, goal.id) {
                    state.goalContributions.filter { it.goalId == goal.id }.take(3)
                }

                LedgerlyCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryIconBadge(iconKey = goal.iconKey, colorHex = goal.colorHex, sizeDp = 40)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = goal.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isComplete) {
                                    Surface(color = financeColors.incomeBg, shape = CircleShape) {
                                        Text(
                                            text = "Completed",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = financeColors.income,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Target: ${Formatters.formatDate(goal.targetDateMillis, state.settings.dateFormat)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (goal.description.isNotBlank()) {
                                Text(
                                    text = goal.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "$pctInt%",
                            style = MonoTextStyles.rowAmount,
                            color = accentColor
                        )
                        IconButton(
                            onClick = { editingGoal = goal; showGoalEditor = true },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Edit goal",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { pendingDeleteId = goal.id },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Delete goal",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = Formatters.formatMoney(goal.savedAmount, currency),
                                style = MonoTextStyles.kpiAmount,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "of ${Formatters.formatMoney(goal.targetAmount, currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(bottom = 1.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isComplete) "Goal reached" else "${Formatters.formatCompactMoney(remaining, currency)} left",
                            style = MonoTextStyles.smallNumber,
                            color = if (isComplete) financeColors.income else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    AnimatedFinanceProgressBar(progress = pct.toFloat(), color = accentColor)

                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { contributingGoal = goal },
                        shape = CircleShape,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Contribution", style = MaterialTheme.typography.labelLarge)
                    }

                    if (logs.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(thickness = 0.7.dp, color = financeColors.cardBorder)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Recent contributions",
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
                                    text = "${Formatters.formatShortDate(log.dateMillis)} · ${log.note.ifBlank { "Contribution" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "+${Formatters.formatMoney(log.amount, currency)}",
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

    if (showGoalEditor) {
        GoalEditorDialog(
            editing = editingGoal,
            currencyCode = currency,
            onSave = { onSaveGoal(it); showGoalEditor = false },
            onDismiss = { showGoalEditor = false }
        )
    }

    contributingGoal?.let { goal ->
        ContributeGoalDialog(
            goal = goal,
            accounts = state.accounts,
            currencyCode = currency,
            onConfirm = { amount, accId, note ->
                onAddContribution(goal, amount, accId, note)
                contributingGoal = null
            },
            onDismiss = { contributingGoal = null }
        )
    }

    pendingDeleteId?.let { id ->
        ConfirmDialog(
            title = "Delete Savings Goal?",
            message = "This removes the goal and its contribution log.",
            onConfirm = { onDeleteGoal(id); pendingDeleteId = null },
            onDismiss = { pendingDeleteId = null }
        )
    }
}

@Composable
private fun GoalEditorDialog(
    editing: GoalEntity?,
    currencyCode: String,
    onSave: (GoalEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(editing?.name.orEmpty()) }
    var description by remember { mutableStateOf(editing?.description.orEmpty()) }
    var targetText by remember { mutableStateOf(editing?.targetAmount?.toString() ?: "") }
    var savedText by remember { mutableStateOf(editing?.savedAmount?.toString() ?: "0") }
    var monthsAhead by remember { mutableStateOf("12") }
    var iconKey by remember { mutableStateOf(editing?.iconKey ?: "savings") }
    var colorHex by remember { mutableLongStateOf(editing?.colorHex ?: 0xFF0C5E44) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "New Savings Goal" else "Edit Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Goal Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Target Amount (${Formatters.symbolFor(currencyCode)})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = savedText,
                        onValueChange = { savedText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Saved So Far") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = monthsAhead,
                        onValueChange = { monthsAhead = it.filter { c -> c.isDigit() } },
                        label = { Text("Target (Months)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(swatchColorChoices) { hex ->
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (colorHex == hex) Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val target = targetText.toDoubleOrNull()
                val saved = savedText.toDoubleOrNull() ?: 0.0
                if (name.isBlank() || target == null || target <= 0.0) {
                    error = "Enter a valid goal name and target amount."
                } else {
                    val m = (monthsAhead.toIntOrNull() ?: 12).coerceIn(1, 360)
                    val targetDate = editing?.targetDateMillis ?: (System.currentTimeMillis() + m * 30L * 24 * 60 * 60 * 1000)
                    onSave(
                        GoalEntity(
                            id = editing?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            description = description.trim(),
                            targetAmount = target,
                            savedAmount = saved.coerceAtLeast(0.0),
                            targetDateMillis = targetDate,
                            iconKey = iconKey,
                            colorHex = colorHex,
                            createdAt = editing?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ContributeGoalDialog(
    goal: GoalEntity,
    accounts: List<AccountEntity>,
    currencyCode: String,
    onConfirm: (Double, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var accountId by remember { mutableStateOf(accounts.firstOrNull()?.id.orEmpty()) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Contribute to ${goal.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Contribution Amount (${Formatters.symbolFor(currencyCode)})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SelectorField(
                    label = "Deduct From Account (Optional)",
                    selectedText = accounts.firstOrNull { it.id == accountId }?.name ?: "External / Do not deduct",
                    options = listOf("") + accounts.map { it.id },
                    optionLabel = { id -> if (id.isEmpty()) "External / Do not deduct" else (accounts.firstOrNull { it.id == id }?.name ?: "") },
                    onSelect = { accountId = it }
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountText.toDoubleOrNull()
                if (amt == null || amt <= 0.0) {
                    error = "Enter a valid positive amount."
                } else {
                    onConfirm(amt, accountId, note.trim())
                }
            }) { Text("Add Contribution") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
