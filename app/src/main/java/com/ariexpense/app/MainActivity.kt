package com.ariexpense.app

import android.app.Activity
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.CategorySpendingSummary
import com.ariexpense.app.data.model.WealthItemWithDelta
import com.ariexpense.app.data.settings.BiometricLockMode
import com.ariexpense.app.data.sync.ExternalDataExporters
import com.ariexpense.app.ui.components.AddAccountSheet
import com.ariexpense.app.ui.components.AddBudgetSheet
import com.ariexpense.app.ui.components.AddEditTransactionSheet
import com.ariexpense.app.ui.components.AddWealthItemSheet
import com.ariexpense.app.ui.components.EditBudgetSheet
import com.ariexpense.app.ui.components.GlassAlertDialog
import com.ariexpense.app.ui.components.GlassBackdrop
import com.ariexpense.app.ui.components.GlassModalState
import com.ariexpense.app.ui.components.GlassSurface
import com.ariexpense.app.ui.components.LocalGlassModalState
import com.ariexpense.app.ui.components.UpdateWealthValuationSheet
import com.ariexpense.app.ui.components.supportsRealBlur
import com.ariexpense.app.ui.navigation.AriBottomNavBar
import com.ariexpense.app.ui.navigation.AriDestination
import com.ariexpense.app.ui.navigation.AriExpressiveFab
import com.ariexpense.app.ui.navigation.BudgetRoutes
import com.ariexpense.app.ui.navigation.MoreRoutes
import com.ariexpense.app.ui.navigation.SettingsRoutes
import com.ariexpense.app.ui.screens.BudgetDetailScreen
import com.ariexpense.app.ui.screens.BudgetHistoryScreen
import com.ariexpense.app.ui.screens.BudgetsScreen
import com.ariexpense.app.ui.screens.HomeScreen
import com.ariexpense.app.ui.screens.SpendingLimitsScreen
import com.ariexpense.app.ui.screens.SpendingSummaryScreen
import com.ariexpense.app.ui.screens.TransactionEditorScreen
import com.ariexpense.app.ui.screens.TransactionsScreen
import com.ariexpense.app.ui.screens.WealthScreen
import com.ariexpense.app.ui.screens.more.AccountsScreen
import com.ariexpense.app.ui.screens.more.ActivityLogScreen
import com.ariexpense.app.ui.screens.more.CalendarScreen
import com.ariexpense.app.ui.screens.more.DataManagerScreen
import com.ariexpense.app.ui.screens.more.GoalsScreen
import com.ariexpense.app.ui.screens.more.LoansScreen
import com.ariexpense.app.ui.screens.more.MoreHubScreen
import com.ariexpense.app.ui.screens.more.SubscriptionsScreen
import com.ariexpense.app.ui.screens.settings.ExchangeRatesScreen
import com.ariexpense.app.ui.screens.settings.GeneralSettingsScreen
import com.ariexpense.app.ui.screens.settings.GoogleDriveSyncScreen
import com.ariexpense.app.ui.screens.settings.ImportExportSettingsScreen
import com.ariexpense.app.ui.screens.settings.LocalizationSettingsScreen
import com.ariexpense.app.ui.screens.settings.PinnedTransactionsScreen
import com.ariexpense.app.ui.screens.settings.ScheduledTransactionsScreen
import com.ariexpense.app.ui.screens.settings.SettingsHubScreen
import com.ariexpense.app.ui.screens.settings.ThemeStyleSettingsScreen
import com.ariexpense.app.ui.screens.settings.TransactionsSettingsScreen
import com.ariexpense.app.ui.state.MainViewModel
import com.ariexpense.app.ui.theme.AriExpenseTheme
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.transitionDurationMs
import com.ariexpense.app.util.BiometricAuthManager
import com.ariexpense.app.util.DateUtils
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private var mainViewModel: MainViewModel? = null
    private var isLockedState = mutableStateOf(false)
    private var authErrorState = mutableStateOf<String?>(null)
    private var hasUnlockedInitialOpen = false
    private var isPromptShowing = false
    private var suppressNextBackgroundLock = false
    private var wentToBackground = false

    fun suppressNextLock() {
        suppressNextBackgroundLock = true
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_UNLOCKED, hasUnlockedInitialOpen)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hasUnlockedInitialOpen = savedInstanceState?.getBoolean(KEY_UNLOCKED, false) ?: false
        val appContainer = (application as AriExpenseApplication).container

        setContent {
            val vm: MainViewModel = viewModel(factory = MainViewModel.Factory(appContainer))
            mainViewModel = vm
            val uiState by vm.uiState.collectAsStateWithLifecycle()
            val isSettingsLoaded by appContainer.settingsRepository.isLoaded.collectAsStateWithLifecycle()
            val isLocked by isLockedState
            val authError by authErrorState

            LaunchedEffect(isSettingsLoaded, uiState.settings.biometricLockMode) {
                if (!isSettingsLoaded) return@LaunchedEffect
                if (!hasUnlockedInitialOpen) {
                    if (uiState.settings.biometricLockMode != BiometricLockMode.OFF &&
                        BiometricAuthManager.canAuthenticate(this@MainActivity)
                    ) {
                        isLockedState.value = true
                        triggerBiometricPrompt()
                    } else {
                        hasUnlockedInitialOpen = true
                        isLockedState.value = false
                    }
                }
            }

            AriExpenseTheme(settings = uiState.settings) {
                when {
                    !isSettingsLoaded -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                        )
                    }
                    isLocked -> {
                        AppLockOverlay(
                            errorMessage = authError,
                            onUnlockClick = { triggerBiometricPrompt() }
                        )
                    }
                    else -> {
                        AriExpenseRoot(
                            viewModel = vm,
                            onBeforeExternalActivity = ::suppressNextLock
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val appContainer = (application as AriExpenseApplication).container
        if (appContainer.settingsRepository.isLoaded.value) {
            val mode = appContainer.settingsRepository.settings.value.biometricLockMode
            if (mode == BiometricLockMode.APP_OPEN_AND_RESUME &&
                wentToBackground &&
                !suppressNextBackgroundLock &&
                BiometricAuthManager.canAuthenticate(this)
            ) {
                isLockedState.value = true
                triggerBiometricPrompt()
            }
        }
        wentToBackground = false
        suppressNextBackgroundLock = false
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            wentToBackground = true
        }
    }

    override fun onResume() {
        super.onResume()
        mainViewModel?.refreshActiveMonth()
    }

    private fun triggerBiometricPrompt() {
        if (isPromptShowing) return
        isPromptShowing = true
        authErrorState.value = null
        BiometricAuthManager.authenticate(
            activity = this,
            onSuccess = {
                isPromptShowing = false
                hasUnlockedInitialOpen = true
                isLockedState.value = false
                authErrorState.value = null
            },
            onError = { err ->
                isPromptShowing = false
                authErrorState.value = err
            }
        )
    }

    companion object {
        private const val KEY_UNLOCKED = "ari_unlocked"
    }
}

