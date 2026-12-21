package com.example.mobile_computing_project

import com.example.mobile_computing_project.DataBase.TransactionDao
import com.example.mobile_computing_project.DataBase.TransactionEntity
import com.example.mobile_computing_project.DataBase.UserDao
import com.example.mobile_computing_project.DataBase.UserEntity
import com.example.mobile_computing_project.services.RechargeResult
import com.example.mobile_computing_project.services.TransferResult
import com.example.mobile_computing_project.services.TransferService
import kotlinx.coroutines.runBlocking
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.instanceOf
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.MockitoAnnotations

class TransferServiceTest {

    @Mock
    lateinit var mockUserDao: UserDao

    @Mock
    lateinit var mockTransactionDao: TransactionDao

    @InjectMocks
    private lateinit var transferService: TransferService

    private val fixedTimestamp = 1700000000000L

    @Before
    fun setUp() {
        // Initialize @Mock and @InjectMocks before each test
        MockitoAnnotations.openMocks(this)
    }

    // --- Daf3a Transfer Tests ---

    @Test
    fun `test transferByDaf3a blocks self transfer`() {
        runBlocking {
            // Arrange
            val sender = UserEntity(1, "ahmed", "1234", "01012345678", 1000L)
            `when`(mockUserDao.getById(1)).thenReturn(sender)
            `when`(mockUserDao.getByPhone("01012345678")).thenReturn(sender)

            // Act
            val result = transferService.transferByDaf3a(1, "01012345678", 200L, fixedTimestamp)

            // Assert
            assertEquals(TransferResult.Error("You cannot send money to yourself"), result)
            // Verify no balance updates and no transaction insert occurred
            verify(mockUserDao, never()).updateBalance(1, 800L)
            verify(mockTransactionDao, never()).insert(
                TransactionEntity(senderId = 1, receiverId = 1, amount = 200L, timestamp = fixedTimestamp)
            )
            verifyNoInteractions(mockTransactionDao)
        }
    }

    @Test
    fun `test transferByDaf3a fails on insufficient balance`() {
        runBlocking {
            // Arrange
            val sender = UserEntity(1, "ahmed", "1234", "01012345678", 150L)
            val receiver = UserEntity(2, "mona", "5678", "01198765432", 500L)
            `when`(mockUserDao.getById(1)).thenReturn(sender)
            `when`(mockUserDao.getByPhone("01198765432")).thenReturn(receiver)

            // Act
            val result = transferService.transferByDaf3a(1, "01198765432", 300L, fixedTimestamp)

            // Assert
            assertEquals(TransferResult.Error("Insufficient balance"), result)
            // Verify neither balance was updated and no transaction was inserted
            verify(mockUserDao, never()).updateBalance(1, -150L)
            verify(mockUserDao, never()).updateBalance(2, 800L)
            verify(mockTransactionDao, never()).insert(
                TransactionEntity(senderId = 1, receiverId = 2, amount = 300L, timestamp = fixedTimestamp)
            )
            verifyNoInteractions(mockTransactionDao)
        }
    }

    @Test
    fun `test transferByDaf3a fails when receiver is not registered`() {
        runBlocking {
            // Arrange
            val sender = UserEntity(1, "ahmed", "1234", "01012345678", 1000L)
            `when`(mockUserDao.getById(1)).thenReturn(sender)
            `when`(mockUserDao.getByPhone("01200000000")).thenReturn(null)

            // Act
            val result = transferService.transferByDaf3a(1, "01200000000", 200L, fixedTimestamp)

            // Assert
            assertEquals(TransferResult.Error("Receiver is not registered in Daf3a"), result)
            verify(mockUserDao, never()).updateBalance(1, 800L)
            verifyNoInteractions(mockTransactionDao)
        }
    }

    @Test
    fun `test transferByDaf3a deducts sender credits receiver and inserts transaction`() {
        runBlocking {
            // Arrange
            val sender = UserEntity(1, "ahmed", "1234", "01012345678", 1000L)
            val receiver = UserEntity(2, "mona", "5678", "01198765432", 500L)
            val expectedTx = TransactionEntity(
                senderId = 1,
                receiverId = 2,
                amount = 300L,
                timestamp = fixedTimestamp
            )
            `when`(mockUserDao.getById(1)).thenReturn(sender)
            `when`(mockUserDao.getByPhone("01198765432")).thenReturn(receiver)
            `when`(mockTransactionDao.insert(expectedTx)).thenReturn(10L)

            // Act
            val result = transferService.transferByDaf3a(1, "01198765432", 300L, fixedTimestamp)

            // Assert
            assertThat(result, instanceOf(TransferResult.Success::class.java))
            val success = result as TransferResult.Success
            assertEquals(700L, success.newSenderBalance)
            assertThat(success.transactionId, equalTo(10L))

            // Verify sender deduction, receiver credit, and transaction insert each happened once
            verify(mockUserDao, times(1)).updateBalance(1, 700L)
            verify(mockUserDao, times(1)).updateBalance(2, 800L)
            verify(mockTransactionDao, times(1)).insert(expectedTx)
        }
    }

