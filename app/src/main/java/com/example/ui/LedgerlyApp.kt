package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.domain.Formatters
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.LedgerlyTheme
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoTextStyles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val bottomBarModules = listOf(
    AppModule.DASHBOARD,
    AppModule.TRANSACTIONS,
    AppModule.ACCOUNTS,
    AppModule.BUDGET,
    AppModule.ANALYTICS
)

private fun iconForModule(module: AppModule): ImageVector = when (module) {
    AppModule.DASHBOARD -> Icons.Default.Dashboard
    AppModule.TRANSACTIONS -> Icons.AutoMirrored.Filled.ReceiptLong
    AppModule.ACCOUNTS -> Icons.Default.AccountBalanceWallet
    AppModule.BUDGET -> Icons.Default.PieChart
    AppModule.ANALYTICS -> Icons.AutoMirrored.Filled.ShowChart
    AppModule.GOALS -> Icons.Default.Flag
    AppModule.DEBTS -> Icons.Default.CreditCard
    AppModule.INVESTMENTS -> Icons.AutoMirrored.Filled.TrendingUp
    AppModule.CATEGORIES -> Icons.Default.Category
    AppModule.SETTINGS -> Icons.Default.Settings
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerlyApp(viewModel: LedgerlyViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    // SAF launchers for CSV Export/Import & JSON Backup/Restore
    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val csv = viewModel.generateCsvExport()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray()) }
                        true
                    }.getOrDefault(false)
                }
                snackbarHostState.showSnackbar(if (ok) "Transactions exported to CSV" else "Could not write CSV file")
            }
        }
    }

    val importCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (!text.isNullOrBlank()) viewModel.importCsv(text)
                else snackbarHostState.showSnackbar("Could not read selected CSV file")
            }
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.generateJsonBackup()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                        true
                    }.getOrDefault(false)
                }
                snackbarHostState.showSnackbar(if (ok) "Full backup saved as JSON" else "Backup export failed")
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (!text.isNullOrBlank()) viewModel.restoreJsonBackup(text)
                else snackbarHostState.showSnackbar("Could not read backup file")
            }
        }
    }

    LedgerlyTheme(themePreference = state.settings.themeMode) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            when {
                state.isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(12.dp))
                            Text("Preparing your Ledgerly workspace...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                !state.settings.isSignedIn -> {
                    WelcomeSignInScreen(
                        defaultName = state.settings.userName,
                        defaultEmail = state.settings.userEmail,
                        onContinue = { name, email -> viewModel.signIn(name, email) }
                    )
                }
                !state.isPinUnlocked -> {
                    PinLockScreen(
                        userName = state.settings.userName,
                        onVerifyPin = { pin -> viewModel.unlockWithPin(pin) }
                    )
                }
                else -> {
                    MainWorkspaceShell(
                        state = state,
                        snackbarHostState = snackbarHostState,
                        viewModel = viewModel,
                        onExportCsv = { exportCsvLauncher.launch("ledgerly_transactions.csv") },
                        onImportCsv = { importCsvLauncher.launch(arrayOf("text/*", "text/csv", "application/csv")) },
                        onExportBackup = { exportBackupLauncher.launch("ledgerly_backup.json") },
                        onRestoreBackup = { restoreBackupLauncher.launch(arrayOf("application/json", "text/*")) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainWorkspaceShell(
    state: LedgerlyUiState,
    snackbarHostState: SnackbarHostState,
    viewModel: LedgerlyViewModel,
    onExportCsv: () -> Unit,
    onImportCsv: () -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val tabStateHolder = rememberSaveableStateHolder()
    var showSearchSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showProfileMenu by remember { mutableStateOf(false) }
    var showTxSheet by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var quickTxInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }

    BackHandler(enabled = drawerState.isOpen || state.currentModule != AppModule.DASHBOARD) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            viewModel.selectModule(AppModule.DASHBOARD)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 700.dp

        val drawerContent: @Composable () -> Unit = {
            ModalDrawerSheet(
                modifier = Modifier.widthIn(max = 290.dp),
                drawerContainerColor = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp)
                ) {
                    // Brand & Net Worth Drawer Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("L", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Ledgerly", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(
                                "Net Worth ${Formatters.formatCompactMoney(state.snapshot.netWorth, state.settings.currencyCode)}",
                                style = MonoTextStyles.smallNumber,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(10.dp))

                    val coreModules = listOf(
                        AppModule.DASHBOARD, AppModule.TRANSACTIONS, AppModule.ACCOUNTS,
                        AppModule.BUDGET, AppModule.ANALYTICS
                    )
                    val wealthModules = listOf(
                        AppModule.GOALS, AppModule.DEBTS, AppModule.INVESTMENTS,
                        AppModule.CATEGORIES, AppModule.SETTINGS
                    )

                    Text(
                        "Workspace",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                    coreModules.forEach { mod ->
                        NavigationDrawerItem(
                            label = { Text(mod.title) },
                            selected = state.currentModule == mod,
                            onClick = {
                                viewModel.selectModule(mod)
                                if (!isExpanded) scope.launch { drawerState.close() }
                            },
                            icon = { Icon(iconForModule(mod), contentDescription = mod.title) },
                            badge = {
                                if (mod == AppModule.BUDGET && state.snapshot.overBudgetCount > 0) {
                                    Badge { Text("${state.snapshot.overBudgetCount}") }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                                .testTag("drawer_nav_${mod.name.lowercase()}")
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(10.dp))

                    Text(
                        "Wealth & Tools",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                    wealthModules.forEach { mod ->
                        NavigationDrawerItem(
                            label = { Text(mod.title) },
                            selected = state.currentModule == mod,
                            onClick = {
                                viewModel.selectModule(mod)
                                if (!isExpanded) scope.launch { drawerState.close() }
                            },
                            icon = { Icon(iconForModule(mod), contentDescription = mod.title) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                                .testTag("drawer_nav_${mod.name.lowercase()}")
                        )
                    }
                }
            }
        }

        val scaffoldBody: @Composable () -> Unit = {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    TopAppBar(
                        navigationIcon = {
                            if (!isExpanded) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("open_drawer_button")
                                ) {
                                    Icon(Icons.Default.Menu, contentDescription = "Open navigation menu")
                                }
                            }
                        },
                        title = {
                            Text(
                                text = if (state.currentModule == AppModule.DASHBOARD) "Ledgerly" else state.currentModule.title,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        actions = {
                            IconButton(
                                onClick = { showSearchSheet = true },
                                modifier = Modifier.testTag("global_search_button")
                            ) {
                                Icon(Icons.Default.Search, contentDescription = "Global Search")
                            }
                            IconButton(
                                onClick = { showNotificationsSheet = true },
                                modifier = Modifier.testTag("notifications_button")
                            ) {
                                val count = state.snapshot.notifications.size
                                BadgedBox(
                                    badge = {
                                        if (count > 0) Badge { Text("$count") }
                                    }
                                ) {
                                    Icon(Icons.Default.NotificationsNone, contentDescription = "Notifications")
                                }
                            }
                            Box {
                                IconButton(
                                    onClick = { showProfileMenu = true },
                                    modifier = Modifier.testTag("profile_menu_button")
                                ) {
                                    if (state.settings.profilePhotoUri.isNotBlank()) {
                                        AsyncImage(
                                            model = state.settings.profilePhotoUri,
                                            contentDescription = "Profile",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(30.dp).clip(CircleShape)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                state.settings.userName.firstOrNull()?.uppercase() ?: "L",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                                DropdownMenu(
                                    expanded = showProfileMenu,
                                    onDismissRequest = { showProfileMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(state.settings.userName, fontWeight = FontWeight.SemiBold)
                                                Text(state.settings.userEmail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        },
                                        onClick = { showProfileMenu = false; viewModel.selectModule(AppModule.SETTINGS) }
                                    )
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text("Quick Add Transaction") },
                                        leadingIcon = { Icon(Icons.Default.Add, null) },
                                        onClick = {
                                            showProfileMenu = false
                                            editingTx = null
                                            quickTxInitialType = TransactionType.EXPENSE
                                            showTxSheet = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Settings") },
                                        leadingIcon = { Icon(Icons.Default.Settings, null) },
                                        onClick = { showProfileMenu = false; viewModel.selectModule(AppModule.SETTINGS) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Sign Out") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, null) },
                                        onClick = { showProfileMenu = false; viewModel.signOut() }
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                },
                bottomBar = {
                    if (!isExpanded) {
                        Column {
                            HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp
                            ) {
                                bottomBarModules.forEach { mod ->
                                    val selected = state.currentModule == mod
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectModule(mod) },
                                        icon = { Icon(iconForModule(mod), contentDescription = mod.title) },
                                        label = {
                                            Text(
                                                text = when (mod) {
                                                    AppModule.DASHBOARD -> "Home"
                                                    AppModule.TRANSACTIONS -> "Ledger"
                                                    else -> mod.title
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag("bottom_nav_${mod.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (state.currentModule in listOf(AppModule.DASHBOARD, AppModule.TRANSACTIONS)) {
                        FloatingActionButton(
                            onClick = {
                                editingTx = null
                                quickTxInitialType = TransactionType.EXPENSE
                                showTxSheet = true
                            },
                            shape = RoundedCornerShape(16.dp),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp),
                            modifier = Modifier.testTag("quick_add_fab")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add Transaction")
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentMod = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)

                    tabStateHolder.SaveableStateProvider(state.currentModule.name) {
                        when (state.currentModule) {
                            AppModule.DASHBOARD -> DashboardScreen(
                                state = state,
                                onDateFilterChange = viewModel::setDateFilter,
                                onNavigate = viewModel::selectModule,
                                onQuickAddTransaction = { type ->
                                    editingTx = null
                                    quickTxInitialType = type
                                    showTxSheet = true
                                },
                                onEditTransaction = { tx ->
                                    editingTx = tx
                                    quickTxInitialType = tx.txType
                                    showTxSheet = true
                                },
                                onPayBill = viewModel::payBill,
                                onSaveBill = viewModel::saveBill,
                                modifier = contentMod
                            )
                            AppModule.TRANSACTIONS -> TransactionsScreen(
                                state = state,
                                onAddTransaction = {
                                    editingTx = null
                                    quickTxInitialType = TransactionType.EXPENSE
                                    showTxSheet = true
                                },
                                onEditTransaction = { tx ->
                                    editingTx = tx
                                    quickTxInitialType = tx.txType
                                    showTxSheet = true
                                },
                                onDeleteTransaction = viewModel::deleteTransaction,
                                onExportCsv = onExportCsv,
                                onImportCsv = onImportCsv,
                                modifier = contentMod
                            )
                            AppModule.ACCOUNTS -> AccountsScreen(
                                state = state,
                                onSaveAccount = viewModel::saveAccount,
                                onDeleteAccount = viewModel::deleteAccount,
                                onTransferFunds = {
                                    editingTx = null
                                    quickTxInitialType = TransactionType.TRANSFER
                                    showTxSheet = true
                                },
                                modifier = contentMod
                            )
                            AppModule.BUDGET -> BudgetScreen(
                                state = state,
                                onSelectMonth = viewModel::setBudgetMonth,
                                onSaveBudget = viewModel::saveBudget,
                                onDeleteBudget = viewModel::deleteBudget,
                                modifier = contentMod
                            )
                            AppModule.ANALYTICS -> AnalyticsScreen(
                                state = state,
                                onDateFilterChange = viewModel::setDateFilter,
                                modifier = contentMod
                            )
                            AppModule.GOALS -> GoalsScreen(
                                state = state,
                                onSaveGoal = viewModel::saveGoal,
                                onDeleteGoal = viewModel::deleteGoal,
                                onAddContribution = viewModel::addGoalContribution,
                                modifier = contentMod
                            )
                            AppModule.DEBTS -> DebtsScreen(
                                state = state,
                                onSaveDebt = viewModel::saveDebt,
                                onDeleteDebt = viewModel::deleteDebt,
                                onRecordPayment = viewModel::recordDebtPayment,
                                modifier = contentMod
                            )
                            AppModule.INVESTMENTS -> InvestmentsScreen(
                                state = state,
                                onAddInvestment = viewModel::addInvestment,
                                onUpdateMarketPrice = viewModel::updateInvestmentMarketPrice,
                                onTradeInvestment = viewModel::tradeInvestment,
                                onDeleteInvestment = viewModel::deleteInvestment,
                                modifier = contentMod
                            )
                            AppModule.CATEGORIES -> CategoriesScreen(
                                state = state,
                                onSaveCategory = viewModel::saveCategory,
                                onDeleteCategory = viewModel::deleteCategory,
                                modifier = contentMod
                            )
                            AppModule.SETTINGS -> SettingsScreen(
                                state = state,
                                onUpdateSettings = viewModel::updateSettings,
                                onExportCsv = onExportCsv,
                                onImportCsv = onImportCsv,
                                onExportBackupJson = onExportBackup,
                                onRestoreBackupJson = onRestoreBackup,
                                onClearAllData = viewModel::clearAllData,
                                onSignOut = viewModel::signOut,
                                modifier = contentMod
                            )
                        }
                    }
                }
            }
        }

        if (isExpanded) {
            PermanentNavigationDrawer(
                drawerContent = drawerContent,
                content = scaffoldBody
            )
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = drawerContent,
                content = scaffoldBody
            )
        }
    }

    if (showTxSheet) {
        TransactionEditorSheet(
            editing = editingTx,
            initialType = quickTxInitialType,
            accounts = state.accounts,
            categories = state.categories,
            currencyCode = state.settings.currencyCode,
            dateFormat = state.settings.dateFormat,
            onSave = viewModel::saveTransaction,
            onDelete = viewModel::deleteTransaction,
            onDismiss = { showTxSheet = false }
        )
    }

    if (showSearchSheet) {
        GlobalSearchSheet(
            state = state,
            onNavigate = viewModel::selectModule,
            onDismiss = { showSearchSheet = false }
        )
    }

    if (showNotificationsSheet) {
        NotificationsSheet(
            state = state,
            onNavigate = viewModel::selectModule,
            onDismiss = { showNotificationsSheet = false }
        )
    }
}

@Composable
private fun WelcomeSignInScreen(
    defaultName: String,
    defaultEmail: String,
    onContinue: (String, String) -> Unit
) {
    val financeColors = LocalFinanceColors.current
    var name by remember { mutableStateOf(defaultName) }
    var email by remember { mutableStateOf(defaultEmail) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = financeColors.heroStart,
            border = BorderStroke(0.8.dp, financeColors.cardBorder.copy(alpha = 0.25f))
        ) {
            Column(
                modifier = Modifier
                    .background(Brush.linearGradient(listOf(financeColors.heroStart, financeColors.heroEnd)))
                    .padding(24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "L",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    "Ledgerly",
                    style = MaterialTheme.typography.displaySmall,
                    color = financeColors.heroOnSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Private personal finance across accounts, budgets, goals, debts, and investments.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = financeColors.heroMuted
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("Set up your profile", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Your Name") },
            shape = RoundedCornerShape(12.dp),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email (Optional)") },
            shape = RoundedCornerShape(12.dp),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = { onContinue(name.trim(), email.trim()) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("welcome_continue_button")
        ) {
            Text("Continue to Ledgerly")
        }
    }
}

@Composable
private fun PinLockScreen(
    userName: String,
    onVerifyPin: (String) -> Boolean
) {
    var entered by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.Lock, contentDescription = "Locked", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
        Spacer(Modifier.height(14.dp))
        Text("Unlock Ledgerly", style = MaterialTheme.typography.headlineSmall)
        Text("Welcome back, $userName", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = entered,
            onValueChange = {
                if (it.length <= 4) {
                    entered = it.filter { c -> c.isDigit() }
                    error = false
                    if (entered.length == 4) {
                        if (!onVerifyPin(entered)) {
                            error = true
                            entered = ""
                        }
                    }
                }
            },
            label = { Text("Enter 4-Digit PIN") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            isError = error,
            supportingText = { if (error) Text("Incorrect PIN. Please try again.") },
            modifier = Modifier.widthIn(max = 260.dp)
        )
    }
}
