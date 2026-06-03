package com.student.budgettracker.firebase

data class FirebaseUser(
    val uid: String = "",
    val username: String = "",
    val email: String = "",
    val minMonthlyGoal: Double = 0.0,
    val maxMonthlyGoal: Double = 5000.0,
    val createdAt: Long = System.currentTimeMillis()
)