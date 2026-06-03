package com.student.budgettracker.ui.fragments

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.utils.ColorTemplate
import com.student.budgettracker.databinding.FragmentGraphBinding
import com.student.budgettracker.viewmodel.BudgetViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import kotlin.collections.ArrayList

class GraphFragment : Fragment() {
    
    private var _binding: FragmentGraphBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: BudgetViewModel
    private val currencyFormatter = NumberFormat.getCurrencyInstance(Locale("en", "ZA"))
    private val dateFormat = SimpleDateFormat("dd MMM", Locale.getDefault())

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGraphBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel = ViewModelProvider(
            requireActivity(),
            ViewModelProvider.AndroidViewModelFactory.getInstance(requireActivity().application)
        )[BudgetViewModel::class.java]

        setupPeriodSpinner()
        setupCharts()
        observeData()
    }

    private fun setupPeriodSpinner() {
        val periods = listOf("Last 7 Days", "Last 30 Days", "This Month", "Last Month", "Custom")
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, periods)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerPeriod.adapter = adapter

        binding.spinnerPeriod.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<<*>?, view: View?, position: Int, id: Long) {
                loadDataForPeriod(position)
            }
            override fun onNothingSelected(parent: AdapterView<<*>?) {}
        }
    }

    private fun setupCharts() {
        // Setup Bar Chart (Category spending)
        binding.barChart.apply {
            description.isEnabled = false
            setDrawValueAboveBar(true)
            setFitBars(true)
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.granularity = 1f
            axisRight.isEnabled = false
            legend.isEnabled = true
        }

        // Setup Line Chart (Daily spending with goals)
        binding.lineChart.apply {
            description.isEnabled = false
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            axisRight.isEnabled = false
            legend.isEnabled = true
        }
    }

    private fun loadDataForPeriod(periodIndex: Int) {
        val calendar = Calendar.getInstance()
        val endDate = calendar.timeInMillis
        
        val startDate = when (periodIndex) {
            0 -> { // Last 7 days
                calendar.add(Calendar.DAY_OF_YEAR, -7)
                calendar.timeInMillis
            }
            1 -> { // Last 30 days
                calendar.add(Calendar.DAY_OF_YEAR, -30)
                calendar.timeInMillis
            }
            2 -> { // This month
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.timeInMillis
            }
            3 -> { // Last month
                calendar.add(Calendar.MONTH, -1)
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                val start = calendar.timeInMillis
                calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH))
                start
            }
            else -> endDate - (30 * 24 * 60 * 60 * 1000) // Default 30 days
        }

        viewModel.getExpensesForPeriod(startDate, endDate).observe(viewLifecycleOwner) { expenses ->
            if (expenses.isNotEmpty()) {
                updateBarChart(expenses)
                updateLineChart(expenses, startDate, endDate)
            }
        }
    }

    private fun updateBarChart(expenses: List<<com.student.budgettracker.data.entity.Expense>) {
        // Group by category
        val categoryTotals = expenses.groupBy { it.categoryId }
            .mapValues { entry -> entry.value.sumOf { it.amount } }

        val entries = ArrayList<<BarEntry>()
        val labels = ArrayList<String>()
        var index = 0f

        categoryTotals.forEach { (categoryId, total) ->
            entries.add(BarEntry(index, total.toFloat()))
            labels.add("Cat $categoryId") 
            index++
        }

        val dataSet = BarDataSet(entries, "Spending by Category").apply {
            colors = ColorTemplate.MATERIAL_COLORS.toList()
            valueTextSize = 12f
            valueFormatter = object : com.github.mikephil.charting.formatter.ValueFormatter() {
                override fun getFormattedValue(value: Float): String {
                    return currencyFormatter.format(value.toDouble())
                }
            }
        }

        val barData = BarData(dataSet)
        barData.barWidth = 0.6f

        binding.barChart.apply {
            xAxis.valueFormatter = IndexAxisValueFormatter(labels)
            data = barData
            invalidate()
            animateY(1000)
        }
    }

    private fun updateLineChart(expenses: List<<com.student.budgettracker.data.entity.Expense>,
                                startDate: Long, endDate: Long) {
        // Group by day
        val dailyTotals = expenses.groupBy { expense ->
            val cal = Calendar.getInstance()
            cal.timeInMillis = expense.date
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.timeInMillis
        }.mapValues { entry -> entry.value.sumOf { it.amount } }

        // Sort by date
        val sortedDays = dailyTotals.toSortedMap()

        val entries = ArrayList<<Entry>()
        val labels = ArrayList<String>()
        var index = 0f

        sortedDays.forEach { (day, total) ->
            entries.add(Entry(index, total.toFloat()))
            labels.add(dateFormat.format(Date(day)))
            index++
        }

        val dataSet = LineDataSet(entries, "Daily Spending").apply {
            color = Color.parseColor("#2196F3")
            setCircleColor(Color.parseColor("#2196F3"))
            lineWidth = 2f
            circleRadius = 4f
            valueTextSize = 10f
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }

        // Add goal lines
        val minGoal = viewModel.currentUser.value?.minMonthlyGoal?.toFloat() ?: 0f
        val maxGoal = viewModel.currentUser.value?.maxMonthlyGoal?.toFloat() ?: 5000f

        val minGoalLine = LimitLine(minGoal, "Min Goal").apply {
            lineColor = Color.parseColor("#4CAF50")
            lineWidth = 2f
            textColor = Color.parseColor("#4CAF50")
            textSize = 12f
        }

        val maxGoalLine = LimitLine(maxGoal, "Max Goal").apply {
            lineColor = Color.parseColor("#F44336")
            lineWidth = 2f
            textColor = Color.parseColor("#F44336")
            textSize = 12f
        }

        binding.lineChart.apply {
            axisLeft.apply {
                removeAllLimitLines()
                addLimitLine(minGoalLine)
                addLimitLine(maxGoalLine)
            }
            xAxis.valueFormatter = IndexAxisValueFormatter(labels)
            data = LineData(dataSet)
            invalidate()
            animateX(1000)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}