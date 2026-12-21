package com.example.mobile_computing_project

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import com.example.mobile_computing_project.DataBase.SessionManager
import com.example.mobile_computing_project.ui.AssistantMessage
import com.example.mobile_computing_project.ui.AssistantScreen

class AssistantActivity : ComponentActivity() {

    private var currentUserId: Int = -1
    private var currentUsername: String = "User"
    private val messages = mutableStateListOf<AssistantMessage>()
    private val isLoading = mutableStateOf(false)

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
            AssistantScreen(
                username = currentUsername,
                messages = messages,
                isLoading = isLoading.value,
                onSendMessage = { prompt ->
                    messages.add(AssistantMessage(text = prompt, isUser = true))
                },
                onClearChat = {
                    messages.clear()
                },
                onBackClick = { finish() }
            )
        }
    }

    companion object {
        const val EXTRA_USER_ID = "EXTRA_USER_ID"
        const val USERNAME = "USERNAME"
    }
}
