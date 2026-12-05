package com.example

import com.example.data.model.FundingSource
import com.example.data.model.IncomeSourceType
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.repository.BalanceState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testTwoMainBalances_TotalMoney() {
        val daily = 150_000L
        val savings = 500_000L
        val totalMoney = daily + savings

        val balanceState = BalanceState(
            dailyBalance = daily,
            savingsBalance = savings,
            totalMoney = totalMoney,
            totalAllocatedToGoals = 300_000L,
            unallocatedSavings = 200_000L
        )

        assertEquals(650_000L, balanceState.totalMoney)
        assertEquals(200_000L, balanceState.unallocatedSavings)
    }

    @Test
    fun testIncomeDistribution_Rules() {
        // Nenek rule: 100% to Saldo Tabungan
        val nenekAmount = 200_000L
        val nenekDaily = 0L
        val nenekSavings = nenekAmount
        assertEquals(nenekAmount, nenekDaily + nenekSavings)

        // Ibu rule: Flexible split (e.g. 70% daily, 30% savings)
        val ibuAmount = 500_000L
        val ibuDaily = (ibuAmount * 70) / 100
        val ibuSavings = ibuAmount - ibuDaily
        assertEquals(350_000L, ibuDaily)
        assertEquals(150_000L, ibuSavings)
        assertEquals(ibuAmount, ibuDaily + ibuSavings)
    }

    @Test
    fun testPurchaseFunding_SplitValidation() {
        val actualPrice = 1_200_000L
        val savingsFunding = 800_000L
        val dailyFunding = 400_000L

        // Daily contribution + Savings contribution must equal actual purchase price
        assertEquals(actualPrice, savingsFunding + dailyFunding)
    }

    @Test
    fun testShortfallCalculation() {
        val targetAmount = 2_000_000L
        val currentDaily = 400_000L
        val currentSavings = 1_100_000L
        val totalAvailable = currentDaily + currentSavings

        val shortfall = (targetAmount - totalAvailable).coerceAtLeast(0L)
        assertEquals(500_000L, shortfall)
    }
}
