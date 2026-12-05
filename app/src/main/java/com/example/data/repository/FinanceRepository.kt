package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.ledger.LedgerCalculator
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
    private val preferencesManager: PreferencesManager,
    private val goalAllocationDao: GoalAllocationDao,
    private val database: AppDatabase
) {
    /** Menjalankan beberapa operasi database sebagai satu kesatuan: semua berhasil atau tidak sama sekali. */
    private suspend fun <R> atomic(block: suspend () -> R): R = database.withTransaction { block() }

    val allTransactions: Flow<List<TransactionEntity>> = transactionDao.getAllTransactionsFlow()
    val allAllocations: Flow<List<GoalAllocationEntity>> = goalAllocationDao.getAllAllocationsFlow()

    fun getAllocationsForGoal(goalId: Long): Flow<List<GoalAllocationEntity>> =
        goalAllocationDao.getAllocationsForGoalFlow(goalId)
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
        allAllocations,
        preferencesManager.initialDailyBalanceFlow,
        preferencesManager.initialSavingsBalanceFlow
    ) { transactions, goals, allocations, initialDaily, initialSavings ->
        val balances = LedgerCalculator.computeBalances(transactions, initialDaily, initialSavings)
        val daily = balances.daily
        val savings = balances.savings
        val total = balances.total

        val nonPurchasedGoals = goals.filter { !it.isPurchased }
        val openGoalIds = nonPurchasedGoals.map { it.id }.toSet()
        val allocated = nonPurchasedGoals.sumOf { it.currentAmount }
        // Hanya dana target yang posisinya di Saldo Tabungan yang mengurangi "tabungan bebas".
        // Dana target yang masih di Saldo Sehari-hari tidak boleh ikut dikurangkan dari tabungan.
        val allocatedFromSavings = allocations
            .filter { it.goalId in openGoalIds && it.source == SOURCE_SAVINGS }
            .sumOf { it.amount }
            .coerceAtLeast(0L)
        val unallocated = (savings - allocatedFromSavings).coerceAtLeast(0L)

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

    // ---------------------------------------------------------------------------------------
    // Transaksi
    // ---------------------------------------------------------------------------------------

    /** Isi categoryId dari tabel kategori (cocok nama + jenis) jika belum ada. */
    private suspend fun withCategoryId(tx: TransactionEntity): TransactionEntity {
        if (tx.categoryId != null) return tx
        val isExpense = when (tx.type) {
            TransactionType.EXPENSE -> true
            TransactionType.INCOME -> false
            else -> return tx
        }
        val category = categoryDao.findByName(tx.categoryName, isExpense) ?: return tx
        return tx.copy(categoryId = category.id)
    }

    /** Hitung ulang cache progres target dari tabel goal_allocations. */
    private suspend fun recomputeGoal(goalId: Long?) {
        if (goalId == null || goalId <= 0) return
        val sum = goalAllocationDao.sumForGoal(goalId)
        savingsGoalDao.setCurrentAmount(goalId, sum, System.currentTimeMillis())
    }

    /** Transaksi Menabung / Ambil Tabungan yang tertaut target menghasilkan satu alokasi bertaut. */
    private suspend fun createLinkedAllocation(tx: TransactionEntity, txId: Long) {
        val goalId = tx.savingsGoalId ?: return
        if (goalId <= 0) return
        if (savingsGoalDao.getGoalById(goalId) == null) return
        val signed = when (tx.type) {
            TransactionType.SAVE -> tx.amount
            TransactionType.WITHDRAW -> -tx.amount
            else -> return
        }
        goalAllocationDao.insertAllocation(
            GoalAllocationEntity(
                goalId = goalId,
                amount = signed,
                source = SOURCE_SAVINGS,
                transactionId = txId,
                date = tx.date,
                time = tx.time,
                note = tx.description
            )
        )
    }

    suspend fun addTransaction(transaction: TransactionEntity): Long = atomic {
        val prepared = withCategoryId(transaction)
        val txId = transactionDao.insertTransaction(prepared)
        createLinkedAllocation(prepared, txId)
        recomputeGoal(prepared.savingsGoalId)
        txId
    }

    suspend fun updateTransaction(newTx: TransactionEntity, oldTx: TransactionEntity): Unit = atomic {
        val prepared = withCategoryId(
            newTx.copy(
                id = oldTx.id,
                createdAt = oldTx.createdAt, // createdAt tidak boleh berubah
                updatedAt = System.currentTimeMillis()
            )
        )
        transactionDao.updateTransaction(prepared)
        goalAllocationDao.deleteByTransactionId(oldTx.id)
        createLinkedAllocation(prepared, oldTx.id)
        recomputeGoal(oldTx.savingsGoalId)
        if (prepared.savingsGoalId != oldTx.savingsGoalId) recomputeGoal(prepared.savingsGoalId)
    }

    suspend fun deleteTransaction(tx: TransactionEntity): Unit = atomic {
        goalAllocationDao.deleteByTransactionId(tx.id)
        transactionDao.deleteTransaction(tx)

        // Menghapus pembelian target: kembalikan target ke status aktif.
        val goalId = tx.savingsGoalId
        if (tx.type == TransactionType.PURCHASE && goalId != null) {
            val goal = savingsGoalDao.getGoalById(goalId)
            if (goal != null && goal.isPurchased) {
                savingsGoalDao.updateGoal(
                    goal.copy(
                        isPurchased = false,
                        purchaseDate = null,
                        purchasePrice = null,
                        originalTargetPrice = null,
                        fundedFromSavings = null,
                        fundedFromDaily = null,
                        totalAmountPaid = null,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
        recomputeGoal(goalId)
    }

    // ---------------------------------------------------------------------------------------
    // Target tabungan
    // ---------------------------------------------------------------------------------------

    suspend fun addGoal(goal: SavingsGoalEntity): Long {
        return savingsGoalDao.insertGoal(goal)
    }

    /** Edit nama/target/tanggal. Progres (currentAmount) selalu dipertahankan dari database. */
    suspend fun updateGoal(goal: SavingsGoalEntity): Unit = atomic {
        val stored = savingsGoalDao.getGoalById(goal.id)
        savingsGoalDao.updateGoal(
            goal.copy(
                currentAmount = stored?.currentAmount ?: goal.currentAmount,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteGoal(goal: SavingsGoalEntity): Unit = atomic {
        goalAllocationDao.deleteByGoalId(goal.id)
        savingsGoalDao.deleteGoal(goal)
    }

    /**
     * Tambah Dana ke target.
     * - performRealTransfer = true  : buat transaksi Menabung (Sehari-hari -> Tabungan), alokasi ikut tertaut.
     * - performRealTransfer = false : hanya menandai uang yang sudah ada di [sourceTag] untuk target ini.
     *   Saldo tidak berubah, tapi tetap tercatat di riwayat alokasi dan bisa dibatalkan.
     */
    suspend fun addGoalProgress(
        goalId: Long,
        additionalProgress: Long,
        sourceTag: String,
        performRealTransfer: Boolean,
        date: String,
        time: String
    ): Unit = atomic {
        val goal = savingsGoalDao.getGoalById(goalId) ?: return@atomic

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
            val txId = transactionDao.insertTransaction(tx)
            createLinkedAllocation(tx, txId)
        } else {
            goalAllocationDao.insertAllocation(
                GoalAllocationEntity(
                    goalId = goal.id,
                    amount = additionalProgress,
                    source = if (sourceTag == SOURCE_DAILY) SOURCE_DAILY else SOURCE_SAVINGS,
                    transactionId = null,
                    date = date,
                    time = time,
                    note = "Alokasi dana"
                )
            )
        }
        recomputeGoal(goal.id)
    }

    /** Batalkan alokasi penanda. Alokasi yang lahir dari transaksi dihapus lewat transaksinya. */
    suspend fun deleteGoalAllocation(allocation: GoalAllocationEntity): Boolean = atomic {
        if (allocation.transactionId != null) return@atomic false
        goalAllocationDao.deleteAllocation(allocation)
        recomputeGoal(allocation.goalId)
        true
    }

    suspend fun purchaseGoalItem(
        goal: SavingsGoalEntity,
        actualPrice: Long,
        dailyFunding: Long,
        savingsFunding: Long,
        date: String,
        time: String,
        notes: String = ""
    ): Long = atomic {
        val stored = savingsGoalDao.getGoalById(goal.id) ?: goal
        val totalPaid = dailyFunding + savingsFunding
        val updatedGoal = stored.copy(
            isPurchased = true,
            purchaseDate = date,
            purchasePrice = actualPrice,
            originalTargetPrice = stored.targetAmount,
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
            categoryIcon = stored.icon.ifBlank { "🛒" },
            description = if (notes.isNotBlank()) notes else "Beli Target: ${stored.name} ($fundingTypeStr)",
            date = date,
            time = time,
            savingsGoalId = stored.id,
            savingsGoalName = stored.name,
            dailyAmount = dailyFunding,
            savingsAmount = savingsFunding,
            isPurchase = true,
            actualPurchasePrice = actualPrice,
            fundingSource = fundingTypeStr
        )
        transactionDao.insertTransaction(tx)
    }

    /**
     * Catat (atau edit, jika [existing] diisi) pemasukan dengan pembagian Sehari-hari/Tabungan.
     */
    suspend fun recordIncomeDistribution(
        totalAmount: Long,
        dailyAmount: Long,
        savingsAmount: Long,
        source: IncomeSourceType,
        providerName: String?,
        description: String,
        date: String,
        time: String,
        existing: TransactionEntity? = null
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
            id = existing?.id ?: 0L,
            type = TransactionType.INCOME,
            amount = totalAmount,
            dailyAmount = dailyAmount,
            savingsAmount = savingsAmount,
            incomeSource = source.name,
            providerName = providerName?.trim()?.ifBlank { null },
            categoryName = categoryLabel,
            categoryIcon = categoryIcon,
            description = if (description.isNotBlank()) description.trim() else defaultDesc,
            date = date,
            time = time,
            createdAt = existing?.createdAt ?: System.currentTimeMillis()
        )
        return if (existing != null) {
            updateTransaction(tx, existing)
            existing.id
        } else {
            transactionDao.insertTransaction(tx)
        }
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

    private fun txTypeFor(category: CategoryEntity): String =
        if (category.isExpense) TransactionType.EXPENSE.name else TransactionType.INCOME.name

    /** Ganti nama/ikon kategori; hanya transaksi milik kategori ini (dan jenis yang sama) yang ikut berubah. */
    suspend fun updateCategory(category: CategoryEntity, oldName: String? = null): Unit = atomic {
        categoryDao.updateCategory(category)
        transactionDao.reassignCategory(
            oldCategoryId = category.id,
            oldCategoryName = oldName ?: category.name,
            txType = txTypeFor(category),
            newCategoryId = category.id,
            newCategoryName = category.name,
            newCategoryIcon = category.icon
        )
    }

    suspend fun countTransactionsByCategory(category: CategoryEntity): Int {
        return transactionDao.countTransactionsByCategory(category.id, category.name, txTypeFor(category))
    }

    /** Hapus kategori; transaksinya dialihkan ke kategori pengganti dengan jenis yang sama. */
    suspend fun deleteCategory(
        category: CategoryEntity,
        reassignToName: String = "Lainnya",
        reassignToIcon: String = "📦"
    ): Unit = atomic {
        val target = categoryDao.findByName(reassignToName, category.isExpense)
        transactionDao.reassignCategory(
            oldCategoryId = category.id,
            oldCategoryName = category.name,
            txType = txTypeFor(category),
            newCategoryId = target?.id,
            newCategoryName = target?.name ?: reassignToName,
            newCategoryIcon = target?.icon ?: reassignToIcon
        )
        categoryDao.deleteCategory(category)
    }

    suspend fun ensureDefaultCategories() {
        val existing = categoryDao.getAllCategories().map { it.name.lowercase() to it.isExpense }.toSet()
        val missingDefaults = (AppDatabase.DEFAULT_EXPENSE_CATEGORIES + AppDatabase.DEFAULT_INCOME_CATEGORIES)
            .filter { (it.name.lowercase() to it.isExpense) !in existing }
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
        atomic<Unit> {
            goalAllocationDao.clearAll()
            transactionDao.clearAll()
            savingsGoalDao.clearAll()
            categoryDao.clearAll()
            budgetDao.clearAll()

            // Re-seed default categories
            categoryDao.insertCategories(AppDatabase.DEFAULT_EXPENSE_CATEGORIES + AppDatabase.DEFAULT_INCOME_CATEGORIES)
        }
        preferencesManager.clearAll()
    }

    suspend fun getAllTransactionsList(): List<TransactionEntity> = transactionDao.getAllTransactions()
    suspend fun getAllGoalsList(): List<SavingsGoalEntity> = savingsGoalDao.getAllGoals()
    suspend fun getAllCategoriesList(): List<CategoryEntity> = categoryDao.getAllCategories()
    suspend fun getAllBudgetsList(): List<MonthlyBudgetEntity> = budgetDao.getAllBudgets()
    suspend fun getAllAllocationsList(): List<GoalAllocationEntity> = goalAllocationDao.getAllAllocations()

    /**
     * Backup lama (sebelum ada goal_allocations): bangun alokasi untuk satu target dengan cara yang sama
     * seperti MIGRATION_2_3 — transaksi Menabung/Ambil Tabungan bertaut + sisa progres lama.
     */
    private suspend fun deriveLegacyAllocations(
        backupGoal: SavingsGoalEntity,
        localGoalId: Long,
        backupTransactions: List<TransactionEntity>,
        txIdMap: Map<Long, Long>
    ) {
        var linkedSum = 0L
        for (t in backupTransactions) {
            if (t.savingsGoalId != backupGoal.id) continue
            val signed = when (t.type) {
                TransactionType.SAVE -> t.amount
                TransactionType.WITHDRAW -> -t.amount
                else -> continue
            }
            val localTxId = txIdMap[t.id] ?: continue
            goalAllocationDao.insertAllocation(
                GoalAllocationEntity(
                    goalId = localGoalId,
                    amount = signed,
                    source = SOURCE_SAVINGS,
                    transactionId = localTxId,
                    date = t.date,
                    time = t.time,
                    note = t.description,
                    createdAt = t.createdAt
                )
            )
            linkedSum += signed
        }
        val remainder = backupGoal.currentAmount - linkedSum
        if (remainder != 0L) {
            goalAllocationDao.insertAllocation(
                GoalAllocationEntity(
                    goalId = localGoalId,
                    amount = remainder,
                    source = SOURCE_SAVINGS,
                    transactionId = null,
                    date = backupTransactions.minOfOrNull { it.date } ?: java.time.LocalDate.now().toString(),
                    note = "Progres dari backup lama",
                    createdAt = backupGoal.createdAt
                )
            )
        }
    }

    /**
     * Pulihkan backup.
     * - replace = true : semua data lokal diganti isi backup (ID dipertahankan).
     * - replace = false: digabung. Transaksi/target/alokasi yang sudah ada TIDAK diduplikasi,
     *   dan tautan transaksi -> target dipetakan ke ID lokal yang benar.
     * [allocations] = null berarti backup dari versi lama (belum punya data alokasi).
     */
    suspend fun restoreAllData(
        transactions: List<TransactionEntity>,
        goals: List<SavingsGoalEntity>,
        categories: List<CategoryEntity>,
        budgets: List<MonthlyBudgetEntity>,
        allocations: List<GoalAllocationEntity>?,
        initialDaily: Long,
        initialSavings: Long,
        allowNegative: Boolean,
        replace: Boolean
    ) {
        atomic<Unit> {
            if (replace) {
                goalAllocationDao.clearAll()
                transactionDao.clearAll()
                savingsGoalDao.clearAll()
                categoryDao.clearAll()
                budgetDao.clearAll()

                if (categories.isNotEmpty()) {
                    categoryDao.insertCategories(categories)
                } else {
                    categoryDao.insertCategories(AppDatabase.DEFAULT_EXPENSE_CATEGORIES + AppDatabase.DEFAULT_INCOME_CATEGORIES)
                }

                for (goal in goals) {
                    savingsGoalDao.insertGoal(goal)
                }
                val txIdMap = mutableMapOf<Long, Long>()
                for (tx in transactions) {
                    txIdMap[tx.id] = transactionDao.insertTransaction(withCategoryId(tx))
                }
                for (budget in budgets) {
                    budgetDao.setBudget(budget)
                }

                if (allocations != null) {
                    for (a in allocations) goalAllocationDao.insertAllocation(a)
                } else {
                    for (goal in goals) deriveLegacyAllocations(goal, goal.id, transactions, txIdMap)
                }
                for (goal in goals) recomputeGoal(goal.id)
            } else {
                // --- Kategori: tambahkan yang belum ada (nama + jenis), petakan ID lama -> lokal
                val categoryIdMap = mutableMapOf<Long, Long>()
                for (c in categories) {
                    val local = categoryDao.findByName(c.name, c.isExpense)
                    val localId = local?.id ?: categoryDao.insertCategory(c.copy(id = 0, isDefault = false))
                    categoryIdMap[c.id] = localId
                }

                // --- Target: kenali target yang sama lewat nama + waktu dibuat
                val goalIdMap = mutableMapOf<Long, Long>()
                val newlyInsertedGoals = mutableListOf<Pair<SavingsGoalEntity, Long>>()
                for (g in goals) {
                    val existingId = savingsGoalDao.findIdByNameAndCreatedAt(g.name, g.createdAt)
                    if (existingId != null) {
                        goalIdMap[g.id] = existingId
                    } else {
                        val newId = savingsGoalDao.insertGoal(g.copy(id = 0))
                        goalIdMap[g.id] = newId
                        newlyInsertedGoals += g to newId
                    }
                }

                // --- Transaksi: lewati duplikat, petakan target & kategori ke ID lokal
                val txIdMap = mutableMapOf<Long, Long>()
                for (t in transactions) {
                    val dupId = transactionDao.findDuplicateId(
                        t.type.name, t.amount, t.date, t.time, t.createdAt, t.description
                    )
                    if (dupId != null) {
                        txIdMap[t.id] = dupId
                        continue
                    }
                    val mapped = t.copy(
                        id = 0,
                        savingsGoalId = t.savingsGoalId?.let { goalIdMap[it] },
                        categoryId = t.categoryId?.let { categoryIdMap[it] }
                    )
                    txIdMap[t.id] = transactionDao.insertTransaction(withCategoryId(mapped))
                }

                // --- Alokasi
                if (allocations != null) {
                    for (a in allocations) {
                        val localGoalId = goalIdMap[a.goalId] ?: continue
                        val localTxId = if (a.transactionId != null) {
                            txIdMap[a.transactionId] ?: continue
                        } else null
                        if (goalAllocationDao.countDuplicates(localGoalId, a.amount, a.createdAt) > 0) continue
                        goalAllocationDao.insertAllocation(
                            a.copy(id = 0, goalId = localGoalId, transactionId = localTxId)
                        )
                    }
                } else {
                    for ((g, localId) in newlyInsertedGoals) {
                        deriveLegacyAllocations(g, localId, transactions, txIdMap)
                    }
                }

                for (budget in budgets) {
                    budgetDao.setBudget(budget)
                }
                for (localId in goalIdMap.values.toSet()) recomputeGoal(localId)
            }
        }

        if (replace) {
            preferencesManager.initialDailyBalance = initialDaily
            preferencesManager.initialSavingsBalance = initialSavings
            preferencesManager.allowNegativeBalance = allowNegative
            preferencesManager.isSetupCompleted = true
        }
    }
}
