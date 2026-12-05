package com.example

import com.example.data.ledger.LedgerCalculator
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Tes aturan saldo memakai kode aplikasi yang sebenarnya (LedgerCalculator),
 * bukan sekadar aritmetika angka konstan.
 */
class LedgerCalculatorTest {

    private var nextId = 1L

    private fun tx(
        type: TransactionType,
        amount: Long,
        date: String,
        daily: Long = 0L,
        savings: Long = 0L
    ) = TransactionEntity(
        id = nextId++,
        type = type,
        amount = amount,
        date = date,
        time = "12:00",
        dailyAmount = daily,
        savingsAmount = savings
    )

    @Test
    fun skenarioMingguan_saldoSelaluTerbawa() {
        val txs = mutableListOf<TransactionEntity>()

        // Minggu 1
        txs += tx(TransactionType.INCOME, 500_000, "2026-09-06")
        txs += tx(TransactionType.EXPENSE, 100_000, "2026-09-07")
        txs += tx(TransactionType.SAVE, 100_000, "2026-09-08")
        var b = LedgerCalculator.computeBalances(txs, 0, 0)
        assertEquals(300_000L, b.daily)
        assertEquals(100_000L, b.savings)
        assertEquals(400_000L, b.total)

        // Minggu 2
        txs += tx(TransactionType.INCOME, 500_000, "2026-09-13")
        txs += tx(TransactionType.EXPENSE, 150_000, "2026-09-14")
        txs += tx(TransactionType.EXPENSE, 50_000, "2026-09-15")
        b = LedgerCalculator.computeBalances(txs, 0, 0)
        assertEquals(600_000L, b.daily)
        assertEquals(100_000L, b.savings)
        assertEquals(700_000L, b.total)

        // Minggu 3
        txs += tx(TransactionType.INCOME, 500_000, "2026-09-20")
        txs += tx(TransactionType.SAVE, 200_000, "2026-09-21")
        b = LedgerCalculator.computeBalances(txs, 0, 0)
        assertEquals(900_000L, b.daily)
        assertEquals(300_000L, b.savings)
        assertEquals(1_200_000L, b.total)
    }

    @Test
    fun ujiPenerimaanMingguan_sisaMingguLaluTidakDobel() {
        val txs = mutableListOf(
            // Minggu 1: 29 Nov – 5 Des 2026
            tx(TransactionType.INCOME, 500_000, "2026-11-29", daily = 500_000),
            tx(TransactionType.EXPENSE, 400_000, "2026-12-02")
        )

        // Minggu baru dimulai 6 Des, belum ada pemasukan
        var w = LedgerCalculator.computeWeek(txs, 100_000, "2026-12-06", "2026-12-12")
        assertEquals(200_000L, w.previousWeekRemaining)
        assertEquals(0L, w.weekIncome)
        assertEquals(0L, w.weekExpense)
        assertEquals(200_000L, w.remainingThisWeek)

        // Pemasukan Ibu Rp500.000 di minggu baru
        txs += tx(TransactionType.INCOME, 500_000, "2026-12-06", daily = 500_000)
        w = LedgerCalculator.computeWeek(txs, 100_000, "2026-12-06", "2026-12-12")
        assertEquals(200_000L, w.previousWeekRemaining)
        assertEquals(500_000L, w.weekIncome)
        assertEquals(700_000L, w.totalAvailableThisWeek)

        val b = LedgerCalculator.computeBalances(txs, 100_000, 1_000_000)
        assertEquals(700_000L, b.daily)
        assertEquals(1_000_000L, b.savings)
        // Dana Minggu Ini harus sama dengan saldo nyata
        assertEquals(b.daily, w.remainingThisWeek)
    }

    @Test
    fun uangNenek_seluruhnyaMasukTabungan() {
        val txs = listOf(tx(TransactionType.INCOME, 1_000_000, "2026-09-01", daily = 0, savings = 1_000_000))
        val b = LedgerCalculator.computeBalances(txs, 200_000, 0)
        assertEquals(200_000L, b.daily)
        assertEquals(1_000_000L, b.savings)
    }

    @Test
    fun pemasukanIbu_dibagiDuaSaldo() {
        val txs = listOf(tx(TransactionType.INCOME, 500_000, "2026-09-01", daily = 400_000, savings = 100_000))
        val b = LedgerCalculator.computeBalances(txs, 0, 0)
        assertEquals(400_000L, b.daily)
        assertEquals(100_000L, b.savings)
    }

    @Test
    fun pembelianKombinasi_mengurangiTotalTepatSekali() {
        val before = LedgerCalculator.computeBalances(emptyList(), 800_000, 1_000_000)
        val txs = listOf(
            tx(TransactionType.PURCHASE, 1_500_000, "2026-09-10", daily = 500_000, savings = 1_000_000)
        )
        val after = LedgerCalculator.computeBalances(txs, 800_000, 1_000_000)
        assertEquals(300_000L, after.daily)
        assertEquals(0L, after.savings)
        assertEquals(before.total - 1_500_000L, after.total)
    }

    @Test
    fun transferAntarSaldo_tidakMengubahTotal() {
        val base = LedgerCalculator.computeBalances(emptyList(), 1_000_000, 500_000)
        val txs = listOf(
            tx(TransactionType.SAVE, 200_000, "2026-09-01"),
            tx(TransactionType.WITHDRAW, 50_000, "2026-09-02")
        )
        val after = LedgerCalculator.computeBalances(txs, 1_000_000, 500_000)
        assertEquals(850_000L, after.daily)
        assertEquals(650_000L, after.savings)
        assertEquals(base.total, after.total)
    }

    @Test
    fun hapusTransaksi_membalikkanEfekTepat() {
        val keep = tx(TransactionType.INCOME, 300_000, "2026-09-01", daily = 200_000, savings = 100_000)
        val removed = tx(TransactionType.PURCHASE, 250_000, "2026-09-02", daily = 50_000, savings = 200_000)
        val withBoth = LedgerCalculator.computeBalances(listOf(keep, removed), 0, 500_000)
        val afterDelete = LedgerCalculator.computeBalances(listOf(keep), 0, 500_000)
        assertEquals(withBoth.daily + 50_000L, afterDelete.daily)
        assertEquals(withBoth.savings + 200_000L, afterDelete.savings)
    }
}
