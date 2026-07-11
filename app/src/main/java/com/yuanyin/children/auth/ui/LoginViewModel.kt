package com.yuanyin.children.auth.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yuanyin.children.auth.data.AuthRepository
import com.yuanyin.children.auth.data.AuthResult
import com.yuanyin.children.core.network.AppError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val phoneNumber: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isSubmitting: Boolean = false,
    val isAuthenticated: Boolean = false,
    val userId: String? = null,
    val message: LoginMessage? = null,
)

enum class LoginMessage {
    InvalidPhoneNumber,
    InvalidPassword,
    InvalidCredentials,
    Offline,
    Timeout,
    InvalidResponse,
    Unexpected,
}

class LoginViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = mutableUiState.asStateFlow()

    fun updatePhoneNumber(value: String) {
        mutableUiState.update { it.copy(phoneNumber = value.filter(Char::isDigit), message = null) }
    }

    fun updatePassword(value: String) {
        mutableUiState.update { it.copy(password = value, message = null) }
    }

    fun togglePasswordVisibility() {
        mutableUiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun signIn() {
        val state = mutableUiState.value
        if (state.isSubmitting) return
        if (!PHONE_PATTERN.matches(state.phoneNumber)) {
            mutableUiState.update { it.copy(message = LoginMessage.InvalidPhoneNumber) }
            return
        }
        if (!PASSWORD_PATTERN.matches(state.password)) {
            mutableUiState.update { it.copy(message = LoginMessage.InvalidPassword) }
            return
        }

        mutableUiState.update { it.copy(isSubmitting = true, message = null) }
        viewModelScope.launch {
            when (val result = authRepository.signIn(state.phoneNumber, state.password)) {
                is AuthResult.Success ->
                    mutableUiState.update {
                        it.copy(
                            password = "",
                            isSubmitting = false,
                            isAuthenticated = true,
                            userId = result.userId,
                        )
                    }
                AuthResult.InvalidCredentials -> finishWith(LoginMessage.InvalidCredentials)
                AuthResult.InvalidResponse -> finishWith(LoginMessage.InvalidResponse)
                is AuthResult.Failure -> finishWith(result.error.toLoginMessage())
            }
        }
    }

    private fun finishWith(message: LoginMessage) {
        mutableUiState.update { it.copy(isSubmitting = false, message = message) }
    }

    companion object {
        private val PHONE_PATTERN = Regex("^((13[0-9])|(14[57])|(15([0-3]|[5-9]))|(17[013678])|(18[0-9]))\\d{8}$")
        private val PASSWORD_PATTERN = Regex("^(?![0-9]+$)(?![a-zA-Z]+$)[0-9A-Za-z]{6,16}$")

        fun factory(authRepository: AuthRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = LoginViewModel(authRepository) as T
            }
    }
}

private fun AppError.toLoginMessage(): LoginMessage =
    when (this) {
        AppError.Offline -> LoginMessage.Offline
        AppError.Timeout -> LoginMessage.Timeout
        AppError.InvalidResponse -> LoginMessage.InvalidResponse
        is AppError.Http,
        AppError.Unexpected,
        -> LoginMessage.Unexpected
    }
