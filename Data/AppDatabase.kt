package com.student.budgettracker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.student.budgettracker.data.dao.CategoryDao
import com.student.budgettracker.data.dao.ExpenseDao
import com.student.budgettracker.data.dao.UserDao
import com.student.budgettracker.data.entity.Category
import com.student.budgettracker.data.entity.Expense
import com.student.budgettracker.data.entity.User
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [User::class, Category::class, Expense::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun categoryDao(): CategoryDao
    abstract fun expenseDao(): ExpenseDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "budget_tracker_database"
                )
                .addCallback(DatabaseCallback())
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                CoroutineScope(Dispatchers.IO).launch {
                    populateDefaultCategories(database.categoryDao())
                }
            }
        }

        private suspend fun populateDefaultCategories(categoryDao: CategoryDao) {
            val defaultCategories = listOf(
                Category(name = "Groceries", color = "#4CAF50", isDefault = true),
                Category(name = "Entertainment", color = "#9C27B0", isDefault = true),
                Category(name = "Transport", color = "#2196F3", isDefault = true),
                Category(name = "Utilities", color = "#FF9800", isDefault = true),
                Category(name = "Healthcare", color = "#F44336", isDefault = true),
                Category(name = "Dining", color = "#E91E63", isDefault = true),
                Category(name = "Shopping", color = "#00BCD4", isDefault = true)
            )
            defaultCategories.forEach { categoryDao.insert(it) }
        }
    }
}