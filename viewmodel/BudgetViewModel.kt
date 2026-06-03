package com.student.budgettracker.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.student.budgettracker.data.AppDatabase
import com.student.budgettracker.data.entity.Category
import com.student.budgettracker.data.entity.Expense
import com.student.budgettracker.data.entity.User
import com.student.budgettracker.firebase.FirebaseRepository
import com.student.budgettracker.repository.BudgetRepository
import com.student.budgettracker.sync.SyncManager
import kotlinx.coroutines.launch
import java.util.Calendar

class BudgetViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository: BudgetRepository
    private val firebaseRepo = FirebaseRepository()
    private val syncManager = SyncManager(application)
    
    private val _currentUser = MutableLiveData<User?>()
    val currentUser: LiveData<User?> = _currentUser
    
    private val _firebaseUserId = MutableLiveData<String?>()
    val firebaseUserId: LiveData<String?> = _firebaseUserId
    
    private val _loginStatus = MutableLiveData<<LoginStatus>()
    val loginStatus: LiveData<<LoginStatus> = _loginStatus
    
    private val _operationStatus = MutableLiveData<<OperationStatus>()
    val operationStatus: LiveData<<OperationStatus> = _operationStatus
    
    private val _syncStatus = MutableLiveData<<SyncStatus>()
    val syncStatus: LiveData<<SyncStatus> = _syncStatus

    init {
        val database = AppDatabase.getDatabase(application)
        repository = BudgetRepository(
            database.userDao(),
            database.categoryDao(),
            database.expenseDao()
        )
    }

    // ==================== FIREBASE AUTH ====================
    
    fun registerWithFirebase(email: String, password: String, username: String) {
        viewModelScope.launch {
            _operationStatus.value = OperationStatus.Loading
            
            when {
                email.isBlank() || password.isBlank() || username.isBlank() -> {
                    _operationStatus.value = OperationStatus.Error("All fields are required")
                }
                password.length < 6 -> {
                    _operationStatus.value = OperationStatus.Error("Password must be at least 6 characters")
                }
                !email.contains("@") -> {
                    _operationStatus.value = OperationStatus.Error("Invalid email format")
                }
                else -> {
                    val result = firebaseRepo.registerWithFirebase(email, password, username)
                    if (result.isSuccess) {
                        _firebaseUserId.value = result.getOrThrow()
                        // Also save to local DB for backward compatibility
                        val localUser = User(username = username, password = password)
                        repository.registerUser(localUser)
                        _operationStatus.value = OperationStatus.Success("Registration successful")
                    } else {
                        _operationStatus.value = OperationStatus.Error(
                            result.exceptionOrNull()?.message ?: "Registration failed"
                        )
                    }
                }
            }
        }
    }

    fun loginWithFirebase(email: String, password: String) {
        viewModelScope.launch {
            _loginStatus.value = LoginStatus.Loading
            
            if (email.isBlank() || password.isBlank()) {
                _loginStatus.value = LoginStatus.Error("Please enter email and password")
                return@launch
            }
            
            val result = firebaseRepo.loginWithFirebase(email, password)
            if (result.isSuccess) {
                val uid = result.getOrThrow()
                _firebaseUserId.value = uid
                
                // Sync from cloud
                _syncStatus.value = SyncStatus.Syncing
                val syncResult = syncManager.syncFromCloud()
                _syncStatus.value = if (syncResult is SyncManager.SyncResult.Success) {
                    SyncStatus.Success
                } else {
                    SyncStatus.Error("Sync incomplete")
                }
                
                _loginStatus.value = LoginStatus.SuccessFirebase(uid)
            } else {
                _loginStatus.value = LoginStatus.Error(
                    result.exceptionOrNull()?.message ?: "Login failed"
                )
            }
        }
    }

    fun logout() {
        firebaseRepo.logout()
        _firebaseUserId.value = null
        _currentUser.value = null
        _loginStatus.value = LoginStatus.Idle
    }

    // ==================== CLOUD SYNC OPERATIONS ====================
    
    fun addExpenseWithSync(amount: Double, date: Long, startTime: String, endTime: String,
                           description: String, categoryId: Long, photoPath: String?,
                           categoryName: String) {
        viewModelScope.launch {
            when {
                amount <= 0 -> {
                    _operationStatus.value = OperationStatus.Error("Amount must be greater than 0")
                }
                description.isBlank() -> {
                    _operationStatus.value = OperationStatus.Error("Description is required")
                }
                categoryId == -1L -> {
                    _operationStatus.value = OperationStatus.Error("Please select a category")
                }
                else -> {
                    val expense = Expense(
                        amount = amount,
                        date = date,
                        startTime = startTime,
                        endTime = endTime,
                        description = description,
                        categoryId = categoryId,
                        photoPath = photoPath
                    )
                    val localId = repository.addExpense(expense)
                    
                    // Sync to cloud
                    val expenseWithId = expense.copy(id = localId)
                    syncManager.syncExpenseToCloud(expenseWithId, categoryName)
                    
                    _operationStatus.value = OperationStatus.Success("Expense added and synced")
                }
            }
        }
    }

    fun uploadPhotoAndSave(uri: Uri, onComplete: (String?) -> Unit) {
        viewModelScope.launch {
            _operationStatus.value = OperationStatus.Loading
            val result = firebaseRepo.uploadPhoto(uri)
            if (result.isSuccess) {
                onComplete(result.getOrThrow())
            } else {
                _operationStatus.value = OperationStatus.Error("Photo upload failed")
                onComplete(null)
            }
        }
    }

    fun manualSync() {
        viewModelScope.launch {
            _syncStatus.value = SyncStatus.Syncing
            syncManager.performFullSync()
            _syncStatus.value = SyncStatus.Success
        }
    }

    // ==================== EXISTING LOCAL OPERATIONS ====================
    
    fun register(username: String, password: String, confirmPassword: String) {
        viewModelScope.launch {
            when {
                username.isBlank() || password.isBlank() -> {
                    _operationStatus.value = OperationStatus.Error("All fields are required")
                }
                password != confirmPassword -> {
                    _operationStatus.value = OperationStatus.Error("Passwords do not match")
                }
                password.length < 6 -> {
                    _operationStatus.value = OperationStatus.Error("Password must be at least 6 characters")
                }
                repository.usernameExists(username) -> {
                    _operationStatus.value = OperationStatus.Error("Username already exists")
                }
                else -> {
                    val user = User(username = username, password = password)
                    val userId = repository.registerUser(user)
                    _operationStatus.value = OperationStatus.Success("Registration successful")
                }
            }
        }
    }

    fun login(username: String, password: String) {
        viewModelScope.launch {
            if (username.isBlank() || password.isBlank()) {
                _loginStatus.value = LoginStatus.Error("Please enter username and password")
                return@launch
            }
            
            val user = repository.login(username, password)
            if (user != null) {
                _currentUser.value = user
                _loginStatus.value = LoginStatus.Success(user)
            } else {
                _loginStatus.value = LoginStatus.Error("Invalid username or password")
            }
        }
    }

    fun addCategory(name: String, color: String) {
        viewModelScope.launch {
            if (name.isBlank()) {
                _operationStatus.value = OperationStatus.Error("Category name cannot be empty")
                return@launch
            }
            val category = Category(name = name, color = color)
            val localId = repository.addCategory(category)
            
            // Sync to cloud
            val categoryWithId = category.copy(id = localId)
            syncManager.syncCategoryToCloud(categoryWithId)
            
            _operationStatus.value = OperationStatus.Success("Category added")
        }
    }

    fun getAllCategories(): LiveData<List<<Category>> = repository.getAllCategories()

    fun deleteCategory(category: Category) {
        viewModelScope.launch {
            repository.deleteCategory(category)
        }
    }

    fun addExpense(amount: Double, date: Long, startTime: String, endTime: String,
                   description: String, categoryId: Long, photoPath: String?) {
        viewModelScope.launch {
            when {
                amount <= 0 -> {
                    _operationStatus.value = OperationStatus.Error("Amount must be greater than 0")
                }
                description.isBlank() -> {
                    _operationStatus.value = OperationStatus.Error("Description is required")
                }
                categoryId == -1L -> {
                    _operationStatus.value = OperationStatus.Error("Please select a category")
                }
                else -> {
                    val expense = Expense(
                        amount = amount,
                        date = date,
                        startTime = startTime,
                        endTime = endTime,
                        description = description,
                        categoryId = categoryId,
                        photoPath = photoPath
                    )
                    repository.addExpense(expense)
                    _operationStatus.value = OperationStatus.Success("Expense added successfully")
                }
            }
        }
    }

    fun getExpensesForPeriod(startDate: Long, endDate: Long): LiveData<List<<Expense>> = 
        repository.getExpensesBetweenDates(startDate, endDate)

    fun getTotalByCategory(categoryId: Long, startDate: Long, endDate: Long): LiveData<Double?> = 
        repository.getTotalByCategory(categoryId, startDate, endDate)

    fun updateGoals(minGoal: Double, maxGoal: Double) {
        viewModelScope.launch {
            val user = _currentUser.value ?: return@launch
            if (minGoal < 0 || maxGoal < 0) {
                _operationStatus.value = OperationStatus.Error("Goals cannot be negative")
                return@launch
            }
            if (minGoal >= maxGoal) {
                _operationStatus.value = OperationStatus.Error("Min goal must be less than max goal")
                return@launch
            }
            val updatedUser = user.copy(minMonthlyGoal = minGoal, maxMonthlyGoal = maxGoal)
            repository.updateUser(updatedUser)
            
            // Sync to cloud
            firebaseRepo.updateUserGoals(minGoal, maxGoal)
            
            _currentUser.value = updatedUser
            _operationStatus.value = OperationStatus.Success("Goals updated")
        }
    }

    fun getMonthBounds(year: Int, month: Int): Pair<Long, Long> {
        val calendar = Calendar.getInstance()
        calendar.set(year, month, 1, 0, 0, 0)
        val start = calendar.timeInMillis
        calendar.set(year, month, calendar.getActualMaximum(Calendar.DAY_OF_MONTH), 23, 59, 59)
        val end = calendar.timeInMillis
        return Pair(start, end)
    }

    // ==================== SEALED CLASSES ====================
    
    sealed class LoginStatus {
        object Idle : LoginStatus()
        object Loading : LoginStatus()
        data class Success(val user: User) : LoginStatus()
        data class SuccessFirebase(val uid: String) : LoginStatus()
        data class Error(val message: String) : LoginStatus()
    }

    sealed class OperationStatus {
        object Loading : OperationStatus()
        data class Success(val message: String) : OperationStatus()
        data class Error(val message: String) : OperationStatus()
    }

    sealed class SyncStatus {
        object Idle : SyncStatus()
        object Syncing : SyncStatus()
        object Success : SyncStatus()
        data class Error(val message: String) : SyncStatus()
    }
}