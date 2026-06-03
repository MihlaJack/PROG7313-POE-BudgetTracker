package com.student.budgettracker.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.student.budgettracker.databinding.ActivityLoginBinding
import com.student.budgettracker.viewmodel.BudgetViewModel

class LoginActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityLoginBinding
    private lateinit var viewModel: BudgetViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel = ViewModelProvider(
            this,
            ViewModelProvider.AndroidViewModelFactory.getInstance(application)
        )[BudgetViewModel::class.java]

        setupObservers()
        setupClickListeners()
    }

    private fun setupObservers() {
        viewModel.loginStatus.observe(this) { status ->
            when (status) {
                is BudgetViewModel.LoginStatus.SuccessFirebase -> {
                    // Firebase login successful, sync data
                    val intent = Intent(this, MainActivity::class.java).apply {
                        putExtra("USER_ID", status.uid)
                        putExtra("IS_FIREBASE", true)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(intent)
                    finish()
                }
                is BudgetViewModel.LoginStatus.Success -> {
                    // Local login successful
                    val intent = Intent(this, MainActivity::class.java).apply {
                        putExtra("USER_ID", status.user.id)
                        putExtra("IS_FIREBASE", false)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(intent)
                    finish()
                }
                is BudgetViewModel.LoginStatus.Error -> {
                    Toast.makeText(this, status.message, Toast.LENGTH_LONG).show()
                }
                is BudgetViewModel.LoginStatus.Loading -> {
                    // Show loading indicator if needed
                }
                else -> {} // Idle
            }
        }

        viewModel.syncStatus.observe(this) { syncStatus ->
            when (syncStatus) {
                is BudgetViewModel.SyncStatus.Syncing -> {
                    Toast.makeText(this, "Syncing data from cloud...", Toast.LENGTH_SHORT).show()
                }
                is BudgetViewModel.SyncStatus.Success -> {
                    Toast.makeText(this, "Sync complete", Toast.LENGTH_SHORT).show()
                }
                is BudgetViewModel.SyncStatus.Error -> {
                    Toast.makeText(this, "Sync failed: ${syncStatus.message}", Toast.LENGTH_SHORT).show()
                }
                else -> {}
            }
        }
    }

    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener {
            val username = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString()

            // Determine if email or username
            if (username.contains("@")) {
                // Firebase login with email
                viewModel.loginWithFirebase(username, password)
            } else {
                // Local login with username
                viewModel.login(username, password)
            }
        }

        binding.btnGoToRegister.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }
    }
}