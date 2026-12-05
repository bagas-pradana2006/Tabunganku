package com.example.data.export

import com.example.data.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter

data class BackupData(
    val version: Int,
    val exportedAt: Long,
    val initialDailyBalance: Long,
    val initialSavingsBalance: Long,
    val allowNegativeBalance: Boolean,
    val transactions: List<TransactionEntity>,
    val savingsGoals: List<SavingsGoalEntity>,
    val categories: List<CategoryEntity>,
    val budgets: List<MonthlyBudgetEntity>,
    /** null = backup dari versi lama yang belum menyimpan riwayat alokasi target. */
    val goalAllocations: List<GoalAllocationEntity>?
)

/** Dilempar saat isi backup rusak; pesannya ditampilkan ke pengguna. */
class InvalidBackupException(message: String) : Exception(message)

object DataBackupManager {
    /** v1 = format lama (tanpa pembagian saldo, data pembelian, dan alokasi). v2 = format lengkap. */
    private const val CURRENT_VERSION = 2

    private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun exportToJson(
        transactions: List<TransactionEntity>,
        goals: List<SavingsGoalEntity>,
        categories: List<CategoryEntity>,
        budgets: List<MonthlyBudgetEntity>,
        allocations: List<GoalAllocationEntity>,
        initialDailyBalance: Long,
        initialSavingsBalance: Long,
        allowNegativeBalance: Boolean
    ): String {
        val root = JSONObject()
        root.put("version", CURRENT_VERSION)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("initialDailyBalance", initialDailyBalance)
        root.put("initialSavingsBalance", initialSavingsBalance)
        root.put("allowNegativeBalance", allowNegativeBalance)

        // Transactions — termasuk pembagian saldo & data pembelian, agar restore tidak mengubah saldo.
        val txArray = JSONArray()
        for (tx in transactions) {
            val obj = JSONObject()
            obj.put("id", tx.id)
            obj.put("type", tx.type.name)
            obj.put("amount", tx.amount)
            obj.put("categoryId", tx.categoryId ?: JSONObject.NULL)
            obj.put("categoryName", tx.categoryName)
            obj.put("categoryIcon", tx.categoryIcon)
            obj.put("description", tx.description)
            obj.put("date", tx.date)
            obj.put("time", tx.time)
            obj.put("savingsGoalId", tx.savingsGoalId ?: JSONObject.NULL)
            obj.put("savingsGoalName", tx.savingsGoalName ?: JSONObject.NULL)
            obj.put("dailyAmount", tx.dailyAmount)
            obj.put("savingsAmount", tx.savingsAmount)
            obj.put("incomeSource", tx.incomeSource ?: JSONObject.NULL)
            obj.put("providerName", tx.providerName ?: JSONObject.NULL)
            obj.put("isPurchase", tx.isPurchase)
            obj.put("actualPurchasePrice", tx.actualPurchasePrice ?: JSONObject.NULL)
            obj.put("fundingSource", tx.fundingSource ?: JSONObject.NULL)
            obj.put("createdAt", tx.createdAt)
            obj.put("updatedAt", tx.updatedAt)
            txArray.put(obj)
        }
        root.put("transactions", txArray)

        // Savings Goals — termasuk status & rincian pembelian.
        val goalsArray = JSONArray()
        for (g in goals) {
            val obj = JSONObject()
            obj.put("id", g.id)
            obj.put("name", g.name)
            obj.put("icon", g.icon)
            obj.put("targetAmount", g.targetAmount)
            obj.put("currentAmount", g.currentAmount)
            obj.put("targetDate", g.targetDate ?: JSONObject.NULL)
            obj.put("description", g.description)
            obj.put("isArchived", g.isArchived)
            obj.put("isPurchased", g.isPurchased)
            obj.put("purchaseDate", g.purchaseDate ?: JSONObject.NULL)
            obj.put("purchasePrice", g.purchasePrice ?: JSONObject.NULL)
            obj.put("originalTargetPrice", g.originalTargetPrice ?: JSONObject.NULL)
            obj.put("fundedFromSavings", g.fundedFromSavings ?: JSONObject.NULL)
            obj.put("fundedFromDaily", g.fundedFromDaily ?: JSONObject.NULL)
            obj.put("totalAmountPaid", g.totalAmountPaid ?: JSONObject.NULL)
            obj.put("createdAt", g.createdAt)
            obj.put("updatedAt", g.updatedAt)
            goalsArray.put(obj)
        }
        root.put("savingsGoals", goalsArray)

        // Categories
        val catArray = JSONArray()
        for (c in categories) {
            val obj = JSONObject()
            obj.put("id", c.id)
            obj.put("name", c.name)
            obj.put("icon", c.icon)
            obj.put("isExpense", c.isExpense)
            obj.put("isDefault", c.isDefault)
            catArray.put(obj)
        }
        root.put("categories", catArray)

        // Budgets
        val budgetArray = JSONArray()
        for (b in budgets) {
            val obj = JSONObject()
            obj.put("yearMonth", b.yearMonth)
            obj.put("budgetAmount", b.budgetAmount)
            budgetArray.put(obj)
        }
        root.put("budgets", budgetArray)

        // Goal allocations
        val allocArray = JSONArray()
        for (a in allocations) {
            val obj = JSONObject()
            obj.put("id", a.id)
            obj.put("goalId", a.goalId)
            obj.put("amount", a.amount)
            obj.put("source", a.source)
            obj.put("transactionId", a.transactionId ?: JSONObject.NULL)
            obj.put("date", a.date)
            obj.put("time", a.time)
            obj.put("note", a.note)
            obj.put("createdAt", a.createdAt)
            allocArray.put(obj)
        }
        root.put("goalAllocations", allocArray)

        return root.toString(2)
    }

