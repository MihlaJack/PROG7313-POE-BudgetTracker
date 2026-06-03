package com.student.budgettracker.ui

import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.SeekBar
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import com.student.budgettracker.data.entity.Category
import com.student.budgettracker.databinding.FragmentAddExpenseBinding
import com.student.budgettracker.viewmodel.BudgetViewModel
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AddExpenseActivity : AppCompatActivity() {
    
    private lateinit var binding: FragmentAddExpenseBinding
    private lateinit var viewModel: BudgetViewModel
    private var selectedCategoryId: Long = -1
    private var selectedCategoryName: String = ""
    private var photoUri: Uri? = null
    private var photoPath: String? = null
    private val categories = mutableListOf<Category>()
    
    private val currencyFormatter = NumberFormat.getCurrencyInstance(Locale("en", "ZA"))

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            photoUri?.let { uri ->
                binding.ivReceiptPhoto.setImageURI(uri)
                // Upload to Firebase Storage
                viewModel.uploadPhotoAndSave(uri) { downloadUrl ->
                    photoPath = downloadUrl
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = FragmentAddExpenseBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel = ViewModelProvider(
            this,
            ViewModelProvider.AndroidViewModelFactory.getInstance(application)
        )[BudgetViewModel::class.java]

        setupSeekBar()
        setupDateTimePickers()
        setupCategorySpinner()
        setupPhotoButton()
        setupSaveButton()
        observeViewModel()
    }

    private fun setupSeekBar() {
        binding.seekBarSatisfaction.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                binding.tvSatisfactionValue.text = "$progress/10"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
    }

    private fun setupDateTimePickers() {
        val calendar = Calendar.getInstance()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

        binding.etDate.setText(dateFormat.format(calendar.time))
        binding.etStartTime.setText(timeFormat.format(calendar.time))
        binding.etEndTime.setText(timeFormat.format(calendar.time))

        binding.etDate.setOnClickListener {
            DatePickerDialog(
                this,
                { _, year, month, day ->
                    calendar.set(year, month, day)
                    binding.etDate.setText(dateFormat.format(calendar.time))
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        binding.etStartTime.setOnClickListener {
            TimePickerDialog(
                this,
                { _, hour, minute ->
                    binding.etStartTime.setText(String.format("%02d:%02d", hour, minute))
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                true
            ).show()
        }

        binding.etEndTime.setOnClickListener {
            TimePickerDialog(
                this,
                { _, hour, minute ->
                    binding.etEndTime.setText(String.format("%02d:%02d", hour, minute))
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                true
            ).show()
        }
    }

    private fun setupCategorySpinner() {
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            mutableListOf("Loading...")
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerCategory.adapter = adapter

        viewModel.getAllCategories().observe(this) { categoryList ->
            categories.clear()
            categories.addAll(categoryList)
            
            val categoryNames = categories.map { it.name }
            val newAdapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_item,
                categoryNames
            )
            newAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            binding.spinnerCategory.adapter = newAdapter
        }

        binding.spinnerCategory.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedCategoryId = categories[position].id
                selectedCategoryName = categories[position].name
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {
                selectedCategoryId = -1
                selectedCategoryName = ""
            }
        }
    }

    private fun setupPhotoButton() {
        binding.btnTakePhoto.setOnClickListener {
            val photoFile = File.createTempFile(
                "receipt_${System.currentTimeMillis()}",
                ".jpg",
                externalCacheDir
            )
            photoUri = FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                photoFile
            )
            
            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            intent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri)
            takePictureLauncher.launch(intent)
        }
    }

    private fun setupSaveButton() {
        binding.btnSaveExpense.setOnClickListener {
            val amountStr = binding.etAmount.text.toString()
            if (amountStr.isEmpty()) {
                binding.etAmount.error = "Amount is required"
                return@setOnClickListener
            }

            val amount = try {
                amountStr.toDouble()
            } catch (e: NumberFormatException) {
                binding.etAmount.error = "Invalid amount format"
                return@setOnClickListener
            }

            if (amount <= 0) {
                binding.etAmount.error = "Amount must be greater than 0"
                return@setOnClickListener
            }

            val description = binding.etDescription.text.toString().trim()
            if (description.isEmpty()) {
                binding.etDescription.error = "Description is required"
                return@setOnClickListener
            }

            if (selectedCategoryId == -1L) {
                Toast.makeText(this, "Please select a category", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val date = dateFormat.parse(binding.etDate.text.toString())?.time ?: System.currentTimeMillis()

            // Use cloud sync version
            viewModel.addExpenseWithSync(
                amount = amount,
                date = date,
                startTime = binding.etStartTime.text.toString(),
                endTime = binding.etEndTime.text.toString(),
                description = description,
                categoryId = selectedCategoryId,
                photoPath = photoPath,
                categoryName = selectedCategoryName
            )
        }
    }

    private fun observeViewModel() {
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
                    // Show loading indicator
                }
            }
        }
    }
}