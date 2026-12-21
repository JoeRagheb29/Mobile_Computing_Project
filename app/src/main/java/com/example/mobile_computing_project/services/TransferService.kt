package com.example.mobile_computing_project.services

import com.example.mobile_computing_project.DataBase.TransactionDao
import com.example.mobile_computing_project.DataBase.TransactionEntity
import com.example.mobile_computing_project.DataBase.UserDao
import com.example.mobile_computing_project.DataBase.UserEntity

sealed class InputValidationResult {
    data class Valid(val amount: Long) : InputValidationResult()
    data class Error(val message: String) : InputValidationResult()
}

sealed class Daf3aValidationResult {
    data class Valid(val sender: UserEntity, val receiver: UserEntity) : Daf3aValidationResult()
    data class Error(val message: String) : Daf3aValidationResult()
}

sealed class WalletValidationResult {
    data class Valid(val sender: UserEntity) : WalletValidationResult()
    data class Error(val message: String) : WalletValidationResult()
}

sealed class TransferResult {
    data class Success(val newSenderBalance: Long, val transactionId: Long) : TransferResult()
    data class Error(val message: String) : TransferResult()
}

sealed class RechargeResult {
    data class Success(val newBalance: Long) : RechargeResult()
    data class Error(val message: String) : RechargeResult()
}

class TransferService(
    private val userDao: UserDao,
    private val transactionDao: TransactionDao
) {

    // Turns +20 100 123 4567 or 0020... into 0100... so it passes the validation
    fun normalizePhone(raw: String): String {
        var number = raw.filter { it.isDigit() || it == '+' }
        if (number.startsWith("+20")) number = "0" + number.removePrefix("+20")
        else if (number.startsWith("0020")) number = "0" + number.removePrefix("0020")
        return number
    }

    // Wallet number structure: 11 digits starting with 010, 011, 012 or 015
    fun isValidPhone(phone: String): Boolean {
        return Regex("^01[0125][0-9]{8}$").matches(phone)
    }

    fun validateTransferInput(phone: String, amountText: String): InputValidationResult {
        if (phone.isEmpty() || amountText.isEmpty()) {
            return InputValidationResult.Error("Please fill all fields")
        }

        val amount = amountText.toLongOrNull()
        if (amount == null || amount <= 0L) {
            return InputValidationResult.Error("Enter a valid amount")
        }

        if (!isValidPhone(phone)) {
            return InputValidationResult.Error("Invalid phone number")
        }

        return InputValidationResult.Valid(amount)
    }

    suspend fun validateDaf3aTransfer(
        senderId: Int,
        receiverPhone: String,
        amount: Long
    ): Daf3aValidationResult {
        if (amount <= 0L) {
            return Daf3aValidationResult.Error("Enter a valid amount")
        }
        if (!isValidPhone(receiverPhone)) {
            return Daf3aValidationResult.Error("Invalid phone number")
        }

        val sender = userDao.getById(senderId)
            ?: return Daf3aValidationResult.Error("Sender not found")
        val receiver = userDao.getByPhone(receiverPhone)
            ?: return Daf3aValidationResult.Error("Receiver is not registered in Daf3a")

        if (receiver.userId == sender.userId) {
            return Daf3aValidationResult.Error("You cannot send money to yourself")
        }
        if (sender.balance < amount) {
            return Daf3aValidationResult.Error("Insufficient balance")
        }

        return Daf3aValidationResult.Valid(sender, receiver)
    }

    suspend fun executeDaf3aTransfer(
        sender: UserEntity,
        receiver: UserEntity,
        amount: Long,
        timestamp: Long = System.currentTimeMillis()
    ): TransferResult.Success {
        val newSenderBalance = sender.balance - amount
        val newReceiverBalance = receiver.balance + amount

        userDao.updateBalance(sender.userId, newSenderBalance)
        userDao.updateBalance(receiver.userId, newReceiverBalance)
        val txnId = transactionDao.insert(
            TransactionEntity(
                senderId = sender.userId,
                receiverId = receiver.userId,
                amount = amount,
                timestamp = timestamp
            )
        )
        return TransferResult.Success(newSenderBalance, txnId)
    }

    suspend fun transferByDaf3a(
        senderId: Int,
        receiverPhone: String,
        amount: Long,
        timestamp: Long = System.currentTimeMillis()
    ): TransferResult {
        return when (val validation = validateDaf3aTransfer(senderId, receiverPhone, amount)) {
            is Daf3aValidationResult.Error -> TransferResult.Error(validation.message)
            is Daf3aValidationResult.Valid -> {
                executeDaf3aTransfer(validation.sender, validation.receiver, amount, timestamp)
            }
        }
    }

    suspend fun validateWalletTransfer(
        senderId: Int,
        receiverPhone: String,
        amount: Long
    ): WalletValidationResult {
        if (amount <= 0L) {
            return WalletValidationResult.Error("Enter a valid amount")
        }
        if (!isValidPhone(receiverPhone)) {
            return WalletValidationResult.Error("Invalid phone number")
        }

        val sender = userDao.getById(senderId)
            ?: return WalletValidationResult.Error("Sender not found")

        if (receiverPhone == sender.phone) {
            return WalletValidationResult.Error("You cannot send money to yourself")
        }
        if (sender.balance < amount) {
            return WalletValidationResult.Error("Insufficient balance")
        }

        return WalletValidationResult.Valid(sender)
    }

    suspend fun executeWalletTransfer(
        sender: UserEntity,
        receiverPhone: String,
        amount: Long,
        timestamp: Long = System.currentTimeMillis()
    ): TransferResult.Success {
        val newSenderBalance = sender.balance - amount

        userDao.updateBalance(sender.userId, newSenderBalance)
        val txnId = transactionDao.insert(
            TransactionEntity(
                senderId = sender.userId,
                receiverId = null,
                receiverPhone = receiverPhone,
                amount = amount,
                timestamp = timestamp
            )
        )
        return TransferResult.Success(newSenderBalance, txnId)
    }

    suspend fun transferByWallet(
        senderId: Int,
        receiverPhone: String,
        amount: Long,
        timestamp: Long = System.currentTimeMillis()
    ): TransferResult {
        return when (val validation = validateWalletTransfer(senderId, receiverPhone, amount)) {
            is WalletValidationResult.Error -> TransferResult.Error(validation.message)
            is WalletValidationResult.Valid -> {
                executeWalletTransfer(validation.sender, receiverPhone, amount, timestamp)
            }
        }
    }

    suspend fun recharge(userId: Int, amount: Long): RechargeResult {
        if (amount <= 0L) {
            return RechargeResult.Error("Enter a valid amount")
        }

        val user = userDao.getById(userId)
            ?: return RechargeResult.Error("User not found")

        val newBalance = user.balance + amount
        userDao.updateBalance(user.userId, newBalance)
        return RechargeResult.Success(newBalance)
    }
}
