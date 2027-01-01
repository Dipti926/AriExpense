package com.ariexpense.app.ui.state

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ariexpense.app.data.local.AccountEntity
import com.ariexpense.app.data.local.BudgetEntity
import com.ariexpense.app.data.local.CategoryEntity
import com.ariexpense.app.data.local.GoalEntity
import com.ariexpense.app.data.local.LoanEntity
import com.ariexpense.app.data.local.PinnedTransactionEntity
import com.ariexpense.app.data.local.ScheduledTransactionEntity
import com.ariexpense.app.data.local.SubscriptionEntity
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.local.WealthItemEntity
import com.ariexpense.app.data.local.WealthSnapshotEntity
import com.ariexpense.app.data.model.CategorySpendingSummary
import com.ariexpense.app.data.model.ChartPoint
import com.ariexpense.app.data.model.LoanCategory
import com.ariexpense.app.data.model.LoanDirection
import com.ariexpense.app.data.model.RecurrenceFrequency
import com.ariexpense.app.data.model.SubscriptionBillingCycle
import com.ariexpense.app.data.model.SyncState
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.data.model.WealthBucketType
import com.ariexpense.app.data.model.WealthItemWithDelta
import com.ariexpense.app.data.model.isNonExpenseCategory
import com.ariexpense.app.data.model.normalizeCategoryName
import com.ariexpense.app.data.repository.AppPreferences
import com.ariexpense.app.data.settings.AccentColorOption
import com.ariexpense.app.data.settings.AnimationLevel
import com.ariexpense.app.data.settings.AppLanguage
import com.ariexpense.app.data.settings.AppSettings
import com.ariexpense.app.data.settings.BiometricLockMode
import com.ariexpense.app.data.settings.CategoryIconPack
import com.ariexpense.app.data.settings.ClockFormat
import com.ariexpense.app.data.settings.ConfirmAmountMode
import com.ariexpense.app.data.settings.DateFormatStyle
import com.ariexpense.app.data.settings.DateTimePickerStyle
import com.ariexpense.app.data.settings.FirstWeekday
import com.ariexpense.app.data.settings.IconStyle
import com.ariexpense.app.data.settings.InitialInputPrompt
import com.ariexpense.app.data.settings.KeypadLayout
import com.ariexpense.app.data.settings.NetTotalStyle
import com.ariexpense.app.data.settings.NumberFormatStyle
import com.ariexpense.app.data.settings.ProgressBarStyle
import com.ariexpense.app.data.settings.ScheduledPaidDateMode
import com.ariexpense.app.data.settings.SummaryCycleUnit
import com.ariexpense.app.data.settings.SummaryHistoryChartMode
import com.ariexpense.app.data.settings.ThemeMode
import com.ariexpense.app.data.settings.TransactionDensity
import com.ariexpense.app.data.settings.WidgetCashFlowPeriod
import com.ariexpense.app.data.settings.WidgetNetWorthPeriod
import com.ariexpense.app.data.settings.WidgetTheme
import com.ariexpense.app.data.sync.AuthResult
import com.ariexpense.app.data.sync.CloudSyncOutcome
import com.ariexpense.app.data.sync.ExternalDataExporters
import com.ariexpense.app.data.sync.ImportSummary
import com.ariexpense.app.di.AppContainer
import com.ariexpense.app.ui.theme.ThemeStyle
import com.ariexpense.app.util.DateUtils
import com.ariexpense.app.util.ExchangeRateService
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

data class TransactionsDateRangeFilter(
    val startMillis: Long,
    val endMillisExclusive: Long,
    val label: String
)

data class MainUiState(
    val preferences: AppPreferences = AppPreferences(),
    val settings: AppSettings = AppSettings(),
    val accounts: List<AccountEntity> = emptyList(),
    val selectedAccountId: String? = null,
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val scheduledTransactions: List<ScheduledTransactionEntity> = emptyList(),
    val pinnedTransactions: List<PinnedTransactionEntity> = emptyList(),
    val subscriptions: List<SubscriptionEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val loans: List<LoanEntity> = emptyList(),
    val currentMonthKey: String = DateUtils.currentMonthKey(),
    val selectedWealthMonthKey: String = DateUtils.currentMonthKey(),
    val overallBudgetLimit: Double = 0.0,
    val currentMonthExpense: Double = 0.0,
    val currentMonthIncome: Double = 0.0,
    val lastMonthExpense: Double = 0.0,
    val cashFlowPoints: List<ChartPoint> = emptyList(),
    val categorySummaries: List<CategorySpendingSummary> = emptyList(),
    val wealthAssets: List<WealthItemWithDelta> = emptyList(),
    val wealthLiabilities: List<WealthItemWithDelta> = emptyList(),
    val totalAssets: Double = 0.0,
    val totalLiabilities: Double = 0.0,
    val previousNetWorth: Double = 0.0,
    val netWorthHistory: List<ChartPoint> = emptyList(),
    val syncState: SyncState = SyncState.IDLE,
    val syncStatusMessage: String? = null,
    val pendingConsentIntent: Intent? = null,
    val lastImportSummary: ImportSummary? = null,
    val isRefreshingRates: Boolean = false,
    val transactionsDateRangeFilter: TransactionsDateRangeFilter? = null,
    val transactionsAccountFilterId: String? = null
) {
    val activeAccount: AccountEntity?
        get() = accounts.firstOrNull { it.id == selectedAccountId } ?: accounts.firstOrNull()

    val activeAccountTxCount: Int
        get() = activeAccount?.let { acc -> transactions.count { it.accountId == acc.id || it.toAccountId == acc.id } } ?: 0

    val budgetRemaining: Double get() = overallBudgetLimit - currentMonthExpense
    val isOverBudget: Boolean get() = overallBudgetLimit > 0.0 && currentMonthExpense > overallBudgetLimit
    val budgetRatio: Float
        get() = if (overallBudgetLimit > 0.0) (currentMonthExpense / overallBudgetLimit).toFloat().coerceAtLeast(0f) else 0f

    val netWorth: Double get() = totalAssets - totalLiabilities
    val netWorthDelta: Double get() = netWorth - previousNetWorth
    val netWorthDeltaPercent: Double
        get() = if (previousNetWorth > 0.01) (netWorthDelta / previousNetWorth) * 100.0 else 0.0

    val savingsRatePercent: Double
        get() = if (currentMonthIncome > 0.01) {
            ((currentMonthIncome - currentMonthExpense) / currentMonthIncome * 100.0).coerceIn(-100.0, 100.0)
        } else 0.0

    val budgetHistoryPeriods: List<com.ariexpense.app.data.model.BudgetPeriodSummary>
        get() = (0L..11L).map { offset ->
            val mk = DateUtils.shiftMonthKey(currentMonthKey, -offset)
            val agg = computeMonthlyBudgetAggregation(categories, transactions, budgets, mk)
            val ym = DateUtils.parseYearMonth(mk)
            val fullLabel = if (offset == 0L) "Current Period" else {
                ym.month.name.lowercase().replaceFirstChar { it.uppercase() } + " 1"
            }
            com.ariexpense.app.data.model.BudgetPeriodSummary(
                monthKey = mk,
                label = fullLabel,
                shortLabel = DateUtils.formatShortMonthLabel(mk),
                spent = agg.currentMonthExpense,
                limit = if (agg.overallBudgetLimit > 0.0) agg.overallBudgetLimit else overallBudgetLimit,
                isCurrent = offset == 0L
            )
        }
}

