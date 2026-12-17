package com.example.mobile_computing_project.agent

import android.content.Intent
import androidx.activity.ComponentActivity
import com.example.mobile_computing_project.DataBase.SessionManager
import com.example.mobile_computing_project.HomeActivity
import com.example.mobile_computing_project.ProfileActivity
import com.example.mobile_computing_project.SendMoneyActivity
import com.example.mobile_computing_project.TransactionHistoryActivity
import com.example.mobile_computing_project.utils.FlutterInsightsLauncher

object AgentActionExecutor {

    fun processAndExecute(
        activity: ComponentActivity,
        rawResponse: String,
        userId: Int = SessionManager(activity).getUserId()
    ): ParsedAgentResponse {
        val parsed = AgentActionParser.parse(rawResponse)
        parsed.primaryAction?.let { action ->
            execute(activity, action, userId)
        }
        return parsed
    }

    fun execute(
        activity: ComponentActivity,
        action: AgentAction,
        userId: Int = SessionManager(activity).getUserId()
    ) {
        val resolvedUserId = if (userId != -1) userId else SessionManager(activity).getUserId()
        when (action) {
            is AgentAction.Navigate -> navigateTo(activity, action.target, resolvedUserId)
            is AgentAction.Send -> openPreFilledSendMoney(activity, action, resolvedUserId)
            is AgentAction.Recharge -> openPreFilledRecharge(activity, action, resolvedUserId)
            AgentAction.OpenFlutter -> FlutterInsightsLauncher.launch(activity, resolvedUserId)
        }
    }

    private fun navigateTo(
        activity: ComponentActivity,
        target: NavigationTarget,
        userId: Int
    ) {
        val intent = when (target) {
            NavigationTarget.HOME -> Intent(activity, HomeActivity::class.java).apply {
                putExtra("USER_ID", userId)
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            NavigationTarget.SEND_MONEY -> Intent(activity, SendMoneyActivity::class.java).apply {
                putExtra(SendMoneyActivity.EXTRA_USER_ID, userId)
            }
            NavigationTarget.HISTORY -> Intent(activity, TransactionHistoryActivity::class.java).apply {
                putExtra("EXTRA_USER_ID", userId)
            }
            NavigationTarget.PROFILE -> Intent(activity, ProfileActivity::class.java).apply {
                putExtra("EXTRA_USER_ID", userId)
            }
        }
        activity.startActivity(intent)
    }

    private fun openPreFilledSendMoney(
        activity: ComponentActivity,
        action: AgentAction.Send,
        userId: Int
    ) {
        val intent = Intent(activity, SendMoneyActivity::class.java).apply {
            putExtra(SendMoneyActivity.EXTRA_USER_ID, userId)
            if (action.recipient.isNotBlank()) {
                putExtra(SendMoneyActivity.EXTRA_PREFILL_RECIPIENT, action.recipient)
            }
            if (action.amount != null && action.amount > 0L) {
                putExtra(SendMoneyActivity.EXTRA_PREFILL_AMOUNT, action.amount.toString())
            }
            putExtra(SendMoneyActivity.EXTRA_PREFILL_METHOD, action.method.label)
        }
        activity.startActivity(intent)
    }

    private fun openPreFilledRecharge(
        activity: ComponentActivity,
        action: AgentAction.Recharge,
        userId: Int
    ) {
        val intent = Intent(activity, HomeActivity::class.java).apply {
            putExtra("USER_ID", userId)
            putExtra(HomeActivity.EXTRA_OPEN_RECHARGE, true)
            if (action.amount != null && action.amount > 0L) {
                putExtra(HomeActivity.EXTRA_PREFILL_RECHARGE_AMOUNT, action.amount.toString())
            }
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        activity.startActivity(intent)
    }
}
