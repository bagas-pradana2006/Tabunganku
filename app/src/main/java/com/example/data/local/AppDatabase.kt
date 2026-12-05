package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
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
        MonthlyBudgetEntity::class,
        GoalAllocationEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao
    abstract fun goalAllocationDao(): GoalAllocationDao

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
                    // Tidak ada fallbackToDestructiveMigration: setiap kenaikan versi WAJIB punya Migration,
                    // supaya data di HP tidak pernah terhapus diam-diam.
                    .addMigrations(MIGRATION_2_3)
                    .addCallback(DatabaseCallback(scope))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        /**
         * v2 -> v3
         * 1. Tabel baru goal_allocations (sumber kebenaran progres target).
         * 2. Transaksi Menabung/Ambil Tabungan yang tertaut ke target dijadikan alokasi bertaut.
         * 3. Sisa progres lama (hasil "Tambah Dana" tanpa transaksi) dijadikan satu alokasi
         *    "Progres sebelum pembaruan", sehingga total progres setiap target TIDAK berubah.
         * 4. Mengisi categoryId transaksi lama berdasarkan nama + jenis kategori.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `goal_allocations` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`goalId` INTEGER NOT NULL, " +
                        "`amount` INTEGER NOT NULL, " +
                        "`source` TEXT NOT NULL, " +
                        "`transactionId` INTEGER, " +
                        "`date` TEXT NOT NULL, " +
                        "`time` TEXT NOT NULL, " +
                        "`note` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_allocations_goalId` ON `goal_allocations` (`goalId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_allocations_transactionId` ON `goal_allocations` (`transactionId`)")

                // (2) Alokasi dari transaksi Menabung / Ambil Tabungan yang tertaut target
                db.execSQL(
                    "INSERT INTO goal_allocations (goalId, amount, source, transactionId, date, time, note, createdAt) " +
                        "SELECT t.savingsGoalId, " +
                        "CASE WHEN t.type = 'SAVE' THEN t.amount ELSE -t.amount END, " +
                        "'SAVINGS', t.id, t.date, t.time, '', t.createdAt " +
                        "FROM transactions t INNER JOIN savings_goals g ON g.id = t.savingsGoalId " +
                        "WHERE t.type IN ('SAVE', 'WITHDRAW')"
                )

                // (3) Sisa progres lama agar total progres tetap sama persis
                db.execSQL(
                    "INSERT INTO goal_allocations (goalId, amount, source, transactionId, date, time, note, createdAt) " +
                        "SELECT g.id, " +
                        "g.currentAmount - COALESCE((SELECT SUM(a.amount) FROM goal_allocations a WHERE a.goalId = g.id), 0), " +
                        "'SAVINGS', NULL, date(g.createdAt / 1000, 'unixepoch', 'localtime'), '', " +
                        "'Progres sebelum pembaruan aplikasi', g.createdAt " +
                        "FROM savings_goals g " +
                        "WHERE g.currentAmount - COALESCE((SELECT SUM(a.amount) FROM goal_allocations a WHERE a.goalId = g.id), 0) != 0"
                )

                // (4) categoryId berdasarkan nama + jenis (pengeluaran vs pemasukan)
                db.execSQL(
                    "UPDATE transactions SET categoryId = (" +
                        "SELECT c.id FROM categories c " +
                        "WHERE c.name = transactions.categoryName " +
                        "AND c.isExpense = (CASE WHEN transactions.type = 'EXPENSE' THEN 1 ELSE 0 END) " +
                        "LIMIT 1) " +
                        "WHERE categoryId IS NULL AND type IN ('EXPENSE', 'INCOME')"
                )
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