private data class LocalSyncUi(
    val selectedAccountId: String?,
    val selectedWealthMonthKey: String,
    val syncState: SyncState,
    val syncMessage: String?,
    val pendingConsentIntent: Intent?,
    val lastImportSummary: ImportSummary?,
    val isRefreshingRates: Boolean,
    val transactionsDateRangeFilter: TransactionsDateRangeFilter?,
    val transactionsAccountFilterId: String?
)

private data class CoreDataBundle(
    val prefs: AppPreferences,
    val settings: AppSettings,
    val accounts: List<AccountEntity>,
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>,
    val budgets: List<BudgetEntity>
)

private data class ExtraDataBundle(
    val wealthItems: List<WealthItemEntity>,
    val wealthSnapshots: List<WealthSnapshotEntity>,
    val scheduled: List<ScheduledTransactionEntity>,
    val pinned: List<PinnedTransactionEntity>,
    val subscriptions: List<SubscriptionEntity>,
    val goals: List<GoalEntity>,
    val loans: List<LoanEntity>
)

class MainViewModel(private val container: AppContainer) : ViewModel() {

    private val _selectedAccountId = MutableStateFlow<String?>(null)
    private val _selectedWealthMonthKey = MutableStateFlow(DateUtils.currentMonthKey())
    private val _activeMonthKey = MutableStateFlow(DateUtils.currentMonthKey())
    private val _syncState = MutableStateFlow(SyncState.IDLE)
    private val _syncMessage = MutableStateFlow<String?>(null)
    private val _pendingConsentIntent = MutableStateFlow<Intent?>(null)
    private val _lastImportSummary = MutableStateFlow<ImportSummary?>(null)
    private val _isRefreshingRates = MutableStateFlow(false)
    private val _transactionsDateRangeFilter = MutableStateFlow<TransactionsDateRangeFilter?>(null)
    private val _transactionsAccountFilterId = MutableStateFlow<String?>(null)

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val isReady: StateFlow<Boolean> = MutableStateFlow(true).asStateFlow()

    private val syncControlFlow1 = combine(
        _selectedAccountId,
        _selectedWealthMonthKey,
        _syncState,
        _syncMessage
    ) { accId, wealthMonth, syncState, syncMsg ->
        arrayOf<Any?>(accId, wealthMonth, syncState, syncMsg)
    }

    private val txFilterFlow = combine(
        _transactionsDateRangeFilter,
        _transactionsAccountFilterId
    ) { dateFilter, accFilter -> dateFilter to accFilter }

    private val localControlsFlow = combine(
        syncControlFlow1,
        _pendingConsentIntent,
        _lastImportSummary,
        _isRefreshingRates,
        txFilterFlow
    ) { arr, intent, summary, refreshing, (txDateFilter, txAccFilter) ->
        LocalSyncUi(
            selectedAccountId = arr[0] as String?,
            selectedWealthMonthKey = arr[1] as String,
            syncState = arr[2] as SyncState,
            syncMessage = arr[3] as String?,
            pendingConsentIntent = intent,
            lastImportSummary = summary,
            isRefreshingRates = refreshing,
            transactionsDateRangeFilter = txDateFilter,
            transactionsAccountFilterId = txAccFilter
        )
    }

    private val coreDataFlow = combine(
        combine(
            container.preferencesRepository.preferences,
            container.settingsRepository.settings
        ) { p, s -> p to s },
        combine(
            container.expenseRepository.accounts,
            container.expenseRepository.categories,
            container.expenseRepository.transactions,
            container.expenseRepository.budgets
        ) { accounts, categories, txs, budgets ->
            arrayOf<Any>(accounts, categories, txs, budgets)
        }
    ) { (prefs, settings), arr ->
        @Suppress("UNCHECKED_CAST")
        CoreDataBundle(
            prefs = prefs,
            settings = settings,
            accounts = arr[0] as List<AccountEntity>,
            categories = arr[1] as List<CategoryEntity>,
            transactions = arr[2] as List<TransactionEntity>,
            budgets = arr[3] as List<BudgetEntity>
        )
    }

    private val extraDataFlow = combine(
        combine(
            container.wealthRepository.wealthItems,
            container.wealthRepository.wealthSnapshots,
            container.expenseRepository.scheduledTransactions,
            container.expenseRepository.pinnedTransactions
        ) { items, snapshots, scheduled, pinned ->
            arrayOf<Any>(items, snapshots, scheduled, pinned)
        },
        combine(
            container.expenseRepository.subscriptions,
            container.expenseRepository.goals,
            container.expenseRepository.loans
        ) { subs, goals, loans ->
            Triple(subs, goals, loans)
        }
    ) { arr, (subs, goals, loans) ->
        @Suppress("UNCHECKED_CAST")
        ExtraDataBundle(
            wealthItems = arr[0] as List<WealthItemEntity>,
            wealthSnapshots = arr[1] as List<WealthSnapshotEntity>,
            scheduled = arr[2] as List<ScheduledTransactionEntity>,
            pinned = arr[3] as List<PinnedTransactionEntity>,
            subscriptions = subs,
            goals = goals,
            loans = loans
        )
    }

