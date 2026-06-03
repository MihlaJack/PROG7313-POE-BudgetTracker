package com.student.budgettracker.firebase

import com.student.budgettracker.data.entity.Category

data class FirebaseCategory(
    val id: String = "",
    val userId: String = "",
    val name: String = "",
    val color: String = "#4CAF50",
    val isDefault: Boolean = false
) {
    fun toLocalCategory(): Category {
        return Category(
            id = id.toLongOrNull() ?: 0,
            name = name,
            color = color,
            isDefault = isDefault
        )
    }

    companion object {
        fun fromLocalCategory(category: Category, userId: String): FirebaseCategory {
            return FirebaseCategory(
                id = category.id.toString(),
                userId = userId,
                name = category.name,
                color = category.color,
                isDefault = category.isDefault
            )
        }
    }
}
