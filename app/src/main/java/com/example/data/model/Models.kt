package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Posisi uang yang dialokasikan ke target (lihat GoalAllocationEntity.source). */
const val SOURCE_DAILY = "DAILY"
const val SOURCE_SAVINGS = "SAVINGS"

enum class TransactionType(val labelIndo: String) {
    INCOME("Pemasukan"),
    EXPENSE("Pengeluaran"),
    SAVE("Menabung"),
    WITHDRAW("Ambil Tabungan"),
    PURCHASE("Beli Barang Target")
}

enum class FundingSource(val labelIndo: String) {
    DAILY("Saldo Sehari-hari"),
    SAVINGS("Saldo Tabungan"),
    BOTH("Kombinasi Keduanya")
}

enum class IncomeSourceType(val labelIndo: String, val icon: String) {
    IBU("Ibu", "👩"),
    NENEK("Nenek", "👵"),
    KELUARGA_LAIN("Keluarga Lain", "👨‍👩‍👧"),
    LAINNYA("Lainnya", "💼")
}

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: TransactionType,
    val amount: Long, // Total amount in IDR
    val categoryId: Long? = null,
    val categoryName: String = "",
    val categoryIcon: String = "",
    val description: String = "",
    val date: String, // YYYY-MM-DD
    val time: String = "", // HH:mm
    val savingsGoalId: Long? = null,
    val savingsGoalName: String? = null,
    // Flexible Funding & Distribution fields
    val dailyAmount: Long = 0L, // Portion affecting Saldo Sehari-hari
    val savingsAmount: Long = 0L, // Portion affecting Saldo Tabungan
    val incomeSource: String? = null, // IBU, NENEK, KELUARGA_LAIN, LAINNYA
    val providerName: String? = null, // e.g., "Kakak", "Om", "Tante"
    val isPurchase: Boolean = false,
    val actualPurchasePrice: Long? = null,
    val fundingSource: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val icon: String = "🎯",
    val targetAmount: Long,
    val currentAmount: Long = 0, // Informational tracked/accumulated progress toward goal
    val targetDate: String? = null, // YYYY-MM-DD
    val description: String = "",
    val isArchived: Boolean = false,
    // Purchase details once bought
    val isPurchased: Boolean = false,
    val purchaseDate: String? = null,
    val purchasePrice: Long? = null,
    val originalTargetPrice: Long? = null,
    val fundedFromSavings: Long? = null,
    val fundedFromDaily: Long? = null,
    val totalAmountPaid: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Catatan alokasi dana ke target tabungan (sumber kebenaran progres target).
 * Progres target = jumlah semua `amount` milik target itu; `SavingsGoalEntity.currentAmount`
 * hanya cache yang selalu dihitung ulang dari tabel ini.
 *
 * source      : di saldo mana uang yang ditandai itu berada — "DAILY" atau "SAVINGS".
 * amount      : positif = menambah progres, negatif = mengurangi (mis. Ambil Tabungan).
 * transactionId: terisi jika alokasi lahir dari transaksi Menabung/Ambil Tabungan;
 *               alokasi ikut terhapus/berubah bersama transaksinya.
 */
@Entity(
    tableName = "goal_allocations",
    indices = [Index(value = ["goalId"]), Index(value = ["transactionId"])]
)
data class GoalAllocationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val goalId: Long,
    val amount: Long,
    val source: String,
    val transactionId: Long? = null,
    val date: String, // YYYY-MM-DD
    val time: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val icon: String,
    val isExpense: Boolean = true, // true for Expense, false for Income
    val isDefault: Boolean = false
)

@Entity(tableName = "monthly_budgets")
data class MonthlyBudgetEntity(
    @PrimaryKey
    val yearMonth: String, // e.g. "2026-09"
    val budgetAmount: Long
)

