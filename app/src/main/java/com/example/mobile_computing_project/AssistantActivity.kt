package com.example.mobile_computing_project

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.lifecycleScope
import com.example.mobile_computing_project.DataBase.Daf3aDatabase
import com.example.mobile_computing_project.DataBase.SessionManager
import com.example.mobile_computing_project.agent.AgentActionExecutor
import com.example.mobile_computing_project.agent.AgentActionParser
import com.example.mobile_computing_project.agent.AgentChatHistoryStore
import com.example.mobile_computing_project.agent.AgentClient
import com.example.mobile_computing_project.agent.LocalChatHistoryStore
import com.example.mobile_computing_project.agent.LocalFallbackAgentClient
import com.example.mobile_computing_project.ui.AssistantMessage
import com.example.mobile_computing_project.ui.AssistantScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AssistantActivity : ComponentActivity() {

    private var currentUserId: Int = -1
    private var currentUsername: String = "User"
    private val messages = mutableStateListOf<AssistantMessage>()
    private val isLoading = mutableStateOf(false)

    // TODO(Member 1): Swap with GeminiAgentClient and ChatHistoryStorage once merged.
    private lateinit var agentClient: AgentClient
    private lateinit var chatHistoryStore: AgentChatHistoryStore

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

        val db = Daf3aDatabase.getInstance(this)
        agentClient = LocalFallbackAgentClient(db)
        chatHistoryStore = LocalChatHistoryStore(this)

        messages.clear()
        messages.addAll(chatHistoryStore.load(currentUserId))

        setContent {
            AssistantScreen(
                username = currentUsername,
                messages = messages,
                isLoading = isLoading.value,
                onSendMessage = { prompt -> sendPrompt(prompt) },
                onClearChat = { clearChat() },
                onBackClick = { finish() }
            )
        }
    }

    private fun sendPrompt(prompt: String) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty() || isLoading.value) return

        val userMessage = AssistantMessage(text = trimmed, isUser = true)
        messages.add(userMessage)
        chatHistoryStore.save(currentUserId, messages.toList())
        isLoading.value = true

        val historySnapshot = messages.toList()
        lifecycleScope.launch {
            try {
                val rawReply = withContext(Dispatchers.IO) {
                    agentClient.sendMessage(
                        userId = currentUserId,
                        username = currentUsername,
                        prompt = trimmed,
                        history = historySnapshot
                    )
                }

                // Parse via Member 3's AgentActionParser first so the clean reply (without
                // ||ACTION=... tags) is shown and saved before launching any target screen.
                val parsed = AgentActionParser.parse(rawReply)
                val cleanReply = parsed.displayText.ifBlank { "Done!" }
                messages.add(AssistantMessage(text = cleanReply, isUser = false))
                chatHistoryStore.save(currentUserId, messages.toList())

                parsed.primaryAction?.let { action ->
                    AgentActionExecutor.execute(
                        activity = this@AssistantActivity,
                        action = action,
                        userId = currentUserId
                    )
                }
            } catch (e: Exception) {
                val fallbackError = "Sorry, something went wrong. Please try again."
                messages.add(AssistantMessage(text = fallbackError, isUser = false))
                chatHistoryStore.save(currentUserId, messages.toList())
                Toast.makeText(
                    this@AssistantActivity,
                    e.message ?: fallbackError,
                    Toast.LENGTH_SHORT
                ).show()
            } finally {
                isLoading.value = false
            }
        }
    }

    private fun clearChat() {
        messages.clear()
        chatHistoryStore.clear(currentUserId)
        Toast.makeText(this, "Chat cleared", Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val EXTRA_USER_ID = "EXTRA_USER_ID"
        const val USERNAME = "USERNAME"
    }
}
