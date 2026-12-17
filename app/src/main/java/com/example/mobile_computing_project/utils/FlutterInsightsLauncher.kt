package com.example.mobile_computing_project.utils

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.example.mobile_computing_project.DataBase.Daf3aDatabase
import com.example.mobile_computing_project.DataBase.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object FlutterInsightsLauncher {

    fun launch(
        activity: ComponentActivity,
        userId: Int = SessionManager(activity).getUserId(),
        fallbackUsername: String = SessionManager(activity).getUsername()
    ) {
        val db = Daf3aDatabase.getInstance(activity)
        activity.lifecycleScope.launch(Dispatchers.IO) {
            val user = db.userDao().getById(userId)
            val transactions = db.transactionDao().getForUser(userId)

            val txArray = JSONArray()
            val nameCache = mutableMapOf<Int, String>()
            for (tx in transactions) {
                val isSent = tx.senderId == userId
                val counterparty = if (isSent) {
                    val targetId = tx.receiverId
                    if (targetId != null) {
                        nameCache.getOrPut(targetId) {
                            db.userDao().getById(targetId)?.username ?: "User #$targetId"
                        }
                    } else {
                        "Wallet (${tx.receiverPhone ?: "External"})"
                    }
                } else {
                    nameCache.getOrPut(tx.senderId) {
                        db.userDao().getById(tx.senderId)?.username ?: "User #${tx.senderId}"
                    }
                }
                txArray.put(
                    JSONObject().apply {
                        put("id", tx.transactionId)
                        put("counterparty", counterparty)
                        put("amount", tx.amount)
                        put("type", if (isSent) "SENT" else "RECEIVED")
                        put("timestamp", tx.timestamp)
                    }
                )
            }

            val payload = JSONObject().apply {
                put("userId", userId)
                put("username", user?.username ?: fallbackUsername)
                put("balance", user?.balance ?: 0L)
                put("transactions", txArray)
            }.toString()

            withContext(Dispatchers.Main) {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("daf3a-flutter://insights")).apply {
                    putExtra("INSIGHTS_PAYLOAD", payload)
                }
                try {
                    activity.startActivity(intent)
                } catch (e: ActivityNotFoundException) {
                    Toast.makeText(
                        activity,
                        "Please install the Daf3a Insights Flutter app first",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }
}
