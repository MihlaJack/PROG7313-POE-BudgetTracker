package com.student.budgettracker.ui.fragments

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.student.budgettracker.databinding.FragmentDashboardBinding
import com.student.budgettracker.databinding.DialogEditGoalsBinding
import com.student.budgettracker.features.SpendingInsights
import com.student.budgettracker.ui.adapters.ExpenseAdapter
import com.student.budgettracker.ui.custom.GoalProgressView
import com.student.budgettracker.viewmodel.BudgetViewModel
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

class DashboardFragment : Fragment() {
    
    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: BudgetViewModel
    private lateinit var expenseAdapter: ExpenseAdapter
    private val currencyFormatter = NumberFormat.getCurrencyInstance(Locale("en", "ZA"))
    private val insightsGenerator = SpendingInsights()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel = ViewModelProvider(
            requireActivity(),
            ViewModelProvider.AndroidViewModelFactory.getInstance(requireActivity().application)
        )[BudgetViewModel::class.java]

        setupRecyclerView()
        setupObservers()
        setupClickListeners()
        loadCurrentMonthData()
    }

    private fun setupRecyclerView() {
        expenseAdapter = ExpenseAdapter { expense ->
            expense.photoPath?.let { path ->
                Toast.makeText(context, "Photo: $path", Toast.LENGTH_SHORT).show()
            }
        }
        binding.rvRecentExpenses.layoutManager = LinearLayoutManager(context)
        binding.rvRecentExpenses.adapter = expenseAdapter
    }

    private fun setupObservers() {
        viewModel.currentUser.observe(viewLifecycleOwner) { user ->
            user?.let {
                binding.tvMinGoal.text = currencyFormatter.format(it.minMonthlyGoal)
                binding.tvMaxGoal.text = currencyFormatter.format(it.maxMonthlyGoal)
            }
        }

        viewModel.getAllCategories().observe(viewLifecycleOwner) { categories ->
            binding.tvCategoryCount.text = categories.size.toString()
        }

        viewModel.operationStatus.observe(viewLifecycleOwner) { status ->
            when (status) {
                is BudgetViewModel.OperationStatus.Success -> {
                    Toast.makeText(context, status.message, Toast.LENGTH_SHORT).show()
                }
                is BudgetViewModel.OperationStatus.Error -> {
                    Toast.makeText(context, status.message, Toast.LENGTH_LONG).show()
                }
                else -> {}
            }
        }
    }

    private fun setupClickListeners() {
        binding.btnEditGoals.setOnClickListener {
            showEditGoalsDialog()
        }

        binding.btnExport.setOnClickListener {
            exportData()
        }
    }

    private fun showEditGoalsDialog() {
        val dialogBinding = DialogEditGoalsBinding.inflate(layoutInflater)
        val user = viewModel.currentUser.value ?: return

        dialogBinding.seekBarMinGoal.max = 10000
        dialogBinding.seekBarMinGoal.progress = user.minMonthlyGoal.toInt()
        dialogBinding.tvMinGoalValue.text = "R${user.minMonthlyGoal.toInt()}"

        dialogBinding.seekBarMaxGoal.max = 50000
        dialogBinding.seekBarMaxGoal.progress = user.maxMonthlyGoal.toInt()
        dialogBinding.tvMaxGoalValue.text = "R${user.maxMonthlyGoal.toInt()}"

        dialogBinding.seekBarMinGoal.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                dialogBinding.tvMinGoalValue.text = "R$progress"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        dialogBinding.seekBarMaxGoal.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                dialogBinding.tvMaxGoalValue.text = "R$progress"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        AlertDialog.Builder(requireContext())
            .setView(dialogBinding.root)
            .create()
            .apply {
                dialogBinding.btnSaveGoals.setOnClickListener {
                    val minGoal = dialogBinding.seekBarMinGoal.progress.toDouble()
                    val maxGoal = dialogBinding.seekBarMaxGoal.progress.toDouble()
                    viewModel.updateGoals(minGoal, maxGoal)
                    dismiss()
                }
                show()
            }
    }

    private fun loadCurrentMonthData() {
        val calendar = Calendar.getInstance()
        val (start, end) = viewModel.getMonthBounds(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH)
        )
        
        viewModel.getExpensesForPeriod(start, end).observe(viewLifecycleOwner) { expenses ->
            expenseAdapter.submitList(expenses.take(5))
            val total = expenses.sumOf { it.amount }
            binding.tvMonthTotal.text = currencyFormatter.format(total)

            // Update goal progress view
            val user = viewModel.currentUser.value
            user?.let {
                binding.goalProgressView.updateValues(
                    min = it.minMonthlyGoal,
                    max = it.maxMonthlyGoal,
                    current = total,
                    name = "Monthly Spending"
                )
            }

            // Generate insights
            displayInsights(expenses, user?.minMonthlyGoal ?: 0.0, user?.maxMonthlyGoal ?: 5000.0)
        }
    }

    private fun displayInsights(expenses: List<com.student.budgettracker.data.entity.Expense>, minGoal: Double, maxGoal: Double) {
        val insights = insightsGenerator.generateInsights(expenses, minGoal, maxGoal)
        
        binding.insightsContainer.removeAllViews()
        
        insights.forEach { insight ->
            val cardView = CardView(requireContext()).apply {
                radius = 12f
                cardElevation = 4f
                setContentPadding(16, 16, 16, 16)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 0, 0, 16)
                }
            }

            val color = when (insight.type) {
                SpendingInsights.InsightType.WARNING -> "#F44336"
                SpendingInsights.InsightType.TIP -> "#2196F3"
                SpendingInsights.InsightType.ACHIEVEMENT -> "#4CAF50"
                SpendingInsights.InsightType.TREND -> "#FF9800"
            }

            val textView = TextView(requireContext()).apply {
                text = "${insight.title}\n${insight.message}"
                textSize = 14f
                setTextColor(android.graphics.Color.parseColor(color))
            }

            cardView.addView(textView)
            binding.insightsContainer.addView(cardView)
        }
    }

    private fun exportData() {
        val calendar = Calendar.getInstance()
        val (start, end) = viewModel.getMonthBounds(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH)
        )
        
        viewModel.getExpensesForPeriod(start, end).observe(viewLifecycleOwner) { expenses ->
            // Implementation would use ExportManager
            Toast.makeText(context, "Export feature: ${expenses.size} expenses ready", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}