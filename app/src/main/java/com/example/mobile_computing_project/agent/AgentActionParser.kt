package com.example.mobile_computing_project.agent

enum class NavigationTarget {
    HOME,
    SEND_MONEY,
    HISTORY,
    PROFILE
}

enum class TransferMethod(val label: String) {
    DAF3A("Daf3a"),
    WALLET("Wallet")
}

sealed class AgentAction {
    data class Navigate(val target: NavigationTarget) : AgentAction()
    data class Send(
        val recipient: String,
        val amount: Long?,
        val method: TransferMethod = TransferMethod.DAF3A
    ) : AgentAction()
    data class Recharge(val amount: Long?) : AgentAction()
    object OpenFlutter : AgentAction()
}

data class ParsedAgentResponse(
    val displayText: String,
    val actions: List<AgentAction>
) {
    val primaryAction: AgentAction?
        get() = actions.firstOrNull()
}

object AgentActionParser {

    private val actionPattern = Regex(
        """`?\|\|\s*ACTION\s*=\s*([^\r\n`]+?)(?:\s*\|\|`?|`?$)""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)
    )

    fun parse(rawText: String): ParsedAgentResponse {
        if (rawText.isBlank()) {
            return ParsedAgentResponse(displayText = "", actions = emptyList())
        }

        val parsedActions = actionPattern.findAll(rawText)
            .mapNotNull { match -> parsePayload(match.groupValues[1]) }
            .toList()

        val cleanText = stripActions(rawText)
        return ParsedAgentResponse(
            displayText = cleanText,
            actions = parsedActions
        )
    }

    fun stripActions(rawText: String): String {
        return rawText
            .replace(actionPattern, "")
            .lines()
            .joinToString("\n") { it.trimEnd() }
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    private fun parsePayload(rawPayload: String): AgentAction? {
        val cleaned = rawPayload.trim().trim('|').trim()
        if (cleaned.isEmpty()) return null

        val delimiter = when {
            ';' in cleaned -> ';'
            ':' in cleaned -> ':'
            '|' in cleaned -> '|'
            ',' in cleaned -> ','
            else -> ':'
        }

        val parts = cleaned.split(delimiter).map { it.trim() }
        val command = parts.firstOrNull()?.uppercase() ?: return null
        val args = parts.drop(1)

        return when (command) {
            "NAVIGATE", "NAV", "OPEN" -> parseNavigate(args.firstOrNull())
            "SEND", "SEND_MONEY", "TRANSFER" -> parseSend(args)
            "RECHARGE", "TOPUP", "TOP_UP" -> AgentAction.Recharge(parseAmount(args.firstOrNull()))
            "OPEN_FLUTTER", "FLUTTER", "INSIGHTS", "SPENDING_INSIGHTS" -> AgentAction.OpenFlutter
            else -> null
        }
    }

    private fun parseNavigate(rawTarget: String?): AgentAction? {
        val target = cleanArg(rawTarget ?: return null).uppercase()
        return when (target) {
            "HOME", "DASHBOARD" -> AgentAction.Navigate(NavigationTarget.HOME)
            "SEND", "SEND_MONEY", "SENDMONEY", "TRANSFER" -> AgentAction.Navigate(NavigationTarget.SEND_MONEY)
            "HISTORY", "TRANSACTIONS", "TRANSACTION_HISTORY", "TRANSACTIONHISTORY" -> AgentAction.Navigate(NavigationTarget.HISTORY)
            "PROFILE", "ACCOUNT" -> AgentAction.Navigate(NavigationTarget.PROFILE)
            "FLUTTER", "INSIGHTS", "SPENDING_INSIGHTS" -> AgentAction.OpenFlutter
            else -> null
        }
    }

    private fun parseSend(args: List<String>): AgentAction {
        val recipient = args.getOrNull(0)?.let { cleanArg(it) }.orEmpty()
        val amount = parseAmount(args.getOrNull(1))
        val rawMethod = args.getOrNull(2)?.let { cleanArg(it) }.orEmpty()
        val method = if (rawMethod.equals("Wallet", ignoreCase = true)) {
            TransferMethod.WALLET
        } else {
            TransferMethod.DAF3A
        }
        return AgentAction.Send(
            recipient = recipient,
            amount = amount,
            method = method
        )
    }

    private fun parseAmount(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val cleaned = cleanArg(raw)
            .uppercase()
            .replace("EGP", "")
            .replace(",", "")
            .trim()
        val numeric = cleaned.toLongOrNull() ?: cleaned.toDoubleOrNull()?.toLong()
        return numeric?.takeIf { it > 0L }
    }

    private fun cleanArg(raw: String): String {
        return raw.substringAfter('=', raw).trim()
    }
}
