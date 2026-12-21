package com.example.mobile_computing_project

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mobile_computing_project.DataBase.SessionManager
import com.example.mobile_computing_project.ui.Daf3aBackground
import com.example.mobile_computing_project.ui.Daf3aPrimary

class AssistantActivity : ComponentActivity() {

    private var currentUserId: Int = -1
    private var currentUsername: String = "User"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val sessionManager = SessionManager(this)
        currentUserId = intent.getIntExtra(EXTRA_USER_ID, -1)
            .takeIf { it != -1 }
            ?: intent.getIntExtra("USER_ID", -1)
                .takeIf { it != -1 }
            ?: sessionManager.getUserId()

        currentUsername = intent.getStringExtra(USERNAME)
            ?.takeIf { it.isNotBlank() }
            ?: sessionManager.getUsername()

        setContent {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Daf3aBackground)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Daf3a AI Assistant ($currentUsername)",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Daf3aPrimary
                )
            }
        }
    }

    companion object {
        const val EXTRA_USER_ID = "EXTRA_USER_ID"
        const val USERNAME = "USERNAME"
    }
}
