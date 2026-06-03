package com.student.budgettracker.ui

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.fragment.app.Fragment
import com.google.android.material.navigation.NavigationView
import com.student.budgettracker.R
import com.student.budgettracker.databinding.ActivityMainBinding
import com.student.budgettracker.ui.fragments.CategoriesFragment
import com.student.budgettracker.ui.fragments.DashboardFragment
import com.student.budgettracker.ui.fragments.ExpenseListFragment
import com.student.budgettracker.ui.fragments.GraphFragment
import com.student.budgettracker.viewmodel.BudgetViewModel
import androidx.lifecycle.ViewModelProvider

class MainActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {
    
    private lateinit var binding: ActivityMainBinding
    private lateinit var toggle: ActionBarDrawerToggle
    private lateinit var viewModel: BudgetViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        viewModel = ViewModelProvider(
            this,
            ViewModelProvider.AndroidViewModelFactory.getInstance(application)
        )[BudgetViewModel::class.java]

        // Setup Drawer Navigation
        toggle = ActionBarDrawerToggle(
            this, binding.drawerLayout, binding.toolbar,
            R.string.navigation_drawer_open,
            R.string.navigation_drawer_close
        )
        binding.drawerLayout.addDrawerListener(toggle)
        toggle.syncState()

        binding.navigationView.setNavigationItemSelectedListener(this)

        // Set default fragment
        if (savedInstanceState == null) {
            replaceFragment(DashboardFragment())
            binding.navigationView.setCheckedItem(R.id.nav_dashboard)
        }

        // FAB click - open AddExpenseActivity
        binding.fabAddExpense.setOnClickListener {
            val intent = Intent(this, AddExpenseActivity::class.java)
            startActivity(intent)
        }

        // Check if we need to sync
        val isFirebase = intent.getBooleanExtra("IS_FIREBASE", false)
        if (isFirebase) {
            viewModel.manualSync()
        }
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.nav_dashboard -> replaceFragment(DashboardFragment())
            R.id.nav_expenses -> replaceFragment(ExpenseListFragment())
            R.id.nav_categories -> replaceFragment(CategoriesFragment())
            R.id.nav_graphs -> replaceFragment(GraphFragment())
            R.id.nav_sync -> {
                viewModel.manualSync()
                Toast.makeText(this, "Syncing...", Toast.LENGTH_SHORT).show()
            }
            R.id.nav_logout -> {
                viewModel.logout()
                finish()
                val intent = Intent(this, LoginActivity::class.java)
                startActivity(intent)
            }
        }
        binding.drawerLayout.closeDrawer(GravityCompat.START)
        return true
    }

    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    override fun onBackPressed() {
        if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        } else {
            super.onBackPressed()
        }
    }
}