package com.student.budgettracker.repository

import androidx.lifecycle.LiveData
import com.student.budgettracker.data.dao.CategoryDao
import com.student.budgettracker.data.dao.ExpenseDao
import com.student.budgettracker.data.dao.UserDao
import com.student.budgettracker.data.entity.Category
import com.student.budgettracker.data.entity.Expense
import com.student.budgettracker.data.entity.User

class BudgetRepository(
    private val userDao: UserDao,
    private val categoryDao: CategoryDao,
    private val expenseDao: ExpenseDao
) {
    // User operations
    suspend fun registerUser(user: User): Long = userDao.insert(user)
    suspend fun login(username: String, password: String): User? = userDao.login(username, password)
    fun getUser(userId: Long): LiveData<User> = userDao.getUserById(userId)
    suspend fun updateUser(user: User) = userDao.update(user)
    suspend fun usernameExists(username: String): Boolean = userDao.usernameExists(username)

    // Category operations
    suspend fun addCategory(category: Category): Long = categoryDao.insert(category)
    fun getAllCategories(): LiveData<List<Category>> = categoryDao.getAllCategories()
    suspend fun deleteCategory(category: Category) = categoryDao.delete(category)

    // Expense operations
    suspend fun addExpense(expense: Expense): Long = expenseDao.insert(expense)
    fun getExpensesBetweenDates(startDate: Long, endDate: Long): LiveData<List<Expense>> = 
        expenseDao.getExpensesBetweenDates(startDate, endDate)
    fun getTotalByCategory(categoryId: Long, startDate: Long, endDate: Long): LiveData<Double?> = 
        expenseDao.getTotalByCategory(categoryId, startDate, endDate)
    suspend fun deleteExpense(expense: Expense) = expenseDao.delete(expense)
    suspend fun getExpenseById(expenseId: Long): Expense? = expenseDao.getExpenseById(expenseId)
}