    val uiState: StateFlow<MainUiState> = combine(
        coreDataFlow,
        extraDataFlow,
        localControlsFlow,
        _activeMonthKey
    ) { core, extra, controls, currentMonth ->
        val monthly = computeMonthlyBudgetAggregation(
            categories = core.categories,
            transactions = core.transactions,
            budgets = core.budgets,
            activeMonthKey = currentMonth,
            zoneId = ZoneId.systemDefault()
        )
        val activeAccount = core.accounts.firstOrNull { it.id == controls.selectedAccountId } ?: core.accounts.firstOrNull()
        val cashFlowPoints = buildLast30DayBalanceSeries(activeAccount, core.transactions)

        val wealthMonth = controls.selectedWealthMonthKey
        val prevWealthMonth = DateUtils.shiftMonthKey(wealthMonth, -1)
        val snapMap = extra.wealthSnapshots.filter { it.monthKey == wealthMonth }.associateBy { it.wealthItemId }
        val prevSnapMap = extra.wealthSnapshots.filter { it.monthKey == prevWealthMonth }.associateBy { it.wealthItemId }

        val mappedWealth = extra.wealthItems.map { item ->
            val currentVal = snapMap[item.id]?.value ?: 0.0
            val prevVal = prevSnapMap[item.id]?.value ?: currentVal
            WealthItemWithDelta(
                itemId = item.id,
                name = item.name,
                subtitle = item.subtitle,
                bucketType = runCatching { WealthBucketType.valueOf(item.bucketType) }
                    .getOrDefault(WealthBucketType.ASSET),
                iconKey = item.iconKey,
                colorHex = item.colorHex,
                currentValue = currentVal,
                previousValue = prevVal,
                sortOrder = item.sortOrder
            )
        }

        val assets = mappedWealth.filter { it.bucketType == WealthBucketType.ASSET }.sortedBy { it.sortOrder }
        val liabilities = mappedWealth.filter { it.bucketType == WealthBucketType.LIABILITY }.sortedBy { it.sortOrder }
        val totalAssets = assets.sumOf { it.currentValue }
        val totalLiabilities = liabilities.sumOf { it.currentValue }
        val prevAssets = assets.sumOf { it.previousValue }
        val prevLiabilities = liabilities.sumOf { it.previousValue }

        val historyPoints = buildNetWorthHistory(extra.wealthItems, extra.wealthSnapshots, currentMonth)

        MainUiState(
            preferences = core.prefs,
            settings = core.settings,
            accounts = core.accounts,
            selectedAccountId = activeAccount?.id,
            categories = core.categories,
            transactions = core.transactions,
            budgets = core.budgets,
            scheduledTransactions = extra.scheduled,
            pinnedTransactions = extra.pinned,
            subscriptions = extra.subscriptions,
            goals = extra.goals,
            loans = extra.loans,
            currentMonthKey = currentMonth,
            selectedWealthMonthKey = wealthMonth,
            overallBudgetLimit = monthly.overallBudgetLimit,
            currentMonthExpense = monthly.currentMonthExpense,
            currentMonthIncome = monthly.currentMonthIncome,
            lastMonthExpense = monthly.lastMonthExpense,
            cashFlowPoints = cashFlowPoints,
            categorySummaries = monthly.categorySummaries,
            wealthAssets = assets,
            wealthLiabilities = liabilities,
            totalAssets = totalAssets,
            totalLiabilities = totalLiabilities,
            previousNetWorth = prevAssets - prevLiabilities,
            netWorthHistory = historyPoints,
            syncState = controls.syncState,
            syncStatusMessage = controls.syncMessage,
            pendingConsentIntent = controls.pendingConsentIntent,
            lastImportSummary = controls.lastImportSummary,
            isRefreshingRates = controls.isRefreshingRates,
            transactionsDateRangeFilter = controls.transactionsDateRangeFilter,
            transactionsAccountFilterId = controls.transactionsAccountFilterId
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    private fun buildLast30DayBalanceSeries(
        account: AccountEntity?,
        allTxs: List<TransactionEntity>
    ): List<ChartPoint> {
        val today = LocalDate.now()
        val endBalance = account?.currentBalance ?: 0.0
        val scopedTxs = if (account != null) {
            allTxs.filter { it.accountId == account.id || it.toAccountId == account.id }
        } else {
            allTxs
        }

        val dailyNetDelta = mutableMapOf<LocalDate, Double>()
        scopedTxs.forEach { tx ->
            val day = DateUtils.toLocalDate(tx.timestamp)
            val delta = when {
                tx.type == TransactionType.INCOME.name -> tx.amount
                tx.type == TransactionType.EXPENSE.name -> -tx.amount
                tx.type == TransactionType.TRANSFER.name -> {
                    when {
                        account == null -> 0.0
                        tx.accountId == account.id -> -tx.amount
                        tx.toAccountId == account.id -> tx.amount
                        else -> 0.0
                    }
                }
                else -> 0.0
            }
            dailyNetDelta[day] = (dailyNetDelta[day] ?: 0.0) + delta
        }

        val points = mutableListOf<ChartPoint>()
        var runningBalance = endBalance
        for (daysAgo in 0..29) {
            val date = today.minusDays(daysAgo.toLong())
            val label = "${date.dayOfMonth}"
            points.add(0, ChartPoint(label = label, value = runningBalance))
            runningBalance -= (dailyNetDelta[date] ?: 0.0)
        }
        return points
    }

    private fun buildNetWorthHistory(
        items: List<WealthItemEntity>,
        snapshots: List<WealthSnapshotEntity>,
        currentMonth: String
    ): List<ChartPoint> {
        val itemBucket = items.associateBy({ it.id }, { it.bucketType })
        val months = (5 downTo 0).map { DateUtils.shiftMonthKey(currentMonth, -it.toLong()) }
        return months.map { mk ->
            val monthSnaps = snapshots.filter { it.monthKey == mk }
            val assets = monthSnaps
                .filter { itemBucket[it.wealthItemId] == WealthBucketType.ASSET.name }
                .sumOf { it.value }
            val liabilities = monthSnaps
                .filter { itemBucket[it.wealthItemId] == WealthBucketType.LIABILITY.name }
                .sumOf { it.value }
            ChartPoint(
                label = DateUtils.formatShortMonthLabel(mk).substringBefore(" "),
                value = assets - liabilities
            )
        }
    }

    // Core data actions
    fun selectAccount(accountId: String) {
        _selectedAccountId.value = accountId
    }

    fun shiftWealthMonth(deltaMonths: Long) {
        _selectedWealthMonthKey.value = DateUtils.shiftMonthKey(_selectedWealthMonthKey.value, deltaMonths)
    }

    fun saveTransaction(
        existingId: String?,
        title: String,
        amount: Double,
        type: TransactionType,
        categoryId: String,
        accountId: String,
        toAccountId: String?,
        timestamp: Long,
        notes: String,
        attachmentUri: String? = null
    ) {
        if (amount <= 0.0) return
        viewModelScope.launch {
            val autoTitle = container.settingsRepository.getCurrentSettings().autoAddTitles
            container.expenseRepository.saveTransaction(
                existingId = existingId,
                title = title,
                amount = amount,
                type = type,
                categoryId = categoryId,
                accountId = accountId,
                toAccountId = toAccountId,
                timestamp = timestamp,
                notes = notes,
                attachmentUri = attachmentUri,
                autoAddTitle = autoTitle
            )
            _snackbarEvents.emit(if (existingId == null) "Transaction added" else "Transaction updated")
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            container.expenseRepository.deleteTransaction(id)
            _snackbarEvents.emit("Transaction deleted")
        }
    }

    fun addAccount(name: String, institution: String, accountType: String, initialBalance: Double, colorHex: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            container.expenseRepository.addAccount(name, institution, accountType, initialBalance, colorHex)
            _snackbarEvents.emit("Account '$name' created")
        }
    }

    fun updateAccount(accountId: String, name: String, institution: String, accountType: String, colorHex: Long) {
        viewModelScope.launch {
            container.expenseRepository.updateAccount(accountId, name, institution, accountType, colorHex)
            _snackbarEvents.emit("Account updated")
        }
    }

    fun setPrimaryAccount(accountId: String) {
        viewModelScope.launch {
            container.expenseRepository.setPrimaryAccount(accountId)
            _snackbarEvents.emit("Primary account updated")
        }
    }

    fun adjustAccountBalance(accountId: String, newBalance: Double) {
        viewModelScope.launch {
            container.expenseRepository.adjustAccountBalance(accountId, newBalance)
            _snackbarEvents.emit("Account balance adjusted")
        }
    }

    fun reorderAccounts(orderedIds: List<String>) {
        viewModelScope.launch { container.expenseRepository.reorderAccounts(orderedIds) }
    }

    fun deleteAccount(accountId: String) {
        viewModelScope.launch {
            container.expenseRepository.deleteAccount(accountId)
            _snackbarEvents.emit("Account deleted")
        }
    }

    fun saveCategory(
        existingId: String?,
        name: String,
        iconKey: String,
        colorHex: Long,
        isIncome: Boolean,
        defaultBudget: Double
    ) {
        viewModelScope.launch {
            container.expenseRepository.saveCategory(existingId, name, iconKey, colorHex, isIncome, defaultBudget)
            _snackbarEvents.emit(if (existingId == null) "Category created" else "Category updated")
        }
    }

    fun reorderCategories(orderedIds: List<String>) {
        viewModelScope.launch { container.expenseRepository.reorderCategories(orderedIds) }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            container.expenseRepository.deleteCategory(categoryId)
            _snackbarEvents.emit("Category deleted")
        }
    }

