package com.student.budgettracker.ui.custom

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

class GoalProgressView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E0E0E0")
        style = Paint.Style.FILL
    }

    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4CAF50")
        style = Paint.Style.FILL
    }

    private val overBudgetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F44336")
        style = Paint.Style.FILL
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 40f
        textAlign = Paint.Align.CENTER
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = 30f
        textAlign = Paint.Align.CENTER
    }

    var minGoal: Double = 0.0
    var maxGoal: Double = 5000.0
    var currentSpending: Double = 0.0
    var categoryName: String = "Category"

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val width = width.toFloat()
        val height = height.toFloat()
        val cornerRadius = 20f

        // Draw background
        val rect = RectF(0f, 0f, width, height)
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, backgroundPaint)

        // Calculate progress
        val progress = if (maxGoal > 0) {
            min(currentSpending / maxGoal, 1.0)
        } else 0.0

        val progressWidth = (width * progress).toFloat()

        // Choose color based on progress
        val paint = when {
            currentSpending > maxGoal -> overBudgetPaint
            currentSpending < minGoal -> Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FFC107") // Yellow - under budget
                style = Paint.Style.FILL
            }
            else -> progressPaint // Green - within range
        }

        // Draw progress
        if (progressWidth > 0) {
            val progressRect = RectF(0f, 0f, progressWidth, height)
            canvas.drawRoundRect(progressRect, cornerRadius, cornerRadius, paint)
        }

        // Draw text
        val centerY = height / 2 + textPaint.textSize / 3
        canvas.drawText(
            "$categoryName: ${String.format("%.2f", currentSpending)} / ${String.format("%.2f", maxGoal)}",
            width / 2,
            centerY,
            textPaint
        )

        // Draw labels below
        canvas.drawText(
            "Min: ${String.format("%.2f", minGoal)}",
            width * 0.25f,
            height + 40f,
            labelPaint
        )
        canvas.drawText(
            "Max: ${String.format("%.2f", maxGoal)}",
            width * 0.75f,
            height + 40f,
            labelPaint
        )
    }

    fun updateValues(min: Double, max: Double, current: Double, name: String) {
        minGoal = min
        maxGoal = max
        currentSpending = current
        categoryName = name
        invalidate()
    }
}