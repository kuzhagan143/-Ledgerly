package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Backspace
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.theme.PlusJakartaSans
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

    LedgerlyTheme(
        themePreference = state.settings.themeMode,
        themePalette = state.settings.themePalette
    ) {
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
                        onVerifyPin = { pin -> viewModel.unlockWithPin(pin) },
                        onSignOut = { viewModel.signOut() }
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
    val financeColors = LocalFinanceColors.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val tabStateHolder = rememberSaveableStateHolder()
    var showSearchSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showProfileMenu by remember { mutableStateOf(false) }
    var showTxSheet by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var quickTxInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }

    val accountBalances = remember(state.snapshot.accountSummaries) {
        state.snapshot.accountSummaries.associate { it.account.id to it.currentBalance }
    }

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
                modifier = Modifier.widthIn(max = 296.dp),
                drawerContainerColor = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 14.dp)
                ) {
                    // Brand & Net Worth Drawer Header
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(financeColors.heroStart)
                                    .border(1.dp, Color(0xFF2B3832), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "L",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = financeColors.mintAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    "Ledgerly",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Offline private ledger · ${state.settings.currencyCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "Net worth",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    Formatters.formatCompactMoney(state.snapshot.netWorth, state.settings.currencyCode),
                                    style = MonoTextStyles.smallNumber,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.8.dp,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Spacer(Modifier.height(10.dp))

                    val coreModules = listOf(
                        AppModule.DASHBOARD, AppModule.TRANSACTIONS, AppModule.ACCOUNTS,
                        AppModule.BUDGET, AppModule.ANALYTICS
                    )
                    val wealthModules = listOf(
                        AppModule.GOALS, AppModule.DEBTS, AppModule.INVESTMENTS,
                        AppModule.CATEGORIES, AppModule.SETTINGS
                    )

                    val drawerItemColors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        "Workspace",
                        style = MaterialTheme.typography.labelMedium,
                        color = financeColors.onSurfaceMuted,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                    coreModules.forEach { mod ->
                        val labelText = when (mod) {
                            AppModule.DASHBOARD -> "Home"
                            AppModule.TRANSACTIONS -> "Ledger"
                            else -> mod.title
                        }
                        NavigationDrawerItem(
                            label = { Text(labelText) },
                            selected = state.currentModule == mod,
                            onClick = {
                                viewModel.selectModule(mod)
                                if (!isExpanded) scope.launch { drawerState.close() }
                            },
                            icon = { Icon(iconForModule(mod), contentDescription = mod.title) },
                            badge = {
                                if (mod == AppModule.BUDGET && state.snapshot.overBudgetCount > 0) {
                                    Badge(
                                        containerColor = financeColors.expense,
                                        contentColor = MaterialTheme.colorScheme.onError
                                    ) {
                                        Text("${state.snapshot.overBudgetCount}")
                                    }
                                }
                            },
                            colors = drawerItemColors,
                            shape = CircleShape,
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                                .testTag("drawer_nav_${mod.name.lowercase()}")
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.8.dp,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Spacer(Modifier.height(10.dp))

                    Text(
                        "Wealth & Tools",
                        style = MaterialTheme.typography.labelMedium,
                        color = financeColors.onSurfaceMuted,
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
                            colors = drawerItemColors,
                            shape = CircleShape,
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
                    Column {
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
                                val topBarTitle = when (state.currentModule) {
                                    AppModule.DASHBOARD -> "Ledgerly"
                                    AppModule.TRANSACTIONS -> "Ledger"
                                    else -> state.currentModule.title
                                }
                                Text(
                                    text = topBarTitle,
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
                                            if (count > 0) {
                                                Badge(
                                                    containerColor = financeColors.expense,
                                                    contentColor = MaterialTheme.colorScheme.onError
                                                ) {
                                                    Text("$count")
                                                }
                                            }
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
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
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
                                                    Text(
                                                        state.settings.userEmail,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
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
                        HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outline)
                    }
                },
                bottomBar = {
                    if (!isExpanded) {
                        Column {
                            HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outline)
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
                                            unselectedIconColor = financeColors.onSurfaceMuted,
                                            unselectedTextColor = financeColors.onSurfaceMuted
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
                            modifier = Modifier
                                .size(56.dp)
                                .testTag("quick_add_fab")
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
            onDismiss = { showTxSheet = false },
            accountBalances = accountBalances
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Charcoal-Ink Monogram Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = financeColors.heroStart,
                border = BorderStroke(0.8.dp, financeColors.heroOnSurface.copy(alpha = 0.14f))
            ) {
                Column(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(financeColors.heroStart, financeColors.heroEnd)))
                        .padding(24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(financeColors.heroOnSurface.copy(alpha = 0.08f))
                                .border(1.dp, financeColors.heroOnSurface.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "L",
                                style = MaterialTheme.typography.headlineSmall,
                                color = financeColors.mintAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = financeColors.heroOnSurface.copy(alpha = 0.08f),
                            border = BorderStroke(0.8.dp, financeColors.mintAccent.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = financeColors.mintAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    "Offline-first · Encrypted locally",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = financeColors.mintAccent
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Text(
                        "Ledgerly",
                        style = MaterialTheme.typography.displaySmall,
                        color = financeColors.heroOnSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Private personal ledger and wealth manager across accounts, budgets, goals, and investments.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = financeColors.heroMuted
                    )
                }
            }

            // Outlined Surface Card
            LedgerlyCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(20.dp)
            ) {
                Text(
                    "Set up your workspace",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Used only to personalise your local ledger and PDF statements.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full name") },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email address") },
                    placeholder = { Text("Optional") },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = { onContinue(name.trim(), email.trim()) },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("welcome_continue_button")
                ) {
                    Text("Continue to Workspace")
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Subtle Offline Footer
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Default.Security,
                    contentDescription = null,
                    tint = financeColors.onSurfaceMuted,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    "Zero cloud sync · INR (₹) default · Local SQLite vault",
                    style = MaterialTheme.typography.bodySmall,
                    color = financeColors.onSurfaceMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun PinLockScreen(
    userName: String,
    onVerifyPin: (String) -> Boolean,
    onSignOut: () -> Unit = {}
) {
    val financeColors = LocalFinanceColors.current
    var entered by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    fun pushDigit(digit: String) {
        if (entered.length >= 4) return
        val next = entered + digit
        entered = next
        error = false
        if (next.length == 4) {
            if (!onVerifyPin(next)) {
                error = true
                entered = ""
            }
        }
    }

    val keypadNumeralStyle = remember {
        TextStyle(
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            fontFeatureSettings = "tnum"
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Charcoal-ink 48dp monogram box
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(financeColors.heroStart)
                    .border(1.dp, financeColors.heroOnSurface.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "L",
                    style = MaterialTheme.typography.headlineSmall,
                    color = financeColors.mintAccent,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "Unlock Ledgerly",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Enter your 4-digit PIN for $userName",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(24.dp))

            // 4 circular PIN indicator dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(4) { idx ->
                    val filled = idx < entered.length
                    val dotBg = when {
                        error -> MaterialTheme.colorScheme.error
                        filled -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.surface
                    }
                    val dotBorder = when {
                        error -> MaterialTheme.colorScheme.error
                        filled -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(dotBg)
                            .border(1.5.dp, dotBorder, CircleShape)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier.height(20.dp),
                contentAlignment = Alignment.Center
            ) {
                if (error) {
                    Text(
                        "Incorrect PIN. Please try again.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Clean 3x4 circular numeral keypad
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )
                rows.forEach { rowDigits ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowDigits.forEach { digit ->
                            PinDigitKey(
                                digit = digit,
                                style = keypadNumeralStyle,
                                onClick = { pushDigit(digit) }
                            )
                        }
                    }
                }

                // Bottom row: Clear/Sign out, 0, Backspace
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            if (entered.isNotEmpty()) {
                                entered = ""
                                error = false
                            } else {
                                onSignOut()
                            }
                        },
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier
                            .size(64.dp)
                            .testTag("pin_clear")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (entered.isNotEmpty()) "Clear" else "Sign out",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }

                    PinDigitKey(
                        digit = "0",
                        style = keypadNumeralStyle,
                        onClick = { pushDigit("0") }
                    )

                    Surface(
                        onClick = {
                            if (entered.isNotEmpty()) {
                                entered = entered.dropLast(1)
                            }
                            error = false
                        },
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier
                            .size(64.dp)
                            .testTag("pin_backspace")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = "Backspace",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinDigitKey(
    digit: String,
    style: TextStyle,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .size(64.dp)
            .testTag("pin_key_$digit")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit,
                style = style,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
