package com.student.budgettracker.data.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.student.budgettracker.data.entity.Expense

@Dao
interface ExpenseDao {
    @Insert
    suspend fun insert(expense: Expense): Long

    @Query("""
        SELECT * FROM expenses 
        WHERE date BETWEEN :startDate AND :endDate 
        ORDER BY date DESC, startTime DESC
    """)
    fun getExpensesBetweenDates(startDate: Long, endDate: Long): LiveData<List<Expense>>

    @Query("""
        SELECT SUM(amount) FROM expenses 
        WHERE categoryId = :categoryId 
        AND date BETWEEN :startDate AND :endDate
    """)
    fun getTotalByCategory(categoryId: Long, startDate: Long, endDate: Long): LiveData<Double?>

    @Delete
    suspend fun delete(expense: Expense)

    @Query("SELECT * FROM expenses WHERE id = :expenseId")
    suspend fun getExpenseById(expenseId: Long): Expense?
}