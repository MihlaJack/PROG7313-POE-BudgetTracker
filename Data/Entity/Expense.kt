package com.student.budgettracker.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import java.util.Date

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class Expense(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Double,
    val date: Long, // Store as timestamp
    val startTime: String, // Format: "HH:mm"
    val endTime: String,   // Format: "HH:mm"
    val description: String,
    val categoryId: Long,
    val photoPath: String? = null, // Nullable - optional photo
    val createdAt: Long = System.currentTimeMillis()
)