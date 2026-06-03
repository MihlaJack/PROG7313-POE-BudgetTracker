package com.student.budgettracker.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.student.budgettracker.databinding.ActivityRegisterBinding
import com.student.budgettracker.viewmodel.BudgetViewModel

class RegisterActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityRegisterBinding
    private lateinit var viewModel: BudgetViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel = ViewModelProvider(
            this,
            ViewModelProvider.AndroidViewModelFactory.getInstance(application)
        )[BudgetViewModel::class.java]

        setupObservers()
        setupClickListeners()
    }

    private fun setupObservers() {
        viewModel.operationStatus.observe(this) { status ->
            when (status) {
                is BudgetViewModel.OperationStatus.Success -> {
                    Toast.makeText(this, status.message, Toast.LENGTH_SHORT).show()
                    finish()
                }
                is BudgetViewModel.OperationStatus.Error -> {
                    Toast.makeText(this, status.message, Toast.LENGTH_LONG).show()
                }
                is BudgetViewModel.OperationStatus.Loading -> {
                    // Show loading
                }
            }
        }
    }

    private fun setupClickListeners() {
        binding.btnRegister.setOnClickListener {
            val username = binding.etRegUsername.text.toString().trim()
            val password = binding.etRegPassword.text.toString()
            val confirmPassword = binding.etRegConfirmPassword.text.toString()

            // Check if email format for Firebase
            if (username.contains("@")) {
                viewModel.registerWithFirebase(username, password, username.substringBefore("@"))
            } else {
                viewModel.register(username, password, confirmPassword)
            }
        }

        binding.btnGoToLogin.setOnClickListener {
            finish()
        }
    }
}