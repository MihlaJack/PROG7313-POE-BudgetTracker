package com.student.budgettracker.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val username: String,
    val password: String, // In production, hash this!
    val minMonthlyGoal: Double = 0.0,
    val maxMonthlyGoal: Double = 5000.0
)