package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.domain.Formatters
import com.example.ui.theme.MonoTextStyles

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
    onDismiss: () -> Unit
) {
    var txType by remember { mutableStateOf(editing?.txType ?: initialType) }
    var amountText by remember { mutableStateOf(editing?.amount?.let { if (it > 0) it.toString() else "" } ?: "") }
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

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editing == null) "New Transaction" else "Edit Transaction",
                    style = MaterialTheme.typography.titleLarge
                )
                if (editing != null && onDelete != null) {
                    IconButton(onClick = {
                        onDelete(editing.id)
                        onDismiss()
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete transaction", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Transaction Type Selector
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                TransactionType.entries.forEachIndexed { index, type ->
                    SegmentedButton(
                        selected = txType == type,
                        onClick = { txType = type },
                        shape = SegmentedButtonDefaults.itemShape(index, TransactionType.entries.size),
                        modifier = Modifier.testTag("tx_type_${type.name.lowercase()}")
                    ) {
                        Text(type.label, maxLines = 1)
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text("Amount") },
                prefix = {
                    Text(
                        Formatters.symbolFor(currencyCode),
                        style = MonoTextStyles.kpiAmount,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                textStyle = MonoTextStyles.kpiAmount,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_amount_input")
            )

            if (accounts.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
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

            SelectorField(
                label = if (txType == TransactionType.TRANSFER) "From Account" else "Account",
                selectedText = accounts.firstOrNull { it.id == selectedAccountId }?.name ?: "Select Account",
                options = accounts,
                optionLabel = { "${it.name} (${it.accountType.label})" },
                onSelect = { selectedAccountId = it.id }
            )

            if (txType == TransactionType.TRANSFER) {
                SelectorField(
                    label = "To Account",
                    selectedText = accounts.firstOrNull { it.id == selectedToAccountId }?.name ?: "Select Destination",
                    options = accounts.filter { it.id != selectedAccountId },
                    optionLabel = { "${it.name} (${it.accountType.label})" },
                    onSelect = { selectedToAccountId = it.id }
                )
            } else {
                SelectorField(
                    label = "Category",
                    selectedText = selectedCategory?.name ?: "Select Category",
                    options = matchingCategories,
                    optionLabel = { it.name },
                    onSelect = {
                        selectedCategoryId = it.id
                        subcategory = ""
                    }
                )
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f).height(56.dp)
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
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_description_input")
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (Optional)") },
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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_transaction_button")
            ) {
                Text(if (editing == null) "Save Transaction" else "Update Transaction")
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
