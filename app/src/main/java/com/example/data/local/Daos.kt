package com.example.data.local

import androidx.room.*
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC, time DESC, id DESC")
    fun getAllTransactionsFlow(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY date DESC, time DESC, id DESC")
    suspend fun getAllTransactions(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getTransactionById(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE date LIKE :yearMonth || '%' ORDER BY date DESC, time DESC")
    fun getTransactionsByMonthFlow(yearMonth: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE date = :today ORDER BY time DESC, id DESC")
    fun getTransactionsTodayFlow(today: String): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long)

    @Query("DELETE FROM transactions")
    suspend fun clearAll()

    // Kategori dicocokkan lewat ID; transaksi lama tanpa ID dicocokkan lewat nama + jenis transaksi,
    // supaya "Hadiah"/"Lainnya" pengeluaran tidak tertukar dengan "Hadiah"/"Lainnya" pemasukan.
    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :categoryId OR (categoryId IS NULL AND categoryName = :categoryName AND type = :txType)")
    suspend fun countTransactionsByCategory(categoryId: Long, categoryName: String, txType: String): Int

    @Query("UPDATE transactions SET categoryId = :newCategoryId, categoryName = :newCategoryName, categoryIcon = :newCategoryIcon WHERE categoryId = :oldCategoryId OR (categoryId IS NULL AND categoryName = :oldCategoryName AND type = :txType)")
    suspend fun reassignCategory(
        oldCategoryId: Long,
        oldCategoryName: String,
        txType: String,
        newCategoryId: Long?,
        newCategoryName: String,
        newCategoryIcon: String
    )

    @Query("SELECT id FROM transactions WHERE type = :txType AND amount = :amount AND date = :date AND time = :time AND createdAt = :createdAt AND description = :description LIMIT 1")
    suspend fun findDuplicateId(txType: String, amount: Long, date: String, time: String, createdAt: Long, description: String): Long?
}

@Dao
interface GoalAllocationDao {
    @Query("SELECT * FROM goal_allocations ORDER BY date DESC, time DESC, id DESC")
    fun getAllAllocationsFlow(): Flow<List<GoalAllocationEntity>>

    @Query("SELECT * FROM goal_allocations")
    suspend fun getAllAllocations(): List<GoalAllocationEntity>

    @Query("SELECT * FROM goal_allocations WHERE goalId = :goalId ORDER BY date DESC, time DESC, id DESC")
    fun getAllocationsForGoalFlow(goalId: Long): Flow<List<GoalAllocationEntity>>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM goal_allocations WHERE goalId = :goalId")
    suspend fun sumForGoal(goalId: Long): Long

    @Query("SELECT COUNT(*) FROM goal_allocations WHERE goalId = :goalId AND amount = :amount AND createdAt = :createdAt")
    suspend fun countDuplicates(goalId: Long, amount: Long, createdAt: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllocation(allocation: GoalAllocationEntity): Long

    @Delete
    suspend fun deleteAllocation(allocation: GoalAllocationEntity)

    @Query("DELETE FROM goal_allocations WHERE transactionId = :transactionId")
    suspend fun deleteByTransactionId(transactionId: Long)

    @Query("DELETE FROM goal_allocations WHERE goalId = :goalId")
    suspend fun deleteByGoalId(goalId: Long)

    @Query("DELETE FROM goal_allocations")
    suspend fun clearAll()
}

@Dao
interface SavingsGoalDao {
    @Query("SELECT * FROM savings_goals WHERE isArchived = 0 ORDER BY id ASC")
    fun getActiveGoalsFlow(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals ORDER BY isArchived ASC, id ASC")
    fun getAllGoalsFlow(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals")
    suspend fun getAllGoals(): List<SavingsGoalEntity>

    @Query("SELECT * FROM savings_goals WHERE id = :id")
    suspend fun getGoalById(id: Long): SavingsGoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: SavingsGoalEntity): Long

    @Update
    suspend fun updateGoal(goal: SavingsGoalEntity)

    @Delete
    suspend fun deleteGoal(goal: SavingsGoalEntity)

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteGoalById(id: Long)

    @Query("UPDATE savings_goals SET currentAmount = :amount, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setCurrentAmount(id: Long, amount: Long, updatedAt: Long)

    @Query("SELECT id FROM savings_goals WHERE name = :name AND createdAt = :createdAt LIMIT 1")
    suspend fun findIdByNameAndCreatedAt(name: String, createdAt: Long): Long?

    @Query("DELETE FROM savings_goals")
    suspend fun clearAll()
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY isDefault DESC, id ASC")
    fun getAllCategoriesFlow(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories")
    suspend fun getAllCategories(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE isExpense = :isExpense ORDER BY id ASC")
    fun getCategoriesByTypeFlow(isExpense: Boolean): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE name = :name AND isExpense = :isExpense LIMIT 1")
    suspend fun findByName(name: String, isExpense: Boolean): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Delete
    suspend fun deleteCategory(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: Long)

    @Query("DELETE FROM categories")
    suspend fun clearAll()
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM monthly_budgets WHERE yearMonth = :yearMonth")
    fun getBudgetForMonthFlow(yearMonth: String): Flow<MonthlyBudgetEntity?>

    @Query("SELECT * FROM monthly_budgets WHERE yearMonth = :yearMonth")
    suspend fun getBudgetForMonth(yearMonth: String): MonthlyBudgetEntity?

    @Query("SELECT * FROM monthly_budgets")
    suspend fun getAllBudgets(): List<MonthlyBudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setBudget(budget: MonthlyBudgetEntity)

    @Query("DELETE FROM monthly_budgets WHERE yearMonth = :yearMonth")
    suspend fun deleteBudget(yearMonth: String)

    @Query("DELETE FROM monthly_budgets")
    suspend fun clearAll()
}
