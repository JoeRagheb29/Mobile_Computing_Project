package com.example.mobile_computing_project

import com.example.mobile_computing_project.agent.AgentAction
import com.example.mobile_computing_project.agent.AgentActionParser
import com.example.mobile_computing_project.agent.NavigationTarget
import com.example.mobile_computing_project.agent.TransferMethod
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.empty
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.hasItem
import org.hamcrest.Matchers.notNullValue
import org.hamcrest.Matchers.nullValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentActionParserTest {

    // --- Plain Replies & Blank Input ---

    @Test
    fun `test parse returns empty result for blank input`() {
        val result = AgentActionParser.parse("   ")

        assertEquals("", result.displayText)
        assertThat(result.actions, empty<AgentAction>())
        assertNull(result.primaryAction)
    }

    @Test
    fun `test parse preserves plain reply with no action tags`() {
        val reply = "Your current balance is 1,500 EGP."
        val result = AgentActionParser.parse(reply)

        assertEquals(reply, result.displayText)
        assertTrue(result.actions.isEmpty())
        assertThat(result.primaryAction, nullValue())
    }

    // --- Valid NAVIGATE Commands ---

    @Test
    fun `test parse extracts NAVIGATE HISTORY and strips action tag`() {
        val raw = "Opening your transaction history.\n||ACTION=NAVIGATE:HISTORY||"
        val result = AgentActionParser.parse(raw)

        assertEquals("Opening your transaction history.", result.displayText)
        assertEquals(1, result.actions.size)
        assertEquals(AgentAction.Navigate(NavigationTarget.HISTORY), result.primaryAction)
    }

    @Test
    fun `test parse supports all navigation targets and is case insensitive`() {
        val homeResult = AgentActionParser.parse("||ACTION=NAVIGATE:HOME||")
        val sendResult = AgentActionParser.parse("||ACTION=NAVIGATE:SEND_MONEY||")
        val profileResult = AgentActionParser.parse("||action=navigate:profile||")

        assertEquals(AgentAction.Navigate(NavigationTarget.HOME), homeResult.primaryAction)
        assertEquals(AgentAction.Navigate(NavigationTarget.SEND_MONEY), sendResult.primaryAction)
        assertEquals(AgentAction.Navigate(NavigationTarget.PROFILE), profileResult.primaryAction)
    }

    // --- Valid SEND Commands ---

    @Test
    fun `test parse extracts SEND command with default Daf3a method`() {
        val raw = "Sure, preparing your transfer.\n||ACTION=SEND:01012345678:250||"
        val result = AgentActionParser.parse(raw)

        assertEquals("Sure, preparing your transfer.", result.displayText)
        assertThat(result.primaryAction, notNullValue())
        assertEquals(
            AgentAction.Send(
                recipient = "01012345678",
                amount = 250L,
                method = TransferMethod.DAF3A
            ),
            result.primaryAction
        )
    }

    @Test
    fun `test parse extracts SEND command with Wallet method and formatted amount`() {
        val raw = "Sending to external wallet.\n||ACTION=SEND:01198765432:1,200 EGP:Wallet||"
        val result = AgentActionParser.parse(raw)

        assertEquals("Sending to external wallet.", result.displayText)
        assertEquals(
            AgentAction.Send(
                recipient = "01198765432",
                amount = 1200L,
                method = TransferMethod.WALLET
            ),
            result.primaryAction
        )
    }

    @Test
    fun `test parse extracts SEND command when amount is omitted`() {
        val result = AgentActionParser.parse("||ACTION=SEND:ahmed||")

        assertEquals(
            AgentAction.Send(
                recipient = "ahmed",
                amount = null,
                method = TransferMethod.DAF3A
            ),
            result.primaryAction
        )
    }

    // --- Valid RECHARGE Commands ---

    @Test
    fun `test parse extracts RECHARGE command with positive amount`() {
        val raw = "Topping up your wallet.\n||ACTION=RECHARGE:500||"
        val result = AgentActionParser.parse(raw)

        assertEquals("Topping up your wallet.", result.displayText)
        assertEquals(AgentAction.Recharge(500L), result.primaryAction)
    }

    @Test
    fun `test parse extracts RECHARGE with null amount when missing or non positive`() {
        val noAmountResult = AgentActionParser.parse("||ACTION=RECHARGE||")
        val negativeAmountResult = AgentActionParser.parse("||ACTION=RECHARGE:-50||")

        assertEquals(AgentAction.Recharge(null), noAmountResult.primaryAction)
        assertEquals(AgentAction.Recharge(null), negativeAmountResult.primaryAction)
    }

    // --- Valid OPEN_FLUTTER Commands ---

    @Test
    fun `test parse extracts OPEN_FLUTTER command`() {
        val raw = "Here are your spending insights!\n||ACTION=OPEN_FLUTTER||"
        val result = AgentActionParser.parse(raw)

        assertEquals("Here are your spending insights!", result.displayText)
        assertThat(result.primaryAction, equalTo<AgentAction?>(AgentAction.OpenFlutter))
    }

    @Test
    fun `test parse maps NAVIGATE INSIGHTS alias to OpenFlutter`() {
        val result = AgentActionParser.parse("||ACTION=NAVIGATE:INSIGHTS||")

        assertEquals(AgentAction.OpenFlutter, result.primaryAction)
    }

    // --- Malformed || Strings ---

    @Test
    fun `test parse ignores stray pipes without ACTION keyword`() {
        val raw = "Just some text || random pipes || here"
        val result = AgentActionParser.parse(raw)

        assertThat(result.displayText, containsString("random pipes"))
        assertTrue(result.actions.isEmpty())
        assertNull(result.primaryAction)
    }

    @Test
    fun `test parse ignores malformed ACTION without equals sign`() {
        val raw = "Hello ||ACTION NAVIGATE:HOME||"
        val result = AgentActionParser.parse(raw)

        assertEquals(raw, result.displayText)
        assertTrue(result.actions.isEmpty())
        assertNull(result.primaryAction)
    }

    @Test
    fun `test parse ignores empty ACTION payload`() {
        val raw = "Hello\n||ACTION=||"
        val result = AgentActionParser.parse(raw)

        assertEquals("Hello", result.displayText)
        assertTrue(result.actions.isEmpty())
        assertNull(result.primaryAction)
    }

    @Test
    fun `test parse ignores unknown command and unknown navigation target`() {
        val unknownCommand = AgentActionParser.parse("Done.\n||ACTION=DELETE_ALL||")
        val unknownTarget = AgentActionParser.parse("||ACTION=NAVIGATE:UNKNOWN_SCREEN||")
        val missingTarget = AgentActionParser.parse("||ACTION=NAVIGATE||")

        assertEquals("Done.", unknownCommand.displayText)
        assertTrue(unknownCommand.actions.isEmpty())
        assertNull(unknownTarget.primaryAction)
        assertNull(missingTarget.primaryAction)
    }

    // --- Semicolon Delimiter & Key=Value Formats (Lab 07 Slide 36) ---

    @Test
    fun `test parse supports semicolon delimited KEY=VAL action syntax`() {
        val navResult = AgentActionParser.parse("Opening history.||ACTION=NAVIGATE;TARGET=HISTORY||")
        val sendResult = AgentActionParser.parse(
            "Preparing transfer.||ACTION=SEND;TO=01012345678;AMOUNT=350;METHOD=Wallet||"
        )
        val rechargeResult = AgentActionParser.parse("Opening recharge.||ACTION=RECHARGE;AMOUNT=250||")

        assertEquals("Opening history.", navResult.displayText)
        assertEquals(AgentAction.Navigate(NavigationTarget.HISTORY), navResult.primaryAction)

        assertEquals("Preparing transfer.", sendResult.displayText)
        assertEquals(
            AgentAction.Send(
                recipient = "01012345678",
                amount = 350L,
                method = TransferMethod.WALLET
            ),
            sendResult.primaryAction
        )

        assertEquals("Opening recharge.", rechargeResult.displayText)
        assertEquals(AgentAction.Recharge(250L), rechargeResult.primaryAction)
    }

    // --- Multiple Actions ---

    @Test
    fun `test parse handles multiple actions and sets primaryAction to the first`() {
        val raw = "Opening insights and history.\n||ACTION=OPEN_FLUTTER||\n||ACTION=NAVIGATE:HISTORY||"
        val result = AgentActionParser.parse(raw)

        assertEquals("Opening insights and history.", result.displayText)
        assertEquals(2, result.actions.size)
        assertThat(result.actions, hasItem<AgentAction>(AgentAction.OpenFlutter))
        assertThat(result.actions, hasItem<AgentAction>(AgentAction.Navigate(NavigationTarget.HISTORY)))
        assertEquals(AgentAction.OpenFlutter, result.primaryAction)
    }
}