@Composable
private fun AppLockOverlay(
    errorMessage: String?,
    onUnlockClick: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        GlassBackdrop(Modifier.matchParentSize())
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
            Text(
                text = "AriExpense is Locked",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = errorMessage ?: "Verify with fingerprint, face, or screen lock to continue.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onUnlockClick,
                shape = RoundedCornerShape(ExpressiveRadii.Button)
            ) {
                Text(stringResource(R.string.action_unlock), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AriExpenseRoot(
    viewModel: MainViewModel,
    onBeforeExternalActivity: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: AriDestination.HOME.route
    val snackbarHostState = remember { SnackbarHostState() }
    // Budget screens and the full-screen editor place their own buttons where the nav bar would sit.
    val isSubRoute = currentRoute.startsWith("settings/") || currentRoute.startsWith("more/") ||
        currentRoute.startsWith("budget/") || currentRoute.startsWith("transaction/")
    val transitionMs = state.settings.transitionDurationMs()
    val hazeState = remember { HazeState() }
    val modalState = remember { GlassModalState() }
    val modalBlur by animateDpAsState(
        targetValue = if (modalState.openCount > 0) 16.dp else 0.dp,
        animationSpec = tween(transitionMs),
        label = "modal_blur"
    )

    // Month shown in Transactions; null follows the current month, including across a month rollover.
    var transactionsMonthKey by rememberSaveable { mutableStateOf<String?>(null) }
    val resetTransactionsPeriod = {
        transactionsMonthKey = null
        viewModel.clearTransactionsDateRangeFilter()
        viewModel.setTransactionsAccountFilter(null)
    }

    // Modal Sheet State
    var showAddTxSheet by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var defaultTxTimestamp by remember { mutableStateOf<Long?>(null) }
    var showAddAccountSheet by remember { mutableStateOf(false) }
    var editingWealthItem by remember { mutableStateOf<WealthItemWithDelta?>(null) }
    var showAddWealthSheet by remember { mutableStateOf(false) }
    var showOverallBudgetSheet by remember { mutableStateOf(false) }
    var showAddBudgetSheet by remember { mutableStateOf(false) }
    var editingCategoryBudget by remember { mutableStateOf<CategorySpendingSummary?>(null) }
    var pendingCsvRange by remember { mutableStateOf<Pair<Long?, Long?>>(null to null) }

    // Global Import Summary Dialog
    state.lastImportSummary?.let { summary ->
        GlassAlertDialog(
            onDismissRequest = viewModel::clearImportSummary,
            title = { Text("Import Summary") },
            text = {
                GlassSurface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Source: ${summary.sourceFormat}", fontWeight = FontWeight.Bold)
                        if (summary.transactionsImported > 0) Text("Transactions imported: ${summary.transactionsImported}")
                        if (summary.accountsImported > 0) Text("Accounts imported: ${summary.accountsImported}")
                        if (summary.categoriesImported > 0) Text("Categories imported: ${summary.categoriesImported}")
                        if (summary.budgetsImported > 0) Text("Budgets imported: ${summary.budgetsImported}")
                        if (summary.wealthItemsImported > 0) Text("Wealth items imported: ${summary.wealthItemsImported}")
                        if (summary.wealthSnapshotsImported > 0) Text("Wealth snapshots imported: ${summary.wealthSnapshotsImported}")
                        if (summary.duplicatesSkipped > 0) Text("Duplicates skipped: ${summary.duplicatesSkipped}")
                        if (summary.invalidRowsSkipped > 0) Text("Invalid rows skipped: ${summary.invalidRowsSkipped}")
                    }
                }
            },
            confirmButton = {
                Button(onClick = viewModel::clearImportSummary) { Text("Done") }
            }
        )
    }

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
            onBeforeExternalActivity()
            consentLauncher.launch(intent)
        }
    }

    // SAF Local Export / Import launchers
    val exportExternalJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val payload = viewModel.exportExternalToolsJson()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                }.onSuccess {
                    snackbarHostState.showSnackbar("Full export saved (ariexpense_full_export.json)")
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
                val (start, end) = pendingCsvRange
                val csv = viewModel.exportCsvBackup(start, end)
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

    val exportCsvTemplateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val template = ExternalDataExporters.csvTemplateContent()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(template.toByteArray(Charsets.UTF_8)) }
                }.onSuccess {
                    snackbarHostState.showSnackbar("CSV template saved")
                }.onFailure {
                    snackbarHostState.showSnackbar("Template save failed: ${it.message}")
                }
            }
        }
    }

    val exportCashewSqlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val sql = viewModel.exportCashewSqlBackup()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(sql.toByteArray(Charsets.UTF_8)) }
                }.onSuccess {
                    snackbarHostState.showSnackbar("Cashew SQL backup saved")
                }.onFailure {
                    snackbarHostState.showSnackbar("Export failed: ${it.message}")
                }
            }
        }
    }

    val importDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackupUri(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Screens draw directly on this Box rather than a Surface, so the default text color is set here;
    // without it, text with no explicit color renders black even in dark mode.
    CompositionLocalProvider(
        LocalContentColor provides MaterialTheme.colorScheme.onBackground,
        LocalGlassModalState provides modalState
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val radius = modalBlur.toPx()
                    renderEffect = if (radius > 0.5f && supportsRealBlur) {
                        BlurEffect(radius, radius, TileMode.Clamp)
                    } else {
                        null
                    }
                }
        ) {
            // Layer 1: Full-bleed NavHost content (sampled by Haze for live frosted glass blur)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState)
            ) {
                GlassBackdrop(Modifier.matchParentSize())
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .then(if (isSubRoute) Modifier.navigationBarsPadding() else Modifier)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = AriDestination.HOME.route,
                        enterTransition = {
                            if (transitionMs == 0) fadeIn(tween(0))
                            else slideInHorizontally(tween(transitionMs)) { it / 6 } + fadeIn(tween(transitionMs))
                        },
                        exitTransition = {
                            if (transitionMs == 0) fadeOut(tween(0))
                            else fadeOut(tween(transitionMs / 2))
                        },
                        popEnterTransition = {
                            if (transitionMs == 0) fadeIn(tween(0))
                            else slideInHorizontally(tween(transitionMs)) { -it / 6 } + fadeIn(tween(transitionMs))
                        },
                        popExitTransition = {
                            if (transitionMs == 0) fadeOut(tween(0))
                            else slideOutHorizontally(tween(transitionMs)) { it / 6 } + fadeOut(tween(transitionMs))
                        }
                    ) {
                        composable(AriDestination.HOME.route) {
                            HomeScreen(
                                state = state,
                                onSelectAccount = viewModel::selectAccount,
                                onAddAccountClick = { showAddAccountSheet = true },
                                onEditBudgetClick = { showOverallBudgetSheet = true },
                                onOpenSettingsClick = {
                                    navController.navigate(SettingsRoutes.SETTINGS_HOME)
                                },
                                onOpenTransactionsClick = {
                                    resetTransactionsPeriod()
                                    navController.navigate(AriDestination.TRANSACTIONS.route) {
                                        popUpTo(AriDestination.HOME.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onOpenWealthClick = {
                                    navController.navigate(AriDestination.WEALTH.route) {
                                        popUpTo(AriDestination.HOME.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onOpenSummary = { navController.navigate(SettingsRoutes.SUMMARY) },
                                onEditTransactionClick = { tx ->
                                    editingTx = tx
                                    defaultTxTimestamp = null
                                    showAddTxSheet = true
                                },
                                onSyncNowClick = viewModel::syncNow
                            )
                        }
                        composable(AriDestination.TRANSACTIONS.route) {
                            TransactionsScreen(
                                state = state,
                                onEditTransaction = { tx ->
                                    editingTx = tx
                                    defaultTxTimestamp = null
                                    showAddTxSheet = true
                                },
                                onDeleteTransaction = viewModel::deleteTransaction,
                                onImportClick = {
                                    onBeforeExternalActivity()
                                    importDocumentLauncher.launch(arrayOf("*/*"))
                                },
                                onQuickLogPinned = viewModel::quickLogPinnedTransaction,
                                onMarkScheduledPaid = viewModel::markScheduledPaid,
                                onClearDateRangeFilter = viewModel::clearTransactionsDateRangeFilter,
                                onClearAccountFilter = { viewModel.setTransactionsAccountFilter(null) },
                                selectedMonthKey = transactionsMonthKey ?: state.currentMonthKey,
                                onSelectMonth = { monthKey ->
                                    transactionsMonthKey = monthKey.takeIf { it != state.currentMonthKey }
                                    viewModel.clearTransactionsDateRangeFilter()
                                },
                                onShowAllTime = viewModel::showAllTransactions
                            )
                        }
                        composable(AriDestination.BUDGETS.route) {
                            BudgetsScreen(
                                state = state,
                                onEditOverallBudget = { showOverallBudgetSheet = true },
                                onEditCategoryBudget = { editingCategoryBudget = it },
                                onOpenSummary = { navController.navigate(SettingsRoutes.SUMMARY) },
                                onAddBudgetClick = { showAddBudgetSheet = true },
                                onOpenBudgetDetail = { navController.navigate(BudgetRoutes.BUDGET_DETAIL) },
                                onOpenBudgetHistory = { navController.navigate(BudgetRoutes.BUDGET_HISTORY) }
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
                            MoreHubScreen(
                                state = state,
                                onOpenSettings = { navController.navigate(SettingsRoutes.SETTINGS_HOME) },
                                onOpenSummary = { navController.navigate(SettingsRoutes.SUMMARY) },
                                onOpenGoogleDrive = { navController.navigate(SettingsRoutes.GOOGLE_DRIVE) },
                                onSignInClick = {
                                    onBeforeExternalActivity()
                                    viewModel.signInWithGoogle(context)
                                },
                                onSyncNowClick = viewModel::syncNow,
                                onOpenCalendar = { navController.navigate(MoreRoutes.CALENDAR) },
                                onOpenActivityLog = { navController.navigate(MoreRoutes.ACTIVITY_LOG) },
                                onOpenSubscriptions = { navController.navigate(MoreRoutes.SUBSCRIPTIONS) },
                                onOpenScheduled = { navController.navigate(MoreRoutes.SCHEDULED) },
                                onOpenGoals = { navController.navigate(MoreRoutes.GOALS) },
                                onOpenLoans = { navController.navigate(MoreRoutes.LOANS) },
                                onOpenAccounts = { navController.navigate(MoreRoutes.ACCOUNTS) },
                                onOpenBudgets = { navController.navigate(MoreRoutes.BUDGETS) },
                                onOpenDataManager = { navController.navigate(MoreRoutes.DATA_MANAGER) }
                            )
                        }
                        composable(SettingsRoutes.SETTINGS_HOME) {
                            SettingsHubScreen(
                                state = state,
                                onOpenGeneral = { navController.navigate(SettingsRoutes.GENERAL) },
                                onOpenThemeStyle = { navController.navigate(SettingsRoutes.THEME) },
                                onOpenTransactions = { navController.navigate(SettingsRoutes.TRANSACTIONS) },
                                onOpenLocalization = { navController.navigate(SettingsRoutes.LOCALIZATION) },
                                onOpenImportExport = { navController.navigate(SettingsRoutes.IMPORT_EXPORT) },
                                onOpenGoogleDrive = { navController.navigate(SettingsRoutes.GOOGLE_DRIVE) },
                                onOpenSummary = { navController.navigate(SettingsRoutes.SUMMARY) },
                                onSignInClick = {
                                    onBeforeExternalActivity()
                                    viewModel.signInWithGoogle(context)
                                },
                                onSyncNowClick = viewModel::syncNow,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        // 9 More Hub interactive feature routes
                        composable(MoreRoutes.CALENDAR) {
                            CalendarScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onAddTransactionForDate = { millis ->
                                    editingTx = null
                                    defaultTxTimestamp = millis
                                    showAddTxSheet = true
                                },
                                onEditTransaction = { tx ->
                                    editingTx = tx
                                    defaultTxTimestamp = null
                                    showAddTxSheet = true
                                }
                            )
                        }
                        composable(MoreRoutes.ACTIVITY_LOG) {
                            ActivityLogScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onAddTransaction = {
                                    editingTx = null
                                    defaultTxTimestamp = null
                                    showAddTxSheet = true
                                },
                                onEditTransaction = { tx ->
                                    editingTx = tx
                                    defaultTxTimestamp = null
                                    showAddTxSheet = true
                                }
                            )
                        }
                        composable(MoreRoutes.SUBSCRIPTIONS) {
                            SubscriptionsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onSaveSubscription = viewModel::saveSubscription,
                                onToggleActive = viewModel::toggleSubscriptionActive,
                                onLogPayment = viewModel::logSubscriptionPayment,
                                onDeleteSubscription = viewModel::deleteSubscription
                            )
                        }
                        composable(MoreRoutes.SCHEDULED) {
                            ScheduledTransactionsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onSave = viewModel::saveScheduledTransaction,
                                onMarkPaid = viewModel::markScheduledPaid,
                                onDelete = viewModel::deleteScheduledTransaction
                            )
                        }
                        composable(MoreRoutes.GOALS) {
                            GoalsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onOpenDataManager = { navController.navigate(MoreRoutes.DATA_MANAGER) },
                                onSaveGoal = viewModel::saveGoal,
                                onContribute = viewModel::contributeToGoal,
                                onDeleteGoal = viewModel::deleteGoal
                            )
                        }
                        composable(MoreRoutes.LOANS) {
                            LoansScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onOpenDataManager = { navController.navigate(MoreRoutes.DATA_MANAGER) },
                                onSaveLoan = viewModel::saveLoan,
                                onRecordRepayment = viewModel::recordLoanRepayment,
                                onDeleteLoan = viewModel::deleteLoan
                            )
                        }
                        composable(MoreRoutes.ACCOUNTS) {
                            AccountsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onOpenDataManager = { navController.navigate(MoreRoutes.DATA_MANAGER) },
                                onAddAccountClick = { showAddAccountSheet = true },
                                onOpenAccountTransactions = { accId ->
                                    viewModel.setTransactionsAccountFilter(accId)
                                    viewModel.showAllTransactions()
                                    navController.navigate(AriDestination.TRANSACTIONS.route) {
                                        popUpTo(AriDestination.HOME.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onUpdateAccount = viewModel::updateAccount,
                                onSetPrimaryAccount = viewModel::setPrimaryAccount,
                                onAdjustBalance = viewModel::adjustAccountBalance,
                                onDeleteAccount = viewModel::deleteAccount
                            )
                        }
                        composable(MoreRoutes.BUDGETS) {
                            BudgetsScreen(
                                state = state,
                                onEditOverallBudget = { showOverallBudgetSheet = true },
                                onEditCategoryBudget = { editingCategoryBudget = it },
                                onOpenSummary = { navController.navigate(SettingsRoutes.SUMMARY) },
                                showBackButton = true,
                                onBack = { navController.popBackStack() },
                                onOpenDataManager = { navController.navigate(MoreRoutes.DATA_MANAGER) },
                                onAddBudgetClick = { showAddBudgetSheet = true }
                            )
                        }
                        composable(MoreRoutes.DATA_MANAGER) {
                            DataManagerScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onReorderAccounts = viewModel::reorderAccounts,
                                onUpdateAccount = viewModel::updateAccount,
                                onDeleteAccount = viewModel::deleteAccount,
                                onReorderCategories = viewModel::reorderCategories,
                                onSaveCategory = viewModel::saveCategory,
                                onDeleteCategory = viewModel::deleteCategory,
                                onRenameTitle = viewModel::renameTransactionTitle,
                                onDeleteTitle = viewModel::deleteTransactionsByTitle,
                                onReorderBudgets = viewModel::reorderBudgets,
                                onUpdateBudget = { bud, newLimit ->
                                    viewModel.updateBudgetForMonth(bud.monthKey, bud.categoryId, newLimit)
                                },
                                onDeleteBudget = viewModel::deleteBudget,
                                onReorderGoals = viewModel::reorderGoals,
                                onUpdateGoal = { goal, newName, newTarget ->
                                    viewModel.saveGoal(goal.id, newName, newTarget, goal.savedAmount, goal.targetDate, goal.iconName, goal.colorHex)
                                },
                                onDeleteGoal = viewModel::deleteGoal,
                                onReorderLoans = viewModel::reorderLoans,
                                onUpdateLoan = { loan, newTitle, newPrincipal ->
                                    viewModel.saveLoan(
                                        existingId = loan.id,
                                        title = newTitle,
                                        personOrLender = loan.personOrLender,
                                        loanCategory = runCatching { com.ariexpense.app.data.model.LoanCategory.valueOf(loan.loanCategory) }
                                            .getOrDefault(com.ariexpense.app.data.model.LoanCategory.ONE_TIME),
                                        direction = runCatching { com.ariexpense.app.data.model.LoanDirection.valueOf(loan.direction) }
                                            .getOrDefault(com.ariexpense.app.data.model.LoanDirection.LENT),
                                        principalAmount = newPrincipal,
                                        paidAmount = loan.paidAmount,
                                        interestRate = loan.interestRate,
                                        startDate = loan.startDate,
                                        dueDate = loan.dueDate,
                                        notes = loan.notes
                                    )
                                },
                                onDeleteLoan = viewModel::deleteLoan
                            )
                        }
                        composable(SettingsRoutes.GENERAL) {
                            GeneralSettingsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onBiometricLockChange = viewModel::setBiometricLockMode,
                                onHapticChange = viewModel::setHapticFeedbackEnabled,
                                onHomeCardsSave = viewModel::setHomeCardsConfig,
                                onNavTabsSave = viewModel::setNavTabsConfig,
                                onNetWorthWidgetSave = viewModel::setNetWorthWidgetConfig,
                                onCashFlowWidgetSave = viewModel::setCashFlowWidgetConfig,
                                onBudgetWidgetSave = viewModel::setBudgetWidgetTarget,
                                onWidgetThemeChange = viewModel::setWidgetTheme,
                                onMessage = viewModel::showMessage
                            )
                        }
                        composable(SettingsRoutes.THEME) {
                            ThemeStyleSettingsScreen(
                                onBack = { navController.popBackStack() },
                                onAccentColorSelect = viewModel::setAccentColor,
                                onMaterialYouChange = viewModel::setMaterialYouEnabled,
                                onThemeModeSelect = viewModel::setThemeMode,
                                onIconStyleSelect = viewModel::setIconStyle,
                                onCategoryIconPackSelect = viewModel::setCategoryIconPack,
                                onTransactionLayoutSave = viewModel::setTransactionLayout,
                                onNetTotalStyleSelect = viewModel::setNetTotalStyle,
                                onProgressBarStyleSelect = viewModel::setProgressBarStyle,
                                onAnimationLevelSelect = viewModel::setAnimationLevel
                            )
                        }
                        composable(SettingsRoutes.TRANSACTIONS) {
                            TransactionsSettingsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onTransactionLayoutSave = viewModel::setTransactionLayout,
                                onAttachmentsChange = viewModel::setShowAttachmentsButton,
                                onAutoAddTitlesChange = viewModel::setAutoAddTitles,
                                onInitialPromptSelect = viewModel::setInitialInputPrompt,
                                onAutoPayChange = viewModel::setAutoPayScheduled,
                                onPaidDateModeSelect = viewModel::setScheduledPaidDateMode,
                                onConfirmAmountModeSelect = viewModel::setConfirmAmountMode,
                                onBillRemindersSave = viewModel::setBillRemindersConfig,
                                onOpenPinnedTransactions = { navController.navigate(SettingsRoutes.PINNED_TRANSACTIONS) },
                                onOpenScheduledTransactions = { navController.navigate(SettingsRoutes.SCHEDULED_TRANSACTIONS) },
                                onMessage = viewModel::showMessage
                            )
                        }
                        composable(SettingsRoutes.PINNED_TRANSACTIONS) {
                            PinnedTransactionsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onQuickLog = viewModel::quickLogPinnedTransaction,
                                onSave = viewModel::savePinnedTransaction,
                                onDelete = viewModel::deletePinnedTransaction,
                                onReorder = viewModel::reorderPinnedTransactions
                            )
                        }
                        composable(SettingsRoutes.SCHEDULED_TRANSACTIONS) {
                            ScheduledTransactionsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onSave = viewModel::saveScheduledTransaction,
                                onMarkPaid = viewModel::markScheduledPaid,
                                onDelete = viewModel::deleteScheduledTransaction
                            )
                        }
                        composable(SettingsRoutes.LOCALIZATION) {
                            LocalizationSettingsScreen(
                                onBack = { navController.popBackStack() },
                                onLanguageSelect = viewModel::setAppLanguage,
                                onOpenExchangeRates = { navController.navigate(SettingsRoutes.EXCHANGE_RATES) },
                                onPrimaryCurrencySelect = viewModel::setPrimaryCurrency,
                                onDateTimePickerStyleSelect = viewModel::setDateTimePickerStyle,
                                onClockFormatSelect = viewModel::setClockFormat,
                                onDateFormatSelect = viewModel::setDateFormatStyle,
                                onFirstWeekdaySelect = viewModel::setFirstWeekday,
                                onKeypadFormatSave = viewModel::setKeypadFormat,
                                onNumberFormatSelect = viewModel::setNumberFormatStyle
                            )
                        }
                        composable(SettingsRoutes.EXCHANGE_RATES) {
                            ExchangeRatesScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onUpdateRate = viewModel::setExchangeRate,
                                onRefreshOnline = viewModel::refreshExchangeRatesOnline
                            )
                        }
                        composable(SettingsRoutes.IMPORT_EXPORT) {
                            ImportExportSettingsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onExportCsv = { start, end ->
                                    pendingCsvRange = start to end
                                    onBeforeExternalActivity()
                                    exportCsvLauncher.launch("ariexpense_transactions.csv")
                                },
                                onDownloadCsvTemplate = {
                                    onBeforeExternalActivity()
                                    exportCsvTemplateLauncher.launch("AriExpense_CSV_Template.csv")
                                },
                                onImportCsvFile = {
                                    onBeforeExternalActivity()
                                    importDocumentLauncher.launch(arrayOf("*/*"))
                                },
                                onImportGoogleSheetUrl = viewModel::importFromGoogleSheetUrl,
                                onExportCashewSql = {
                                    onBeforeExternalActivity()
                                    exportCashewSqlLauncher.launch("AriExpense_Cashew_Backup.sql")
                                },
                                onImportCashewFile = {
                                    onBeforeExternalActivity()
                                    importDocumentLauncher.launch(arrayOf("*/*"))
                                },
                                onOpenGoogleDrive = { navController.navigate(SettingsRoutes.GOOGLE_DRIVE) },
                                onExportExternalJson = {
                                    onBeforeExternalActivity()
                                    exportExternalJsonLauncher.launch("ariexpense_full_export.json")
                                },
                                onMessage = viewModel::showMessage
                            )
                        }
                        composable(SettingsRoutes.GOOGLE_DRIVE) {
                            GoogleDriveSyncScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onSignInClick = {
                                    onBeforeExternalActivity()
                                    viewModel.signInWithGoogle(context)
                                },
                                onSignOutClick = viewModel::signOut,
                                onSyncNowClick = viewModel::syncNow,
                                onRestoreClick = viewModel::restoreFromCloud,
                                onAutoSyncChange = viewModel::updateAutoSync,
                                onDisplayNameSave = viewModel::updateDisplayName
                            )
                        }
                        composable(SettingsRoutes.SUMMARY) {
                            SpendingSummaryScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onAddTransaction = {
                                    editingTx = null
                                    defaultTxTimestamp = null
                                    showAddTxSheet = true
                                },
                                onEditTransaction = { tx ->
                                    editingTx = tx
                                    defaultTxTimestamp = null
                                    showAddTxSheet = true
                                },
                                onSavePeriodConfig = viewModel::setSummaryPeriodConfig,
                                onSaveClassificationOptions = viewModel::setSummaryClassificationOptions,
                                onSaveHistoryChartMode = viewModel::setSummaryHistoryChartMode,
                                onViewAllTransactions = { startMs, endMs, label ->
                                    if (startMs != null && endMs != null && label != null) {
                                        viewModel.setTransactionsDateRangeFilter(startMs, endMs, label)
                                    } else {
                                        viewModel.showAllTransactions()
                                    }
                                    navController.navigate(AriDestination.TRANSACTIONS.route) {
                                        popUpTo(AriDestination.HOME.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                        composable(BudgetRoutes.BUDGET_DETAIL) {
                            BudgetDetailScreen(
                                state = state,
                                monthKey = state.currentMonthKey,
                                onBack = { navController.popBackStack() },
                                onEditBudget = { showOverallBudgetSheet = true },
                                onEditCategoryLimit = { editingCategoryBudget = it },
                                onOpenSpendingLimits = { navController.navigate(BudgetRoutes.SPENDING_LIMITS) },
                                onOpenBudgetHistory = { navController.navigate(BudgetRoutes.BUDGET_HISTORY) },
                                onApplySort = viewModel::setSortPreference,
                                onEditTransaction = { tx -> navController.navigate(BudgetRoutes.editTransaction(tx.id)) },
                                onAddTransaction = { navController.navigate(BudgetRoutes.ADD_TRANSACTION) }
                            )
                        }
                        composable(BudgetRoutes.BUDGET_DETAIL_WITH_MONTH) { backStackEntry ->
                            val monthKey = backStackEntry.arguments?.getString("monthKey") ?: state.currentMonthKey
                            BudgetDetailScreen(
                                state = state,
                                monthKey = monthKey,
                                onBack = { navController.popBackStack() },
                                onEditBudget = { showOverallBudgetSheet = true },
                                onEditCategoryLimit = { editingCategoryBudget = it },
                                onOpenSpendingLimits = { navController.navigate(BudgetRoutes.SPENDING_LIMITS) },
                                onOpenBudgetHistory = { navController.navigate(BudgetRoutes.BUDGET_HISTORY) },
                                onApplySort = viewModel::setSortPreference,
                                onEditTransaction = { tx -> navController.navigate(BudgetRoutes.editTransaction(tx.id)) },
                                onAddTransaction = { navController.navigate(BudgetRoutes.ADD_TRANSACTION) }
                            )
                        }
                        composable(BudgetRoutes.SPENDING_LIMITS) {
                            SpendingLimitsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onSetLimitTotalType = viewModel::setLimitTotalType,
                                onSetLimitMode = viewModel::setSpendingLimitMode,
                                onEditCategoryLimit = { editingCategoryBudget = it }
                            )
                        }
                        composable(BudgetRoutes.BUDGET_HISTORY) {
                            BudgetHistoryScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onEditBudget = { showOverallBudgetSheet = true },
                                onOpenPeriodDetail = { mk -> navController.navigate(BudgetRoutes.budgetDetailForMonth(mk)) }
                            )
                        }
                        composable(BudgetRoutes.ADD_TRANSACTION) {
                            TransactionEditorScreen(
                                existing = null,
                                accounts = state.accounts,
                                categories = state.categories,
                                defaultAccountId = state.activeAccount?.id,
                                transactions = state.transactions,
                                onBack = { navController.popBackStack() },
                                onSave = { id, title, amount, type, catId, accId, toAccId, ts, notes ->
                                    viewModel.saveTransaction(id, title, amount, type, catId, accId, toAccId, ts, notes)
                                },
                                onDelete = null
                            )
                        }
                        composable(BudgetRoutes.EDIT_TRANSACTION) { backStackEntry ->
                            val txId = backStackEntry.arguments?.getString("txId")
                            val existing = state.transactions.firstOrNull { it.id == txId }
                            TransactionEditorScreen(
                                existing = existing,
                                accounts = state.accounts,
                                categories = state.categories,
                                defaultAccountId = state.activeAccount?.id,
                                transactions = state.transactions,
                                onBack = { navController.popBackStack() },
                                onSave = { id, title, amount, type, catId, accId, toAccId, ts, notes ->
                                    viewModel.saveTransaction(id, title, amount, type, catId, accId, toAccId, ts, notes)
                                },
                                onDelete = existing?.let { tx ->
                                    { viewModel.deleteTransaction(tx.id) }
                                }
                            )
                        }
                    }
                }
            }

            // Layer 2: Snackbar elevated above floating glass bar
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (isSubRoute) 16.dp else 96.dp, start = 16.dp, end = 16.dp)
            )

            // Layer 3: Expressive FAB elevated above floating glass bar on Home & Transactions
            if (!isSubRoute &&
                (currentRoute == AriDestination.HOME.route || currentRoute == AriDestination.TRANSACTIONS.route)
            ) {
                AriExpressiveFab(
                    onClick = {
                        editingTx = null
                        defaultTxTimestamp = null
                        showAddTxSheet = true
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 18.dp, bottom = 96.dp)
                )
            }

            // Layer 4: Floating Material You Frosted Glass Bottom Navigation Bar
            if (!isSubRoute) {
                AriBottomNavBar(
                    currentRoute = currentRoute,
                    hazeState = hazeState,
                    onNavigate = { dest ->
                        if (dest == AriDestination.TRANSACTIONS) resetTransactionsPeriod()
                        navController.navigate(dest.route) {
                            popUpTo(AriDestination.HOME.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        // Bottom Sheets
        if (showAddTxSheet) {
            AddEditTransactionSheet(
                existing = editingTx,
                accounts = state.accounts,
                categories = state.categories,
                defaultAccountId = state.selectedAccountId,
                defaultTimestampMillis = defaultTxTimestamp,
                transactions = state.transactions,
                onDismiss = {
                    showAddTxSheet = false
                    editingTx = null
                    defaultTxTimestamp = null
                },
                onBeforeExternalActivity = onBeforeExternalActivity,
                onPinAsTemplate = { title, amount, type, catId, accId, toAccId, notes ->
                    viewModel.savePinnedTransaction(null, title, amount, type, catId, accId, toAccId, notes)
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

        if (showAddBudgetSheet) {
            AddBudgetSheet(
                categories = state.categories,
                onDismiss = { showAddBudgetSheet = false },
                onSaveOverall = viewModel::updateOverallBudget,
                onSaveCategory = viewModel::updateCategoryBudget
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
}