    // ---------------------------------------------------------------------------------------
    // Helpers parsing + validasi
    // ---------------------------------------------------------------------------------------

    private fun JSONObject.optLongOrNull(key: String): Long? =
        if (!has(key) || isNull(key)) null else getLong(key)

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (!has(key) || isNull(key)) null else getString(key)

    private fun requireValidDate(value: String, where: String) {
        try {
            LocalDate.parse(value)
        } catch (e: Exception) {
            throw InvalidBackupException("$where: tanggal '$value' tidak valid")
        }
    }

    private fun requireValidTime(value: String, where: String) {
        if (value.isBlank()) return
        try {
            LocalTime.parse(value, TIME_FORMAT)
        } catch (e: Exception) {
            throw InvalidBackupException("$where: waktu '$value' tidak valid")
        }
    }

    fun parseJson(jsonString: String): Result<BackupData> {
        return runCatching {
            val root = try {
                JSONObject(jsonString)
            } catch (e: Exception) {
                throw InvalidBackupException("bukan file JSON")
            }
            if (!root.has("transactions") && !root.has("savingsGoals")) {
                throw InvalidBackupException("bukan file backup Tabunganku")
            }
            val version = root.optInt("version", 1)
            val exportedAt = root.optLong("exportedAt", System.currentTimeMillis())
            val initialDaily = root.optLong("initialDailyBalance", 0L)
            val initialSavings = root.optLong("initialSavingsBalance", 0L)
            val allowNegative = root.optBoolean("allowNegativeBalance", false)
            if (initialDaily < 0 || initialSavings < 0) {
                throw InvalidBackupException("saldo awal tidak boleh negatif")
            }

            // Transactions
            val transactions = mutableListOf<TransactionEntity>()
            val txArray = root.optJSONArray("transactions") ?: JSONArray()
            for (i in 0 until txArray.length()) {
                val where = "Transaksi ke-${i + 1}"
                val obj = txArray.getJSONObject(i)
                val typeStr = obj.optString("type", "")
                val type = TransactionType.entries.firstOrNull { it.name == typeStr }
                    ?: throw InvalidBackupException("$where: tipe '$typeStr' tidak dikenal")
                val amount = obj.optLong("amount", 0L)
                if (amount <= 0) throw InvalidBackupException("$where: nominal harus lebih dari 0")
                val date = obj.optString("date", "")
                requireValidDate(date, where)
                val time = obj.optString("time", "")
                requireValidTime(time, where)
                val dailyAmount = obj.optLong("dailyAmount", 0L)
                val savingsAmount = obj.optLong("savingsAmount", 0L)
                if (dailyAmount < 0 || savingsAmount < 0) {
                    throw InvalidBackupException("$where: pembagian saldo tidak boleh negatif")
                }
                if ((dailyAmount > 0 || savingsAmount > 0) && dailyAmount + savingsAmount != amount) {
                    throw InvalidBackupException("$where: pembagian saldo tidak sama dengan nominal")
                }

                transactions.add(
                    TransactionEntity(
                        id = obj.optLong("id", 0L),
                        type = type,
                        amount = amount,
                        categoryId = obj.optLongOrNull("categoryId"),
                        categoryName = obj.optString("categoryName", ""),
                        categoryIcon = obj.optString("categoryIcon", ""),
                        description = obj.optString("description", ""),
                        date = date,
                        time = time,
                        savingsGoalId = obj.optLongOrNull("savingsGoalId"),
                        savingsGoalName = obj.optStringOrNull("savingsGoalName"),
                        dailyAmount = dailyAmount,
                        savingsAmount = savingsAmount,
                        incomeSource = obj.optStringOrNull("incomeSource"),
                        providerName = obj.optStringOrNull("providerName"),
                        isPurchase = obj.optBoolean("isPurchase", type == TransactionType.PURCHASE),
                        actualPurchasePrice = obj.optLongOrNull("actualPurchasePrice"),
                        fundingSource = obj.optStringOrNull("fundingSource"),
                        createdAt = com.example.util.Formatters.parseTimestampFromIsoOrMillis(obj.opt("createdAt")),
                        updatedAt = com.example.util.Formatters.parseTimestampFromIsoOrMillis(obj.opt("updatedAt"))
                    )
                )
            }

            // Goals
            val goals = mutableListOf<SavingsGoalEntity>()
            val goalsArray = root.optJSONArray("savingsGoals") ?: JSONArray()
            for (i in 0 until goalsArray.length()) {
                val where = "Target ke-${i + 1}"
                val obj = goalsArray.getJSONObject(i)
                val name = obj.optString("name", "")
                if (name.isBlank()) throw InvalidBackupException("$where: nama kosong")
                val targetAmount = obj.optLong("targetAmount", 0L)
                if (targetAmount <= 0) throw InvalidBackupException("$where: target harus lebih dari 0")
                goals.add(
                    SavingsGoalEntity(
                        id = obj.optLong("id", 0L),
                        name = name,
                        icon = obj.optString("icon", "🎯"),
                        targetAmount = targetAmount,
                        currentAmount = obj.optLong("currentAmount", 0L),
                        targetDate = obj.optStringOrNull("targetDate"),
                        description = obj.optString("description", ""),
                        isArchived = obj.optBoolean("isArchived", false),
                        isPurchased = obj.optBoolean("isPurchased", false),
                        purchaseDate = obj.optStringOrNull("purchaseDate"),
                        purchasePrice = obj.optLongOrNull("purchasePrice"),
                        originalTargetPrice = obj.optLongOrNull("originalTargetPrice"),
                        fundedFromSavings = obj.optLongOrNull("fundedFromSavings"),
                        fundedFromDaily = obj.optLongOrNull("fundedFromDaily"),
                        totalAmountPaid = obj.optLongOrNull("totalAmountPaid"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }

            // Categories
            val categories = mutableListOf<CategoryEntity>()
            val catArray = root.optJSONArray("categories") ?: JSONArray()
            for (i in 0 until catArray.length()) {
                val obj = catArray.getJSONObject(i)
                val name = obj.optString("name", "")
                if (name.isBlank()) throw InvalidBackupException("Kategori ke-${i + 1}: nama kosong")
                categories.add(
                    CategoryEntity(
                        id = obj.optLong("id", 0L),
                        name = name,
                        icon = obj.optString("icon", "🏷️"),
                        isExpense = obj.optBoolean("isExpense", true),
                        isDefault = obj.optBoolean("isDefault", false)
                    )
                )
            }

            // Budgets
            val budgets = mutableListOf<MonthlyBudgetEntity>()
            val budgetArray = root.optJSONArray("budgets") ?: JSONArray()
            for (i in 0 until budgetArray.length()) {
                val where = "Anggaran ke-${i + 1}"
                val obj = budgetArray.getJSONObject(i)
                val yearMonth = obj.optString("yearMonth", "")
                try {
                    YearMonth.parse(yearMonth)
                } catch (e: Exception) {
                    throw InvalidBackupException("$where: bulan '$yearMonth' tidak valid")
                }
                val budgetAmount = obj.optLong("budgetAmount", 0L)
                if (budgetAmount <= 0) throw InvalidBackupException("$where: nominal harus lebih dari 0")
                budgets.add(MonthlyBudgetEntity(yearMonth = yearMonth, budgetAmount = budgetAmount))
            }

            // Goal allocations (hanya ada di backup versi 2+)
            val allocations: List<GoalAllocationEntity>? = root.optJSONArray("goalAllocations")?.let { arr ->
                val list = mutableListOf<GoalAllocationEntity>()
                for (i in 0 until arr.length()) {
                    val where = "Alokasi target ke-${i + 1}"
                    val obj = arr.getJSONObject(i)
                    val source = obj.optString("source", "")
                    if (source != SOURCE_DAILY && source != SOURCE_SAVINGS) {
                        throw InvalidBackupException("$where: sumber '$source' tidak dikenal")
                    }
                    val date = obj.optString("date", "")
                    requireValidDate(date, where)
                    list.add(
                        GoalAllocationEntity(
                            id = obj.optLong("id", 0L),
                            goalId = obj.optLong("goalId", 0L),
                            amount = obj.optLong("amount", 0L),
                            source = source,
                            transactionId = obj.optLongOrNull("transactionId"),
                            date = date,
                            time = obj.optString("time", ""),
                            note = obj.optString("note", ""),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
                list
            }

            BackupData(
                version = version,
                exportedAt = exportedAt,
                initialDailyBalance = initialDaily,
                initialSavingsBalance = initialSavings,
                allowNegativeBalance = allowNegative,
                transactions = transactions,
                savingsGoals = goals,
                categories = categories,
                budgets = budgets,
                goalAllocations = allocations
            )
        }
    }
}
