package com.student.budgettracker.firebase

import com.student.budgettracker.data.entity.Expense
import java.util.Date

data class FirebaseExpense(
    val id: String = "",
    val userId: String = "",
    val amount: Double = 0.0,
    val date: Long = System.currentTimeMillis(),
    val startTime: String = "",
    val endTime: String = "",
    val description: String = "",
    val categoryId: Long = 0,
    val categoryName: String = "",
    val photoUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toLocalExpense(): Expense {
        return Expense(
            id = 0, // Room will auto-generate
            amount = amount,
            date = date,
            startTime = startTime,
            endTime = endTime,
            description = description,
            categoryId = categoryId,
            photoPath = photoUrl
        )
    }

    companion object {
        fun fromLocalExpense(expense: Expense, userId: String, categoryName: String): FirebaseExpense {
            return FirebaseExpense(
                id = expense.id.toString(),
                userId = userId,
                amount = expense.amount,
                date = expense.date,
                startTime = expense.startTime,
                endTime = expense.endTime,
                description = expense.description,
                categoryId = expense.categoryId,
                categoryName = categoryName,
                photoUrl = expense.photoPath,
                createdAt = expense.createdAt
            )
        }
    }
}