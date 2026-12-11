package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AccountType
import com.example.data.InvestmentType
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoTextStyles

@Composable
fun LedgerlyCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val borderColor = LocalFinanceColors.current.cardBorder
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(0.8.dp, borderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Card(
            modifier = modifier,
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(0.8.dp, borderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun <T> CompactFilterPillStrip(
    items: List<T>,
    selectedItem: T,
    label: (T) -> String,
    tagForItem: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            val selected = item == selectedItem
            Surface(
                onClick = { onSelect(item) },
                shape = CircleShape,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                border = if (selected) null else BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.testTag(tagForItem(item))
            ) {
                Text(
                    text = label(item),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun KpiMetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    tintBg: Color,
    subtext: String? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    LedgerlyCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(tintBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = value,
            style = MonoTextStyles.kpiAmount,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!subtext.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtext,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    LedgerlyCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(4.dp))
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onAction,
                    shape = CircleShape
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Delete",
    isDestructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = CircleShape,
                colors = if (isDestructive) {
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier.testTag("confirm_dialog_ok")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun <T> SelectorField(
    label: String,
    selectedText: String,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = selectedText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            shape = RoundedCornerShape(12.dp),
            trailingIcon = {
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Select $label")
            },
            modifier = Modifier.fillMaxWidth()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { expanded = true }
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { item ->
                DropdownMenuItem(
                    text = { Text(optionLabel(item)) },
                    onClick = {
                        onSelect(item)
                        expanded = false
                    }
                )
            }
        }
    }
}

val categoryIconChoices: List<Pair<String, ImageVector>> = listOf(
    "restaurant" to Icons.Default.Restaurant,
    "shopping_bag" to Icons.Default.ShoppingBag,
    "directions_car" to Icons.Default.DirectionsCar,
    "home" to Icons.Default.Home,
    "medical_services" to Icons.Default.MedicalServices,
    "school" to Icons.Default.School,
    "movie" to Icons.Default.Movie,
    "bolt" to Icons.Default.Bolt,
    "flight" to Icons.Default.Flight,
    "shield" to Icons.Default.Shield,
    "spa" to Icons.Default.Spa,
    "payments" to Icons.Default.Payments,
    "storefront" to Icons.Default.Storefront,
    "laptop_mac" to Icons.Default.LaptopMac,
    "trending_up" to Icons.AutoMirrored.Filled.TrendingUp,
    "apartment" to Icons.Default.Apartment,
    "account_balance" to Icons.Default.AccountBalance,
    "redeem" to Icons.Default.Redeem,
    "savings" to Icons.Default.Savings,
    "category" to Icons.Default.Category,
    "more_horiz" to Icons.Default.MoreHoriz
)

val swatchColorChoices: List<Long> = listOf(
    0xFF0C5E44, 0xFF0F766E, 0xFF0E7490, 0xFF1D5B8C, 0xFF0284C7,
    0xFFB45309, 0xFFD97706, 0xFFEA580C, 0xFFC8333A, 0xFFBE185D,
    0xFF15803D, 0xFF334155, 0xFF5C6560
)

fun iconForKey(key: String): ImageVector =
    categoryIconChoices.firstOrNull { it.first == key }?.second ?: Icons.Default.Category

fun iconForAccountType(type: AccountType): ImageVector = when (type) {
    AccountType.CASH -> Icons.Default.Payments
    AccountType.SAVINGS -> Icons.Default.Savings
    AccountType.CURRENT -> Icons.Default.AccountBalance
    AccountType.BANK -> Icons.Default.AccountBalance
    AccountType.CREDIT_CARD -> Icons.Default.CreditCard
    AccountType.WALLET -> Icons.Default.AccountBalanceWallet
    AccountType.FIXED_DEPOSIT -> Icons.Default.LockClock
    AccountType.OTHER -> Icons.Default.AccountBalanceWallet
}

fun iconForInvestmentType(type: InvestmentType): ImageVector = when (type) {
    InvestmentType.STOCKS -> Icons.Default.CandlestickChart
    InvestmentType.MUTUAL_FUNDS -> Icons.AutoMirrored.Filled.TrendingUp
    InvestmentType.ETFS -> Icons.Default.PieChart
    InvestmentType.FIXED_DEPOSITS -> Icons.Default.AccountBalance
    InvestmentType.BONDS -> Icons.Default.Description
    InvestmentType.GOLD -> Icons.Default.Diamond
    InvestmentType.CRYPTO -> Icons.Default.CurrencyBitcoin
    InvestmentType.OTHER -> Icons.Default.Workspaces
}

@Composable
fun CategoryIconBadge(
    iconKey: String,
    colorHex: Long,
    sizeDp: Int = 40
) {
    val tint = Color(colorHex)
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = iconForKey(iconKey),
            contentDescription = iconKey,
            tint = tint,
            modifier = Modifier.size((sizeDp * 0.52f).dp)
        )
    }
}
