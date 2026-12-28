package com.ariexpense.app

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.CategorySpendingSummary
import com.ariexpense.app.data.model.WealthItemWithDelta
import com.ariexpense.app.ui.components.AddAccountSheet
import com.ariexpense.app.ui.components.AddEditTransactionSheet
import com.ariexpense.app.ui.components.AddWealthItemSheet
import com.ariexpense.app.ui.components.EditBudgetSheet
import com.ariexpense.app.ui.components.UpdateWealthValuationSheet
import com.ariexpense.app.ui.navigation.AriBottomNavBar
import com.ariexpense.app.ui.navigation.AriDestination
import com.ariexpense.app.ui.navigation.AriExpressiveFab
import com.ariexpense.app.ui.screens.BudgetsScreen
import com.ariexpense.app.ui.screens.HomeScreen
import com.ariexpense.app.ui.screens.MoreScreen
import com.ariexpense.app.ui.screens.TransactionsScreen
import com.ariexpense.app.ui.screens.WealthScreen
import com.ariexpense.app.ui.state.MainViewModel
import com.ariexpense.app.ui.theme.AriExpenseTheme
import com.ariexpense.app.util.DateUtils
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as AriExpenseApplication).container

        setContent {
            val vm: MainViewModel = viewModel(factory = MainViewModel.Factory(appContainer))
            val uiState by vm.uiState.collectAsStateWithLifecycle()

            AriExpenseTheme(themeStyle = uiState.preferences.themeStyle) {
                AriExpenseRoot(viewModel = vm)
            }
        }
    }
}

