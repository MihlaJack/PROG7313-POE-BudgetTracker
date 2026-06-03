package com.student.budgettracker.features

import com.student.budgettracker.data.entity.Expense
import java.util.Calendar

class SpendingInsights {
    
    data class Insight(
        val title: String,
        val message: String,
        val type: InsightType
    )

    enum class InsightType {
        WARNING, TIP, ACHIEVEMENT, TREND
    }

    fun generateInsights(expenses: List<<Expense>, minGoal: Double, maxGoal: Double): List<<Insight> {
        val insights = mutableListOf<<Insight>()
        
        if (expenses.isEmpty()) return insights

        val totalSpending = expenses.sumOf { it.amount }
        val avgDaily = totalSpending / 30 // Approximate

        // Goal insights
        when {
            totalSpending > maxGoal -> {
                insights.add(Insight(
                    "Over Budget!",
                    "You've exceeded your maximum goal by ${String.format("%.2f", totalSpending - maxGoal)}",
                    InsightType.WARNING
                ))
            }
            totalSpending < minGoal -> {
                insights.add(Insight(
                    "Under Budget",
                    "You're ${String.format("%.2f", minGoal - totalSpending)} under your minimum goal",
                    InsightType.ACHIEVEMENT
                ))
            }
            else -> {
                insights.add(Insight(
                    "On Track",
                    "You're within your budget goals. Great job!",
                    InsightType.ACHIEVEMENT
                ))
            }
        }

        // Weekend spending pattern
        val weekendSpending = expenses.filter { expense ->
            val cal = Calendar.getInstance()
            cal.timeInMillis = expense.date
            val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
            dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY
        }.sumOf { it.amount }

        if (weekendSpending > totalSpending * 0.4) {
            insights.add(Insight(
                "Weekend Spender",
                "You spend ${String.format("%.1f", (weekendSpending/totalSpending)*100)}% on weekends",
                InsightType.TREND
            ))
        }

        // Highest category
        val categoryTotals = expenses.groupBy { it.categoryId }
            .mapValues { it.value.sumOf { e -> e.amount } }
        
        val highestCategory = categoryTotals.maxByOrNull { it.value }
        highestCategory?.let { (catId, amount) ->
            insights.add(Insight(
                "Top Category",
                "Your highest spending category accounts for ${String.format("%.1f", (amount/totalSpending)*100)}% of expenses",
                InsightType.TIP
            ))
        }

        return insights
    }
}