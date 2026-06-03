package com.student.budgettracker

import com.student.budgettracker.data.entity.Expense
import com.student.budgettracker.features.SpendingInsights
import org.junit.Test
import org.junit.Assert.*

class InsightsUnitTest {

    private val insights = SpendingInsights()

    @Test
    fun emptyExpenses_returnsEmptyInsights() {
        val result = insights.generateInsights(emptyList(), 0.0, 5000.0)
        assertTrue(result.isEmpty())
    }

    @Test
    fun overMaxGoal_returnsWarning() {
        val expenses = listOf(
            Expense(amount = 6000.0, date = System.currentTimeMillis(), 
                   startTime = "10:00", endTime = "11:00", 
                   description = "Test", categoryId = 1)
        )
        val result = insights.generateInsights(expenses, 0.0, 5000.0)
        assertTrue(result.any { it.type == SpendingInsights.InsightType.WARNING })
    }

    @Test
    fun underMinGoal_returnsAchievement() {
        val expenses = listOf(
            Expense(amount = 500.0, date = System.currentTimeMillis(),
                   startTime = "10:00", endTime = "11:00",
                   description = "Test", categoryId = 1)
        )
        val result = insights.generateInsights(expenses, 1000.0, 5000.0)
        assertTrue(result.any { it.type == SpendingInsights.InsightType.ACHIEVEMENT })
    }

    @Test
    fun withinGoals_returnsOnTrack() {
        val expenses = listOf(
            Expense(amount = 2500.0, date = System.currentTimeMillis(),
                   startTime = "10:00", endTime = "11:00",
                   description = "Test", categoryId = 1)
        )
        val result = insights.generateInsights(expenses, 1000.0, 5000.0)
        assertTrue(result.any { it.title == "On Track" })
    }
}