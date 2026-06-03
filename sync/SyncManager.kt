package com.student.budgettracker.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.student.budgettracker.data.AppDatabase
import com.student.budgettracker.data.entity.Category
import com.student.budgettracker.data.entity.Expense
import com.student.budgettracker.firebase.FirebaseCategory
import com.student.budgettracker.firebase.FirebaseExpense
import com.student.budgettracker.firebase.FirebaseRepository
import com.student.budgettracker.repository.BudgetRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SyncManager(context: Context) {
    
    private val firebaseRepo = FirebaseRepository()
    private val localDb = AppDatabase.getDatabase(context)
    private val localRepo = BudgetRepository(
        localDb.userDao(),
        localDb.categoryDao(),
        localDb.expenseDao()
    )

    private val connectivityManager = 
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    fun isOnline(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    // ==================== SYNC TO CLOUD ====================
    
    suspend fun syncExpenseToCloud(expense: Expense, categoryName: String) {
        if (!isOnline()) return
        
        val userId = firebaseRepo.currentUserId ?: return
        
        val firebaseExpense = FirebaseExpense.fromLocalExpense(expense, userId, categoryName)
        firebaseRepo.syncExpenseToCloud(firebaseExpense)
    }

    suspend fun syncCategoryToCloud(category: Category) {
        if (!isOnline()) return
        
        val userId = firebaseRepo.currentUserId ?: return
        
        val firebaseCategory = FirebaseCategory.fromLocalCategory(category, userId)
        firebaseRepo.syncCategoryToCloud(firebaseCategory)
    }

    // ==================== SYNC FROM CLOUD ====================
    
    suspend fun syncFromCloud(): SyncResult {
        if (!isOnline()) {
            return SyncResult.Error("No internet connection")
        }

        return try {
            // Get categories from cloud
            val categoriesResult = firebaseRepo.getCategoriesFromCloud()
            if (categoriesResult.isSuccess) {
                val cloudCategories = categoriesResult.getOrThrow()
                // Merge with local (cloud wins if conflict)
                cloudCategories.forEach { firebaseCategory ->
                    val localCategory = firebaseCategory.toLocalCategory()
                    localRepo.addCategory(localCategory)
                }
            }

            // Get expenses from cloud
            val expensesResult = firebaseRepo.getExpensesFromCloud()
            if (expensesResult.isSuccess) {
                val cloudExpenses = expensesResult.getOrThrow()
                cloudExpenses.forEach { firebaseExpense ->
                    // Check if already exists locally
                    val existing = localRepo.getExpenseById(firebaseExpense.id.toLongOrNull() ?: 0)
                    if (existing == null) {
                        val localExpense = firebaseExpense.toLocalExpense()
                        localRepo.addExpense(localExpense)
                    }
                }
            }

            SyncResult.Success
        } catch (e: Exception) {
            SyncResult.Error(e.message ?: "Sync failed")
        }
    }

    // ==================== FULL SYNC ====================
    
    suspend fun performFullSync() {
        if (!isOnline()) return
        
        // Push local data to cloud
        val localCategories = localRepo.getAllCategories().value ?: emptyList()
        localCategories.forEach { category ->
            syncCategoryToCloud(category)
        }

        // Pull from cloud
        syncFromCloud()
    }

    sealed class SyncResult {
        object Success : SyncResult()
        data class Error(val message: String) : SyncResult()
    }
}