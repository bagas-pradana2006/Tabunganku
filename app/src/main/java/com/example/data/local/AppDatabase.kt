package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        TransactionEntity::class,
        SavingsGoalEntity::class,
        CategoryEntity::class,
        MonthlyBudgetEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tabunganku_db"
                )
                    .fallbackToDestructiveMigration()
                    .addCallback(DatabaseCallback(scope))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        val DEFAULT_EXPENSE_CATEGORIES = listOf(
            CategoryEntity(name = "Makanan", icon = "🍜", isExpense = true, isDefault = true),
            CategoryEntity(name = "Belanja", icon = "🛒", isExpense = true, isDefault = true),
            CategoryEntity(name = "Transportasi", icon = "🚌", isExpense = true, isDefault = true),
            CategoryEntity(name = "Hiburan", icon = "🎮", isExpense = true, isDefault = true),
            CategoryEntity(name = "Kebutuhan", icon = "🏠", isExpense = true, isDefault = true),
            CategoryEntity(name = "Pendidikan", icon = "🎓", isExpense = true, isDefault = true),
            CategoryEntity(name = "Teknologi", icon = "💻", isExpense = true, isDefault = true),
            CategoryEntity(name = "Kesehatan", icon = "💊", isExpense = true, isDefault = true),
            CategoryEntity(name = "Hadiah", icon = "🎁", isExpense = true, isDefault = true),
            CategoryEntity(name = "Tagihan", icon = "💳", isExpense = true, isDefault = true),
            CategoryEntity(name = "Lainnya", icon = "📦", isExpense = true, isDefault = true)
        )

        val DEFAULT_INCOME_CATEGORIES = listOf(
            CategoryEntity(name = "Uang Mingguan", icon = "💰", isExpense = false, isDefault = true),
            CategoryEntity(name = "Gaji", icon = "💼", isExpense = false, isDefault = true),
            CategoryEntity(name = "Freelance", icon = "🧑‍💻", isExpense = false, isDefault = true),
            CategoryEntity(name = "Hadiah", icon = "🎁", isExpense = false, isDefault = true),
            CategoryEntity(name = "Lainnya", icon = "📦", isExpense = false, isDefault = true)
        )

        private class DatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        database.categoryDao().insertCategories(DEFAULT_EXPENSE_CATEGORIES + DEFAULT_INCOME_CATEGORIES)
                    }
                }
            }
        }
    }
}
