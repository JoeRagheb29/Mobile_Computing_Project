package com.example.mobile_computing_project.agent

import android.content.Context
import com.example.mobile_computing_project.DataBase.Daf3aDatabase
import com.example.mobile_computing_project.ui.AssistantMessage
import org.json.JSONArray
import org.json.JSONObject

/**
 * Contract for the AI chat backend.
 *
 * TODO(Member 1): Replace [LocalFallbackAgentClient] in AssistantActivity with
 * an adapter wrapping Member 1's `GeminiAgentClient` once merged into master.
 */
interface AgentClient {
    suspend fun sendMessage(
        userId: Int,
        username: String,
        prompt: String,
        history: List<AssistantMessage>
    ): String
}

/**
 * Contract for persisting conversation history per user.
 *
 * TODO(Member 1): Replace [LocalChatHistoryStore] in AssistantActivity with
 * an adapter wrapping Member 1's `ChatHistoryStorage` once merged into master.
 */
interface AgentChatHistoryStore {
    fun load(userId: Int): List<AssistantMessage>
    fun save(userId: Int, messages: List<AssistantMessage>)
    fun clear(userId: Int)
}

/**
 * Adapter connecting Member 1's [AgentPromptBuilder] + [GeminiAgentClient]
 * to [AssistantActivity]'s [AgentClient] contract.
 */
class GeminiAgentClientAdapter(
    private val db: Daf3aDatabase,
    private val geminiClient: GeminiAgentClient = GeminiAgentClient()
) : AgentClient {

    override suspend fun sendMessage(
        userId: Int,
        username: String,
        prompt: String,
        history: List<AssistantMessage>
    ): String {
        val systemPrompt = AgentPromptBuilder.buildForUser(db, userId)

        // AssistantActivity appends the current user prompt to history before calling sendMessage,
        // so exclude that trailing entry to avoid duplicating the current message in the request.
        val previousMessages = if (history.lastOrNull()?.isUser == true &&
            history.lastOrNull()?.text == prompt
        ) {
            history.dropLast(1)
        } else {
            history
        }

        val chatHistory = JSONArray()
        for (msg in previousMessages) {
            chatHistory.put(
                JSONObject()
                    .put("role", if (msg.isUser) "user" else "assistant")
                    .put("content", msg.text)
            )
        }

        return when (val result = geminiClient.sendMessage(prompt, systemPrompt, chatHistory)) {
            is GeminiResult.Success -> result.reply
            is GeminiResult.Error -> throw IllegalStateException(result.message)
        }
    }
}

/**
 * Adapter connecting Member 1's [ChatHistoryStorage] to [AgentChatHistoryStore].
 */
class ChatHistoryStorageAdapter(
    private val context: Context
) : AgentChatHistoryStore {

    override fun load(userId: Int): List<AssistantMessage> {
        return ChatHistoryStorage(context, userId)
            .loadMessages()
            .mapIndexed { index, msg ->
                AssistantMessage(
                    id = "$userId-$index-${msg.role}",
                    text = msg.content,
                    isUser = msg.role == "user"
                )
            }
    }

    override fun save(userId: Int, messages: List<AssistantMessage>) {
        val array = JSONArray()
        for (msg in messages) {
            array.put(
                JSONObject()
                    .put("role", if (msg.isUser) "user" else "assistant")
                    .put("content", msg.text)
            )
        }
        ChatHistoryStorage(context, userId).saveHistory(array)
    }

    override fun clear(userId: Int) {
        ChatHistoryStorage(context, userId).clearHistory()
    }
}

/**
 * Temporary SharedPreferences-backed history store used until Member 1's
 * `ChatHistoryStorage` lands.
 */
