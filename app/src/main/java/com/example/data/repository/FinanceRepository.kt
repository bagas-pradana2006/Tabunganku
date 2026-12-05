package com.example.data.repository

import com.example.data.local.*
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

data class BalanceState(
    val dailyBalance: Long = 0L,
    val savingsBalance: Long = 0L,
    val totalMoney: Long = 0L,
    val totalAllocatedToGoals: Long = 0L,
    val unallocatedSavings: Long = 0L
)

class FinanceRepository(
    private val transactionDao: TransactionDao,
    private val savingsGoalDao: SavingsGoalDao,
    private val categoryDao: CategoryDao,
    private val budgetDao: BudgetDao,
    private val preferencesManager: PreferencesManager
) {
    val allTransactions: Flow<List<TransactionEntity>> = transactionDao.getAllTransactionsFlow()
    val allGoals: Flow<List<SavingsGoalEntity>> = savingsGoalDao.getAllGoalsFlow()
    val activeGoals: Flow<List<SavingsGoalEntity>> = savingsGoalDao.getActiveGoalsFlow()
    val allCategories: Flow<List<CategoryEntity>> = categoryDao.getAllCategoriesFlow()
    val expenseCategories: Flow<List<CategoryEntity>> = categoryDao.getCategoriesByTypeFlow(isExpense = true)
    val incomeCategories: Flow<List<CategoryEntity>> = categoryDao.getCategoriesByTypeFlow(isExpense = false)

    val isSetupCompletedFlow: Flow<Boolean> = preferencesManager.isSetupCompletedFlow
    val initialDailyBalanceFlow: Flow<Long> = preferencesManager.initialDailyBalanceFlow
    val initialSavingsBalanceFlow: Flow<Long> = preferencesManager.initialSavingsBalanceFlow

    val balanceState: Flow<BalanceState> = combine(
        allTransactions,
        activeGoals,
        preferencesManager.initialDailyBalanceFlow,
        preferencesManager.initialSavingsBalanceFlow
    ) { transactions, goals, initialDaily, initialSavings ->
        var incomeDailySum = 0L
        var incomeSavingsSum = 0L
        var expenseDailySum = 0L
        var expenseSavingsSum = 0L
        var saveSum = 0L
        var withdrawSum = 0L

        for (tx in transactions) {
            when (tx.type) {
                TransactionType.INCOME -> {
                    if (tx.dailyAmount > 0 || tx.savingsAmount > 0) {
                        incomeDailySum += tx.dailyAmount
                        incomeSavingsSum += tx.savingsAmount
                    } else {
                        incomeDailySum += tx.amount
                    }
                }
                TransactionType.EXPENSE -> {
                    if (tx.dailyAmount > 0 || tx.savingsAmount > 0) {
                        expenseDailySum += tx.dailyAmount
                        expenseSavingsSum += tx.savingsAmount
                    } else {
                        expenseDailySum += tx.amount
                    }
                }
                TransactionType.SAVE -> {
                    saveSum += tx.amount
                }
                TransactionType.WITHDRAW -> {
                    withdrawSum += tx.amount
                }
                TransactionType.PURCHASE -> {
                    if (tx.dailyAmount > 0 || tx.savingsAmount > 0) {
                        expenseDailySum += tx.dailyAmount
                        expenseSavingsSum += tx.savingsAmount
                    } else {
                        expenseDailySum += tx.amount
                    }
                }
            }
        }

        val daily = initialDaily + incomeDailySum - expenseDailySum - saveSum + withdrawSum
        val savings = initialSavings + incomeSavingsSum - expenseSavingsSum + saveSum - withdrawSum
        val total = daily + savings

        val nonPurchasedGoals = goals.filter { !it.isPurchased }
        val allocated = nonPurchasedGoals.sumOf { it.currentAmount }
        val unallocated = (savings - allocated).coerceAtLeast(0L)

        BalanceState(
            dailyBalance = daily,
            savingsBalance = savings,
            totalMoney = total,
            totalAllocatedToGoals = allocated,
            unallocatedSavings = unallocated
        )
    }

    fun getInitialDailyBalance(): Long = preferencesManager.initialDailyBalance
    fun getInitialSavingsBalance(): Long = preferencesManager.initialSavingsBalance

    fun getCurrentBalanceState(): BalanceState {
        val initialDaily = preferencesManager.initialDailyBalance
        val initialSavings = preferencesManager.initialSavingsBalance
        return BalanceState(
            dailyBalance = initialDaily,
            savingsBalance = initialSavings,
            totalMoney = initialDaily + initialSavings,
            totalAllocatedToGoals = 0L,
            unallocatedSavings = initialSavings
        )
    }

    fun getBudgetForMonth(yearMonth: String): Flow<MonthlyBudgetEntity?> {
        return budgetDao.getBudgetForMonthFlow(yearMonth)
    }

    suspend fun setBudget(yearMonth: String, amount: Long) {
        budgetDao.setBudget(MonthlyBudgetEntity(yearMonth = yearMonth, budgetAmount = amount))
    }

    suspend fun deleteBudget(yearMonth: String) {
        budgetDao.deleteBudget(yearMonth)
    }

    suspend fun addTransaction(transaction: TransactionEntity): Long {
        val txId = transactionDao.insertTransaction(transaction)
        
        // Update linked savings goal if applicable
        if (transaction.savingsGoalId != null && transaction.savingsGoalId > 0) {
            val goal = savingsGoalDao.getGoalById(transaction.savingsGoalId)
            if (goal != null) {
                val newAmount = when (transaction.type) {
                    TransactionType.SAVE -> goal.currentAmount + transaction.amount
                    TransactionType.WITHDRAW -> (goal.currentAmount - transaction.amount).coerceAtLeast(0L)
                    else -> goal.currentAmount
                }
                savingsGoalDao.updateGoal(goal.copy(currentAmount = newAmount, updatedAt = System.currentTimeMillis()))
            }
        }
        return txId
    }

    suspend fun updateTransaction(newTx: TransactionEntity, oldTx: TransactionEntity) {
        // Revert old goal impact
        if (oldTx.savingsGoalId != null && oldTx.savingsGoalId > 0) {
            val oldGoal = savingsGoalDao.getGoalById(oldTx.savingsGoalId)
            if (oldGoal != null) {
                val revertedAmount = when (oldTx.type) {
                    TransactionType.SAVE -> (oldGoal.currentAmount - oldTx.amount).coerceAtLeast(0L)
                    TransactionType.WITHDRAW -> oldGoal.currentAmount + oldTx.amount
                    else -> oldGoal.currentAmount
                }
                savingsGoalDao.updateGoal(oldGoal.copy(currentAmount = revertedAmount, updatedAt = System.currentTimeMillis()))
            }
        }

        // Apply new goal impact
        if (newTx.savingsGoalId != null && newTx.savingsGoalId > 0) {
            val newGoal = savingsGoalDao.getGoalById(newTx.savingsGoalId)
            if (newGoal != null) {
                val updatedAmount = when (newTx.type) {
                    TransactionType.SAVE -> newGoal.currentAmount + newTx.amount
                    TransactionType.WITHDRAW -> (newGoal.currentAmount - newTx.amount).coerceAtLeast(0L)
                    else -> newGoal.currentAmount
                }
                savingsGoalDao.updateGoal(newGoal.copy(currentAmount = updatedAmount, updatedAt = System.currentTimeMillis()))
            }
        }

        transactionDao.updateTransaction(newTx.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteTransaction(tx: TransactionEntity) {
        // Revert goal impact
        if (tx.savingsGoalId != null && tx.savingsGoalId > 0) {
            val goal = savingsGoalDao.getGoalById(tx.savingsGoalId)
            if (goal != null) {
                val revertedAmount = when (tx.type) {
                    TransactionType.SAVE -> (goal.currentAmount - tx.amount).coerceAtLeast(0L)
                    TransactionType.WITHDRAW -> goal.currentAmount + tx.amount
                    else -> goal.currentAmount
                }
                savingsGoalDao.updateGoal(goal.copy(currentAmount = revertedAmount, updatedAt = System.currentTimeMillis()))
            }
        }
        transactionDao.deleteTransaction(tx)
    }

    // Savings Goals operations
    suspend fun addGoal(goal: SavingsGoalEntity): Long {
        return savingsGoalDao.insertGoal(goal)
    }

    suspend fun updateGoal(goal: SavingsGoalEntity) {
        savingsGoalDao.updateGoal(goal.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteGoal(goal: SavingsGoalEntity) {
        savingsGoalDao.deleteGoal(goal)
    }

    suspend fun addGoalProgress(
        goalId: Long,
        additionalProgress: Long,
        sourceTag: String,
        performRealTransfer: Boolean,
        date: String,
        time: String
    ) {
        val goal = savingsGoalDao.getGoalById(goalId) ?: return
        val newProgress = goal.currentAmount + additionalProgress
        savingsGoalDao.updateGoal(goal.copy(currentAmount = newProgress, updatedAt = System.currentTimeMillis()))

        if (performRealTransfer) {
            val tx = TransactionEntity(
                type = TransactionType.SAVE,
                amount = additionalProgress,
                categoryName = "Menabung (${goal.name})",
                categoryIcon = goal.icon.ifBlank { "🏦" },
                description = "Nabung untuk target: ${goal.name}",
                date = date,
                time = time,
                savingsGoalId = goal.id,
                savingsGoalName = goal.name
            )
            transactionDao.insertTransaction(tx)
        }
    }

    suspend fun purchaseGoalItem(
        goal: SavingsGoalEntity,
        actualPrice: Long,
        dailyFunding: Long,
        savingsFunding: Long,
        date: String,
        time: String,
        notes: String = ""
    ): Long {
        val totalPaid = dailyFunding + savingsFunding
        val updatedGoal = goal.copy(
            isPurchased = true,
            purchaseDate = date,
            purchasePrice = actualPrice,
            originalTargetPrice = goal.targetAmount,
            fundedFromSavings = savingsFunding,
            fundedFromDaily = dailyFunding,
            totalAmountPaid = totalPaid,
            updatedAt = System.currentTimeMillis()
        )
        savingsGoalDao.updateGoal(updatedGoal)

        val fundingTypeStr = when {
            savingsFunding > 0 && dailyFunding > 0 -> "Kombinasi (Tabungan & Sehari-hari)"
            savingsFunding > 0 -> "Saldo Tabungan"
            else -> "Saldo Sehari-hari"
        }

        val tx = TransactionEntity(
            type = TransactionType.PURCHASE,
            amount = actualPrice,
            categoryName = "Pembelian Target",
            categoryIcon = goal.icon.ifBlank { "🛒" },
            description = if (notes.isNotBlank()) notes else "Beli Target: ${goal.name} ($fundingTypeStr)",
            date = date,
            time = time,
            savingsGoalId = goal.id,
            savingsGoalName = goal.name,
            dailyAmount = dailyFunding,
            savingsAmount = savingsFunding,
            isPurchase = true,
            actualPurchasePrice = actualPrice,
            fundingSource = fundingTypeStr
        )
        return transactionDao.insertTransaction(tx)
    }

    suspend fun recordIncomeDistribution(
        totalAmount: Long,
        dailyAmount: Long,
        savingsAmount: Long,
        source: IncomeSourceType,
        providerName: String?,
        description: String,
        date: String,
        time: String
    ): Long {
        val categoryLabel = when (source) {
            IncomeSourceType.IBU -> "Pemasukan Ibu"
            IncomeSourceType.NENEK -> "Pemasukan Nenek"
            IncomeSourceType.KELUARGA_LAIN -> if (!providerName.isNullOrBlank()) "Pemasukan ($providerName)" else "Pemasukan Keluarga"
            IncomeSourceType.LAINNYA -> "Pemasukan Lainnya"
        }

        val categoryIcon = source.icon

        val defaultDesc = when (source) {
            IncomeSourceType.IBU -> "Uang dari Ibu"
            IncomeSourceType.NENEK -> "Uang dari Nenek (100% Tabungan)"
            IncomeSourceType.KELUARGA_LAIN -> if (!providerName.isNullOrBlank()) "Uang dari $providerName" else "Uang dari Keluarga"
            IncomeSourceType.LAINNYA -> "Pemasukan"
        }

        val tx = TransactionEntity(
            type = TransactionType.INCOME,
            amount = totalAmount,
            dailyAmount = dailyAmount,
            savingsAmount = savingsAmount,
            incomeSource = source.name,
            providerName = providerName?.trim(),
            categoryName = categoryLabel,
            categoryIcon = categoryIcon,
            description = if (description.isNotBlank()) description.trim() else defaultDesc,
            date = date,
            time = time
        )
        return transactionDao.insertTransaction(tx)
    }

    // Categories operations
    suspend fun addCategory(name: String, icon: String, isExpense: Boolean): Long {
        return categoryDao.insertCategory(
            CategoryEntity(
                name = name.trim(),
                icon = icon.ifBlank { if (isExpense) "🏷️" else "💰" },
                isExpense = isExpense,
                isDefault = false
            )
        )
    }

    suspend fun updateCategory(category: CategoryEntity, oldName: String? = null) {
        categoryDao.updateCategory(category)
        if (oldName != null && oldName != category.name) {
            transactionDao.reassignCategory(oldName, category.name, category.icon)
        }
    }

    suspend fun countTransactionsByCategory(categoryName: String): Int {
        return transactionDao.countTransactionsByCategory(categoryName)
    }

    suspend fun deleteCategory(
        category: CategoryEntity,
        reassignToName: String = "Lainnya",
        reassignToIcon: String = "📦"
    ) {
        val affected = transactionDao.countTransactionsByCategory(category.name)
        if (affected > 0) {
            transactionDao.reassignCategory(category.name, reassignToName, reassignToIcon)
        }
        categoryDao.deleteCategory(category)
    }

    suspend fun ensureDefaultCategories() {
        val existing = categoryDao.getAllCategories().map { it.name.lowercase() }.toSet()
        val missingDefaults = (AppDatabase.DEFAULT_EXPENSE_CATEGORIES + AppDatabase.DEFAULT_INCOME_CATEGORIES)
            .filter { it.name.lowercase() !in existing }
        if (missingDefaults.isNotEmpty()) {
            categoryDao.insertCategories(missingDefaults)
        }
    }

    // Preferences & Setup
    fun isSetupCompleted(): Boolean = preferencesManager.isSetupCompleted

    fun completeSetup(initialDaily: Long, initialSavings: Long): Boolean {
        return preferencesManager.saveInitialBalances(initialDaily, initialSavings)
    }

    fun updateInitialBalances(initialDaily: Long, initialSavings: Long): Boolean {
        return preferencesManager.updateInitialBalances(initialDaily, initialSavings)
    }

    fun getAllowNegativeBalance(): Boolean = preferencesManager.allowNegativeBalance

    fun setAllowNegativeBalance(allow: Boolean) {
        preferencesManager.allowNegativeBalance = allow
    }

    fun getThemeMode(): String = preferencesManager.themeMode

    fun setThemeMode(mode: String) {
        preferencesManager.themeMode = mode
    }

    fun getDefaultWeeklyIncome(): Long = preferencesManager.defaultWeeklyIncome

    fun setDefaultWeeklyIncome(amount: Long) {
        preferencesManager.defaultWeeklyIncome = amount
    }

    fun getDailyReminderEnabled(): Boolean = preferencesManager.dailyReminderEnabled
    fun setDailyReminderEnabled(enabled: Boolean) {
        preferencesManager.dailyReminderEnabled = enabled
    }

    fun getDailyReminderHour(): Int = preferencesManager.dailyReminderHour
    fun setDailyReminderHour(hour: Int) {
        preferencesManager.dailyReminderHour = hour
    }

    fun getDailyReminderMinute(): Int = preferencesManager.dailyReminderMinute
    fun setDailyReminderMinute(minute: Int) {
        preferencesManager.dailyReminderMinute = minute
    }

    fun getLowBalanceAlertEnabled(): Boolean = preferencesManager.lowBalanceAlertEnabled
    fun setLowBalanceAlertEnabled(enabled: Boolean) {
        preferencesManager.lowBalanceAlertEnabled = enabled
    }

    fun getLowBalanceThreshold(): Long = preferencesManager.lowBalanceThreshold
    fun setLowBalanceThreshold(threshold: Long) {
        preferencesManager.lowBalanceThreshold = threshold
    }

    fun getBudgetAlertEnabled(): Boolean = preferencesManager.budgetAlertEnabled
    fun setBudgetAlertEnabled(enabled: Boolean) {
        preferencesManager.budgetAlertEnabled = enabled
    }

    suspend fun clearAllData() {
        transactionDao.clearAll()
        savingsGoalDao.clearAll()
        categoryDao.clearAll()
        budgetDao.clearAll()
        preferencesManager.clearAll()

        // Re-seed default categories
        categoryDao.insertCategories(AppDatabase.DEFAULT_EXPENSE_CATEGORIES + AppDatabase.DEFAULT_INCOME_CATEGORIES)
    }

    suspend fun getAllTransactionsList(): List<TransactionEntity> = transactionDao.getAllTransactions()
    suspend fun getAllGoalsList(): List<SavingsGoalEntity> = savingsGoalDao.getAllGoals()
    suspend fun getAllCategoriesList(): List<CategoryEntity> = categoryDao.getAllCategories()
    suspend fun getAllBudgetsList(): List<MonthlyBudgetEntity> = budgetDao.getAllBudgets()

    suspend fun restoreAllData(
        transactions: List<TransactionEntity>,
        goals: List<SavingsGoalEntity>,
        categories: List<CategoryEntity>,
        budgets: List<MonthlyBudgetEntity>,
        initialDaily: Long,
        initialSavings: Long,
        allowNegative: Boolean,
        replace: Boolean
    ) {
        if (replace) {
            transactionDao.clearAll()
            savingsGoalDao.clearAll()
            categoryDao.clearAll()
            budgetDao.clearAll()

            preferencesManager.initialDailyBalance = initialDaily
            preferencesManager.initialSavingsBalance = initialSavings
            preferencesManager.allowNegativeBalance = allowNegative
            preferencesManager.isSetupCompleted = true

            if (categories.isNotEmpty()) {
                categoryDao.insertCategories(categories)
            } else {
                categoryDao.insertCategories(AppDatabase.DEFAULT_EXPENSE_CATEGORIES + AppDatabase.DEFAULT_INCOME_CATEGORIES)
            }

            for (goal in goals) {
                savingsGoalDao.insertGoal(goal)
            }
            for (tx in transactions) {
                transactionDao.insertTransaction(tx)
            }
            for (budget in budgets) {
                budgetDao.setBudget(budget)
            }
        } else {
            // Merge
            val existingCategories = categoryDao.getAllCategories().map { it.name.lowercase() }.toSet()
            val newCategories = categories.filter { it.name.lowercase() !in existingCategories }
            if (newCategories.isNotEmpty()) {
                categoryDao.insertCategories(newCategories)
            }

            for (goal in goals) {
                savingsGoalDao.insertGoal(goal.copy(id = 0))
            }
            for (tx in transactions) {
                transactionDao.insertTransaction(tx.copy(id = 0))
            }
            for (budget in budgets) {
                budgetDao.setBudget(budget)
            }
        }
    }
}
