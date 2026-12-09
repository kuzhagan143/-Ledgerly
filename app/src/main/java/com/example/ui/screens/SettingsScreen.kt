package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ThemePreference
import com.example.data.UserSettings
import com.example.domain.Formatters
import com.example.ui.LedgerlyUiState
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.LedgerlyCard
import com.example.ui.components.SelectorField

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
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
                        Text(settings.userName, style = MaterialTheme.typography.titleMedium)
                        Text(settings.userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Tap avatar to pick photo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { showProfileDialog = true }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit profile")
                    }
                }
            }
        }

        // Regional & Appearance Preferences
        item {
            LedgerlyCard {
                Text("Appearance & Regional", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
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
                Spacer(Modifier.height(12.dp))
                Text("Theme Mode", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemePreference.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = settings.themeMode == mode,
                            onClick = { onUpdateSettings(null) { it.copy(themeMode = mode) } },
                            shape = SegmentedButtonDefaults.itemShape(idx, ThemePreference.entries.size)
                        ) {
                            Text(mode.label.substringBefore(" "))
                        }
                    }
                }
            }
        }

        // Notifications Preferences
        item {
            LedgerlyCard {
                Text("Notification Preferences", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                SettingSwitchRow(
                    title = "Over-Budget Alerts",
                    subtitle = "Highlight categories crossing 80% or 100% of limit",
                    checked = settings.overBudgetAlerts,
                    onCheckedChange = { v -> onUpdateSettings(null) { it.copy(overBudgetAlerts = v) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingSwitchRow(
                    title = "Upcoming Bill Reminders",
                    subtitle = "Alert when bills are due within 7 days",
                    checked = settings.billReminders,
                    onCheckedChange = { v -> onUpdateSettings(null) { it.copy(billReminders = v) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingSwitchRow(
                    title = "Goal Milestones",
                    subtitle = "Celebrate reaching 75% and 100% of savings targets",
                    checked = settings.goalMilestones,
                    onCheckedChange = { v -> onUpdateSettings(null) { it.copy(goalMilestones = v) } }
                )
            }
        }

        // Security & Privacy PIN
        item {
            LedgerlyCard {
                Text("Account Security", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Your financial ledger is stored privately on this device. Protect access with an optional 4-digit PIN passcode.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("4-Digit Privacy PIN Lock", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (settings.pinEnabled) "Active — required when launching Ledgerly" else "Disabled",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(onClick = { showPinDialog = true }) {
                        Text(if (settings.pinEnabled) "Manage PIN" else "Set PIN")
                    }
                }
            }
        }

        // Data Import / Export & Backup / Restore
        item {
            LedgerlyCard {
                Text("Data Management & Backup", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onExportCsv, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.FileDownload, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export CSV")
                    }
                    OutlinedButton(onClick = onImportCsv, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.FileUpload, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import CSV")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onExportBackupJson, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Backup, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Backup JSON")
                    }
                    FilledTonalButton(onClick = onRestoreBackupJson, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Restore, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restore")
                    }
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Clear All Data")
                }
            }
        }

        // Logout
        item {
            Button(
                onClick = { showSignOutConfirm = true },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("logout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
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
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
