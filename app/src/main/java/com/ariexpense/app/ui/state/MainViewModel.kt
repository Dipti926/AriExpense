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
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.local.WealthItemEntity
import com.ariexpense.app.data.local.WealthSnapshotEntity
import com.ariexpense.app.data.model.CategorySpendingSummary
import com.ariexpense.app.data.model.ChartPoint
import com.ariexpense.app.data.model.SyncState
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.data.model.WealthBucketType
import com.ariexpense.app.data.model.WealthItemWithDelta
import com.ariexpense.app.data.model.isNonExpenseCategory
import com.ariexpense.app.data.model.normalizeCategoryName
import com.ariexpense.app.data.repository.AppPreferences
import com.ariexpense.app.data.sync.AuthResult
import com.ariexpense.app.data.sync.CloudSyncOutcome
import com.ariexpense.app.di.AppContainer
import com.ariexpense.app.ui.theme.ThemeStyle
import com.ariexpense.app.util.DateUtils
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

data class MainUiState(
    val preferences: AppPreferences = AppPreferences(),
    val accounts: List<AccountEntity> = emptyList(),
    val selectedAccountId: String? = null,
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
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
    val pendingConsentIntent: Intent? = null
) {
    val activeAccount: AccountEntity?
        get() = accounts.firstOrNull { it.id == selectedAccountId } ?: accounts.firstOrNull()

    val activeAccountTxCount: Int
        get() = activeAccount?.let { acc -> transactions.count { it.accountId == acc.id || it.toAccountId == acc.id } } ?: 0

    val budgetRemaining: Double get() = overallBudgetLimit - currentMonthExpense
    val isOverBudget: Boolean get() = currentMonthExpense > overallBudgetLimit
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
}

private data class LocalSyncUi(
    val selectedAccountId: String?,
    val selectedWealthMonthKey: String,
    val syncState: SyncState,
    val syncMessage: String?,
    val pendingConsentIntent: Intent?
)

class MainViewModel(private val container: AppContainer) : ViewModel() {

    private val _selectedAccountId = MutableStateFlow<String?>(null)
    private val _selectedWealthMonthKey = MutableStateFlow(DateUtils.currentMonthKey())
    private val _activeMonthKey = MutableStateFlow(DateUtils.currentMonthKey())
    private val _syncState = MutableStateFlow(SyncState.IDLE)
    private val _syncMessage = MutableStateFlow<String?>(null)
    private val _pendingConsentIntent = MutableStateFlow<Intent?>(null)

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val isReady: StateFlow<Boolean> = MutableStateFlow(true).asStateFlow()

    private val localControlsFlow = combine(
        _selectedAccountId,
        _selectedWealthMonthKey,
        _syncState,
        _syncMessage,
        _pendingConsentIntent
    ) { accId, wealthMonth, syncState, syncMsg, intent ->
        LocalSyncUi(accId, wealthMonth, syncState, syncMsg, intent)
    }

    private val dataFlow = combine(
        container.preferencesRepository.preferences,
        container.expenseRepository.accounts,
        container.expenseRepository.categories,
        container.expenseRepository.transactions,
        container.expenseRepository.budgets
    ) { prefs, accounts, categories, txs, budgets ->
        Tuple5(prefs, accounts, categories, txs, budgets)
    }

    private val wealthFlow = combine(
        container.wealthRepository.wealthItems,
        container.wealthRepository.wealthSnapshots
    ) { items, snapshots -> items to snapshots }