    fun renameTransactionTitle(oldTitle: String, newTitle: String) {
        viewModelScope.launch {
            container.expenseRepository.renameTransactionTitle(oldTitle, newTitle)
            _snackbarEvents.emit("Title renamed")
        }
    }

    fun deleteTransactionsByTitle(title: String) {
        viewModelScope.launch {
            container.expenseRepository.deleteTransactionsByTitle(title)
            _snackbarEvents.emit("Deleted transactions with title '$title'")
        }
    }

    fun setTransactionsAccountFilter(accountId: String?) {
        _transactionsAccountFilterId.value = accountId
    }

    fun updateOverallBudget(limitAmount: Double) {
        viewModelScope.launch {
            container.expenseRepository.setOverallBudget(DateUtils.currentMonthKey(), limitAmount)
            _snackbarEvents.emit("Monthly budget updated")
        }
    }

    fun updateCategoryBudget(categoryId: String, limitAmount: Double) {
        viewModelScope.launch {
            container.expenseRepository.setCategoryBudget(DateUtils.currentMonthKey(), categoryId, limitAmount)
            _snackbarEvents.emit("Category budget updated")
        }
    }

    fun updateBudgetForMonth(monthKey: String, categoryId: String?, limitAmount: Double) {
        viewModelScope.launch {
            if (categoryId == null) {
                container.expenseRepository.setOverallBudget(monthKey, limitAmount)
            } else {
                container.expenseRepository.setCategoryBudget(monthKey, categoryId, limitAmount)
            }
            _snackbarEvents.emit("Budget updated")
        }
    }

    fun deleteBudget(budgetId: String) {
        viewModelScope.launch {
            container.expenseRepository.deleteBudget(budgetId)
            _snackbarEvents.emit("Budget deleted")
        }
    }

    fun reorderBudgets(orderedIds: List<String>) {
        viewModelScope.launch { container.expenseRepository.reorderBudgets(orderedIds) }
    }

    // Subscriptions
    fun saveSubscription(
        existingId: String?,
        title: String,
        amount: Double,
        categoryId: String,
        accountId: String,
        billingCycle: SubscriptionBillingCycle,
        nextBillingDate: Long,
        autoPay: Boolean,
        isActive: Boolean = true,
        notes: String = ""
    ) {
        viewModelScope.launch {
            container.expenseRepository.saveSubscription(
                existingId, title, amount, categoryId, accountId,
                billingCycle, nextBillingDate, autoPay, isActive, notes
            )
            _snackbarEvents.emit(if (existingId == null) "Subscription added" else "Subscription updated")
        }
    }

    fun toggleSubscriptionActive(id: String) {
        viewModelScope.launch { container.expenseRepository.toggleSubscriptionActive(id) }
    }

    fun logSubscriptionPayment(subscription: SubscriptionEntity) {
        viewModelScope.launch {
            container.expenseRepository.logSubscriptionPayment(subscription)
            _snackbarEvents.emit("Logged '${subscription.title}' payment")
        }
    }

