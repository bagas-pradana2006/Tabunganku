package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.export.DataBackupManager
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.model.CategoryEntity
import com.example.data.model.IncomeSourceType
import com.example.data.model.SOURCE_DAILY
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.repository.FinanceRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Tes perilaku repository terhadap database Room sungguhan (in-memory). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RepositoryRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var prefs: PreferencesManager
    private lateinit var repo: FinanceRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        prefs = PreferencesManager(context)
        prefs.clearAll()
        prefs.saveInitialBalances(daily = 1_000_000L, savings = 1_000_000L)
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = FinanceRepository(
            transactionDao = db.transactionDao(),
            savingsGoalDao = db.savingsGoalDao(),
            categoryDao = db.categoryDao(),
            budgetDao = db.budgetDao(),
            preferencesManager = prefs,
            goalAllocationDao = db.goalAllocationDao(),
            database = db
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun goal(id: Long) = db.savingsGoalDao().getGoalById(id)!!

    @Test
    fun `edit pemasukan Nenek mempertahankan pembagian ke tabungan`() = runBlocking {
        val id = repo.recordIncomeDistribution(
            totalAmount = 500_000, dailyAmount = 0, savingsAmount = 500_000,
            source = IncomeSourceType.NENEK, providerName = null, description = "",
            date = "2026-12-01", time = "10:00"
        )
        val original = db.transactionDao().getTransactionById(id)!!

        // Edit lewat dialog pembagian (keputusan 1A): nominal naik, tetap 100% tabungan
        repo.recordIncomeDistribution(
            totalAmount = 700_000, dailyAmount = 0, savingsAmount = 700_000,
            source = IncomeSourceType.NENEK, providerName = null, description = "",
            date = "2026-12-01", time = "10:00", existing = original
        )
        val b = repo.balanceState.first()
        assertEquals(1_000_000L, b.dailyBalance)
        assertEquals(1_700_000L, b.savingsBalance)

        val edited = db.transactionDao().getTransactionById(id)!!
        assertEquals(original.createdAt, edited.createdAt)
    }

    @Test
    fun `menabung ke target lalu hapus transaksi mengembalikan progres`() = runBlocking {
        val goalId = repo.addGoal(SavingsGoalEntity(name = "SSD", targetAmount = 1_500_000))
        val txId = repo.addTransaction(
            TransactionEntity(
                type = TransactionType.SAVE, amount = 200_000, date = "2026-12-01", time = "10:00",
                savingsGoalId = goalId, savingsGoalName = "SSD"
            )
        )
        assertEquals(200_000L, goal(goalId).currentAmount)

        repo.deleteTransaction(db.transactionDao().getTransactionById(txId)!!)
        assertEquals(0L, goal(goalId).currentAmount)
        assertEquals(1_000_000L, repo.balanceState.first().dailyBalance)
    }

    @Test
    fun `alokasi penanda dari Sehari-hari tidak mengurangi tabungan bebas dan bisa dibatalkan`() = runBlocking {
        val goalId = repo.addGoal(SavingsGoalEntity(name = "Headset", targetAmount = 750_000))
        repo.addGoalProgress(goalId, 300_000, SOURCE_DAILY, performRealTransfer = false, date = "2026-12-01", time = "10:00")

        assertEquals(300_000L, goal(goalId).currentAmount)
        val b = repo.balanceState.first()
        assertEquals(1_000_000L, b.dailyBalance) // saldo tidak berubah
        assertEquals(1_000_000L, b.unallocatedSavings) // dana di Sehari-hari tidak memotong tabungan bebas

        val allocation = repo.getAllocationsForGoal(goalId).first().single()
        assertTrue(repo.deleteGoalAllocation(allocation))
        assertEquals(0L, goal(goalId).currentAmount)
    }

    @Test
    fun `hapus pembelian mengembalikan saldo dan status target`() = runBlocking {
        val goalId = repo.addGoal(SavingsGoalEntity(name = "Laptop", targetAmount = 1_500_000))
        val purchaseId = repo.purchaseGoalItem(
            goal = goal(goalId), actualPrice = 1_500_000, dailyFunding = 500_000, savingsFunding = 1_000_000,
            date = "2026-12-02", time = "11:00"
        )
        assertTrue(goal(goalId).isPurchased)
        var b = repo.balanceState.first()
        assertEquals(500_000L, b.dailyBalance)
        assertEquals(0L, b.savingsBalance)

        repo.deleteTransaction(db.transactionDao().getTransactionById(purchaseId)!!)
        assertFalse(goal(goalId).isPurchased)
        b = repo.balanceState.first()
        assertEquals(1_000_000L, b.dailyBalance)
        assertEquals(1_000_000L, b.savingsBalance)
    }

    @Test
    fun `ganti nama kategori pengeluaran tidak mengubah kategori pemasukan bernama sama`() = runBlocking {
        val expenseId = db.categoryDao().insertCategory(CategoryEntity(name = "Hadiah", icon = "🎁", isExpense = true))
        db.categoryDao().insertCategory(CategoryEntity(name = "Hadiah", icon = "🎁", isExpense = false))
        repo.addTransaction(TransactionEntity(type = TransactionType.EXPENSE, amount = 20_000, categoryName = "Hadiah", date = "2026-12-01"))
        val incomeTxId = repo.addTransaction(TransactionEntity(type = TransactionType.INCOME, amount = 50_000, categoryName = "Hadiah", date = "2026-12-01"))

        val expenseCat = db.categoryDao().getAllCategories().first { it.id == expenseId }
        repo.updateCategory(expenseCat.copy(name = "Kado Teman"), oldName = "Hadiah")

        assertEquals("Hadiah", db.transactionDao().getTransactionById(incomeTxId)!!.categoryName)
        assertEquals(1, db.transactionDao().getAllTransactions().count { it.categoryName == "Kado Teman" })
    }

    @Test
    fun `gabung backup yang sama dua kali tidak membuat duplikat`() = runBlocking {
        val goalId = repo.addGoal(SavingsGoalEntity(name = "SSD", targetAmount = 1_500_000))
        repo.addTransaction(
            TransactionEntity(
                type = TransactionType.SAVE, amount = 200_000, date = "2026-12-01", time = "10:00",
                savingsGoalId = goalId, savingsGoalName = "SSD"
            )
        )
        repo.recordIncomeDistribution(
            totalAmount = 500_000, dailyAmount = 400_000, savingsAmount = 100_000,
            source = IncomeSourceType.IBU, providerName = null, description = "",
            date = "2026-12-01", time = "09:00"
        )
        val json = DataBackupManager.exportToJson(
            transactions = repo.getAllTransactionsList(),
            goals = repo.getAllGoalsList(),
            categories = repo.getAllCategoriesList(),
            budgets = repo.getAllBudgetsList(),
            allocations = repo.getAllAllocationsList(),
            initialDailyBalance = 1_000_000,
            initialSavingsBalance = 1_000_000,
            allowNegativeBalance = false
        )
        val before = repo.balanceState.first()
        val data = DataBackupManager.parseJson(json).getOrThrow()

        repeat(2) {
            repo.restoreAllData(
                transactions = data.transactions, goals = data.savingsGoals, categories = data.categories,
                budgets = data.budgets, allocations = data.goalAllocations,
                initialDaily = data.initialDailyBalance, initialSavings = data.initialSavingsBalance,
                allowNegative = data.allowNegativeBalance, replace = false
            )
        }

        assertEquals(2, repo.getAllTransactionsList().size)
        assertEquals(1, repo.getAllGoalsList().size)
        assertEquals(200_000L, goal(goalId).currentAmount)
        val after = repo.balanceState.first()
        assertEquals(before.dailyBalance, after.dailyBalance)
        assertEquals(before.savingsBalance, after.savingsBalance)
    }

    @Test
    fun `ganti dari backup mempertahankan pembagian saldo dan status pembelian`() = runBlocking {
        val goalId = repo.addGoal(SavingsGoalEntity(name = "SSD", targetAmount = 300_000))
        repo.recordIncomeDistribution(
            totalAmount = 1_000_000, dailyAmount = 0, savingsAmount = 1_000_000,
            source = IncomeSourceType.NENEK, providerName = null, description = "",
            date = "2026-12-01", time = "09:00"
        )
        repo.purchaseGoalItem(goal(goalId), 300_000, 100_000, 200_000, "2026-12-02", "10:00")
        val before = repo.balanceState.first()

        val json = DataBackupManager.exportToJson(
            transactions = repo.getAllTransactionsList(),
            goals = repo.getAllGoalsList(),
            categories = repo.getAllCategoriesList(),
            budgets = repo.getAllBudgetsList(),
            allocations = repo.getAllAllocationsList(),
            initialDailyBalance = 1_000_000,
            initialSavingsBalance = 1_000_000,
            allowNegativeBalance = false
        )
        val data = DataBackupManager.parseJson(json).getOrThrow()
        repo.restoreAllData(
            transactions = data.transactions, goals = data.savingsGoals, categories = data.categories,
            budgets = data.budgets, allocations = data.goalAllocations,
            initialDaily = data.initialDailyBalance, initialSavings = data.initialSavingsBalance,
            allowNegative = data.allowNegativeBalance, replace = true
        )

        val after = repo.balanceState.first()
        assertEquals(before.dailyBalance, after.dailyBalance)
        assertEquals(before.savingsBalance, after.savingsBalance)
        assertTrue(goal(goalId).isPurchased)
    }

    @Test
    fun `backup rusak ditolak`() {
        val bad = """{"transactions":[{"type":"HADIAH","amount":1000,"date":"2026-12-01"}]}"""
        assertTrue(DataBackupManager.parseJson(bad).isFailure)
        val negative = """{"transactions":[{"type":"EXPENSE","amount":-5,"date":"2026-12-01"}]}"""
        assertTrue(DataBackupManager.parseJson(negative).isFailure)
        val badDate = """{"transactions":[{"type":"EXPENSE","amount":5,"date":"2026-99-99"}]}"""
        assertTrue(DataBackupManager.parseJson(badDate).isFailure)
    }
}
