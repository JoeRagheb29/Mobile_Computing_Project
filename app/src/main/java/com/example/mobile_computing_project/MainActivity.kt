package com.example.mobile_computing_project

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import com.example.mobile_computing_project.DataBase.Daf3aDatabase
import com.example.mobile_computing_project.DataBase.SessionManager
import com.example.mobile_computing_project.services.AuthResult
import com.example.mobile_computing_project.services.AuthService
import com.example.mobile_computing_project.services.RegistrationValidationResult
import com.example.mobile_computing_project.ui.LoginScreen
import com.example.mobile_computing_project.ui.RegisterScreen
import com.example.mobile_computing_project.ui.TwoFactorAuthDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private lateinit var db: Daf3aDatabase
    private lateinit var authService: AuthService
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        db = Daf3aDatabase.getInstance(this)
        authService = AuthService(db.userDao())
        sessionManager = SessionManager(this)

        // Skip login if user already has an active session (Lab 4 SharedPreferences)
        if (sessionManager.isLoggedIn()) {
            navigateToHome(sessionManager.getUserId(), sessionManager.getUsername())
            return
        }

        setContent {
            var isLoginScreen by remember { mutableStateOf(true) }

            if (isLoginScreen) {
                LoginScreen(
                    onLoginClick = { username, password ->
                        handleLogin(username, password)
                    },
                    onNavigateToRegister = { isLoginScreen = false }
                )
            } else {
                RegisterScreen(
                    onRegisterClick = { username, phone, password, balance ->
                        handleRegister(username, phone, password, balance) {
                            isLoginScreen = true
                        }
                    },
                    onNavigateToLogin = { isLoginScreen = true }
                )
            }
        }
    }

    private fun handleLogin(username: String, password: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            val result = authService.login(username, password)
            withContext(Dispatchers.Main) {
                when (result) {
                    is AuthResult.Success -> {
                        val user = result.user
                        TwoFactorAuthDialog(
                            context = this@MainActivity,
                            userPhone = user.phone,
                            onVerified = {
                                sessionManager.saveUserSession(user.userId, user.username)
                                Toast.makeText(this@MainActivity, "Welcome ${user.username}!", Toast.LENGTH_SHORT).show()
                                navigateToHome(user.userId, user.username)
                            }
                        ).show()
                    }
                    is AuthResult.Error -> {
                        Toast.makeText(this@MainActivity, result.message, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun handleRegister(
        username: String,
        phone: String,
        password: String,
        balance: Long,
        onSuccess: () -> Unit
    ) {
        lifecycleScope.launch(Dispatchers.IO) {
            val validation = authService.validateRegistration(username, phone, password)
            withContext(Dispatchers.Main) {
                when (validation) {
                    is RegistrationValidationResult.Error -> {
                        Toast.makeText(this@MainActivity, validation.message, Toast.LENGTH_SHORT).show()
                    }
                    is RegistrationValidationResult.Valid -> {
                        TwoFactorAuthDialog(
                            context = this@MainActivity,
                            userPhone = phone,
                            onVerified = {
                                completeRegistration(username, phone, password, balance, onSuccess)
                            }
                        ).show()
                    }
                }
            }
        }
    }

    private fun completeRegistration(
        username: String,
        phone: String,
        password: String,
        balance: Long,
        onSuccess: () -> Unit
    ) {
        lifecycleScope.launch(Dispatchers.IO) {
            authService.registerUser(username, phone, password, balance)

            withContext(Dispatchers.Main) {
                Toast.makeText(this@MainActivity, "Account created! Please login.", Toast.LENGTH_SHORT).show()
                onSuccess()
            }
        }
    }

    private fun navigateToHome(userId: Int, username: String) {
        val intent = Intent(this, HomeActivity::class.java).apply {
            putExtra("USER_ID", userId)
            putExtra("USERNAME", username)
        }
        startActivity(intent)
        finish()
    }
}