class LocalChatHistoryStore(context: Context) : AgentChatHistoryStore {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(userId: Int): List<AssistantMessage> {
        val raw = prefs.getString(keyForUser(userId), null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val text = obj.optString("text")
                    if (text.isBlank()) continue
                    add(
                        AssistantMessage(
                            id = obj.optString("id").ifBlank { "$i-${obj.optLong("timestamp")}" },
                            text = text,
                            isUser = obj.optBoolean("isUser", false),
                            timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    override fun save(userId: Int, messages: List<AssistantMessage>) {
        val array = JSONArray()
        for (msg in messages) {
            array.put(
                JSONObject().apply {
                    put("id", msg.id)
                    put("text", msg.text)
                    put("isUser", msg.isUser)
                    put("timestamp", msg.timestamp)
                }
            )
        }
        prefs.edit().putString(keyForUser(userId), array.toString()).apply()
    }

    override fun clear(userId: Int) {
        prefs.edit().remove(keyForUser(userId)).apply()
    }

    private fun keyForUser(userId: Int): String = "CHAT_HISTORY_$userId"

    companion object {
        private const val PREFS_NAME = "Daf3aChatPrefs"
    }
}

/**
 * Temporary local fallback client used until Member 1's `GeminiAgentClient` lands.
 * Reads live wallet data from Room and emits standard `||ACTION=...||` tags so the
 * full UI -> AgentActionParser -> AgentActionExecutor pipeline works end-to-end.
 */
class LocalFallbackAgentClient(
    private val db: Daf3aDatabase
) : AgentClient {

    private val egyptPhoneRegex = Regex("""01[0125]\d{8}""")
    private val amountRegex = Regex("""\b(\d+)\b""")

    override suspend fun sendMessage(
        userId: Int,
        username: String,
        prompt: String,
        history: List<AssistantMessage>
    ): String {
        val lower = prompt.lowercase()
        val user = db.userDao().getById(userId)

        return when {
            "balance" in lower || "how much" in lower || "رصيد" in lower -> {
                val balance = user?.balance ?: 0L
                "Your current Daf3a balance is $balance EGP."
            }

            "insight" in lower || "flutter" in lower || "chart" in lower || "spending" in lower -> {
                "Opening your Spending Insights now.\n||ACTION=OPEN_FLUTTER||"
            }

            "history" in lower || "transaction" in lower || "recent" in lower || "سجل" in lower -> {
                val count = db.transactionDao().getForUser(userId).size
                "You have $count transaction(s). Opening your transaction history.\n||ACTION=NAVIGATE:HISTORY||"
            }

            "profile" in lower || "account" in lower || "my phone" in lower || "بروفايل" in lower -> {
                "Opening your profile screen.\n||ACTION=NAVIGATE:PROFILE||"
            }

            "home" in lower || "dashboard" in lower || "الرئيسية" in lower -> {
                "Taking you back to the Home screen.\n||ACTION=NAVIGATE:HOME||"
            }

            "recharge" in lower || "top up" in lower || "topup" in lower || "شحن" in lower -> {
                val amount = amountRegex.find(prompt)?.groupValues?.get(1)?.toLongOrNull()
                if (amount != null && amount > 0L) {
                    "Sure, opening Recharge pre-filled with $amount EGP.\n||ACTION=RECHARGE:$amount||"
                } else {
                    "Sure, opening Recharge for you.\n||ACTION=RECHARGE||"
                }
            }

            "send" in lower || "transfer" in lower || "pay" in lower || "حول" in lower -> {
                val phone = egyptPhoneRegex.find(prompt)?.value
                val promptWithoutPhone = if (phone != null) prompt.replace(phone, " ") else prompt
                val amount = amountRegex.find(promptWithoutPhone)?.groupValues?.get(1)?.toLongOrNull()
                if (phone != null || (amount != null && amount > 0L)) {
                    val recipientPart = phone.orEmpty()
                    val amountPart = amount?.toString().orEmpty()
                    val method = if ("wallet" in lower) "Wallet" else "Daf3a"
                    "Opening Send Money with your transfer details pre-filled.\n||ACTION=SEND:$recipientPart:$amountPart:$method||"
                } else {
                    "Opening Send Money for you.\n||ACTION=NAVIGATE:SEND_MONEY||"
                }
            }

            else -> {
                "Hi $username! I'm running in local mode right now until GeminiAgentClient is merged. Try asking: \"What's my balance?\", \"Open Insights\", \"Show my history\", \"Recharge 100 EGP\", or \"Send money\"."
            }
        }
    }
}
