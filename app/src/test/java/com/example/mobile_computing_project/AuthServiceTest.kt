package com.example.mobile_computing_project

import com.example.mobile_computing_project.DataBase.UserDao
import com.example.mobile_computing_project.DataBase.UserEntity
import com.example.mobile_computing_project.services.AuthResult
import com.example.mobile_computing_project.services.AuthService
import com.example.mobile_computing_project.services.RegistrationValidationResult
import kotlinx.coroutines.runBlocking
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.instanceOf
import org.hamcrest.Matchers.`is`
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.MockitoAnnotations

class AuthServiceTest {


    @Mock
    lateinit var mockUserDao: UserDao

    @InjectMocks
    private lateinit var authService: AuthService

    @Before
    fun setUp() {
        // Initialize @Mock and @InjectMocks before each test
        MockitoAnnotations.openMocks(this)
    }

    // --- Egyptian Phone Format Tests ---

    @Test
    fun `test isValidPhone accepts valid Egyptian numbers`() {
        assertTrue(authService.isValidPhone("01012345678"))
        assertTrue(authService.isValidPhone("01198765432"))
        assertTrue(authService.isValidPhone("01234567890"))
        assertThat(authService.isValidPhone("01555555555"), `is`(true))
    }

    @Test
    fun `test isValidPhone rejects invalid phone formats`() {
        assertFalse(authService.isValidPhone("01312345678")) // invalid prefix
        assertFalse(authService.isValidPhone("0101234567"))  // too short (10 digits)
        assertFalse(authService.isValidPhone("010123456789")) // too long (12 digits)
        assertThat(authService.isValidPhone("0101234abcd"), `is`(false))
    }

    // --- Registration Validation Tests ---

    @Test
    fun `test validateRegistration fails when username is empty`() {
        runBlocking {
            // Act
            val result = authService.validateRegistration("", "01012345678", "pass123")

            // Assert
            assertEquals(RegistrationValidationResult.Error("Please fill all fields"), result)
            // Verify database was never queried
            verify(mockUserDao, never()).getByUsername("")
        }
    }

    @Test
    fun `test validateRegistration fails when phone or password is empty`() {
        runBlocking {
            // Act
            val emptyPhoneResult = authService.validateRegistration("musaad", "", "pass123")
            val emptyPasswordResult = authService.validateRegistration("musaad", "01012345678", "")

            // Assert
            assertThat(
                emptyPhoneResult,
                equalTo<RegistrationValidationResult>(RegistrationValidationResult.Error("Please fill all fields"))
            )
            assertThat(
                emptyPasswordResult,
                equalTo<RegistrationValidationResult>(RegistrationValidationResult.Error("Please fill all fields"))
            )
            // Verify database was never touched
            verifyNoInteractions(mockUserDao)
        }
    }

    @Test
    fun `test validateRegistration fails for invalid Egyptian phone format`() {
        runBlocking {
            // Act
            val result = authService.validateRegistration("musaad", "01912345678", "pass123")

            // Assert
            assertThat(result, instanceOf(RegistrationValidationResult.Error::class.java))
            val error = result as RegistrationValidationResult.Error
            assertThat(error.message, containsString("Invalid phone"))
            // Verify DAO was not called for invalid phone
            verify(mockUserDao, never()).getByUsername("musaad")
        }
    }

    @Test
    fun `test validateRegistration fails when username already exists`() {
        runBlocking {
            // Arrange
            val existingUser = UserEntity(1, "mohamed", "1234", "01111111111", 500L)
            `when`(mockUserDao.getByUsername("mohamed")).thenReturn(existingUser)

            // Act
            val result = authService.validateRegistration("mohamed", "01012345678", "pass123")

            // Assert
            assertEquals(RegistrationValidationResult.Error("Username already taken"), result)
            // Verify username lookup ran once and phone lookup was skipped
            verify(mockUserDao, times(1)).getByUsername("mohamed")
            verify(mockUserDao, never()).getByPhone("01012345678")
        }
    }

