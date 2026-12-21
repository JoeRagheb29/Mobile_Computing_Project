package com.example.mobile_computing_project.services

import com.example.mobile_computing_project.DataBase.UserDao
import com.example.mobile_computing_project.DataBase.UserEntity

sealed class AuthResult {
    data class Success(val user: UserEntity) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

sealed class RegistrationValidationResult {
    object Valid : RegistrationValidationResult()
    data class Error(val message: String) : RegistrationValidationResult()
}

class AuthService(private val userDao: UserDao) {

    // Phone number structure: 11 digits starting with 010, 011, 012 or 015
    fun isValidPhone(phone: String): Boolean {
        return Regex("^01[0125][0-9]{8}$").matches(phone)
    }

    suspend fun login(username: String, password: String): AuthResult {
        if (username.isBlank() || password.isBlank()) {
            return AuthResult.Error("Please fill all fields")
        }

        val user = userDao.getByUsername(username)
        return if (user != null && user.password == password) {
            AuthResult.Success(user)
        } else {
            AuthResult.Error("Invalid username or password")
        }
    }

    suspend fun validateRegistration(
        username: String,
        phone: String,
        password: String
    ): RegistrationValidationResult {
        if (username.isBlank() || phone.isBlank() || password.isBlank()) {
            return RegistrationValidationResult.Error("Please fill all fields")
        }

        if (!isValidPhone(phone)) {
            return RegistrationValidationResult.Error("Invalid phone number")
        }

        val existingUser = userDao.getByUsername(username)
        if (existingUser != null) {
            return RegistrationValidationResult.Error("Username already taken")
        }

        val existingPhone = userDao.getByPhone(phone)
        if (existingPhone != null) {
            return RegistrationValidationResult.Error("Phone number already registered")
        }

        return RegistrationValidationResult.Valid
    }

    suspend fun registerUser(
        username: String,
        phone: String,
        password: String,
        balance: Long
    ): Long {
        val newUser = UserEntity(
            username = username,
            password = password,
            phone = phone,
            balance = balance
        )
        return userDao.insert(newUser)
    }
}