    // --- External Wallet Transfer Tests ---

    @Test
    fun `test transferByWallet blocks self transfer`() {
        runBlocking {
            // Arrange
            val sender = UserEntity(1, "ahmed", "1234", "01012345678", 1000L)
            `when`(mockUserDao.getById(1)).thenReturn(sender)

            // Act
            val result = transferService.transferByWallet(1, "01012345678", 100L, fixedTimestamp)

            // Assert
            assertEquals(TransferResult.Error("You cannot send money to yourself"), result)
            verify(mockUserDao, never()).updateBalance(1, 900L)
            verifyNoInteractions(mockTransactionDao)
        }
    }

    @Test
    fun `test transferByWallet fails on insufficient balance`() {
        runBlocking {
            // Arrange
            val sender = UserEntity(1, "ahmed", "1234", "01012345678", 100L)
            `when`(mockUserDao.getById(1)).thenReturn(sender)

            // Act
            val result = transferService.transferByWallet(1, "01555555555", 250L, fixedTimestamp)

            // Assert
            assertEquals(TransferResult.Error("Insufficient balance"), result)
            verify(mockUserDao, never()).updateBalance(1, -150L)
            verifyNoInteractions(mockTransactionDao)
        }
    }

    @Test
    fun `test transferByWallet deducts sender and inserts external transaction`() {
        runBlocking {
            // Arrange
            val sender = UserEntity(1, "ahmed", "1234", "01012345678", 1000L)
            val expectedTx = TransactionEntity(
                senderId = 1,
                receiverId = null,
                receiverPhone = "01555555555",
                amount = 400L,
                timestamp = fixedTimestamp
            )
            `when`(mockUserDao.getById(1)).thenReturn(sender)
            `when`(mockTransactionDao.insert(expectedTx)).thenReturn(20L)

            // Act
            val result = transferService.transferByWallet(1, "01555555555", 400L, fixedTimestamp)

            // Assert
            assertThat(result, instanceOf(TransferResult.Success::class.java))
            val success = result as TransferResult.Success
            assertEquals(600L, success.newSenderBalance)
            assertEquals(20L, success.transactionId)

            // Verify balance update and transaction insert
            verify(mockUserDao, times(1)).updateBalance(1, 600L)
            verify(mockTransactionDao, times(1)).insert(expectedTx)
        }
    }

    // --- Recharge Validation Tests ---

    @Test
    fun `test recharge fails for zero or negative amount`() {
        runBlocking {
            // Act
            val zeroResult = transferService.recharge(1, 0L)
            val negativeResult = transferService.recharge(1, -100L)

            // Assert
            assertThat(
                zeroResult,
                equalTo<RechargeResult>(RechargeResult.Error("Enter a valid amount"))
            )
            assertThat(
                negativeResult,
                equalTo<RechargeResult>(RechargeResult.Error("Enter a valid amount"))
            )
            // Verify DAO was never touched
            verify(mockUserDao, never()).getById(1)
            verify(mockUserDao, never()).updateBalance(1, 0L)
            verifyNoInteractions(mockTransactionDao)
        }
    }

    @Test
    fun `test recharge fails when user is not found`() {
        runBlocking {
            // Arrange
            `when`(mockUserDao.getById(99)).thenReturn(null)

            // Act
            val result = transferService.recharge(99, 500L)

            // Assert
            assertEquals(RechargeResult.Error("User not found"), result)
            verify(mockUserDao, times(1)).getById(99)
            verify(mockUserDao, never()).updateBalance(99, 500L)
        }
    }

    @Test
    fun `test recharge adds amount and updates user balance`() {
        runBlocking {
            // Arrange
            val user = UserEntity(1, "ahmed", "1234", "01012345678", 1000L)
            `when`(mockUserDao.getById(1)).thenReturn(user)

            // Act
            val result = transferService.recharge(1, 500L)

            // Assert
            assertThat(result, instanceOf(RechargeResult.Success::class.java))
            val success = result as RechargeResult.Success
            assertEquals(1500L, success.newBalance)

            // Verify lookup and balance update happened once
            verify(mockUserDao, times(1)).getById(1)
            verify(mockUserDao, times(1)).updateBalance(1, 1500L)
            verifyNoInteractions(mockTransactionDao)
        }
    }
}
