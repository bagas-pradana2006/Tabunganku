package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.model.CategoryEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.repository.FinanceRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Tabunganku", appName)
    }

    @Test
    fun `initial balances persist accurately across preferences restarts`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsManager1 = PreferencesManager(context)

        // Simulate setup completion
        val saved = prefsManager1.saveInitialBalances(daily = 500_000L, savings = 1_000_000L)
        assertTrue(saved)
        assertEquals(true, prefsManager1.isSetupCompleted)
        assertEquals(500_000L, prefsManager1.initialDailyBalance)
        assertEquals(1_000_000L, prefsManager1.initialSavingsBalance)

        // Simulate app restart by creating a new PreferencesManager instance
        val prefsManager2 = PreferencesManager(context)
        assertEquals(true, prefsManager2.isSetupCompleted)
        assertEquals(500_000L, prefsManager2.initialDailyBalance)
        assertEquals(1_000_000L, prefsManager2.initialSavingsBalance)
    }

    @Test
    fun `balance state incorporates persisted initial balance and transactions correctly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsManager = PreferencesManager(context)
        prefsManager.clearAll()
        prefsManager.saveInitialBalances(daily = 500_000L, savings = 1_000_000L)

        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repository = FinanceRepository(
            transactionDao = db.transactionDao(),
            savingsGoalDao = db.savingsGoalDao(),
            categoryDao = db.categoryDao(),
            budgetDao = db.budgetDao(),
            preferencesManager = prefsManager,
            goalAllocationDao = db.goalAllocationDao(),
            database = db
        )

        // 1. Initial balance check
        val initialBalance = repository.balanceState.first()
        assertEquals(500_000L, initialBalance.dailyBalance)
        assertEquals(1_000_000L, initialBalance.savingsBalance)
        assertEquals(1_500_000L, initialBalance.totalMoney)

        // 2. Add expense of Rp50.000 from daily balance
        repository.addTransaction(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amount = 50_000L,
                categoryName = "Makan",
                categoryIcon = "🍜",
                description = "Makan siang",
                date = "2026-09-01",
                time = "12:00"
            )
        )

        val afterExpense = repository.balanceState.first()
        assertEquals(450_000L, afterExpense.dailyBalance)
        assertEquals(1_000_000L, afterExpense.savingsBalance)
        assertEquals(1_450_000L, afterExpense.totalMoney)

        // 3. Edit initial daily balance to Rp700.000 (a +Rp200.000 adjustment)
        repository.updateInitialBalances(initialDaily = 700_000L, initialSavings = 1_000_000L)

        val afterEditInitial = repository.balanceState.first()
        assertEquals(650_000L, afterEditInitial.dailyBalance) // 700k - 50k
        assertEquals(1_000_000L, afterEditInitial.savingsBalance)
        assertEquals(1_650_000L, afterEditInitial.totalMoney)

        db.close()
    }
}