@Composable
private fun AriExpenseRoot(viewModel: MainViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: AriDestination.HOME.route
    val snackbarHostState = remember { SnackbarHostState() }

    // Modal Sheet State
    var showAddTxSheet by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var showAddAccountSheet by remember { mutableStateOf(false) }
    var editingWealthItem by remember { mutableStateOf<WealthItemWithDelta?>(null) }
    var showAddWealthSheet by remember { mutableStateOf(false) }
    var showOverallBudgetSheet by remember { mutableStateOf(false) }
    var editingCategoryBudget by remember { mutableStateOf<CategorySpendingSummary?>(null) }

    // OAuth recoverable Drive consent launcher
    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.clearPendingConsentIntent()
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.syncNow()
        }
    }

    LaunchedEffect(state.pendingConsentIntent) {
        val intent = state.pendingConsentIntent
        if (intent != null) {
            consentLauncher.launch(intent)
        }
    }

    // SAF Local Backup Export / Import launchers
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val payload = viewModel.exportJsonBackup()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                }.onSuccess {
                    snackbarHostState.showSnackbar("JSON backup saved")
                }.onFailure {
                    snackbarHostState.showSnackbar("Export failed: ${it.message}")
                }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csv = viewModel.exportCsvBackup()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
                }.onSuccess {
                    snackbarHostState.showSnackbar("CSV ledger exported")
                }.onFailure {
                    snackbarHostState.showSnackbar("Export failed: ${it.message}")
                }
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.onSuccess { raw ->
                    if (!raw.isNullOrBlank()) viewModel.importJsonBackup(raw)
                }.onFailure {
                    snackbarHostState.showSnackbar("Import failed: ${it.message}")
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            AriBottomNavBar(
                currentRoute = currentRoute,
                onNavigate = { dest ->
                    navController.navigate(dest.route) {
                        popUpTo(AriDestination.HOME.route) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        },
        floatingActionButton = {
            if (currentRoute == AriDestination.HOME.route || currentRoute == AriDestination.TRANSACTIONS.route) {
                AriExpressiveFab(
                    onClick = {
                        editingTx = null
                        showAddTxSheet = true
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            NavHost(
                navController = navController,
                startDestination = AriDestination.HOME.route
            ) {
                composable(AriDestination.HOME.route) {
                    HomeScreen(
                        state = state,
                        onSelectAccount = viewModel::selectAccount,
                        onAddAccountClick = { showAddAccountSheet = true },
                        onEditBudgetClick = { showOverallBudgetSheet = true },
                        onOpenSettingsClick = {
                            navController.navigate(AriDestination.MORE.route) {
                                popUpTo(AriDestination.HOME.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onSyncNowClick = viewModel::syncNow
                    )
                }
                composable(AriDestination.TRANSACTIONS.route) {
                    TransactionsScreen(
                        state = state,
                        onEditTransaction = { tx ->
                            editingTx = tx
                            showAddTxSheet = true
                        },
                        onDeleteTransaction = viewModel::deleteTransaction,
                        onImportClick = { importJsonLauncher.launch(arrayOf("*/*")) }
                    )
                }
                composable(AriDestination.BUDGETS.route) {
                    BudgetsScreen(
                        state = state,
                        onEditOverallBudget = { showOverallBudgetSheet = true },
                        onEditCategoryBudget = { editingCategoryBudget = it }
                    )
                }
                composable(AriDestination.WEALTH.route) {
                    WealthScreen(
                        state = state,
                        onShiftMonth = viewModel::shiftWealthMonth,
                        onWealthItemClick = { editingWealthItem = it },
                        onAddWealthItemClick = { showAddWealthSheet = true }
                    )
                }
                composable(AriDestination.MORE.route) {
                    MoreScreen(
                        state = state,
                        onSignInClick = { viewModel.signInWithGoogle(context) },
                        onSignOutClick = viewModel::signOut,
                        onSyncNowClick = viewModel::syncNow,
                        onRestoreClick = viewModel::restoreFromCloud,
                        onAutoSyncChange = viewModel::updateAutoSync,
                        onDisplayNameSave = viewModel::updateDisplayName,
                        onThemeStyleSelect = viewModel::updateThemeStyle,
                        onExportJsonClick = { exportJsonLauncher.launch("ariexpense_backup.json") },
                        onExportCsvClick = { exportCsvLauncher.launch("ariexpense_transactions.csv") },
                        onImportJsonClick = { importJsonLauncher.launch(arrayOf("*/*")) }
                    )
                }
            }
        }
    }

    // Bottom Sheets
    if (showAddTxSheet) {
        AddEditTransactionSheet(
            existing = editingTx,
            accounts = state.accounts,
            categories = state.categories,
            defaultAccountId = state.selectedAccountId,
            onDismiss = {
                showAddTxSheet = false
                editingTx = null
            },
            onSave = viewModel::saveTransaction,
            onDelete = viewModel::deleteTransaction
        )
    }

    if (showAddAccountSheet) {
        AddAccountSheet(
            onDismiss = { showAddAccountSheet = false },
            onCreate = viewModel::addAccount
        )
    }

    if (showAddWealthSheet) {
        AddWealthItemSheet(
            onDismiss = { showAddWealthSheet = false },
            onCreate = viewModel::addWealthItem
        )
    }

    editingWealthItem?.let { item ->
        UpdateWealthValuationSheet(
            item = item,
            monthLabel = DateUtils.formatMonthLabel(state.selectedWealthMonthKey),
            onDismiss = { editingWealthItem = null },
            onSave = { newVal -> viewModel.updateWealthValuation(item.itemId, newVal) }
        )
    }

    if (showOverallBudgetSheet) {
        EditBudgetSheet(
            title = "Overall Monthly",
            currentLimit = state.overallBudgetLimit,
            onDismiss = { showOverallBudgetSheet = false },
            onSave = viewModel::updateOverallBudget
        )
    }

    editingCategoryBudget?.let { cat ->
        EditBudgetSheet(
            title = cat.categoryName,
            currentLimit = cat.budgetLimit,
            onDismiss = { editingCategoryBudget = null },
            onSave = { newLimit -> viewModel.updateCategoryBudget(cat.categoryId, newLimit) }
        )
    }
}
