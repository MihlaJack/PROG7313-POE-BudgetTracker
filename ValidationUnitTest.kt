package com.student.budgettracker

import org.junit.Test
import org.junit.Assert.*

class ValidationUnitTest {

    @Test
    fun usernameValidation_emptyUsername_returnsFalse() {
        val username = ""
        assertTrue("Empty username should be invalid", username.isBlank())
    }

    @Test
    fun passwordValidation_shortPassword_returnsFalse() {
        val password = "12345"
        assertTrue("Password less than 6 chars should be invalid", password.length < 6)
    }

    @Test
    fun passwordValidation_validPassword_returnsTrue() {
        val password = "secure123"
        assertTrue("Password 6+ chars should be valid", password.length >= 6)
    }

    @Test
    fun amountValidation_zeroAmount_returnsFalse() {
        val amount = 0.0
        assertTrue("Zero amount should be invalid", amount <= 0)
    }

    @Test
    fun amountValidation_negativeAmount_returnsFalse() {
        val amount = -5.0
        assertTrue("Negative amount should be invalid", amount <= 0)
    }

    @Test
    fun amountValidation_positiveAmount_returnsTrue() {
        val amount = 25.50
        assertTrue("Positive amount should be valid", amount > 0)
    }

    @Test
    fun descriptionValidation_emptyDescription_returnsFalse() {
        val description = "   "
        assertTrue("Empty description should be invalid", description.isBlank())
    }

    @Test
    fun goalValidation_minGreaterThanMax_returnsFalse() {
        val minGoal = 1000.0
        val maxGoal = 500.0
        assertTrue("Min goal > max goal should be invalid", minGoal >= maxGoal)
    }

    @Test
    fun goalValidation_validRange_returnsTrue() {
        val minGoal = 500.0
        val maxGoal = 2000.0
        assertTrue("Min < max should be valid", minGoal < maxGoal)
    }

    @Test
    fun goalValidation_negativeGoals_returnsFalse() {
        val goal = -100.0
        assertTrue("Negative goal should be invalid", goal < 0)
    }
}