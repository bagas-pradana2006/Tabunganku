package com.example.data.export

import com.example.data.model.*
import org.json.JSONArray
import org.json.JSONObject

data class BackupData(
    val version: Int,
    val exportedAt: Long,
    val initialDailyBalance: Long,
    val initialSavingsBalance: Long,
    val allowNegativeBalance: Boolean,
    val transactions: List<TransactionEntity>,
    val savingsGoals: List<SavingsGoalEntity>,
    val categories: List<CategoryEntity>,
    val budgets: List<MonthlyBudgetEntity>
)

object DataBackupManager {
    fun exportToJson(
        transactions: List<TransactionEntity>,
        goals: List<SavingsGoalEntity>,
        categories: List<CategoryEntity>,
        budgets: List<MonthlyBudgetEntity>,
        initialDailyBalance: Long,
        initialSavingsBalance: Long,
        allowNegativeBalance: Boolean
    ): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("initialDailyBalance", initialDailyBalance)
        root.put("initialSavingsBalance", initialSavingsBalance)
        root.put("allowNegativeBalance", allowNegativeBalance)

        // Transactions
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
            obj.put("createdAt", tx.createdAt)
            obj.put("updatedAt", tx.updatedAt)
            txArray.put(obj)
        }
        root.put("transactions", txArray)

        // Savings Goals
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

        return root.toString(2)
    }

    fun parseJson(jsonString: String): Result<BackupData> {
        return runCatching {
            val root = JSONObject(jsonString)
            val version = root.optInt("version", 1)
            val exportedAt = root.optLong("exportedAt", System.currentTimeMillis())
            val initialDaily = root.optLong("initialDailyBalance", 0L)
            val initialSavings = root.optLong("initialSavingsBalance", 0L)
            val allowNegative = root.optBoolean("allowNegativeBalance", false)

            // Transactions
            val transactions = mutableListOf<TransactionEntity>()
            val txArray = root.optJSONArray("transactions") ?: JSONArray()
            for (i in 0 until txArray.length()) {
                val obj = txArray.getJSONObject(i)
                val typeStr = obj.getString("type")
                val type = try {
                    TransactionType.valueOf(typeStr)
                } catch (e: Exception) {
                    TransactionType.EXPENSE
                }
                transactions.add(
                    TransactionEntity(
                        id = obj.optLong("id", 0L),
                        type = type,
                        amount = obj.getLong("amount"),
                        categoryId = if (obj.isNull("categoryId")) null else obj.optLong("categoryId"),
                        categoryName = obj.optString("categoryName", ""),
                        categoryIcon = obj.optString("categoryIcon", ""),
                        description = obj.optString("description", ""),
                        date = obj.getString("date"),
                        time = obj.optString("time", ""),
                        savingsGoalId = if (obj.isNull("savingsGoalId")) null else obj.optLong("savingsGoalId"),
                        savingsGoalName = if (obj.isNull("savingsGoalName")) null else obj.optString("savingsGoalName"),
                        createdAt = com.example.util.Formatters.parseTimestampFromIsoOrMillis(obj.opt("createdAt")),
                        updatedAt = com.example.util.Formatters.parseTimestampFromIsoOrMillis(obj.opt("updatedAt"))
                    )
                )
            }

            // Goals
            val goals = mutableListOf<SavingsGoalEntity>()
            val goalsArray = root.optJSONArray("savingsGoals") ?: JSONArray()
            for (i in 0 until goalsArray.length()) {
                val obj = goalsArray.getJSONObject(i)
                goals.add(
                    SavingsGoalEntity(
                        id = obj.optLong("id", 0L),
                        name = obj.getString("name"),
                        icon = obj.optString("icon", "🎯"),
                        targetAmount = obj.getLong("targetAmount"),
                        currentAmount = obj.optLong("currentAmount", 0L),
                        targetDate = if (obj.isNull("targetDate")) null else obj.optString("targetDate"),
                        description = obj.optString("description", ""),
                        isArchived = obj.optBoolean("isArchived", false),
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
                categories.add(
                    CategoryEntity(
                        id = obj.optLong("id", 0L),
                        name = obj.getString("name"),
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
                val obj = budgetArray.getJSONObject(i)
                budgets.add(
                    MonthlyBudgetEntity(
                        yearMonth = obj.getString("yearMonth"),
                        budgetAmount = obj.getLong("budgetAmount")
                    )
                )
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
                budgets = budgets
            )
        }
    }
}
