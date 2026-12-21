package com.example.mobile_computing_project.agent

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class ChatMessage(
    val role: String,
    val content: String
)

class ChatHistoryStorage(
    context: Context,
    userId: Int = -1
) {

    private val storage: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val historyKey: String = if (userId != -1) "${KEY_HISTORY}_$userId" else KEY_HISTORY

    fun loadHistory(): JSONArray {
        val raw = storage.getString(historyKey, "[]") ?: "[]"
        return try {
            JSONArray(raw)
        } catch (_: Exception) {
            JSONArray()
        }
    }

    fun loadMessages(): List<ChatMessage> {
        val history = loadHistory()
        val messages = ArrayList<ChatMessage>(history.length())
        for (i in 0 until history.length()) {
            val item = history.optJSONObject(i) ?: continue
            val role = item.optString("role")
            val content = item.optString("content")
            if (role.isNotBlank() && content.isNotBlank()) {
                messages.add(ChatMessage(role = role, content = content))
            }
        }
        return messages
    }

    fun appendMessage(role: String, content: String): JSONArray {
        val chatHistory = loadHistory()
        chatHistory.put(
            JSONObject()
                .put("role", role)
                .put("content", content)
        )
        val trimmed = trimToLimit(chatHistory)
        saveHistory(trimmed)
        return trimmed
    }

    fun appendExchange(userPrompt: String, assistantReply: String): JSONArray {
        val chatHistory = loadHistory()
        chatHistory.put(
            JSONObject()
                .put("role", "user")
                .put("content", userPrompt)
        )
        chatHistory.put(
            JSONObject()
                .put("role", "assistant")
                .put("content", assistantReply)
        )
        val trimmed = trimToLimit(chatHistory)
        saveHistory(trimmed)
        return trimmed
    }

    fun saveHistory(chatHistory: JSONArray) {
        val trimmed = trimToLimit(chatHistory)
        storage.edit()
            .putString(historyKey, trimmed.toString())
            .apply()
    }

    fun clearHistory() {
        storage.edit()
            .remove(historyKey)
            .apply()
    }

    private fun trimToLimit(chatHistory: JSONArray): JSONArray {
        if (chatHistory.length() <= MAX_HISTORY_MESSAGES) {
            return chatHistory
        }
        val trimmed = JSONArray()
        val startIndex = chatHistory.length() - MAX_HISTORY_MESSAGES
        for (i in startIndex until chatHistory.length()) {
            trimmed.put(chatHistory.getJSONObject(i))
        }
        return trimmed
    }

    companion object {
        private const val PREFS_NAME = "gemini_chat"
        private const val KEY_HISTORY = "history"
        private const val MAX_HISTORY_MESSAGES = 40
    }
}
