package com.student.budgettracker

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.student.budgettracker.data.AppDatabase
import com.student.budgettracker.data.dao.CategoryDao
import com.student.budgettracker.data.dao.ExpenseDao
import com.student.budgettracker.data.dao.UserDao
import com.student.budgettracker.data.entity.Category
import com.student.budgettracker.data.entity.Expense
import com.student.budgettracker.data.entity.User
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
class DatabaseUnitTest {
    
    private lateinit var db: AppDatabase
    private lateinit var userDao: UserDao
    private lateinit var categoryDao: CategoryDao
    private lateinit var expenseDao: ExpenseDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(
            context, AppDatabase::class.java
        ).build()
        userDao = db.userDao()
        categoryDao = db.categoryDao()
        expenseDao = db.expenseDao()
    }

    @After
    @Throws(IOException::class)
    fun closeDb() {
        db.close()
    }

    @Test
    @Throws(Exception::class)
    fun insertAndRetrieveUser() = runBlocking {
        val user = User(username = "testuser", password = "password123")
        val userId = userDao.insert(user)
        
        val retrievedUser = userDao.login("testuser", "password123")
        assertNotNull(retrievedUser)
        assertEquals("testuser", retrievedUser?.username)
    }

    @Test
    @Throws(Exception::class)
    fun insertAndRetrieveCategory() = runBlocking {
        val category = Category(name = "Test Category", color = "#FF0000")
        val categoryId = categoryDao.insert(category)
        
        val retrievedCategory = categoryDao.getCategoryById(categoryId)
        assertNotNull(retrievedCategory)
        assertEquals("Test Category", retrievedCategory?.name)
    }

    @Test
    @Throws(Exception::class)
    fun insertAndRetrieveExpense() = runBlocking {
        // First create a category
        val category = Category(name = "Food", color = "#4CAF50")
        val categoryId = categoryDao.insert(category)
        
        val expense = Expense(
            amount = 25.50,
            date = System.currentTimeMillis(),
            startTime = "12:00",
            endTime = "13:00",
            description = "Lunch",
            categoryId = categoryId
        )
        val expenseId = expenseDao.insert(expense)
        
        val retrievedExpense = expenseDao.getExpenseById(expenseId)
        assertNotNull(retrievedExpense)
        assertEquals(25.50, retrievedExpense?.amount ?: 0.0, 0.01)
        assertEquals("Lunch", retrievedExpense?.description)
    }

    @Test
    @Throws(Exception::class)
    fun usernameExists_returnsTrue() = runBlocking {
        val user = User(username = "existinguser", password = "pass")
        userDao.insert(user)
        
        val exists = userDao.usernameExists("existinguser")
        assertTrue(exists)
    }

    @Test
    @Throws(Exception::class)
    fun usernameExists_returnsFalse() = runBlocking {
        val exists = userDao.usernameExists("nonexistent")
        assertFalse(exists)
    }

    @Test
    @Throws(Exception::class)
    fun invalidLogin_returnsNull() = runBlocking {
        val user = User(username = "user", password = "correct")
        userDao.insert(user)
        
        val result = userDao.login("user", "wrongpassword")
        assertNull(result)
    }
}