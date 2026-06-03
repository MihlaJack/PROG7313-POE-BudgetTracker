package com.student.budgettracker

import com.student.budgettracker.firebase.FirebaseCategory
import com.student.budgettracker.firebase.FirebaseExpense
import com.student.budgettracker.firebase.FirebaseUser
import org.junit.Test
import org.junit.Assert.*

class FirebaseUnitTest {

    @Test
    fun firebaseUser_defaultGoals_areCorrect() {
        val user = FirebaseUser()
        assertEquals(0.0, user.minMonthlyGoal, 0.01)
        assertEquals(5000.0, user.maxMonthlyGoal, 0.01)
    }

    @Test
    fun firebaseExpense_defaultValues_areCorrect() {
        val expense = FirebaseExpense()
        assertEquals(0.0, expense.amount, 0.01)
        assertEquals("", expense.description)
        assertNull(expense.photoUrl)
    }

    @Test
    fun firebaseCategory_defaultColor_isGreen() {
        val category = FirebaseCategory()
        assertEquals("#4CAF50", category.color)
    }

    @Test
    fun firebaseExpense_toLocalExpense_mapsCorrectly() {
        val firebaseExpense = FirebaseExpense(
            id = "123",
            amount = 100.0,
            date = 1609459200000, // Jan 1, 2021
            startTime = "10:00",
            endTime = "11:00",
            description = "Test",
            categoryId = 1,
            photoUrl = "http://example.com/photo.jpg"
        )

        val local = firebaseExpense.toLocalExpense()
        assertEquals(100.0, local.amount, 0.01)
        assertEquals("Test", local.description)
        assertEquals("http://example.com/photo.jpg", local.photoPath)
    }

    @Test
    fun firebaseCategory_toLocalCategory_mapsCorrectly() {
        val firebaseCategory = FirebaseCategory(
            id = "5",
            name = "Food",
            color = "#FF0000"
        )

        val local = firebaseCategory.toLocalCategory()
        assertEquals(5, local.id)
        assertEquals("Food", local.name)
        assertEquals("#FF0000", local.color)
    }
}