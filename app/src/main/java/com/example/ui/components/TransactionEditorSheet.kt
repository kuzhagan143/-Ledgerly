package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.domain.Formatters
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoTextStyles

private val editorTxTypes = listOf(
    TransactionType.EXPENSE,
    TransactionType.INCOME,
    TransactionType.TRANSFER
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionEditorSheet(
    editing: TransactionEntity?,
    initialType: TransactionType = TransactionType.EXPENSE,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    currencyCode: String,
    dateFormat: String,
    onSave: (TransactionEntity) -> Unit,
    onDelete: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
    accountBalances: Map<String, Double> = emptyMap()
) {
    val financeColors = LocalFinanceColors.current

    var txType by remember { mutableStateOf(editing?.txType ?: initialType) }
    var amountText by remember {
        mutableStateOf(
            editing?.amount?.let {
                if (it > 0) {
                    if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
                } else ""
            } ?: ""
        )
    }
    var selectedAccountId by remember { mutableStateOf(editing?.accountId ?: accounts.firstOrNull()?.id.orEmpty()) }
    var selectedToAccountId by remember {
        mutableStateOf(
            editing?.toAccountId?.takeIf { it.isNotEmpty() }
                ?: accounts.firstOrNull { it.id != selectedAccountId }?.id.orEmpty()
        )
    }
    val matchingCategories = remember(categories, txType) {
        val targetCatType = if (txType == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
        categories.filter { it.categoryType == targetCatType }
    }
    var selectedCategoryId by remember(txType) {
        val currentValid = editing?.categoryId?.takeIf { id -> matchingCategories.any { it.id == id } }
        mutableStateOf(currentValid ?: matchingCategories.firstOrNull()?.id.orEmpty())
    }
    var subcategory by remember { mutableStateOf(editing?.subcategory.orEmpty()) }
    var paymentMethod by remember { mutableStateOf(editing?.method ?: PaymentMethod.UPI) }
    var description by remember { mutableStateOf(editing?.description.orEmpty()) }
    var notes by remember { mutableStateOf(editing?.notes.orEmpty()) }
    var dateMillis by remember { mutableLongStateOf(editing?.dateMillis ?: System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val selectedCategory = matchingCategories.firstOrNull { it.id == selectedCategoryId }
    val selectedAccount = accounts.firstOrNull { it.id == selectedAccountId }
    val selectedToAccount = accounts.firstOrNull { it.id == selectedToAccountId }

    val accentColor = when (txType) {
        TransactionType.EXPENSE -> financeColors.expense
        TransactionType.INCOME -> financeColors.income
        TransactionType.TRANSFER -> financeColors.transfer
    }

    val sheetRadius = if (MaterialTheme.shapes.extraLarge == RoundedCornerShape(20.dp)) 20.dp else 24.dp
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = sheetRadius, topEnd = sheetRadius),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Drag handle pill
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }

            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editing == null) "Add transaction" else "Edit transaction",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 3-Way Pill Segmented Selector (Expense / Income / Transfer)
            Surface(
                shape = CircleShape,
                color = financeColors.surfaceLow,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    editorTxTypes.forEach { type ->
                        val selected = txType == type
                        val pillBg = when {
                            !selected -> Color.Transparent
                            type == TransactionType.EXPENSE -> financeColors.expense
                            type == TransactionType.INCOME -> financeColors.income
                            else -> financeColors.transfer
                        }
                        val pillText = when {
                            !selected -> MaterialTheme.colorScheme.onSurfaceVariant
                            type == TransactionType.EXPENSE -> MaterialTheme.colorScheme.onError
                            type == TransactionType.INCOME -> MaterialTheme.colorScheme.onPrimary
                            else -> MaterialTheme.colorScheme.onSecondary
                        }
                        Surface(
                            onClick = { txType = type },
                            shape = CircleShape,
                            color = pillBg,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tx_type_${type.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = type.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = pillText,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Oversized Amount Hero Box
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Formatters.symbolFor(currencyCode),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (amountText.isEmpty()) {
                            Text(
                                text = "0",
                                style = MonoTextStyles.heroAmount,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            )
                        }
                        BasicTextField(
                            value = amountText,
                            onValueChange = { input ->
                                val filtered = input.filter { ch -> ch.isDigit() || ch == '.' }
                                val parts = filtered.split('.')
                                amountText = if (parts.size <= 2) filtered else "${parts[0]}.${parts[1]}"
                                errorMsg = null
                            },
                            textStyle = MonoTextStyles.heroAmount.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(accentColor),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tx_amount_input")
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = financeColors.surfaceLow,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            text = currencyCode,
                            style = MonoTextStyles.smallNumber,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            if (accounts.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Please add at least one account in the Accounts module before recording a transaction.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Horizontal Category Badge Picker (Expense / Income)
            if (txType != TransactionType.TRANSFER) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        matchingCategories.forEach { cat ->
                            val isSelected = cat.id == selectedCategoryId
                            Column(
                                modifier = Modifier
                                    .width(64.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        selectedCategoryId = cat.id
                                        subcategory = ""
                                    }
                                    .padding(vertical = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary
                                            else financeColors.surfaceLow
                                        )
                                        .border(
                                            width = if (isSelected) 1.dp else 0.8.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            shape = RoundedCornerShape(12.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = iconForKey(cat.iconKey),
                                        contentDescription = cat.name,
                                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else Color(cat.colorHex),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    val subs = selectedCategory?.subcategories.orEmpty()
                    if (subs.isNotEmpty()) {
                        SelectorField(
                            label = "Subcategory (Optional)",
                            selectedText = subcategory.ifBlank { "None" },
                            options = listOf("") + subs,
                            optionLabel = { it.ifBlank { "None" } },
                            onSelect = { subcategory = it }
                        )
                    }
                }
            }

            // Account Selector(s) + Balance Helper
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SelectorField(
                    label = if (txType == TransactionType.TRANSFER) "From Account" else "Account",
                    selectedText = selectedAccount?.name ?: "Select Account",
                    options = accounts,
                    optionLabel = { "${it.name} (${it.accountType.label})" },
                    onSelect = { selectedAccountId = it.id }
                )
                if (selectedAccount != null) {
                    val bal = accountBalances[selectedAccount.id] ?: selectedAccount.openingBalance
                    Text(
                        text = "Bal: ${Formatters.formatMoney(bal, selectedAccount.currency.ifBlank { currencyCode })}",
                        style = MonoTextStyles.smallNumber,
                        color = financeColors.onSurfaceMuted,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }

            if (txType == TransactionType.TRANSFER) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SelectorField(
                        label = "To Account",
                        selectedText = selectedToAccount?.name ?: "Select Destination",
                        options = accounts.filter { it.id != selectedAccountId },
                        optionLabel = { "${it.name} (${it.accountType.label})" },
                        onSelect = { selectedToAccountId = it.id }
                    )
                    if (selectedToAccount != null) {
                        val toBal = accountBalances[selectedToAccount.id] ?: selectedToAccount.openingBalance
                        Text(
                            text = "Bal: ${Formatters.formatMoney(toBal, selectedToAccount.currency.ifBlank { currencyCode })}",
                            style = MonoTextStyles.smallNumber,
                            color = financeColors.onSurfaceMuted,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
            }

            // Date Chip & Payment Method Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 6.dp)
                        .height(56.dp)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = "Pick date", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(Formatters.formatDate(dateMillis, dateFormat), maxLines = 1)
                }
                Box(modifier = Modifier.weight(1f)) {
                    SelectorField(
                        label = "Method",
                        selectedText = paymentMethod.label,
                        options = PaymentMethod.entries,
                        optionLabel = { it.label },
                        onSelect = { paymentMethod = it }
                    )
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                placeholder = { Text(if (txType == TransactionType.TRANSFER) "e.g., Credit card settlement" else "e.g., Groceries, Salary") },
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_description_input")
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (Optional)") },
                shape = RoundedCornerShape(12.dp),
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    when {
                        amount == null || amount <= 0.0 -> errorMsg = "Enter a valid positive amount."
                        selectedAccountId.isBlank() -> errorMsg = "Please select an account."
                        txType == TransactionType.TRANSFER && (selectedToAccountId.isBlank() || selectedToAccountId == selectedAccountId) ->
                            errorMsg = "Select a different destination account for transfers."
                        txType != TransactionType.TRANSFER && selectedCategoryId.isBlank() ->
                            errorMsg = "Please select a category."
                        else -> {
                            val entity = TransactionEntity(
                                id = editing?.id ?: java.util.UUID.randomUUID().toString(),
                                type = txType.name,
                                amount = amount,
                                dateMillis = dateMillis,
                                categoryId = if (txType == TransactionType.TRANSFER) "" else selectedCategoryId,
                                subcategory = if (txType == TransactionType.TRANSFER) "" else subcategory,
                                accountId = selectedAccountId,
                                toAccountId = if (txType == TransactionType.TRANSFER) selectedToAccountId else "",
                                paymentMethod = paymentMethod.name,
                                description = description.trim().ifBlank {
                                    if (txType == TransactionType.TRANSFER) "Account Transfer"
                                    else selectedCategory?.name ?: txType.label
                                },
                                notes = notes.trim(),
                                linkedEntityType = editing?.linkedEntityType ?: LinkedEntityType.NONE.name,
                                linkedEntityId = editing?.linkedEntityId.orEmpty(),
                                createdAt = editing?.createdAt ?: System.currentTimeMillis()
                            )
                            onSave(entity)
                            onDismiss()
                        }
                    }
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_transaction_button")
            ) {
                Text(if (editing == null) "Save transaction" else "Update transaction")
            }

            if (editing != null && onDelete != null) {
                OutlinedButton(
                    onClick = {
                        onDelete(editing.id)
                        onDismiss()
                    },
                    shape = CircleShape,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete transaction")
                }
            }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { dateMillis = it }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}
