package com.student.budgettracker.firebase

import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.ktx.storage
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class FirebaseRepository {
    
    private val auth: FirebaseAuth = Firebase.auth
    private val db: FirebaseFirestore = Firebase.firestore
    private val storage: FirebaseStorage = Firebase.storage

    // Current user ID
    val currentUserId: String?
        get() = auth.currentUser?.uid

    // ==================== AUTHENTICATION ====================
    
    suspend fun registerWithFirebase(email: String, password: String, username: String): Result<String> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val uid = result.user?.uid ?: throw Exception("User creation failed")
            
            // Save user data to Firestore
            val firebaseUser = FirebaseUser(
                uid = uid,
                username = username,
                email = email
            )
            db.collection("users").document(uid).set(firebaseUser).await()
            
            Result.success(uid)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loginWithFirebase(email: String, password: String): Result<String> {
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            val uid = result.user?.uid ?: throw Exception("Login failed")
            Result.success(uid)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun logout() {
        auth.signOut()
    }

    // ==================== WRITE DATA ====================
    
    suspend fun syncExpenseToCloud(expense: FirebaseExpense): Result<Unit> {
        val userId = currentUserId ?: return Result.failure(Exception("Not logged in"))
        
        return try {
            val expenseWithUser = expense.copy(userId = userId)
            db.collection("users")
                .document(userId)
                .collection("expenses")
                .document(expense.id)
                .set(expenseWithUser)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncCategoryToCloud(category: FirebaseCategory): Result<Unit> {
        val userId = currentUserId ?: return Result.failure(Exception("Not logged in"))
        
        return try {
            val categoryWithUser = category.copy(userId = userId)
            db.collection("users")
                .document(userId)
                .collection("categories")
                .document(category.id)
                .set(categoryWithUser)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateUserGoals(minGoal: Double, maxGoal: Double): Result<Unit> {
        val userId = currentUserId ?: return Result.failure(Exception("Not logged in"))
        
        return try {
            db.collection("users")
                .document(userId)
                .update(
                    "minMonthlyGoal", minGoal,
                    "maxMonthlyGoal", maxGoal
                )
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==================== READ DATA ====================
    
    suspend fun getExpensesFromCloud(): Result<List<<FirebaseExpense>> {
        val userId = currentUserId ?: return Result.failure(Exception("Not logged in"))
        
        return try {
            val snapshot = db.collection("users")
                .document(userId)
                .collection("expenses")
                .get()
                .await()
            
            val expenses = snapshot.toObjects(FirebaseExpense::class.java)
            Result.success(expenses)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getCategoriesFromCloud(): Result<List<<FirebaseCategory>> {
        val userId = currentUserId ?: return Result.failure(Exception("Not logged in"))
        
        return try {
            val snapshot = db.collection("users")
                .document(userId)
                .collection("categories")
                .get()
                .await()
            
            val categories = snapshot.toObjects(FirebaseCategory::class.java)
            Result.success(categories)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getUserDataFromCloud(): Result<<FirebaseUser> {
        val userId = currentUserId ?: return Result.failure(Exception("Not logged in"))
        
        return try {
            val snapshot = db.collection("users")
                .document(userId)
                .get()
                .await()
            
            val user = snapshot.toObject(FirebaseUser::class.java)
                ?: throw Exception("User data not found")
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    //  PHOTO UPLOAD
    
    suspend fun uploadPhoto(uri: Uri): Result<String> {
        val userId = currentUserId ?: return Result.failure(Exception("Not logged in"))
        
        return try {
            val filename = "receipts/${userId}/${System.currentTimeMillis()}.jpg"
            val ref = storage.reference.child(filename)
            
            ref.putFile(uri).await()
            val downloadUrl = ref.downloadUrl.await().toString()
            
            Result.success(downloadUrl)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==================== DELETE DATA ====================
    
    suspend fun deleteExpenseFromCloud(expenseId: String): Result<Unit> {
        val userId = currentUserId ?: return Result.failure(Exception("Not logged in"))
        
        return try {
            db.collection("users")
                .document(userId)
                .collection("expenses")
                .document(expenseId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}