package com.student.budgettracker.ui.fragments

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.student.budgettracker.databinding.FragmentCategoriesBinding
import com.student.budgettracker.ui.adapters.CategoryAdapter
import com.student.budgettracker.viewmodel.BudgetViewModel
import kotlin.random.Random

class CategoriesFragment : Fragment() {
    
    private var _binding: FragmentCategoriesBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: BudgetViewModel
    private lateinit var categoryAdapter: CategoryAdapter

    // Predefined colors for categories
    private val categoryColors = listOf(
        "#4CAF50", "#2196F3", "#9C27B0", "#FF9800",
        "#F44336", "#00BCD4", "#E91E63", "#8BC34A",
        "#FFEB3B", "#795548", "#607D8B", "#3F51B5"
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCategoriesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel = ViewModelProvider(
            requireActivity(),
            ViewModelProvider.AndroidViewModelFactory.getInstance(requireActivity().application)
        )[BudgetViewModel::class.java]

        setupRecyclerView()
        setupClickListeners()
        observeCategories()
    }

    private fun setupRecyclerView() {
        categoryAdapter = CategoryAdapter { category ->
            // Handle delete
            viewModel.deleteCategory(category)
            Toast.makeText(context, "Category deleted", Toast.LENGTH_SHORT).show()
        }
        binding.rvCategories.layoutManager = LinearLayoutManager(context)
        binding.rvCategories.adapter = categoryAdapter
    }

    private fun setupClickListeners() {
        binding.btnAddCategory.setOnClickListener {
            val name = binding.etNewCategory.text.toString().trim()
            
            if (name.isEmpty()) {
                binding.etNewCategory.error = "Category name is required"
                return@setOnClickListener
            }

            // Pick random color
            val randomColor = categoryColors[Random.nextInt(categoryColors.size)]
            
            viewModel.addCategory(name, randomColor)
            binding.etNewCategory.text?.clear()
        }
    }

    private fun observeCategories() {
        viewModel.getAllCategories().observe(viewLifecycleOwner) { categories ->
            categoryAdapter.submitList(categories)
        }

        viewModel.operationStatus.observe(viewLifecycleOwner) { status ->
            when (status) {
                is BudgetViewModel.OperationStatus.Success -> {
                    Toast.makeText(context, status.message, Toast.LENGTH_SHORT).show()
                }
                is BudgetViewModel.OperationStatus.Error -> {
                    Toast.makeText(context, status.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}