    fun reorderSubscriptions(orderedIds: List<String>) {
        viewModelScope.launch { container.expenseRepository.reorderSubscriptions(orderedIds) }
    }

    fun deleteSubscription(id: String) {
        viewModelScope.launch {
            container.expenseRepository.deleteSubscription(id)
            _snackbarEvents.emit("Subscription deleted")
        }
    }

    // Goals
    fun saveGoal(
        existingId: String?,
        name: String,
        targetAmount: Double,
        savedAmount: Double,
        targetDate: Long?,
        iconName: String,
        colorHex: Long
    ) {
        viewModelScope.launch {
            container.expenseRepository.saveGoal(existingId, name, targetAmount, savedAmount, targetDate, iconName, colorHex)
            _snackbarEvents.emit(if (existingId == null) "Goal created" else "Goal updated")
        }
    }

    fun contributeToGoal(goalId: String, deltaAmount: Double, postToAccountId: String?) {
        viewModelScope.launch {
            container.expenseRepository.contributeToGoal(goalId, deltaAmount, postToAccountId)
            _snackbarEvents.emit(if (deltaAmount >= 0) "Goal contribution recorded" else "Goal withdrawal recorded")
        }
    }

    fun reorderGoals(orderedIds: List<String>) {
        viewModelScope.launch { container.expenseRepository.reorderGoals(orderedIds) }
    }

    fun deleteGoal(id: String) {
        viewModelScope.launch {
            container.expenseRepository.deleteGoal(id)
            _snackbarEvents.emit("Goal deleted")
        }
    }

    // Loans
    fun saveLoan(
        existingId: String?,
        title: String,
        personOrLender: String,
        loanCategory: LoanCategory,
        direction: LoanDirection,
        principalAmount: Double,
        paidAmount: Double,
        interestRate: Double,
        startDate: Long,
        dueDate: Long?,
        notes: String
    ) {
        viewModelScope.launch {
            container.expenseRepository.saveLoan(
                existingId, title, personOrLender, loanCategory, direction,
                principalAmount, paidAmount, interestRate, startDate, dueDate, notes
            )
            _snackbarEvents.emit(if (existingId == null) "Loan saved" else "Loan updated")
        }
    }

    fun recordLoanRepayment(
        loanId: String,
        amount: Double,
        markSettled: Boolean,
        postToAccountId: String?
    ) {
        viewModelScope.launch {
            container.expenseRepository.recordLoanRepayment(loanId, amount, markSettled, postToAccountId)
            _snackbarEvents.emit(if (markSettled) "Loan marked settled" else "Repayment recorded")
        }
    }

    fun reorderLoans(orderedIds: List<String>) {
        viewModelScope.launch { container.expenseRepository.reorderLoans(orderedIds) }
    }

    fun deleteLoan(id: String) {
        viewModelScope.launch {
            container.expenseRepository.deleteLoan(id)
            _snackbarEvents.emit("Loan deleted")
        }
    }

    fun updateWealthValuation(wealthItemId: String, newValue: Double) {
        viewModelScope.launch {
            container.wealthRepository.updateValuation(_selectedWealthMonthKey.value, wealthItemId, newValue)
            _snackbarEvents.emit("Valuation updated for ${DateUtils.formatMonthLabel(_selectedWealthMonthKey.value)}")
        }
    }