    val uiState: StateFlow<MainUiState> = combine(
        dataFlow,
        wealthFlow,
        localControlsFlow,
        _activeMonthKey
    ) { (prefs, accounts, categories, txs, budgets), (wealthItems, snapshots), controls, currentMonth ->
        val monthly = computeMonthlyBudgetAggregation(
            categories = categories,
            transactions = txs,
            budgets = budgets,
            activeMonthKey = currentMonth,
            zoneId = ZoneId.systemDefault()
        )
        val currentMonthExpense = monthly.currentMonthExpense
        val currentMonthIncome = monthly.currentMonthIncome
        val lastMonthExpense = monthly.lastMonthExpense
        val overallBudget = monthly.overallBudgetLimit
        val categorySummaries = monthly.categorySummaries

        val activeAccount = accounts.firstOrNull { it.id == controls.selectedAccountId } ?: accounts.firstOrNull()
        val cashFlowPoints = buildLast30DayBalanceSeries(activeAccount, txs)

        // Wealth calculations for selected month
        val wealthMonth = controls.selectedWealthMonthKey
        val prevWealthMonth = DateUtils.shiftMonthKey(wealthMonth, -1)
        val snapMap = snapshots.filter { it.monthKey == wealthMonth }.associateBy { it.wealthItemId }
        val prevSnapMap = snapshots.filter { it.monthKey == prevWealthMonth }.associateBy { it.wealthItemId }

        val mappedWealth = wealthItems.map { item ->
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

        val historyPoints = buildNetWorthHistory(wealthItems, snapshots, currentMonth)

        MainUiState(
            preferences = prefs,
            accounts = accounts,
            selectedAccountId = activeAccount?.id,
            categories = categories,
            transactions = txs,
            currentMonthKey = currentMonth,
            selectedWealthMonthKey = wealthMonth,
            overallBudgetLimit = overallBudget,
            currentMonthExpense = currentMonthExpense,
            currentMonthIncome = currentMonthIncome,
            lastMonthExpense = lastMonthExpense,
            cashFlowPoints = cashFlowPoints,
            categorySummaries = categorySummaries,
            wealthAssets = assets,
            wealthLiabilities = liabilities,
            totalAssets = totalAssets,
            totalLiabilities = totalLiabilities,
            previousNetWorth = prevAssets - prevLiabilities,
            netWorthHistory = historyPoints,
            syncState = controls.syncState,
            syncStatusMessage = controls.syncMessage,
            pendingConsentIntent = controls.pendingConsentIntent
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

        // Reconstruct daily closing balance working backward from current balance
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
        notes: String
    ) {
        if (amount <= 0.0) return
        viewModelScope.launch {
            container.expenseRepository.saveTransaction(
                existingId = existingId,
                title = title,
                amount = amount,
                type = type,
                categoryId = categoryId,
                accountId = accountId,
                toAccountId = toAccountId,
                timestamp = timestamp,
                notes = notes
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

    fun addAccount(
        name: String,
        institution: String,
        accountType: String,
        initialBalance: Double,
        colorHex: Long
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            container.expenseRepository.addAccount(name, institution, accountType, initialBalance, colorHex)
            _snackbarEvents.emit("Account '$name' created")
        }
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

    fun updateWealthValuation(wealthItemId: String, newValue: Double) {
        viewModelScope.launch {
            container.wealthRepository.updateValuation(_selectedWealthMonthKey.value, wealthItemId, newValue)
            _snackbarEvents.emit("Valuation updated for ${DateUtils.formatMonthLabel(_selectedWealthMonthKey.value)}")
        }
    }

    fun updateDisplayName(name: String) {
        viewModelScope.launch {
            container.preferencesRepository.setDisplayName(name)
            _snackbarEvents.emit("Display name saved")
        }
    }

    fun updateThemeStyle(style: ThemeStyle) {
        viewModelScope.launch {
            container.preferencesRepository.setThemeStyle(style)
        }
    }

    fun updateAutoSync(enabled: Boolean) {
        viewModelScope.launch {
            container.preferencesRepository.setAutoSyncEnabled(enabled)
        }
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

    suspend fun exportJsonBackup(): String = container.cloudSyncManager.exportSnapshotJson()

    suspend fun exportCsvBackup(): String = container.cloudSyncManager.exportTransactionsCsv()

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

    fun importBackupUri(uri: Uri) {
        viewModelScope.launch {
            container.backupImporter.importFromUri(uri)
                .onSuccess { summary ->
                    _snackbarEvents.emit(summary.toUserMessage())
                }
                .onFailure { err ->
                    _snackbarEvents.emit("Import failed: ${err.message}")
                }
        }
    }

    fun importJsonBackup(rawJson: String) {
        viewModelScope.launch {
            container.cloudSyncManager.importSnapshotJson(rawJson)
                .onSuccess { count ->
                    _snackbarEvents.emit("Imported backup ($count transactions merged)")
                }
                .onFailure { err ->
                    _snackbarEvents.emit("Import failed: ${err.message}")
                }
        }
    }

    fun refreshActiveMonth(nowMonthKey: String = DateUtils.currentMonthKey()) {
        if (_activeMonthKey.value != nowMonthKey) {
            _activeMonthKey.value = nowMonthKey
        }
    }

    private data class Tuple5<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E
    )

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

    // Group by normalized category name so duplicate category rows merge into one clean pill
    val categorySummaries = expenseCategories
        .groupBy { normalizeCategoryName(it.name) }
        .values
        .map { dupGroup ->
            val primary = dupGroup.first()
            val groupIds = dupGroup.map { it.id }.toSet()
            val spent = currentMonthTxs
                .filter { isTrueExpense(it) && it.categoryId in groupIds }
                .sumOf { it.amount }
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
                budgetLimit = limit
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
