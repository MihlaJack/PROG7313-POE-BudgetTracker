package com.student.budgettracker.ui.fragments

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.*
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.student.budgettracker.databinding.FragmentExpenseListBinding
import com.student.budgettracker.features.ExportManager
import com.student.budgettracker.ui.adapters.ExpenseAdapter
import com.student.budgettracker.viewmodel.BudgetViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ExpenseListFragment : Fragment() {
    
    private var _binding: FragmentExpenseListBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: BudgetViewModel
    private lateinit var expenseAdapter: ExpenseAdapter
    private lateinit var exportManager: ExportManager
    private val currencyFormatter = NumberFormat.getCurrencyInstance(Locale("en", "ZA"))
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    
    private var startDate: Long = 0
    private var endDate: Long = System.currentTimeMillis()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentExpenseListBinding.inflate(inflater, container, false)
        setHasOptionsMenu(true)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel = ViewModelProvider(
            requireActivity(),
            ViewModelProvider.AndroidViewModelFactory.getInstance(requireActivity().application)
        )[BudgetViewModel::class.java]

        exportManager = ExportManager(requireContext())

        setupRecyclerView()
        setupClickListeners()
        
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        startDate = calendar.timeInMillis
        loadExpenses()
    }

    private fun setupRecyclerView() {
        expenseAdapter = ExpenseAdapter { expense ->
            expense.photoPath?.let { path ->
                Toast.makeText(context, "Photo saved at: $path", Toast.LENGTH_LONG).show()
            }
        }
        binding.rvExpenses.layoutManager = LinearLayoutManager(context)
        binding.rvExpenses.adapter = expenseAdapter
    }

    private fun setupClickListeners() {
        binding.btnSelectStartDate.setOnClickListener {
            showDatePicker(true)
        }

        binding.btnSelectEndDate.setOnClickListener {
            showDatePicker(false)
        }

        binding.btnFilter.setOnClickListener {
            if (startDate > endDate) {
                Toast.makeText(context, "Start date must be before end date", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            loadExpenses()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_expense_list, menu)
        super.onCreateOptionsMenu(menu, inflater)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_export -> {
                exportCurrentData()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun exportCurrentData() {
        viewModel.getExpensesForPeriod(startDate, endDate).observe(viewLifecycleOwner) { expenses ->
            viewModel.getAllCategories().observe(viewLifecycleOwner) { categories ->
                val categoryMap = categories.associateBy { it.id }.mapValues { it.value.name }
                
                // Use lifecycleScope for coroutine
                androidx.lifecycle.lifecycleScope.launchWhenStarted {
                    val uri = exportManager.exportToCSV(expenses, categoryMap)
                    uri?.let {
                        exportManager.shareExport(it)
                    }
                }
            }
        }
    }

    private fun showDatePicker(isStartDate: Boolean) {
        val calendar = Calendar.getInstance()
        if (isStartDate && startDate > 0) {
            calendar.timeInMillis = startDate
        } else if (!isStartDate) {
            calendar.timeInMillis = endDate
        }

        DatePickerDialog(
            requireContext(),
            { _, year, month, day ->
                calendar.set(year, month, day)
                if (isStartDate) {
                    startDate = calendar.timeInMillis
                    binding.btnSelectStartDate.text = dateFormat.format(calendar.time)
                } else {
                    calendar.set(Calendar.HOUR_OF_DAY, 23)
                    calendar.set(Calendar.MINUTE, 59)
                    calendar.set(Calendar.SECOND, 59)
                    endDate = calendar.timeInMillis
                    binding.btnSelectEndDate.text = dateFormat.format(calendar.time)
                }
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun loadExpenses() {
        viewModel.getExpensesForPeriod(startDate, endDate).observe(viewLifecycleOwner) { expenses ->
            if (expenses.isEmpty()) {
                binding.tvNoExpenses.visibility = View.VISIBLE
                binding.rvExpenses.visibility = View.GONE
            } else {
                binding.tvNoExpenses.visibility = View.GONE
                binding.rvExpenses.visibility = View.VISIBLE
                expenseAdapter.submitList(expenses)
                
                val total = expenses.sumOf { it.amount }
                binding.tvTotalAmount.text = "Total: ${currencyFormatter.format(total)}"
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}