    fun addWealthItem(
        name: String,
        subtitle: String,
        bucketType: WealthBucketType,
        iconKey: String,
        colorHex: Long,
        initialValue: Double
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            container.wealthRepository.addWealthItem(
                name = name,
                subtitle = subtitle,
                bucketType = bucketType,
                iconKey = iconKey,
                colorHex = colorHex,
                initialMonthKey = _selectedWealthMonthKey.value,
                initialValue = initialValue
            )
            _snackbarEvents.emit("Added '$name' to ${if (bucketType == WealthBucketType.ASSET) "Assets" else "Liabilities"}")
        }
    }

    // Scheduled Transactions actions
    fun saveScheduledTransaction(
        existingId: String?,
        title: String,
        amount: Double,
        type: TransactionType,
        categoryId: String,
        accountId: String,
        toAccountId: String?,
        nextDueAt: Long,
        recurrence: RecurrenceFrequency,
        isVariableAmount: Boolean,
        notes: String,
        isActive: Boolean = true
    ) {
        viewModelScope.launch {
            container.expenseRepository.saveScheduledTransaction(
                existingId, title, amount, type, categoryId, accountId, toAccountId,
                nextDueAt, recurrence, isVariableAmount, notes, isActive
            )
            _snackbarEvents.emit(if (existingId == null) "Scheduled bill added" else "Scheduled bill updated")
        }
    }

    fun deleteScheduledTransaction(id: String) {
        viewModelScope.launch {
            container.expenseRepository.deleteScheduledTransaction(id)
            _snackbarEvents.emit("Scheduled bill deleted")
        }
    }

    fun markScheduledPaid(
        scheduled: ScheduledTransactionEntity,
        overrideAmount: Double? = null
    ) {
        viewModelScope.launch {
            val currentSettings = container.settingsRepository.getCurrentSettings()
            val paidTimestamp = when (currentSettings.scheduledPaidDateMode) {
                ScheduledPaidDateMode.CURRENT_DATE -> System.currentTimeMillis()
                ScheduledPaidDateMode.SCHEDULED_DUE_DATE -> scheduled.nextDueAt
            }
            val finalAmount = overrideAmount ?: scheduled.amount
            container.expenseRepository.markScheduledTransactionPaid(scheduled, finalAmount, paidTimestamp)
            _snackbarEvents.emit("Marked '${scheduled.title}' as paid")
        }
    }

    fun runOverdueScheduledCheck() {
        viewModelScope.launch {
            val posted = container.expenseRepository.processOverdueScheduledTransactions()
            if (posted > 0) {
                _snackbarEvents.emit("Auto-posted $posted overdue transaction(s)")
            }
        }
    }

    // Pinned Transactions actions
    fun savePinnedTransaction(
        existingId: String?,
        title: String,
        amount: Double,
        type: TransactionType,
        categoryId: String,
        accountId: String,
        toAccountId: String?,
        notes: String
    ) {
        viewModelScope.launch {
            container.expenseRepository.savePinnedTransaction(
                existingId, title, amount, type, categoryId, accountId, toAccountId, notes
            )
            _snackbarEvents.emit("Pinned template saved")
        }
    }

    fun deletePinnedTransaction(id: String) {
        viewModelScope.launch {
            container.expenseRepository.deletePinnedTransaction(id)
            _snackbarEvents.emit("Template unpinned")
        }
    }

    fun reorderPinnedTransactions(orderedIds: List<String>) {
        viewModelScope.launch {
            container.expenseRepository.reorderPinnedTransactions(orderedIds)
        }
    }

    fun quickLogPinnedTransaction(pinned: PinnedTransactionEntity) {
        viewModelScope.launch {
            container.expenseRepository.logPinnedTransaction(pinned)
            _snackbarEvents.emit("Logged '${pinned.title}'")
        }
    }

    // Settings mutators — Screen 1: General
    fun setBiometricLockMode(mode: BiometricLockMode) {
        viewModelScope.launch { container.settingsRepository.setBiometricLockMode(mode) }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setHapticFeedbackEnabled(enabled) }
    }

    fun setHomeCardsConfig(order: List<String>, hidden: Set<String>) {
        viewModelScope.launch { container.settingsRepository.setHomeCardsConfig(order, hidden) }
    }

    fun setNavTabsConfig(order: List<String>, hidden: Set<String>) {
        viewModelScope.launch { container.settingsRepository.setNavTabsConfig(order, hidden) }
    }

    fun setNetWorthWidgetConfig(accountIds: Set<String>, period: WidgetNetWorthPeriod) {
        viewModelScope.launch {
            container.settingsRepository.setNetWorthWidgetConfig(accountIds, period)
            _snackbarEvents.emit("Net Worth widget updated")
        }
    }

    fun setCashFlowWidgetConfig(accountIds: Set<String>, period: WidgetCashFlowPeriod) {
        viewModelScope.launch {
            container.settingsRepository.setCashFlowWidgetConfig(accountIds, period)
            _snackbarEvents.emit("Income/Expense widget updated")
        }
    }

    fun setBudgetWidgetTarget(targetId: String) {
        viewModelScope.launch {
            container.settingsRepository.setBudgetWidgetTarget(targetId)
            _snackbarEvents.emit("Budget widget updated")
        }
    }

    fun setWidgetTheme(theme: WidgetTheme) {
        viewModelScope.launch {
            container.settingsRepository.setWidgetTheme(theme)
            _snackbarEvents.emit("Widget theme applied")
        }
    }

    // Settings mutators — Screen 2: Theme & Style
    fun setAccentColor(option: AccentColorOption) {
        viewModelScope.launch { container.settingsRepository.setAccentColor(option) }
    }

    fun setMaterialYouEnabled(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setMaterialYouEnabled(enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { container.settingsRepository.setThemeMode(mode) }
    }

    fun setIconStyle(style: IconStyle) {
        viewModelScope.launch { container.settingsRepository.setIconStyle(style) }
    }

    fun setCategoryIconPack(pack: CategoryIconPack) {
        viewModelScope.launch { container.settingsRepository.setCategoryIconPack(pack) }
    }

    fun setTransactionLayout(
        density: TransactionDensity,
        showCategoryBadges: Boolean,
        showAccountName: Boolean,
        groupByDate: Boolean
    ) {
        viewModelScope.launch {
            container.settingsRepository.setTransactionLayout(density, showCategoryBadges, showAccountName, groupByDate)
        }
    }

    fun setNetTotalStyle(style: NetTotalStyle) {
        viewModelScope.launch { container.settingsRepository.setNetTotalStyle(style) }
    }

    fun setProgressBarStyle(style: ProgressBarStyle) {
        viewModelScope.launch { container.settingsRepository.setProgressBarStyle(style) }
    }

    fun setAnimationLevel(level: AnimationLevel) {
        viewModelScope.launch { container.settingsRepository.setAnimationLevel(level) }
    }

    // Settings mutators — Screen 3: Transactions
    fun setShowAttachmentsButton(show: Boolean) {
        viewModelScope.launch { container.settingsRepository.setShowAttachmentsButton(show) }
    }

    fun setAutoAddTitles(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setAutoAddTitles(enabled) }
    }

    fun setInitialInputPrompt(prompt: InitialInputPrompt) {
        viewModelScope.launch { container.settingsRepository.setInitialInputPrompt(prompt) }
    }

    fun setAutoPayScheduled(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsRepository.setAutoPayScheduled(enabled)
            if (enabled) {
                runOverdueScheduledCheck()
                container.triggerScheduledTransactionWorker()
            }
        }
    }

    fun setScheduledPaidDateMode(mode: ScheduledPaidDateMode) {
        viewModelScope.launch { container.settingsRepository.setScheduledPaidDateMode(mode) }
    }

    fun setConfirmAmountMode(mode: ConfirmAmountMode) {
        viewModelScope.launch { container.settingsRepository.setConfirmAmountMode(mode) }
    }

    fun setBillRemindersConfig(enabled: Boolean, daysBefore: Int, hour: Int, minute: Int) {
        viewModelScope.launch {
            container.settingsRepository.setBillRemindersConfig(enabled, daysBefore, hour, minute)
            if (enabled) {
                container.triggerScheduledTransactionWorker()
            }
            _snackbarEvents.emit(if (enabled) "Bill reminders enabled" else "Bill reminders disabled")
        }
    }

    // Settings mutators — Screen 4: Localization
    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch { container.settingsRepository.setAppLanguage(language) }
    }

    fun setPrimaryCurrency(code: String) {
        viewModelScope.launch {
            container.settingsRepository.setPrimaryCurrency(code)
            _snackbarEvents.emit("Primary currency set to $code")
        }
    }

    fun setExchangeRate(code: String, rate: Double) {
        viewModelScope.launch {
            container.settingsRepository.setExchangeRate(code, rate)
            _snackbarEvents.emit("Updated rate for $code")
        }
    }

    fun refreshExchangeRatesOnline() {
        if (_isRefreshingRates.value) return
        viewModelScope.launch {
            _isRefreshingRates.value = true
            val base = container.settingsRepository.getCurrentSettings().primaryCurrencyCode
            ExchangeRateService.fetchRates(base)
                .onSuccess { rates ->
                    container.settingsRepository.setExchangeRates(rates)
                    _snackbarEvents.emit("Exchange rates refreshed for $base")
                }
                .onFailure { err ->
                    _snackbarEvents.emit("Rate refresh failed: ${err.message}")
                }
            _isRefreshingRates.value = false
        }
    }

    fun setDateTimePickerStyle(style: DateTimePickerStyle) {
        viewModelScope.launch { container.settingsRepository.setDateTimePickerStyle(style) }
    }

    fun setClockFormat(format: ClockFormat) {
        viewModelScope.launch { container.settingsRepository.setClockFormat(format) }
    }

    fun setDateFormatStyle(style: DateFormatStyle) {
        viewModelScope.launch { container.settingsRepository.setDateFormatStyle(style) }
    }

    fun setFirstWeekday(weekday: FirstWeekday) {
        viewModelScope.launch { container.settingsRepository.setFirstWeekday(weekday) }
    }

    fun setKeypadFormat(layout: KeypadLayout, mathOperatorsEnabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setKeypadFormat(layout, mathOperatorsEnabled) }
    }

    fun setNumberFormatStyle(style: NumberFormatStyle) {
        viewModelScope.launch { container.settingsRepository.setNumberFormatStyle(style) }
    }

    // All Spending Summary & Transactions period pre-filter actions
    fun setTransactionsDateRangeFilter(startMillis: Long, endMillisExclusive: Long, label: String) {
        _transactionsDateRangeFilter.value = TransactionsDateRangeFilter(
            startMillis = startMillis,
            endMillisExclusive = endMillisExclusive,
            label = label
        )
    }

    fun showAllTransactions() {
        setTransactionsDateRangeFilter(Long.MIN_VALUE, Long.MAX_VALUE, "All time")
    }

    fun clearTransactionsDateRangeFilter() {
        _transactionsDateRangeFilter.value = null
    }

    fun setSummaryPeriodConfig(
        isAllTime: Boolean,
        cycleCount: Int,
        cycleUnit: SummaryCycleUnit,
        cycleStartEpochDay: Long
    ) {
        viewModelScope.launch {
            container.settingsRepository.setSummaryPeriodConfig(
                isAllTime = isAllTime,
                cycleCount = cycleCount,
                cycleUnit = cycleUnit,
                cycleStartEpochDay = cycleStartEpochDay
            )
        }
    }

    fun setSummaryClassificationOptions(
        includeSavings: Boolean,
        includeTransfers: Boolean
    ) {
        viewModelScope.launch {
            container.settingsRepository.setSummaryClassificationOptions(
                includeSavings = includeSavings,
                includeTransfers = includeTransfers
            )
        }
    }

    fun setSummaryHistoryChartMode(mode: SummaryHistoryChartMode) {
        viewModelScope.launch {
            container.settingsRepository.setSummaryHistoryChartMode(mode)
        }
    }

    // Legacy Preferences & Cloud Sync
    fun updateDisplayName(name: String) {
        viewModelScope.launch {
            container.preferencesRepository.setDisplayName(name)
            _snackbarEvents.emit("Display name saved")
        }
    }

    fun updateThemeStyle(style: ThemeStyle) {
        viewModelScope.launch { container.preferencesRepository.setThemeStyle(style) }
    }

    fun updateAutoSync(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setAutoSyncEnabled(enabled) }
    }

    fun setSortPreference(field: com.ariexpense.app.data.model.SortField, ascending: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setSortPreference(field, ascending) }
    }

    fun setLimitTotalType(type: com.ariexpense.app.data.model.LimitTotalType) {
        viewModelScope.launch { container.preferencesRepository.setLimitTotalType(type) }
    }

    fun setSpendingLimitMode(mode: com.ariexpense.app.data.model.SpendingLimitMode) {
        viewModelScope.launch { container.preferencesRepository.setSpendingLimitMode(mode) }
    }

    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch {
            _syncState.value = SyncState.SYNCING
            _syncMessage.value = "Opening Google Sign-In…"
            when (val result = container.googleAuthManager.signInWithGoogle(activityContext)) {
                is AuthResult.Success -> {
                    container.preferencesRepository.setGoogleAccount(
                        result.account.email,
                        result.account.displayName
                    )
                    _syncState.value = SyncState.SUCCESS
                    _syncMessage.value = "Connected as ${result.account.email}"
                    _snackbarEvents.emit("Signed in as ${result.account.email}")
                    syncNow()
                }
                is AuthResult.Cancelled -> {
                    _syncState.value = SyncState.IDLE
                    _syncMessage.value = null
                }
                is AuthResult.Error -> {
                    _syncState.value = SyncState.ERROR
                    _syncMessage.value = result.message
                    _snackbarEvents.emit(result.message)
                }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            container.googleAuthManager.signOut()
            container.preferencesRepository.setGoogleAccount(null, null)
            _syncState.value = SyncState.IDLE
            _syncMessage.value = "Signed out"
            _pendingConsentIntent.value = null
            _snackbarEvents.emit("Signed out from Google")
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            _syncState.value = SyncState.SYNCING
            _syncMessage.value = "Syncing with Google Drive…"
            when (val outcome = container.cloudSyncManager.syncNow()) {
                is CloudSyncOutcome.Success -> {
                    _syncState.value = SyncState.SUCCESS
                    _syncMessage.value = outcome.message
                    _pendingConsentIntent.value = null
                    _snackbarEvents.emit(outcome.message)
                }
                is CloudSyncOutcome.NeedsConsent -> {
                    _syncState.value = SyncState.IDLE
                    _syncMessage.value = outcome.message
                    _pendingConsentIntent.value = outcome.recoverIntent
                }
                is CloudSyncOutcome.Error -> {
                    _syncState.value = SyncState.ERROR
                    _syncMessage.value = outcome.message
                    _snackbarEvents.emit(outcome.message)
                }
            }
        }
    }

    fun restoreFromCloud() {
        viewModelScope.launch {
            _syncState.value = SyncState.SYNCING
            _syncMessage.value = "Restoring from Google Drive…"
            when (val outcome = container.cloudSyncManager.restoreFromCloud()) {
                is CloudSyncOutcome.Success -> {
                    _syncState.value = SyncState.SUCCESS
                    _syncMessage.value = outcome.message
                    _pendingConsentIntent.value = null
                    _snackbarEvents.emit(outcome.message)
                }
                is CloudSyncOutcome.NeedsConsent -> {
                    _syncState.value = SyncState.IDLE
                    _syncMessage.value = outcome.message
                    _pendingConsentIntent.value = outcome.recoverIntent
                }
                is CloudSyncOutcome.Error -> {
                    _syncState.value = SyncState.ERROR
                    _syncMessage.value = outcome.message
                    _snackbarEvents.emit(outcome.message)
                }
            }
        }
    }

    fun clearPendingConsentIntent() {
        _pendingConsentIntent.value = null
    }

    fun clearImportSummary() {
        _lastImportSummary.value = null
    }

    // Export / Import Pipelines
    suspend fun exportJsonBackup(): String = container.cloudSyncManager.exportSnapshotJson()

    suspend fun exportCsvBackup(startMillis: Long? = null, endMillis: Long? = null): String =
        container.cloudSyncManager.exportTransactionsCsv(startMillis, endMillis)

    suspend fun exportCashewSqlBackup(): String = container.cloudSyncManager.exportCashewSqlBackup()

    suspend fun exportExternalToolsJson(): String {
        val snapshot = container.cloudSyncManager.buildSnapshot()
        val settings = container.settingsRepository.getCurrentSettings()
        return ExternalDataExporters.exportExternalToolsJson(
            snapshot = snapshot,
            settings = settings,
            monthlyNetWorth = uiState.value.netWorthHistory
        )
    }

    fun importBackupUri(uri: Uri) {
        viewModelScope.launch {
            container.backupImporter.importFromUri(uri)
                .onSuccess { summary ->
                    _lastImportSummary.value = summary
                }
                .onFailure { err ->
                    _snackbarEvents.emit("Import failed: ${err.message}")
                }
        }
    }

    fun importFromGoogleSheetUrl(url: String) {
        viewModelScope.launch {
            _snackbarEvents.emit("Fetching Google Sheet…")
            container.backupImporter.importFromGoogleSheetUrl(url)
                .onSuccess { summary ->
                    _lastImportSummary.value = summary
                }
                .onFailure { err ->
                    _snackbarEvents.emit("Sheet import failed: ${err.message}")
                }
        }
    }

    fun showMessage(message: String) {
        viewModelScope.launch { _snackbarEvents.emit(message) }
    }

    fun refreshActiveMonth(nowMonthKey: String = DateUtils.currentMonthKey()) {
        if (_activeMonthKey.value != nowMonthKey) {
            _activeMonthKey.value = nowMonthKey
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }
}

