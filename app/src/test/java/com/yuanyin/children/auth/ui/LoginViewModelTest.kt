package com.yuanyin.children.auth.ui

import com.yuanyin.children.auth.data.AuthRepository
import com.yuanyin.children.auth.data.AuthResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeAuthRepository
    private lateinit var viewModel: LoginViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeAuthRepository()
        viewModel = LoginViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun rejectsInvalidPhoneAndPasswordBeforeNetworkCall() {
        viewModel.updatePhoneNumber("123")
        viewModel.updatePassword("abc123")
        viewModel.signIn()
        assertEquals(LoginMessage.InvalidPhoneNumber, viewModel.uiState.value.message)

        viewModel.updatePhoneNumber("13800138000")
        viewModel.updatePassword("password")
        viewModel.signIn()
        assertEquals(LoginMessage.InvalidPassword, viewModel.uiState.value.message)
        assertEquals(0, repository.callCount)
    }

    @Test
    fun authenticatesOnceAndClearsPassword() =
        runTest(dispatcher) {
            repository.result = AuthResult.Success("1001")
            viewModel.updatePhoneNumber("13800138000")
            viewModel.updatePassword("abc123")

            viewModel.signIn()
            viewModel.signIn()
            advanceUntilIdle()

            assertEquals(1, repository.callCount)
            assertEquals("13800138000", repository.phoneNumber)
            assertEquals("abc123", repository.password)
            assertTrue(viewModel.uiState.value.isAuthenticated)
            assertFalse(viewModel.uiState.value.isSubmitting)
            assertEquals("", viewModel.uiState.value.password)
            assertEquals("1001", viewModel.uiState.value.userId)
        }

    @Test
    fun exposesLegacyCredentialFailureMessage() =
        runTest(dispatcher) {
            repository.result = AuthResult.InvalidCredentials
            viewModel.updatePhoneNumber("13800138000")
            viewModel.updatePassword("abc123")

            viewModel.signIn()
            advanceUntilIdle()

            assertEquals(LoginMessage.InvalidCredentials, viewModel.uiState.value.message)
            assertFalse(viewModel.uiState.value.isAuthenticated)
            assertFalse(viewModel.uiState.value.isSubmitting)
        }
}

private class FakeAuthRepository : AuthRepository {
    var result: AuthResult = AuthResult.InvalidResponse
    var callCount = 0
    var phoneNumber: String? = null
    var password: String? = null

    override suspend fun signIn(
        phoneNumber: String,
        password: String,
    ): AuthResult {
        callCount += 1
        this.phoneNumber = phoneNumber
        this.password = password
        return result
    }
}