    @Test
    fun `test validateRegistration fails when phone already registered`() {
        runBlocking {
            // Arrange
            val existingPhoneOwner = UserEntity(2, "otherUser", "1234", "01012345678", 500L)
            `when`(mockUserDao.getByUsername("musaad")).thenReturn(null)
            `when`(mockUserDao.getByPhone("01012345678")).thenReturn(existingPhoneOwner)

            // Act
            val result = authService.validateRegistration("musaad", "01012345678", "pass123")

            // Assert
            assertEquals(RegistrationValidationResult.Error("Phone number already registered"), result)
            // Verify both lookups were called once
            verify(mockUserDao, times(1)).getByUsername("musaad")
            verify(mockUserDao, times(1)).getByPhone("01012345678")
        }
    }

    @Test
    fun `test validateRegistration succeeds for valid unique input`() {
        runBlocking {
            // Arrange
            `when`(mockUserDao.getByUsername("musaad")).thenReturn(null)
            `when`(mockUserDao.getByPhone("01012345678")).thenReturn(null)

            // Act
            val result = authService.validateRegistration("musaad", "01012345678", "ab12")

            // Assert
            assertThat(result, `is`<RegistrationValidationResult>(RegistrationValidationResult.Valid))
            // Verify both DAO checks ran exactly once
            verify(mockUserDao, times(1)).getByUsername("musaad")
            verify(mockUserDao, times(1)).getByPhone("01012345678")
        }
    }

    @Test
    fun `test registerUser inserts new user into DAO`() {
        runBlocking {
            // Arrange
            val expectedUser = UserEntity(
                username = "musaad",
                password = "ab12",
                phone = "01012345678",
                balance = 1000L
            )
            `when`(mockUserDao.insert(expectedUser)).thenReturn(1L)

            // Act
            val insertedId = authService.registerUser("musaad", "01012345678", "ab12", 1000L)

            // Assert
            assertEquals(1L, insertedId)
            // Verify insert was called once with the expected user
            verify(mockUserDao, times(1)).insert(expectedUser)
        }
    }

    // --- Login Tests ---

    @Test
    fun `test login fails when fields are empty`() {
        runBlocking {
            // Act
            val result = authService.login("", "")

            // Assert
            assertEquals(AuthResult.Error("Please fill all fields"), result)
            // Verify DAO was never queried
            verifyNoInteractions(mockUserDao)
        }
    }

    @Test
    fun `test login fails when user does not exist`() {
        runBlocking {
            // Arrange
            `when`(mockUserDao.getByUsername("ghost")).thenReturn(null)

            // Act
            val result = authService.login("ghost", "1234")

            // Assert
            assertEquals(AuthResult.Error("Invalid username or password"), result)
            verify(mockUserDao, times(1)).getByUsername("ghost")
        }
    }

    @Test
    fun `test login fails when password is incorrect`() {
        runBlocking {
            // Arrange
            val storedUser = UserEntity(1, "musaad", "correctPass", "01012345678", 1000L)
            `when`(mockUserDao.getByUsername("musaad")).thenReturn(storedUser)

            // Act
            val result = authService.login("musaad", "wrongPass")

            // Assert
            assertEquals(AuthResult.Error("Invalid username or password"), result)
            verify(mockUserDao, times(1)).getByUsername("musaad")
        }
    }

    @Test
    fun `test login succeeds with valid username and password`() {
        runBlocking {
            // Arrange
            val storedUser = UserEntity(1, "musaad", "ab12", "01012345678", 1000L)
            `when`(mockUserDao.getByUsername("musaad")).thenReturn(storedUser)

            // Act
            val result = authService.login("musaad", "ab12")

            // Assert
            assertThat(result, instanceOf(AuthResult.Success::class.java))
            val success = result as AuthResult.Success
            assertEquals(storedUser, success.user)
            assertThat(success.user.username, equalTo("musaad"))
            // Verify DAO lookup happened exactly once
            verify(mockUserDao, times(1)).getByUsername("musaad")
        }
    }
}