data class MonthlyBudgetAggregation(
    val overallBudgetLimit: Double,
    val currentMonthExpense: Double,
    val currentMonthIncome: Double,
    val lastMonthExpense: Double,
    val categorySummaries: List<CategorySpendingSummary>
)

/**
 * Pure, timezone-aware monthly budget & expense aggregator:
 *  - Filters strictly by half-open interval [startOfMonth, endOfMonthExclusive) in [zoneId].
 *  - Excludes INCOME, TRANSFER, and SAVINGS transactions/categories from expenses & donut chart.
 *  - Groups duplicate category rows by normalized name so pills like "Transit" never render twice.
 */
fun computeMonthlyBudgetAggregation(
    categories: List<CategoryEntity>,
    transactions: List<TransactionEntity>,
    budgets: List<BudgetEntity>,
    activeMonthKey: String,
    zoneId: ZoneId = ZoneId.systemDefault()
): MonthlyBudgetAggregation {
    val lastMonthKey = DateUtils.shiftMonthKey(activeMonthKey, -1)
    val categoryById = categories.associateBy { it.id }

    val currentMonthTxs = transactions.filter { DateUtils.isInMonth(it.timestamp, activeMonthKey, zoneId) }
    val lastMonthTxs = transactions.filter { DateUtils.isInMonth(it.timestamp, lastMonthKey, zoneId) }

    fun isTrueExpense(tx: TransactionEntity): Boolean {
        if (tx.type != TransactionType.EXPENSE.name) return false
        val cat = categoryById[tx.categoryId]
        return if (cat != null) {
            !isNonExpenseCategory(cat.name, cat.isIncome, cat.id)
        } else {
            tx.categoryId != "cat_transfer" && tx.categoryId != "cat_salary" && tx.categoryId != "cat_savings"
        }
    }

    val currentMonthExpense = currentMonthTxs.filter(::isTrueExpense).sumOf { it.amount }
    val currentMonthIncome = currentMonthTxs.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
    val lastMonthExpense = lastMonthTxs.filter(::isTrueExpense).sumOf { it.amount }

    val monthBudgets = budgets.filter { it.monthKey == activeMonthKey }
    val expenseCategories = categories.filter { !isNonExpenseCategory(it.name, it.isIncome, it.id) }
    val overallBudget = monthBudgets.firstOrNull { it.categoryId == null }?.limitAmount
        ?: expenseCategories.sumOf { it.defaultBudget }

    val catBudgetMap = monthBudgets
        .filter { it.categoryId != null }
        .associateBy({ it.categoryId!! }, { it.limitAmount })

    val categorySummaries = expenseCategories
        .groupBy { normalizeCategoryName(it.name) }
        .values
        .map { dupGroup ->
            val primary = dupGroup.first()
            val groupIds = dupGroup.map { it.id }.toSet()
            val matchingTxs = currentMonthTxs.filter { isTrueExpense(it) && it.categoryId in groupIds }
            val spent = matchingTxs.sumOf { it.amount }
            val lastSpent = lastMonthTxs
                .filter { isTrueExpense(it) && it.categoryId in groupIds }
                .sumOf { it.amount }
            val limit = dupGroup.maxOfOrNull { catBudgetMap[it.id] ?: it.defaultBudget } ?: 0.0
            CategorySpendingSummary(
                categoryId = primary.id,
                categoryName = primary.name.trim(),
                iconKey = primary.iconKey,
                colorHex = primary.colorHex,
                spent = spent,
                lastMonthSpent = lastSpent,
                budgetLimit = limit,
                transactionCount = matchingTxs.size,
                parentCategoryId = primary.parentCategoryId
            )
        }
        .sortedByDescending { it.spent }

    return MonthlyBudgetAggregation(
        overallBudgetLimit = overallBudget,
        currentMonthExpense = currentMonthExpense,
        currentMonthIncome = currentMonthIncome,
        lastMonthExpense = lastMonthExpense,
        categorySummaries = categorySummaries
    )
}
