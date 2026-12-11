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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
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
fun CategoriesScreen(
    state: LedgerlyUiState,
    onSaveCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = state.settings.currencyCode
    val financeColors = LocalFinanceColors.current
    var typeTab by remember { mutableStateOf(CategoryType.EXPENSE) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val filtered = remember(state.categories, typeTab) {
        state.categories.filter { it.categoryType == typeTab }
    }
    val expenseCount = remember(state.categories) { state.categories.count { it.categoryType == CategoryType.EXPENSE } }
    val incomeCount = remember(state.categories) { state.categories.count { it.categoryType == CategoryType.INCOME } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("categories_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoryType.entries.forEach { ct ->
                        val selected = typeTab == ct
                        val count = if (ct == CategoryType.EXPENSE) expenseCount else incomeCount
                        Surface(
                            onClick = { typeTab = ct },
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            border = if (selected) null else BorderStroke(0.8.dp, financeColors.cardBorder)
                        ) {
                            Text(
                                text = "${ct.label} ($count)",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Button(
                    onClick = { editingCategory = null; showEditor = true },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("add_category_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Category,
                    title = "No ${typeTab.label.lowercase()} categories",
                    description = "Create custom categories and subcategories to keep your ledger organized.",
                    actionLabel = "Add Category",
                    onAction = { editingCategory = null; showEditor = true }
                )
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${typeTab.label} categories",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${filtered.size} ${if (filtered.size == 1) "item" else "items"}",
                        style = MonoTextStyles.smallNumber,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                LedgerlyCard(contentPadding = PaddingValues(0.dp)) {
                    filtered.forEachIndexed { index, cat ->
                        val (totalAmt, txCount) = state.snapshot.categoryTotals[cat.id] ?: (0.0 to 0)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryIconBadge(iconKey = cat.iconKey, colorHex = cat.colorHex, sizeDp = 40)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$txCount transactions · ${Formatters.formatMoney(totalAmt, currency)}",
                                        style = MonoTextStyles.smallNumber,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { editingCategory = cat; showEditor = true },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "Edit category",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { pendingDeleteId = cat.id },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Delete category",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            if (cat.subcategories.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(cat.subcategories) { sub ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = CircleShape
                                        ) {
                                            Text(
                                                text = sub,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (index < filtered.lastIndex) {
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

    if (showEditor) {
        CategoryEditorDialog(
            editing = editingCategory,
            defaultType = typeTab,
            onSave = { onSaveCategory(it); showEditor = false },
            onDismiss = { showEditor = false }
        )
    }

    pendingDeleteId?.let { id ->
        ConfirmDialog(
            title = "Delete Category?",
            message = "Remove this category? Existing transactions will keep their amount history.",
            onConfirm = { onDeleteCategory(id); pendingDeleteId = null },
            onDismiss = { pendingDeleteId = null }
        )
    }
}

@Composable
private fun CategoryEditorDialog(
    editing: CategoryEntity?,
    defaultType: CategoryType,
    onSave: (CategoryEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(editing?.name.orEmpty()) }
    var type by remember { mutableStateOf(editing?.categoryType ?: defaultType) }
    var iconKey by remember { mutableStateOf(editing?.iconKey ?: "category") }
    var colorHex by remember { mutableLongStateOf(editing?.colorHex ?: 0xFF0C5E44) }
    var subsCsv by remember { mutableStateOf(editing?.subcategoriesCsv.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "New Category" else "Edit Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                SelectorField(
                    label = "Category Type",
                    selectedText = type.label,
                    options = CategoryType.entries,
                    optionLabel = { it.label },
                    onSelect = { type = it }
                )
                OutlinedTextField(
                    value = subsCsv,
                    onValueChange = { subsCsv = it },
                    label = { Text("Subcategories (comma-separated)") },
                    placeholder = { Text("e.g., Coffee, Groceries, Dining") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Color", style = MaterialTheme.typography.labelMedium)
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
                            if (colorHex == hex) Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Text("Icon", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categoryIconChoices) { (key, vec) ->
                        val selected = key == iconKey
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) Color(colorHex).copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { iconKey = key },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(vec, contentDescription = key, tint = if (selected) Color(colorHex) else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isBlank()) error = "Enter a category name."
                else {
                    onSave(
                        CategoryEntity(
                            id = editing?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            type = type.name,
                            iconKey = iconKey,
                            colorHex = colorHex,
                            subcategoriesCsv = subsCsv.trim(),
                            isDefault = editing?.isDefault ?: false
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
