package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import coil.compose.AsyncImage
import com.example.data.AppThemePalette
import com.example.data.ThemePreference
import com.example.data.UserSettings
import com.example.domain.Formatters
import com.example.ui.LedgerlyUiState
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.LedgerlyCard
import com.example.ui.components.SelectorField
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoTextStyles

@Composable
fun SettingsScreen(
    state: LedgerlyUiState,
    onUpdateSettings: (String?, (UserSettings) -> UserSettings) -> Unit,
    onExportCsv: () -> Unit,
    onImportCsv: () -> Unit,
    onExportBackupJson: () -> Unit,
    onRestoreBackupJson: () -> Unit,
    onClearAllData: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = state.settings
    val financeColors = LocalFinanceColors.current
    var showProfileDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }

    // Play-policy compliant Android Photo Picker (zero storage permissions!)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onUpdateSettings("Profile photo updated") { it.copy(profilePhotoUri = uri.toString()) }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Card
        item {
            LedgerlyCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (settings.profilePhotoUri.isNotBlank()) {
                            AsyncImage(
                                model = settings.profilePhotoUri,
                                contentDescription = "Profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            val initials = settings.userName.split(" ")
                                .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                                .take(2).joinToString("").ifBlank { "L" }
                            Text(initials, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = settings.userName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (settings.userEmail.isNotBlank()) {
                            Text(
                                text = settings.userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Tap avatar to pick photo",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    OutlinedButton(
                        onClick = { showProfileDialog = true },
                        shape = CircleShape,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit profile", modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Regional & Appearance Preferences
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Appearance & regional",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "${settings.currencyCode} · ${Formatters.symbolFor(settings.currencyCode).trim()}",
                            style = MonoTextStyles.smallNumber,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                LedgerlyCard {
                    SelectorField(
                        label = "Primary Currency",
                        selectedText = Formatters.supportedCurrencies.firstOrNull { it.code == settings.currencyCode }?.label ?: "Indian Rupee (₹)",
                        options = Formatters.supportedCurrencies,
                        optionLabel = { it.label },
                        onSelect = { opt ->
                            onUpdateSettings("Currency switched to ${opt.code}") { it.copy(currencyCode = opt.code) }
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    SelectorField(
                        label = "Date Format",
                        selectedText = settings.dateFormat,
                        options = listOf("DD/MM/YYYY", "MM/DD/YYYY", "YYYY-MM-DD"),
                        optionLabel = { it },
                        onSelect = { fmt ->
                            onUpdateSettings("Date format updated") { it.copy(dateFormat = fmt) }
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    SelectorField(
                        label = "Language & Locale",
                        selectedText = settings.language,
                        options = listOf("English (India)", "English (US)", "English (UK)", "Hindi / Hinglish"),
                        optionLabel = { it },
                        onSelect = { lang ->
                            onUpdateSettings("Language preference saved") { it.copy(language = lang) }
                        }
                    )

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(thickness = 0.7.dp, color = financeColors.cardBorder)
                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "App theme",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppThemePalette.entries.forEach { palette ->
                            val selected = settings.themePalette == palette
                            val swatches = if (palette == AppThemePalette.FOREST_PAPER) {
                                listOf(Color(0xFFF4F5F2), Color(0xFF0C5E44), Color(0xFF1D5B8C), Color(0xFF111715))
                            } else {
                                listOf(Color(0xFFFAF5EE), Color(0xFF9E3B24), Color(0xFF2E5A44), Color(0xFF1F1714))
                            }
                            Surface(
                                onClick = {
                                    onUpdateSettings("Theme switched to ${palette.label}") {
                                        it.copy(themePalette = palette)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                } else {
                                    financeColors.surfaceLow
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 0.8.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else financeColors.cardBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_palette_${palette.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            swatches.forEach { swatch ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .clip(CircleShape)
                                                        .background(swatch)
                                                        .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                                )
                                            }
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = if (palette == AppThemePalette.FOREST_PAPER) "Forest & Paper" else "Warm Linen",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = palette.tagline,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(thickness = 0.7.dp, color = financeColors.cardBorder)
                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "Theme mode",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemePreference.entries.forEach { mode ->
                            val selected = settings.themeMode == mode
                            Surface(
                                onClick = { onUpdateSettings(null) { it.copy(themeMode = mode) } },
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                border = if (selected) null else BorderStroke(0.8.dp, financeColors.cardBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mode.label.substringBefore(" "),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Notifications Preferences
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Notifications",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LedgerlyCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                    SettingSwitchRow(
                        icon = Icons.Default.NotificationsActive,
                        iconTint = financeColors.warning,
                        iconBg = financeColors.warningBg,
                        title = "Over-budget alerts",
                        subtitle = "Highlight categories crossing 80% or 100% of limit",
                        checked = settings.overBudgetAlerts,
                        onCheckedChange = { v -> onUpdateSettings(null) { it.copy(overBudgetAlerts = v) } }
                    )
                    HorizontalDivider(thickness = 0.7.dp, color = financeColors.cardBorder)
                    SettingSwitchRow(
                        icon = Icons.Default.EventRepeat,
                        iconTint = financeColors.transfer,
                        iconBg = financeColors.transferBg,
                        title = "Upcoming bill reminders",
                        subtitle = "Alert when bills are due within 7 days",
                        checked = settings.billReminders,
                        onCheckedChange = { v -> onUpdateSettings(null) { it.copy(billReminders = v) } }
                    )
                    HorizontalDivider(thickness = 0.7.dp, color = financeColors.cardBorder)
                    SettingSwitchRow(
                        icon = Icons.Default.Flag,
                        iconTint = financeColors.income,
                        iconBg = financeColors.incomeBg,
                        title = "Goal milestones",
                        subtitle = "Celebrate reaching 75% and 100% of savings targets",
                        checked = settings.goalMilestones,
                        onCheckedChange = { v -> onUpdateSettings(null) { it.copy(goalMilestones = v) } }
                    )
                }
            }
        }

        // Security & Privacy PIN
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Security & privacy",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LedgerlyCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (settings.pinEnabled) financeColors.incomeBg else MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (settings.pinEnabled) financeColors.income else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "4-digit privacy PIN",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    color = if (settings.pinEnabled) financeColors.incomeBg else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = if (settings.pinEnabled) "Active" else "Off",
                                        style = MonoTextStyles.smallNumber,
                                        color = if (settings.pinEnabled) financeColors.income else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (settings.pinEnabled) "Required when launching Ledgerly" else "Optional local passcode protection",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Your financial ledger is stored privately on this device. Protect access with an optional 4-digit PIN passcode.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    FilledTonalButton(
                        onClick = { showPinDialog = true },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (settings.pinEnabled) "Manage PIN" else "Set PIN", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Data Import / Export & Backup / Restore
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Data management & backup",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LedgerlyCard {
                    Text(
                        text = "Spreadsheet CSV",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onExportCsv,
                            shape = CircleShape,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.FileDownload, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export CSV")
                        }
                        OutlinedButton(
                            onClick = onImportCsv,
                            shape = CircleShape,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.FileUpload, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import CSV")
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(thickness = 0.7.dp, color = financeColors.cardBorder)
                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "Full device backup",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onExportBackupJson,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Backup, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Backup JSON")
                        }
                        FilledTonalButton(
                            onClick = onRestoreBackupJson,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Restore, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restore")
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(thickness = 0.7.dp, color = financeColors.cardBorder)
                    Spacer(Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        shape = CircleShape,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clear All Data", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Logout
        item {
            Button(
                onClick = { showSignOutConfirm = true },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("logout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (showProfileDialog) {
        var name by remember { mutableStateOf(settings.userName) }
        var email by remember { mutableStateOf(settings.userEmail) }
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onUpdateSettings("Profile updated") {
                            it.copy(userName = name.trim(), userEmail = email.trim())
                        }
                        showProfileDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showProfileDialog = false }) { Text("Cancel") } }
        )
    }

    if (showPinDialog) {
        var newPin by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text(if (settings.pinEnabled) "Manage Privacy PIN" else "Set 4-Digit PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 4) newPin = it.filter { c -> c.isDigit() } },
                        label = { Text("New 4-Digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    if (settings.pinEnabled) {
                        TextButton(
                            onClick = {
                                onUpdateSettings("Privacy PIN disabled") { it.copy(pinEnabled = false, pinCode = "") }
                                showPinDialog = false
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) { Text("Disable PIN Lock") }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newPin.length != 4) error = "PIN must be exactly 4 digits."
                    else {
                        onUpdateSettings("4-digit PIN lock enabled") { it.copy(pinEnabled = true, pinCode = newPin) }
                        showPinDialog = false
                    }
                }) { Text("Save PIN") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Cancel") } }
        )
    }

    if (showResetConfirm) {
        ConfirmDialog(
            title = "Clear All Financial Data?",
            message = "This permanently deletes all accounts, transactions, budgets, goals, debts, and investments on this device.",
            confirmLabel = "Clear All",
            onConfirm = { onClearAllData(); showResetConfirm = false },
            onDismiss = { showResetConfirm = false }
        )
    }

    if (showSignOutConfirm) {
        ConfirmDialog(
            title = "Sign Out?",
            message = "Lock this session and return to the Ledgerly profile screen? Your saved data stays safe on this device.",
            confirmLabel = "Sign Out",
            isDestructive = false,
            onConfirm = { onSignOut(); showSignOutConfirm = false },
            onDismiss = { showSignOutConfirm = false }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
