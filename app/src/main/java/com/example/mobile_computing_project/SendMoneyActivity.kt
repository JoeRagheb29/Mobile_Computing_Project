package com.example.mobile_computing_project

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.example.mobile_computing_project.DataBase.Daf3aDatabase
import com.example.mobile_computing_project.DataBase.SessionManager
import com.example.mobile_computing_project.DataBase.UserEntity
import com.example.mobile_computing_project.services.Daf3aValidationResult
import com.example.mobile_computing_project.services.InputValidationResult
import com.example.mobile_computing_project.services.TransferService
import com.example.mobile_computing_project.services.WalletValidationResult
import com.example.mobile_computing_project.ui.TwoFactorAuthDialog
import com.example.mobile_computing_project.ui.theme.Mobile_Computing_ProjectTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SendMoneyActivity : ComponentActivity() {

    private lateinit var db: Daf3aDatabase
    private lateinit var transferService: TransferService
    private var userId = -1
    private var balance by mutableStateOf(0L)
    private var pickedPhone by mutableStateOf("")
    private var clearTrigger by mutableStateOf(0)

    // Receives the contact the user picked from the system contacts list
    private val pickContactLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val uri = result.data?.data ?: return@registerForActivityResult
            val projection = arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER)
            contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    pickedPhone = normalizePhone(cursor.getString(0) ?: "")
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Get the logged in user id sent from the previous activity,
        // fall back to the saved session if it is missing
        val sessionManager = SessionManager(this)
        userId = intent.getIntExtra(EXTRA_USER_ID, sessionManager.getUserId())
        db = Daf3aDatabase.getInstance(this)
        transferService = TransferService(db.userDao(), db.transactionDao())

        val rawRecipient = (intent.getStringExtra(EXTRA_PREFILL_PHONE)
            ?: intent.getStringExtra(EXTRA_PREFILL_RECIPIENT)).orEmpty().trim()
        val prefillAmount = intent.getStringExtra(EXTRA_PREFILL_AMOUNT)?.trim().orEmpty()
        val prefillMethod = intent.getStringExtra(EXTRA_PREFILL_METHOD)?.trim().orEmpty().ifEmpty { "Daf3a" }

        val isPhoneLike = rawRecipient.isNotEmpty() &&
            rawRecipient.any { it.isDigit() } &&
            rawRecipient.all { it.isDigit() || it in "+- ()" }
        if (isPhoneLike) {
            pickedPhone = normalizePhone(rawRecipient)
        }

        // Load the sender balance in a different scope, update the UI on the main thread
        lifecycleScope.launch(Dispatchers.IO) {
            val userDao = db.userDao()
            val sender = userDao.getById(userId)
            val matchedReceiver = if (rawRecipient.isNotEmpty() && pickedPhone.isEmpty()) {
                userDao.getByUsername(rawRecipient)
                    ?: userDao.getByUsername(rawRecipient.lowercase())
                    ?: userDao.getByUsername(rawRecipient.replaceFirstChar { it.uppercase() })
            } else {
                null
            }
            withContext(Dispatchers.Main) {
                if (sender == null) {
                    showMessage("User not found")
                    finish()
                } else {
                    balance = sender.balance
                    if (matchedReceiver != null) {
                        pickedPhone = normalizePhone(matchedReceiver.phone)
                    }
                }
            }
        }

        setContent {
            Mobile_Computing_ProjectTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    SendMoneyScreen(
                        balance = balance,
                        onContactsClick = { openContacts() },
                        onSendClick = { phone, amount, method ->
                            onSendClicked(phone, amount, method)
                        },
                        modifier = Modifier.padding(innerPadding),
                        pickedPhone = pickedPhone,
                        clearTrigger = clearTrigger,
                        onBackClick = { finish() },
                        initialAmount = prefillAmount,
                        initialMethod = prefillMethod
                    )
                }
            }
        }
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    // Opens the contacts list on top of the app so the user can choose a number
    private fun openContacts() {
        val intent = Intent(
            Intent.ACTION_PICK,
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        )
        try {
            pickContactLauncher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            showMessage("No contacts app found")
        }
    }

    private fun normalizePhone(raw: String): String {
        return transferService.normalizePhone(raw)
    }

    // Returns the amount as a number, or null if the input is not valid
    private fun validateInput(phone: String, amountText: String): Long? {
        return when (val result = transferService.validateTransferInput(phone, amountText)) {
            is InputValidationResult.Valid -> result.amount
            is InputValidationResult.Error -> {
                showMessage(result.message)
                null
            }
        }
    }

    private fun onSendClicked(phone: String, amountText: String, method: String) {
        val amount = validateInput(phone.trim(), amountText.trim()) ?: return

        if (method == "Daf3a") {
            sendByDaf3a(phone.trim(), amount)
        } else {
            sendByWallet(phone.trim(), amount)
        }
    }

    private fun sendByDaf3a(phone: String, amount: Long) {
        lifecycleScope.launch(Dispatchers.IO) {
            when (val validation = transferService.validateDaf3aTransfer(userId, phone, amount)) {
                is Daf3aValidationResult.Error -> {
                    withContext(Dispatchers.Main) { showMessage(validation.message) }
                }
                is Daf3aValidationResult.Valid -> {
                    withContext(Dispatchers.Main) {
                        TwoFactorAuthDialog(this@SendMoneyActivity, validation.sender.phone) {
                            performDaf3aTransfer(validation.sender, validation.receiver, amount)
                        }.show()
                    }
                }
            }
        }
    }

    private fun performDaf3aTransfer(sender: UserEntity, receiver: UserEntity, amount: Long) {
        lifecycleScope.launch(Dispatchers.IO) {
            val result = transferService.executeDaf3aTransfer(sender, receiver, amount)
            val formattedDate = getCurrentFormattedDate()
            withContext(Dispatchers.Main) {
                balance = result.newSenderBalance
                pickedPhone = ""
                clearTrigger++
                TransactionReceiptActivity.start(
                    context = this@SendMoneyActivity,
                    txnId = System.currentTimeMillis().toString(),
                    amount = "$amount EGP",
                    sender = sender.phone,
                    receiver = receiver.phone,
                    date = formattedDate
                )
            }
        }
    }

    private fun sendByWallet(phone: String, amount: Long) {
        lifecycleScope.launch(Dispatchers.IO) {
            when (val validation = transferService.validateWalletTransfer(userId, phone, amount)) {
                is WalletValidationResult.Error -> {
                    withContext(Dispatchers.Main) { showMessage(validation.message) }
                }
                is WalletValidationResult.Valid -> {
                    withContext(Dispatchers.Main) {
                        TwoFactorAuthDialog(this@SendMoneyActivity, validation.sender.phone) {
                            performWalletTransfer(validation.sender, phone, amount)
                        }.show()
                    }
                }
            }
        }
    }

    private fun performWalletTransfer(sender: UserEntity, phone: String, amount: Long) {
        lifecycleScope.launch(Dispatchers.IO) {
            val result = transferService.executeWalletTransfer(sender, phone, amount)
            val formattedDate = getCurrentFormattedDate()
            withContext(Dispatchers.Main) {
                balance = result.newSenderBalance
                pickedPhone = ""
                clearTrigger++
                TransactionReceiptActivity.start(
                    context = this@SendMoneyActivity,
                    txnId = System.currentTimeMillis().toString(),
                    amount = "$amount EGP",
                    sender = sender.phone,
                    receiver = phone,
                    date = formattedDate
                )
            }
        }
    }

    private fun getCurrentFormattedDate(): String {
        val formatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        return formatter.format(Date())
    }

    companion object {
        const val EXTRA_USER_ID = "EXTRA_USER_ID"
        const val EXTRA_PREFILL_PHONE = "EXTRA_PREFILL_PHONE"
        const val EXTRA_PREFILL_RECIPIENT = "EXTRA_PREFILL_RECIPIENT"
        const val EXTRA_PREFILL_AMOUNT = "EXTRA_PREFILL_AMOUNT"
        const val EXTRA_PREFILL_METHOD = "EXTRA_PREFILL_METHOD"
    }
}