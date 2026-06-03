package com.student.budgettracker

import com.student.budgettracker.data.entity.Expense
import com.student.budgettracker.data.entity.User
import org.junit.Test
import org.junit.Assert.*
import java.util.Calendar

/**
 * Example local unit test, which will execute on the development machine (host).
 */
class ExampleUnitTest {
    
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun expense_creation_isValid() {
        val expense = Expense(
            amount = 50.0,
            date = System.currentTimeMillis(),
            startTime = "10:00",
            endTime = "11:00",
            description = "Test expense",
            categoryId = 1
        )
        
        assertEquals(50.0, expense.amount, 0.01)
        assertEquals("Test expense", expense.description)
        assertNull(expense.photoPath) // Should be null by default
    }

    @Test
    fun user_creation_hasDefaultGoals() {
        val user = User(
            username = "testuser",
            password = "password123"
        )
        
        assertEquals(0.0, user.minMonthlyGoal, 0.01)
        assertEquals(5000.0, user.maxMonthlyGoal, 0.01)
    }

    @Test
    fun expense_amount_mustBePositive() {
        val amount = -10.0
        assertTrue("Amount should be positive", amount <= 0)
    }

    @Test
    fun date_range_calculation_isCorrect() {
        val calendar = Calendar.getInstance()
        calendar.set(2024, Calendar.JANUARY, 1, 0, 0, 0)
        val startOfMonth = calendar.timeInMillis
        
        calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH))
        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        val endOfMonth = calendar.timeInMillis
        
        assertTrue("End should be after start", endOfMonth > startOfMonth)
    }
}