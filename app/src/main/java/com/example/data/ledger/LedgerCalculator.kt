package com.example.data.ledger

import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType

/**
 * Satu-satunya tempat aturan akuntansi Tabunganku.
 *
 * Semua saldo dihitung ulang dari: saldo awal + seluruh transaksi.
 * Fungsi di sini murni (tidak menyentuh database/Android), jadi bisa dites dengan JUnit biasa.
 */
object LedgerCalculator {

    data class Balances(val daily: Long, val savings: Long) {
        val total: Long get() = daily + savings
    }

    data class WeekStats(
        val previousWeekRemaining: Long,
        val weekIncome: Long,
        val weekExpense: Long,
        val weekSaved: Long,
        val weekWithdrawn: Long,
        val totalAvailableThisWeek: Long,
        val remainingThisWeek: Long
    )

    /** True jika transaksi menyimpan pembagian eksplisit Sehari-hari/Tabungan. */
    fun hasSplit(tx: TransactionEntity): Boolean = tx.dailyAmount > 0 || tx.savingsAmount > 0

    /** Bagian transaksi yang menyentuh Saldo Sehari-hari (selalu bernilai positif). */
    fun dailyPortion(tx: TransactionEntity): Long = when (tx.type) {
        TransactionType.INCOME, TransactionType.EXPENSE, TransactionType.PURCHASE ->
            if (hasSplit(tx)) tx.dailyAmount else tx.amount
        TransactionType.SAVE, TransactionType.WITHDRAW -> tx.amount
    }

    /** Bagian transaksi yang menyentuh Saldo Tabungan (selalu bernilai positif). */
    fun savingsPortion(tx: TransactionEntity): Long = when (tx.type) {
        TransactionType.INCOME, TransactionType.EXPENSE, TransactionType.PURCHASE ->
            if (hasSplit(tx)) tx.savingsAmount else 0L
        TransactionType.SAVE, TransactionType.WITHDRAW -> tx.amount
    }

    /** Perubahan bertanda pada Saldo Sehari-hari akibat satu transaksi. */
    fun dailyDelta(tx: TransactionEntity): Long = when (tx.type) {
        TransactionType.INCOME, TransactionType.WITHDRAW -> dailyPortion(tx)
        TransactionType.EXPENSE, TransactionType.PURCHASE, TransactionType.SAVE -> -dailyPortion(tx)
    }

    /** Perubahan bertanda pada Saldo Tabungan akibat satu transaksi. */
    fun savingsDelta(tx: TransactionEntity): Long = when (tx.type) {
        TransactionType.INCOME, TransactionType.SAVE -> savingsPortion(tx)
        TransactionType.EXPENSE, TransactionType.PURCHASE, TransactionType.WITHDRAW -> -savingsPortion(tx)
    }

    fun computeBalances(
        transactions: List<TransactionEntity>,
        initialDaily: Long,
        initialSavings: Long
    ): Balances {
        var daily = initialDaily
        var savings = initialSavings
        for (tx in transactions) {
            daily += dailyDelta(tx)
            savings += savingsDelta(tx)
        }
        return Balances(daily, savings)
    }

    /**
     * Statistik mingguan (Minggu–Sabtu). Ini hanya laporan: tidak pernah mengubah saldo.
     * [weekStart] dan [weekEnd] berformat YYYY-MM-DD (perbandingan string aman untuk format ini).
     */
    fun computeWeek(
        transactions: List<TransactionEntity>,
        initialDaily: Long,
        weekStart: String,
        weekEnd: String
    ): WeekStats {
        var carryOver = initialDaily
        var income = 0L
        var expense = 0L
        var saved = 0L
        var withdrawn = 0L

        for (tx in transactions) {
            if (tx.date < weekStart) {
                carryOver += dailyDelta(tx)
            } else if (tx.date <= weekEnd) {
                when (tx.type) {
                    TransactionType.INCOME -> income += dailyPortion(tx)
                    TransactionType.EXPENSE, TransactionType.PURCHASE -> expense += dailyPortion(tx)
                    TransactionType.SAVE -> saved += tx.amount
                    TransactionType.WITHDRAW -> withdrawn += tx.amount
                }
            }
        }

        val available = carryOver + income
        return WeekStats(
            previousWeekRemaining = carryOver,
            weekIncome = income,
            weekExpense = expense,
            weekSaved = saved,
            weekWithdrawn = withdrawn,
            totalAvailableThisWeek = available,
            remainingThisWeek = available - expense - saved + withdrawn
        )
    }
}
