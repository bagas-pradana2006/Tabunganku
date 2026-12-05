package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.export.BackupData
import com.example.data.export.DataBackupManager
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.model.*
import com.example.data.repository.BalanceState
import com.example.data.repository.FinanceRepository
import com.example.util.Formatters
import com.example.util.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class ScreenTab(val title: String, val iconTag: String) {
    DASHBOARD("Beranda", "home"),
    TRANSACTIONS("Transaksi", "list"),
    GOALS("Target", "target"),
    STATISTICS("Statistik", "stats"),
    SETTINGS("Pengaturan", "settings")
}

data class MonthlySummary(
    val totalIncome: Long = 0L,
    val totalExpense: Long = 0L,
    val totalSaved: Long = 0L,
    val totalWithdrawn: Long = 0L,
    val transactionCount: Int = 0,
    val averageDailyExpense: Long = 0L,
    val netChange: Long = 0L,
    val highestExpense: Long = 0L,
    val mostExpensiveCategory: String = "-"
)

data class TodaySummary(
    val income: Long = 0L,
    val expense: Long = 0L,
    val saved: Long = 0L,
    val transactionCount: Int = 0
)

data class CategoryExpenseBreakdown(
    val categoryName: String,
    val categoryIcon: String,
    val totalAmount: Long,
    val percentage: Float
)

data class DailySpending(
    val date: String,
    val formattedDate: String,
    val amount: Long
)

data class CurrentWeekSummary(
    val weekStartDate: String = "",
    val weekEndDate: String = "",
    val weekDateRange: String = "",
    val previousWeekRemaining: Long = 0L,
    val weekIncome: Long = 0L,
    val weekExpense: Long = 0L,
    val weekSaved: Long = 0L,
    val weekWithdrawn: Long = 0L,
    val totalAvailableThisWeek: Long = 0L,
    val remainingThisWeek: Long = 0L,
    val weeklyIncomeTransactions: List<TransactionEntity> = emptyList(),
    val weeklyExpenseTransactions: List<TransactionEntity> = emptyList()
)

class FinanceViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val database = AppDatabase.getDatabase(application, viewModelScope)
    private val preferencesManager = PreferencesManager(application)
    val repository = FinanceRepository(
        transactionDao = database.transactionDao(),
        savingsGoalDao = database.savingsGoalDao(),
        categoryDao = database.categoryDao(),
        budgetDao = database.budgetDao(),
        preferencesManager = preferencesManager
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureDefaultCategories()
            NotificationHelper.createNotificationChannels(app)
        }
    }

    // UI Navigation State
    private val _currentTab = MutableStateFlow(ScreenTab.DASHBOARD)
    val currentTab: StateFlow<ScreenTab> = _currentTab.asStateFlow()

    val isSetupCompleted: StateFlow<Boolean> = repository.isSetupCompletedFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, repository.isSetupCompleted())

    val initialDailyBalance: StateFlow<Long> = repository.initialDailyBalanceFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, repository.getInitialDailyBalance())

    val initialSavingsBalance: StateFlow<Long> = repository.initialSavingsBalanceFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, repository.getInitialSavingsBalance())

    private val _themeMode = MutableStateFlow(repository.getThemeMode())
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _allowNegativeBalance = MutableStateFlow(repository.getAllowNegativeBalance())
    val allowNegativeBalance: StateFlow<Boolean> = _allowNegativeBalance.asStateFlow()

    // Weekly Income Preferences
    private val _defaultWeeklyIncome = MutableStateFlow(repository.getDefaultWeeklyIncome())
    val defaultWeeklyIncome: StateFlow<Long> = _defaultWeeklyIncome.asStateFlow()

    // Notification Preferences
    private val _dailyReminderEnabled = MutableStateFlow(repository.getDailyReminderEnabled())
    val dailyReminderEnabled: StateFlow<Boolean> = _dailyReminderEnabled.asStateFlow()

    private val _dailyReminderHour = MutableStateFlow(repository.getDailyReminderHour())
    val dailyReminderHour: StateFlow<Int> = _dailyReminderHour.asStateFlow()

    private val _dailyReminderMinute = MutableStateFlow(repository.getDailyReminderMinute())
    val dailyReminderMinute: StateFlow<Int> = _dailyReminderMinute.asStateFlow()

    private val _lowBalanceAlertEnabled = MutableStateFlow(repository.getLowBalanceAlertEnabled())
    val lowBalanceAlertEnabled: StateFlow<Boolean> = _lowBalanceAlertEnabled.asStateFlow()

    private val _lowBalanceThreshold = MutableStateFlow(repository.getLowBalanceThreshold())
    val lowBalanceThreshold: StateFlow<Long> = _lowBalanceThreshold.asStateFlow()

    private val _budgetAlertEnabled = MutableStateFlow(repository.getBudgetAlertEnabled())
    val budgetAlertEnabled: StateFlow<Boolean> = _budgetAlertEnabled.asStateFlow()

    // Balances
    val balanceState: StateFlow<BalanceState> = repository.balanceState
        .stateIn(viewModelScope, SharingStarted.Eagerly, repository.getCurrentBalanceState())

    // All Transactions & Goals
    val allTransactions: StateFlow<List<TransactionEntity>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeGoals: StateFlow<List<SavingsGoalEntity>> = repository.activeGoals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allGoals: StateFlow<List<SavingsGoalEntity>> = repository.allGoals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenseCategories: StateFlow<List<CategoryEntity>> = repository.expenseCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val incomeCategories: StateFlow<List<CategoryEntity>> = repository.incomeCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCategories: StateFlow<List<CategoryEntity>> = repository.allCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Selected Month for Dashboard & Stats (e.g. "2026-09")
    private val _selectedMonth = MutableStateFlow(Formatters.getCurrentYearMonth())
    val selectedMonth: StateFlow<String> = _selectedMonth.asStateFlow()

    // Monthly Budget for selected month
    val currentMonthBudget: StateFlow<MonthlyBudgetEntity?> = _selectedMonth.flatMapLatest { month ->
        repository.getBudgetForMonth(month)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Today's summary
    val todaySummary: StateFlow<TodaySummary> = allTransactions.map { txList ->
        val today = Formatters.getTodayDate()
        val todayTxs = txList.filter { it.date == today }
        var inc = 0L
        var exp = 0L
        var sav = 0L
        for (tx in todayTxs) {
            when (tx.type) {
                TransactionType.INCOME -> inc += tx.amount
                TransactionType.EXPENSE -> exp += tx.amount
                TransactionType.PURCHASE -> exp += tx.amount
                TransactionType.SAVE -> sav += tx.amount
                TransactionType.WITHDRAW -> {}
            }
        }
        TodaySummary(
            income = inc,
            expense = exp,
            saved = sav,
            transactionCount = todayTxs.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TodaySummary())

    // Monthly Summary
    val monthlySummary: StateFlow<MonthlySummary> = combine(allTransactions, _selectedMonth) { txList, month ->
        val monthTxs = txList.filter { it.date.startsWith(month) }
        var inc = 0L
        var exp = 0L
        var sav = 0L
        var wdr = 0L
        var maxExp = 0L
        val catMap = mutableMapOf<String, Long>()
        val distinctDays = mutableSetOf<String>()

        for (tx in monthTxs) {
            when (tx.type) {
                TransactionType.INCOME -> inc += tx.amount
                TransactionType.EXPENSE, TransactionType.PURCHASE -> {
                    exp += tx.amount
                    distinctDays.add(tx.date)
                    if (tx.amount > maxExp) maxExp = tx.amount
                    val cat = tx.categoryName.ifBlank { "Lainnya" }
                    catMap[cat] = (catMap[cat] ?: 0L) + tx.amount
                }
                TransactionType.SAVE -> sav += tx.amount
                TransactionType.WITHDRAW -> wdr += tx.amount
            }
        }

        val topCategory = catMap.maxByOrNull { it.value }?.key ?: "-"
        val daysCount = if (distinctDays.isEmpty()) 1 else distinctDays.size
        val avgDaily = if (exp > 0) exp / daysCount else 0L

        MonthlySummary(
            totalIncome = inc,
            totalExpense = exp,
            totalSaved = sav,
            totalWithdrawn = wdr,
            transactionCount = monthTxs.size,
            averageDailyExpense = avgDaily,
            netChange = inc - exp - sav + wdr,
            highestExpense = maxExp,
            mostExpensiveCategory = topCategory
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MonthlySummary())

    // Weekly Income History (transactions of type INCOME with category 'Uang Mingguan')
    val weeklyIncomeHistory: StateFlow<List<TransactionEntity>> = allTransactions.map { txList ->
        txList.filter { it.type == TransactionType.INCOME && (it.categoryName.equals("Uang Mingguan", ignoreCase = true) || it.description.contains("mingguan", ignoreCase = true)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Current Week Summary (Sunday to Saturday cycle with carry-over "Sisa dari Minggu Lalu")
    val currentWeekSummary: StateFlow<CurrentWeekSummary> = combine(
        allTransactions,
        repository.initialDailyBalanceFlow
    ) { txList, initialDaily ->
        val today = Formatters.getTodayDate()
        val weekStart = Formatters.getCurrentWeekStart()
        val weekEnd = Formatters.getCurrentWeekEnd()

        var prevDailyIncome = 0L
        var prevDailyExpense = 0L
        var prevSaveTransfers = 0L
        var prevWithdrawTransfers = 0L

        var currentWeekDailyIncome = 0L
        var currentWeekDailyExpense = 0L
        var currentWeekSaveTransfers = 0L
        var currentWeekWithdrawTransfers = 0L
        val weeklyIncomeTxs = mutableListOf<TransactionEntity>()
        val weeklyExpenseTxs = mutableListOf<TransactionEntity>()

        for (tx in txList) {
            if (tx.date < weekStart) {
                // Transactions prior to the start of current week
                when (tx.type) {
                    TransactionType.INCOME -> {
                        val daily = if (tx.dailyAmount > 0 || tx.savingsAmount > 0) tx.dailyAmount else tx.amount
                        prevDailyIncome += daily
                    }
                    TransactionType.EXPENSE, TransactionType.PURCHASE -> {
                        val daily = if (tx.dailyAmount > 0 || tx.savingsAmount > 0) tx.dailyAmount else tx.amount
                        prevDailyExpense += daily
                    }
                    TransactionType.SAVE -> {
                        prevSaveTransfers += tx.amount
                    }
                    TransactionType.WITHDRAW -> {
                        prevWithdrawTransfers += tx.amount
                    }
                }
            } else if (tx.date <= weekEnd) {
                // Transactions within the current week (Sunday to Saturday)
                when (tx.type) {
                    TransactionType.INCOME -> {
                        val daily = if (tx.dailyAmount > 0 || tx.savingsAmount > 0) tx.dailyAmount else tx.amount
                        currentWeekDailyIncome += daily
                        weeklyIncomeTxs.add(tx)
                    }
                    TransactionType.EXPENSE, TransactionType.PURCHASE -> {
                        val daily = if (tx.dailyAmount > 0 || tx.savingsAmount > 0) tx.dailyAmount else tx.amount
                        currentWeekDailyExpense += daily
                        weeklyExpenseTxs.add(tx)
                    }
                    TransactionType.SAVE -> {
                        currentWeekSaveTransfers += tx.amount
                    }
                    TransactionType.WITHDRAW -> {
                        currentWeekWithdrawTransfers += tx.amount
                    }
                }
            }
        }

        val sisaMingguLalu = initialDaily + prevDailyIncome - prevDailyExpense - prevSaveTransfers + prevWithdrawTransfers
        val danaMingguIni = sisaMingguLalu + currentWeekDailyIncome
        val remainingThisWeek = danaMingguIni - currentWeekDailyExpense - currentWeekSaveTransfers + currentWeekWithdrawTransfers

        CurrentWeekSummary(
            weekStartDate = weekStart,
            weekEndDate = weekEnd,
            weekDateRange = Formatters.formatWeekLabel(today),
            previousWeekRemaining = sisaMingguLalu,
            weekIncome = currentWeekDailyIncome,
            weekExpense = currentWeekDailyExpense,
            weekSaved = currentWeekSaveTransfers,
            weekWithdrawn = currentWeekWithdrawTransfers,
            totalAvailableThisWeek = danaMingguIni,
            remainingThisWeek = remainingThisWeek,
            weeklyIncomeTransactions = weeklyIncomeTxs,
            weeklyExpenseTransactions = weeklyExpenseTxs
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CurrentWeekSummary())

    // Category Expense Breakdown for Selected Month
    val categoryBreakdown: StateFlow<List<CategoryExpenseBreakdown>> = combine(allTransactions, _selectedMonth) { txList, month ->
        val monthTxs = txList.filter { it.date.startsWith(month) && it.type == TransactionType.EXPENSE }
        val totalExp = monthTxs.sumOf { it.amount }
        if (totalExp == 0L) return@combine emptyList()

        val grouped = monthTxs.groupBy { it.categoryName.ifBlank { "Lainnya" } }
        grouped.map { (catName, txs) ->
            val catTotal = txs.sumOf { it.amount }
            val icon = txs.firstOrNull()?.categoryIcon?.ifBlank { "🏷️" } ?: "🏷️"
            val percentage = (catTotal.toFloat() / totalExp.toFloat()) * 100f
            CategoryExpenseBreakdown(
                categoryName = catName,
                categoryIcon = icon,
                totalAmount = catTotal,
                percentage = percentage
            )
        }.sortedByDescending { it.totalAmount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Daily spending chart data for Selected Month
    val dailySpendingList: StateFlow<List<DailySpending>> = combine(allTransactions, _selectedMonth) { txList, month ->
        val monthTxs = txList.filter { it.date.startsWith(month) && it.type == TransactionType.EXPENSE }
        val groupedByDate = monthTxs.groupBy { it.date }
        groupedByDate.map { (dateStr, txs) ->
            DailySpending(
                date = dateStr,
                formattedDate = Formatters.formatIndoShortDate(dateStr),
                amount = txs.sumOf { it.amount }
            )
        }.sortedBy { it.date }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // User Feedback / Messages
    private val _userMessage = MutableStateFlow<String?>(null)
    val userMessage: StateFlow<String?> = _userMessage.asStateFlow()

    fun showMessage(message: String) {
        _userMessage.value = message
    }

    fun clearMessage() {
        _userMessage.value = null
    }

    fun setScreenTab(tab: ScreenTab) {
        _currentTab.value = tab
    }

    fun setSelectedMonth(month: String) {
        _selectedMonth.value = month
    }

    fun previousMonth() {
        _selectedMonth.value = Formatters.getPreviousMonth(_selectedMonth.value)
    }

    fun nextMonth() {
        _selectedMonth.value = Formatters.getNextMonth(_selectedMonth.value)
    }

    fun completeSetup(
        initialDaily: Long,
        initialSavings: Long,
        firstGoalName: String? = null,
        firstGoalAmount: Long = 0L,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val saved = repository.completeSetup(initialDaily, initialSavings)
                if (!saved) {
                    onError("Gagal menyimpan saldo awal ke penyimpanan perangkat. Silakan coba lagi.")
                    return@launch
                }
                if (!firstGoalName.isNullOrBlank() && firstGoalAmount > 0) {
                    repository.addGoal(
                        SavingsGoalEntity(
                            name = firstGoalName.trim(),
                            icon = "🎯",
                            targetAmount = firstGoalAmount,
                            currentAmount = 0L
                        )
                    )
                }
                onSuccess()
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Terjadi kesalahan saat menyimpan data.")
            }
        }
    }

    fun updateInitialBalances(
        newDaily: Long,
        newSavings: Long,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (newDaily < 0 || newSavings < 0) {
            onError("Saldo awal tidak boleh bernilai negatif.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val saved = repository.updateInitialBalances(newDaily, newSavings)
                if (saved) {
                    showMessage("Saldo awal berhasil diperbarui!")
                    onSuccess()
                } else {
                    onError("Gagal memperbarui saldo awal.")
                }
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Terjadi kesalahan.")
            }
        }
    }

    fun setAllowNegativeBalance(allow: Boolean) {
        repository.setAllowNegativeBalance(allow)
        _allowNegativeBalance.value = allow
    }

    fun setThemeMode(mode: String) {
        repository.setThemeMode(mode)
        _themeMode.value = mode
    }

    // Weekly Income Management
    fun setDefaultWeeklyIncome(amount: Long) {
        if (amount > 0) {
            repository.setDefaultWeeklyIncome(amount)
            _defaultWeeklyIncome.value = amount
            showMessage("Nominal uang mingguan default diatur ke ${Formatters.formatRupiah(amount)}")
        }
    }

    fun addWeeklyIncome(
        amount: Long,
        date: String = Formatters.getTodayDate(),
        description: String = "Uang mingguan",
        onSuccess: () -> Unit = {}
    ) {
        if (amount <= 0) {
            showMessage("Nominal harus lebih dari 0.")
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val tx = TransactionEntity(
                type = TransactionType.INCOME,
                amount = amount,
                categoryName = "Uang Mingguan",
                categoryIcon = "💰",
                description = description.ifBlank { "Uang mingguan" },
                date = date,
                time = Formatters.getCurrentTime()
            )
            repository.addTransaction(tx)
            showMessage("+ ${Formatters.formatRupiah(amount)} berhasil ditambahkan ke Saldo Sehari-hari!")
            onSuccess()
        }
    }

    // Notification Preferences
    fun updateDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        repository.setDailyReminderEnabled(enabled)
        repository.setDailyReminderHour(hour)
        repository.setDailyReminderMinute(minute)
        _dailyReminderEnabled.value = enabled
        _dailyReminderHour.value = hour
        _dailyReminderMinute.value = minute

        NotificationHelper.scheduleDailyReminder(app, hour, minute, enabled)
        val timeStr = String.format("%02d:%02d", hour, minute)
        showMessage(if (enabled) "Pengingat harian aktif pukul $timeStr." else "Pengingat harian dinonaktifkan.")
    }

    fun updateLowBalanceAlert(enabled: Boolean, threshold: Long) {
        repository.setLowBalanceAlertEnabled(enabled)
        repository.setLowBalanceThreshold(threshold)
        _lowBalanceAlertEnabled.value = enabled
        _lowBalanceThreshold.value = threshold
        showMessage(if (enabled) "Peringatan saldo rendah aktif (< ${Formatters.formatRupiah(threshold)})." else "Peringatan saldo rendah dinonaktifkan.")
    }

    fun updateBudgetAlert(enabled: Boolean) {
        repository.setBudgetAlertEnabled(enabled)
        _budgetAlertEnabled.value = enabled
        showMessage(if (enabled) "Peringatan batas anggaran aktif." else "Peringatan batas anggaran dinonaktifkan.")
    }

    fun sendTestNotification() {
        NotificationHelper.sendTestNotification(app)
        showMessage("Notifikasi uji coba terkirim!")
    }

    // Save/Update Transaction with validation & notification check
    fun saveTransaction(
        type: TransactionType,
        amount: Long,
        categoryName: String,
        categoryIcon: String,
        description: String,
        date: String,
        time: String,
        savingsGoalId: Long? = null,
        savingsGoalName: String? = null,
        editingTx: TransactionEntity? = null,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (amount <= 0) {
            onError("Nominal harus lebih dari 0.")
            return
        }

        val currentDaily = balanceState.value.dailyBalance
        val currentSavings = balanceState.value.savingsBalance

        // Validation for Expense
        if (type == TransactionType.EXPENSE) {
            val netImpact = if (editingTx != null && editingTx.type == TransactionType.EXPENSE) {
                amount - editingTx.amount
            } else {
                amount
            }
            if (!allowNegativeBalance.value && currentDaily < netImpact) {
                onError("Saldo sehari-hari tidak mencukupi.")
                return
            }
        }

        // Validation for Save Money
        if (type == TransactionType.SAVE) {
            val netImpact = if (editingTx != null && editingTx.type == TransactionType.SAVE) {
                amount - editingTx.amount
            } else {
                amount
            }
            if (currentDaily < netImpact) {
                onError("Saldo sehari-hari tidak mencukupi untuk ditabung.")
                return
            }
        }

        // Validation for Withdraw from savings
        if (type == TransactionType.WITHDRAW) {
            val netImpact = if (editingTx != null && editingTx.type == TransactionType.WITHDRAW) {
                amount - editingTx.amount
            } else {
                amount
            }
            if (currentSavings < netImpact) {
                onError("Saldo tabungan tidak mencukupi.")
                return
            }
            if (savingsGoalId != null && savingsGoalId > 0) {
                val goal = activeGoals.value.find { it.id == savingsGoalId }
                if (goal != null) {
                    val availableInGoal = if (editingTx != null && editingTx.savingsGoalId == savingsGoalId && editingTx.type == TransactionType.WITHDRAW) {
                        goal.currentAmount + editingTx.amount
                    } else {
                        goal.currentAmount
                    }
                    if (availableInGoal < amount) {
                        onError("Nominal melebihi saldo yang ada pada target ${goal.name}.")
                        return
                    }
                }
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            val newTx = TransactionEntity(
                id = editingTx?.id ?: 0L,
                type = type,
                amount = amount,
                categoryName = categoryName,
                categoryIcon = categoryIcon,
                description = description.trim(),
                date = date,
                time = time.ifBlank { Formatters.getCurrentTime() },
                savingsGoalId = savingsGoalId,
                savingsGoalName = savingsGoalName,
                createdAt = editingTx?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )

            if (editingTx != null) {
                repository.updateTransaction(newTx, editingTx)
                showMessage("Transaksi berhasil diperbarui.")
            } else {
                repository.addTransaction(newTx)
                showMessage("Transaksi berhasil disimpan.")
            }

            // Check notification triggers
            if (type == TransactionType.EXPENSE || type == TransactionType.SAVE) {
                val updatedBalance = if (type == TransactionType.EXPENSE) currentDaily - amount else currentDaily - amount
                if (_lowBalanceAlertEnabled.value && updatedBalance <= _lowBalanceThreshold.value) {
                    NotificationHelper.sendLowBalanceAlert(app, updatedBalance, _lowBalanceThreshold.value)
                }

                // Check monthly budget alert
                val currBudget = currentMonthBudget.value
                if (_budgetAlertEnabled.value && currBudget != null && currBudget.budgetAmount > 0) {
                    val updatedMonthlyExp = monthlySummary.value.totalExpense + if (editingTx == null) amount else (amount - editingTx.amount)
                    if (updatedMonthlyExp >= (currBudget.budgetAmount * 0.8)) {
                        NotificationHelper.sendBudgetAlert(app, "Bulan Ini", updatedMonthlyExp, currBudget.budgetAmount)
                    }
                }
            }

            onSuccess()
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteTransaction(tx)
            showMessage("Transaksi berhasil dihapus.")
        }
    }

    // Savings Goals
    fun saveGoal(
        name: String,
        icon: String,
        targetAmount: Long,
        targetDate: String?,
        description: String,
        editingGoal: SavingsGoalEntity? = null,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (name.isBlank()) {
            onError("Nama target tabungan tidak boleh kosong.")
            return
        }
        if (targetAmount <= 0) {
            onError("Target harus lebih besar dari 0.")
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            if (editingGoal != null) {
                repository.updateGoal(
                    editingGoal.copy(
                        name = name.trim(),
                        icon = icon.ifBlank { "🎯" },
                        targetAmount = targetAmount,
                        targetDate = targetDate,
                        description = description.trim()
                    )
                )
                showMessage("Target tabungan diperbarui.")
            } else {
                repository.addGoal(
                    SavingsGoalEntity(
                        name = name.trim(),
                        icon = icon.ifBlank { "🎯" },
                        targetAmount = targetAmount,
                        currentAmount = 0L,
                        targetDate = targetDate,
                        description = description.trim()
                    )
                )
                showMessage("Target tabungan dibuat.")
            }
            onSuccess()
        }
    }

    fun toggleArchiveGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateGoal(goal.copy(isArchived = !goal.isArchived))
            val status = if (!goal.isArchived) "diarsipkan" else "diaktifkan kembali"
            showMessage("Target '${goal.name}' $status.")
        }
    }

    fun deleteGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteGoal(goal)
            showMessage("Target '${goal.name}' dihapus.")
        }
    }

    fun addGoalProgress(
        goal: SavingsGoalEntity,
        amount: Long,
        sourceTag: String, // "DAILY" or "SAVINGS"
        performRealTransfer: Boolean,
        date: String = Formatters.getTodayDate(),
        time: String = Formatters.getCurrentTime(),
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (amount <= 0) {
            onError("Nominal harus lebih dari 0.")
            return
        }

        val currDaily = balanceState.value.dailyBalance
        val currSavings = balanceState.value.savingsBalance

        if (sourceTag == "DAILY" && performRealTransfer && currDaily < amount) {
            onError("Saldo Sehari-hari tidak mencukupi untuk transfer ke tabungan.")
            return
        }
        if (sourceTag == "SAVINGS" && currSavings < amount) {
            // Informational warning check: if assigning more than unallocated savings
            val unallocated = balanceState.value.unallocatedSavings
            if (unallocated < amount) {
                // They can still allocate if they have savings, but let's inform if total savings is less
                if (currSavings < amount) {
                    onError("Saldo Tabungan tidak mencukupi.")
                    return
                }
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            repository.addGoalProgress(
                goalId = goal.id,
                additionalProgress = amount,
                sourceTag = sourceTag,
                performRealTransfer = performRealTransfer,
                date = date,
                time = time
            )
            val sourceText = if (sourceTag == "DAILY") "Saldo Sehari-hari" else "Saldo Tabungan"
            showMessage("Berhasil menambahkan ${Formatters.formatRupiah(amount)} ke target '${goal.name}' (dari $sourceText).")
            onSuccess()
        }
    }

    fun purchaseGoalItem(
        goal: SavingsGoalEntity,
        actualPrice: Long,
        dailyFunding: Long,
        savingsFunding: Long,
        date: String = Formatters.getTodayDate(),
        time: String = Formatters.getCurrentTime(),
        notes: String = "",
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (actualPrice <= 0) {
            onError("Harga beli harus lebih dari 0.")
            return
        }
        if (dailyFunding + savingsFunding != actualPrice) {
            onError("Total sumber dana (${Formatters.formatRupiah(dailyFunding + savingsFunding)}) harus sama dengan harga barang (${Formatters.formatRupiah(actualPrice)}).")
            return
        }

        val currDaily = balanceState.value.dailyBalance
        val currSavings = balanceState.value.savingsBalance

        if (dailyFunding > 0 && currDaily < dailyFunding && !allowNegativeBalance.value) {
            onError("Saldo Sehari-hari tidak mencukupi (Kurang ${Formatters.formatRupiah(dailyFunding - currDaily)}).")
            return
        }

        if (savingsFunding > 0 && currSavings < savingsFunding) {
            onError("Saldo Tabungan tidak mencukupi (Kurang ${Formatters.formatRupiah(savingsFunding - currSavings)}).")
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            repository.purchaseGoalItem(
                goal = goal,
                actualPrice = actualPrice,
                dailyFunding = dailyFunding,
                savingsFunding = savingsFunding,
                date = date,
                time = time,
                notes = notes
            )
            showMessage("Selamat! 🎉 '${goal.name}' berhasil dibeli seharga ${Formatters.formatRupiah(actualPrice)}.")
            onSuccess()
        }
    }

    fun recordIncomeWithDistribution(
        totalAmount: Long,
        dailyAmount: Long,
        savingsAmount: Long,
        source: IncomeSourceType,
        providerName: String? = null,
        description: String = "",
        date: String = Formatters.getTodayDate(),
        time: String = Formatters.getCurrentTime(),
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (totalAmount <= 0) {
            onError("Nominal harus lebih dari 0.")
            return
        }
        if (dailyAmount + savingsAmount != totalAmount) {
            onError("Jumlah pembagian (${Formatters.formatRupiah(dailyAmount + savingsAmount)}) tidak sesuai dengan total uang masuk (${Formatters.formatRupiah(totalAmount)}).")
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            repository.recordIncomeDistribution(
                totalAmount = totalAmount,
                dailyAmount = dailyAmount,
                savingsAmount = savingsAmount,
                source = source,
                providerName = providerName,
                description = description,
                date = date,
                time = time
            )
            val sourceLabel = when (source) {
                IncomeSourceType.IBU -> "dari Ibu"
                IncomeSourceType.NENEK -> "dari Nenek"
                IncomeSourceType.KELUARGA_LAIN -> if (!providerName.isNullOrBlank()) "dari $providerName" else "dari Keluarga"
                IncomeSourceType.LAINNYA -> "Pemasukan"
            }
            showMessage("+ ${Formatters.formatRupiah(totalAmount)} ($sourceLabel) berhasil dicatat & dialokasikan.")
            onSuccess()
        }
    }

    // Category Management (Create, Rename, Delete with Reassignment)
    fun addCustomCategory(name: String, icon: String, isExpense: Boolean, onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (name.isBlank()) {
            onError("Nama kategori tidak boleh kosong.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.addCategory(name, icon, isExpense)
            showMessage("Kategori '$name' berhasil ditambahkan.")
            onSuccess()
        }
    }

    fun updateCategory(category: CategoryEntity, newName: String, newIcon: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (newName.isBlank()) {
            onError("Nama kategori tidak boleh kosong.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val oldName = category.name
            repository.updateCategory(category.copy(name = newName.trim(), icon = newIcon), oldName = oldName)
            showMessage("Kategori '$newName' berhasil diperbarui.")
            onSuccess()
        }
    }

    suspend fun getTransactionCountForCategory(categoryName: String): Int {
        return repository.countTransactionsByCategory(categoryName)
    }

    fun deleteCategory(
        category: CategoryEntity,
        reassignToName: String = "Lainnya",
        reassignToIcon: String = "📦",
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteCategory(category, reassignToName = reassignToName, reassignToIcon = reassignToIcon)
            showMessage("Kategori '${category.name}' dihapus (transaksi dialihkan ke '$reassignToName').")
            onSuccess()
        }
    }

    // Monthly Budget
    fun setMonthlyBudget(yearMonth: String, amount: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            if (amount <= 0) {
                repository.deleteBudget(yearMonth)
                showMessage("Anggaran bulanan dihapus.")
            } else {
                repository.setBudget(yearMonth, amount)
                showMessage("Anggaran bulanan diatur ke ${Formatters.formatRupiah(amount)}.")
            }
        }
    }

    // Export / Import
    suspend fun generateExportJson(): String {
        val txs = repository.getAllTransactionsList()
        val goals = repository.getAllGoalsList()
        val cats = repository.getAllCategoriesList()
        val budgets = repository.getAllBudgetsList()

        return DataBackupManager.exportToJson(
            transactions = txs,
            goals = goals,
            categories = cats,
            budgets = budgets,
            initialDailyBalance = preferencesManager.initialDailyBalance,
            initialSavingsBalance = preferencesManager.initialSavingsBalance,
            allowNegativeBalance = preferencesManager.allowNegativeBalance
        )
    }

    fun restoreBackup(jsonString: String, replace: Boolean, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val parseResult = DataBackupManager.parseJson(jsonString)
        if (parseResult.isFailure) {
            onError("File backup tidak valid.")
            return
        }

        val data = parseResult.getOrThrow()
        viewModelScope.launch(Dispatchers.IO) {
            repository.restoreAllData(
                transactions = data.transactions,
                goals = data.savingsGoals,
                categories = data.categories,
                budgets = data.budgets,
                initialDaily = data.initialDailyBalance,
                initialSavings = data.initialSavingsBalance,
                allowNegative = data.allowNegativeBalance,
                replace = replace
            )
            _allowNegativeBalance.value = data.allowNegativeBalance
            showMessage(if (replace) "Data berhasil diganti dari backup." else "Data berhasil digabungkan.")
            onSuccess()
        }
    }

    fun resetAllData() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAllData()
            _allowNegativeBalance.value = false
            showMessage("Semua data berhasil dibersihkan.")
        }
    }

    // Sample Data Generation for Testing / Showcase
    fun generateSampleData() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAllData()
            repository.completeSetup(initialDaily = 1000000L, initialSavings = 500000L)

            // Add sample goals
            val ssdGoalId = repository.addGoal(
                SavingsGoalEntity(
                    name = "Beli SSD 2TB",
                    icon = "💾",
                    targetAmount = 1500000L,
                    currentAmount = 800000L,
                    targetDate = "2026-12-31",
                    description = "Upgrade storage laptop"
                )
            )

            val laptopGoalId = repository.addGoal(
                SavingsGoalEntity(
                    name = "Laptop Baru",
                    icon = "💻",
                    targetAmount = 15000000L,
                    currentAmount = 5000000L,
                    targetDate = "2027-06-30",
                    description = "Untuk kerja dan coding"
                )
            )

            val headsetGoalId = repository.addGoal(
                SavingsGoalEntity(
                    name = "Headset ANC",
                    icon = "🎧",
                    targetAmount = 750000L,
                    currentAmount = 250000L,
                    targetDate = "2026-10-31",
                    description = "Untuk fokus belajar"
                )
            )

            val today = Formatters.getTodayDate()
            val currMonth = Formatters.getCurrentYearMonth()

            // Set Monthly Budget
            repository.setBudget(currMonth, 2000000L)

            // Sample Transactions
            repository.addTransaction(
                TransactionEntity(
                    type = TransactionType.INCOME,
                    amount = 2500000L,
                    categoryName = "Uang Bulanan",
                    categoryIcon = "💰",
                    description = "Uang bulanan September",
                    date = "$currMonth-01",
                    time = "09:00"
                )
            )

            repository.addTransaction(
                TransactionEntity(
                    type = TransactionType.EXPENSE,
                    amount = 35000L,
                    categoryName = "Makanan",
                    categoryIcon = "🍜",
                    description = "Nasi Padang siang",
                    date = today,
                    time = "12:30"
                )
            )

            repository.addTransaction(
                TransactionEntity(
                    type = TransactionType.EXPENSE,
                    amount = 16000L,
                    categoryName = "Makanan",
                    categoryIcon = "🍜",
                    description = "Sarapan bubur ayam",
                    date = today,
                    time = "07:30"
                )
            )

            repository.addTransaction(
                TransactionEntity(
                    type = TransactionType.EXPENSE,
                    amount = 50000L,
                    categoryName = "Transportasi",
                    categoryIcon = "🚌",
                    description = "Bensin motor",
                    date = "$currMonth-02",
                    time = "14:15"
                )
            )

            repository.addTransaction(
                TransactionEntity(
                    type = TransactionType.EXPENSE,
                    amount = 150000L,
                    categoryName = "Tagihan",
                    categoryIcon = "💳",
                    description = "Paket Data Internet",
                    date = "$currMonth-01",
                    time = "10:00"
                )
            )

            repository.addTransaction(
                TransactionEntity(
                    type = TransactionType.SAVE,
                    amount = 200000L,
                    categoryName = "Menabung",
                    categoryIcon = "🏦",
                    description = "Nabung mingguan untuk SSD",
                    date = today,
                    time = "15:00",
                    savingsGoalId = ssdGoalId,
                    savingsGoalName = "Beli SSD 2TB"
                )
            )

            showMessage("Data contoh berhasil dimuat!")
        }
    }
}
