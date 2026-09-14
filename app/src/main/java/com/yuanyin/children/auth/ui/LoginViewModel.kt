package com.yuanyin.children.auth.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yuanyin.children.auth.credentials.InMemoryRememberedCredentialsStorage
import com.yuanyin.children.auth.credentials.RememberedCredentials
import com.yuanyin.children.auth.credentials.RememberedCredentialsStorage
import com.yuanyin.children.auth.data.AuthRepository
import com.yuanyin.children.auth.data.AuthResult
import com.yuanyin.children.auth.data.LogoutResult
import com.yuanyin.children.auth.data.RegistrationCodeResult
import com.yuanyin.children.auth.data.RegistrationRequest
import com.yuanyin.children.auth.data.RegistrationResult
import com.yuanyin.children.auth.data.SessionRestoreResult
import com.yuanyin.children.auth.data.UserModeSelectionResult
import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.network.AppError
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LoginUiState(
    val phoneNumber: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val rememberPassword: Boolean = false,
    val isRestoringSession: Boolean = true,
    val isSubmitting: Boolean = false,
    val isSigningOut: Boolean = false,
    val isAuthenticated: Boolean = false,
    val userId: String? = null,
    val userMode: UserMode? = null,
    val isSelectingUserMode: Boolean = false,
    val userModeSelectionFailed: Boolean = false,
    val message: LoginMessage? = null,
    val page: AuthPage = AuthPage.SignIn,
    val registration: RegistrationUiState = RegistrationUiState(),
    val isAgreementVisible: Boolean = false,
)

enum class AuthPage {
    SignIn,
    Registration,
}

data class RegistrationUiState(
    val phoneNumber: String = "",
    val verificationCode: String = "",
    val password: String = "",
    val confirmation: String = "",
    val userMode: UserMode = UserMode.Child,
    val hasAcceptedAgreement: Boolean = false,
    val isRequestingCode: Boolean = false,
    val isSubmitting: Boolean = false,
    val message: RegistrationMessage? = null,
)

enum class LoginMessage {
    InvalidPhoneNumber,
    InvalidPassword,
    InvalidCredentials,
    SessionExpired,
    Offline,
    Timeout,
    InvalidResponse,
    Unexpected,
    LogoutNotConfirmed,
    RegistrationComplete,
}

enum class RegistrationMessage {
    InvalidPhoneNumber,
    InvalidVerificationCode,
    InvalidPassword,
    PasswordMismatch,
    AgreementRequired,
    CodeReady,
    VerificationRejected,
    VerificationUnavailable,
    AlreadyRegistered,
    RateLimited,
    Offline,
    Timeout,
    InvalidResponse,
    Unexpected,
}

class LoginViewModel(
    private val authRepository: AuthRepository,
    private val rememberedCredentialsStorage: RememberedCredentialsStorage =
        InMemoryRememberedCredentialsStorage(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(LoginUiState())
    private var loginFieldsEdited = false
    val uiState: StateFlow<LoginUiState> = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            val remembered = readRememberedCredentials()
            val state = mutableUiState.value
            if (!loginFieldsEdited && !state.isAuthenticated && state.page == AuthPage.SignIn && remembered != null) {
                mutableUiState.update {
                    it.copy(
                        phoneNumber = remembered.phoneNumber,
                        password = remembered.password,
                        rememberPassword = true,
                    )
                }
            }
        }
        viewModelScope.launch {
            when (val result = authRepository.restoreSession()) {
                is SessionRestoreResult.Authenticated ->
                    mutableUiState.update {
                        it.copy(
                            isRestoringSession = false,
                            isAuthenticated = true,
                            userId = result.userId,
                            userMode = result.userMode,
                            password = "",
                        )
                    }
                SessionRestoreResult.SignedOut ->
                    mutableUiState.update { it.copy(isRestoringSession = false) }
                is SessionRestoreResult.Unavailable ->
                    mutableUiState.update {
                        it.copy(
                            isRestoringSession = false,
                            message = result.error.toLoginMessage(),
                        )
                    }
            }
        }
        viewModelScope.launch {
            authRepository.authenticatedUserId.collect { userId ->
                val state = mutableUiState.value
                if (!state.isRestoringSession && state.isAuthenticated && userId == null) {
                    mutableUiState.value =
                        LoginUiState(
                            isRestoringSession = false,
                            message = LoginMessage.SessionExpired,
                        )
                    mutableUiState.value = signedOutState(LoginMessage.SessionExpired)
                }
            }
        }
        viewModelScope.launch {
            authRepository.authenticatedUserMode.collect { userMode ->
                val state = mutableUiState.value
                if (!state.isRestoringSession && state.isAuthenticated && userMode != null) {
                    mutableUiState.update { it.copy(userMode = userMode) }
                }
            }
        }
    }

    fun updatePhoneNumber(value: String) {
        loginFieldsEdited = true
        mutableUiState.update { it.copy(phoneNumber = value.filter(Char::isDigit), message = null) }
    }

    fun updatePassword(value: String) {
        loginFieldsEdited = true
        mutableUiState.update { it.copy(password = value, message = null) }
    }

    fun updateRememberPassword(value: Boolean) {
        mutableUiState.update { it.copy(rememberPassword = value, message = null) }
        if (!value) {
            viewModelScope.launch {
                withContext(ioDispatcher) { rememberedCredentialsStorage.clear() }
            }
        }
    }

    fun togglePasswordVisibility() {
        mutableUiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun showRegistration() {
        val state = mutableUiState.value
        if (state.isSubmitting) return
        mutableUiState.update {
            it.copy(
                page = AuthPage.Registration,
                message = null,
                registration = it.registration.copy(phoneNumber = it.phoneNumber, message = null),
            )
        }
    }

    fun showSignIn() {
        val state = mutableUiState.value
        if (state.registration.isSubmitting || state.registration.isRequestingCode) return
        mutableUiState.update {
            it.copy(
                page = AuthPage.SignIn,
                phoneNumber = it.registration.phoneNumber,
                message = null,
                isAgreementVisible = false,
            )
        }
    }

    fun updateRegistrationPhoneNumber(value: String) =
        updateRegistration { it.copy(phoneNumber = value.filter(Char::isDigit), message = null) }

    fun updateRegistrationCode(value: String) =
        updateRegistration { it.copy(verificationCode = value.filter(Char::isDigit).take(6), message = null) }

    fun updateRegistrationPassword(value: String) = updateRegistration { it.copy(password = value, message = null) }

    fun updateRegistrationConfirmation(value: String) =
        updateRegistration { it.copy(confirmation = value, message = null) }

    fun updateRegistrationUserMode(value: UserMode) = updateRegistration { it.copy(userMode = value, message = null) }

    fun updateRegistrationAgreement(value: Boolean) =
        updateRegistration { it.copy(hasAcceptedAgreement = value, message = null) }

    fun showAgreement() {
        mutableUiState.update { it.copy(isAgreementVisible = true) }
    }

    fun hideAgreement() {
        mutableUiState.update { it.copy(isAgreementVisible = false) }
    }

    fun requestRegistrationCode() {
        val registration = mutableUiState.value.registration
        if (registration.isRequestingCode || registration.isSubmitting) return
        if (!PHONE_PATTERN.matches(registration.phoneNumber)) {
            updateRegistration { it.copy(message = RegistrationMessage.InvalidPhoneNumber) }
            return
        }
        updateRegistration { it.copy(isRequestingCode = true, message = null) }
        viewModelScope.launch {
            val message =
                when (val result = authRepository.requestRegistrationCode(registration.phoneNumber)) {
                    RegistrationCodeResult.Success -> RegistrationMessage.CodeReady
                    RegistrationCodeResult.InvalidPhoneNumber -> RegistrationMessage.InvalidPhoneNumber
                    RegistrationCodeResult.VerificationUnavailable -> RegistrationMessage.VerificationUnavailable
                    RegistrationCodeResult.RateLimited -> RegistrationMessage.RateLimited
                    RegistrationCodeResult.InvalidResponse -> RegistrationMessage.InvalidResponse
                    is RegistrationCodeResult.Failure -> result.error.toRegistrationMessage()
                }
            updateRegistration { it.copy(isRequestingCode = false, message = message) }
        }
    }

    fun register() {
        val registration = mutableUiState.value.registration
        if (registration.isSubmitting || registration.isRequestingCode) return
        val validationMessage =
            when {
                !PHONE_PATTERN.matches(registration.phoneNumber) -> RegistrationMessage.InvalidPhoneNumber
                !VERIFICATION_CODE_PATTERN.matches(registration.verificationCode) ->
                    RegistrationMessage.InvalidVerificationCode
                !PASSWORD_PATTERN.matches(registration.password) -> RegistrationMessage.InvalidPassword
                registration.confirmation != registration.password -> RegistrationMessage.PasswordMismatch
                !registration.hasAcceptedAgreement -> RegistrationMessage.AgreementRequired
                else -> null
            }
        if (validationMessage != null) {
            updateRegistration { it.copy(message = validationMessage) }
            return
        }

        updateRegistration { it.copy(isSubmitting = true, message = null) }
        viewModelScope.launch {
            when (
                val result =
                    authRepository.register(
                        RegistrationRequest(
                            phoneNumber = registration.phoneNumber,
                            verificationCode = registration.verificationCode,
                            password = registration.password,
                            userMode = registration.userMode,
                        ),
                    )
            ) {
                is RegistrationResult.Success ->
                    mutableUiState.value =
                        LoginUiState(
                            isRestoringSession = false,
                            isAuthenticated = true,
                            userId = result.userId,
                            userMode = result.userMode,
                        )
                RegistrationResult.RegisteredButSignInFailed ->
                    mutableUiState.value =
                        LoginUiState(
                            isRestoringSession = false,
                            phoneNumber = registration.phoneNumber,
                            message = LoginMessage.RegistrationComplete,
                        )
                else -> finishRegistrationWith(result.toRegistrationMessage())
            }
        }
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
                is AuthResult.Success -> {
                    val shouldRemember = mutableUiState.value.rememberPassword
                    val remembered =
                        withContext(ioDispatcher) {
                            if (shouldRemember) {
                                rememberedCredentialsStorage.write(
                                    RememberedCredentials(state.phoneNumber, state.password),
                                )
                            } else {
                                rememberedCredentialsStorage.clear()
                                false
                            }
                        }
                    mutableUiState.update {
                        it.copy(
                            password = "",
                            rememberPassword = shouldRemember && remembered,
                            isSubmitting = false,
                            isAuthenticated = true,
                            userId = result.userId,
                            userMode = result.userMode,
                        )
                    }
                }
                AuthResult.InvalidCredentials -> finishWith(LoginMessage.InvalidCredentials)
                AuthResult.InvalidResponse -> finishWith(LoginMessage.InvalidResponse)
                is AuthResult.Failure -> finishWith(result.error.toLoginMessage())
            }
        }
    }

    fun logout() {
        val state = mutableUiState.value
        if (!state.isAuthenticated || state.isSigningOut) return
        mutableUiState.update { it.copy(isSigningOut = true, message = null) }
        viewModelScope.launch {
            val result = authRepository.logout()
            mutableUiState.value =
                signedOutState(
                    if (result is LogoutResult.Failure) LoginMessage.LogoutNotConfirmed else null,
                )
        }
    }

    fun selectUserMode(userMode: UserMode) {
        val state = mutableUiState.value
        if (
            !state.isAuthenticated ||
            state.userId == null ||
            state.userMode == userMode ||
            state.isSelectingUserMode
        ) {
            return
        }
        mutableUiState.update {
            it.copy(isSelectingUserMode = true, userModeSelectionFailed = false)
        }
        viewModelScope.launch(ioDispatcher) {
            val result = authRepository.selectUserMode(userMode)
            mutableUiState.update {
                when (result) {
                    UserModeSelectionResult.Success ->
                        it.copy(
                            userMode = userMode,
                            isSelectingUserMode = false,
                            userModeSelectionFailed = false,
                        )
                    UserModeSelectionResult.PersistenceFailure ->
                        it.copy(
                            isSelectingUserMode = false,
                            userModeSelectionFailed = true,
                        )
                    UserModeSelectionResult.InvalidResponse,
                    is UserModeSelectionResult.Failure,
                    ->
                        it.copy(
                            isSelectingUserMode = false,
                            userModeSelectionFailed = true,
                        )
                }
            }
        }
    }

    fun dismissUserModeSelectionFailure() {
        mutableUiState.update { it.copy(userModeSelectionFailed = false) }
    }

    private fun finishWith(message: LoginMessage) {
        mutableUiState.update { it.copy(isSubmitting = false, message = message) }
    }

    private fun finishRegistrationWith(message: RegistrationMessage) {
        updateRegistration { it.copy(isSubmitting = false, message = message) }
    }

    private fun updateRegistration(transform: (RegistrationUiState) -> RegistrationUiState) {
        mutableUiState.update { it.copy(registration = transform(it.registration)) }
    }

    private suspend fun signedOutState(message: LoginMessage?): LoginUiState {
        val remembered = readRememberedCredentials()
        return LoginUiState(
            isRestoringSession = false,
            phoneNumber = remembered?.phoneNumber.orEmpty(),
            password = remembered?.password.orEmpty(),
            rememberPassword = remembered != null,
            message = message,
        )
    }

    private suspend fun readRememberedCredentials(): RememberedCredentials? =
        withContext(ioDispatcher) { rememberedCredentialsStorage.read() }

    companion object {
        private val PHONE_PATTERN = Regex("^1[3-9]\\d{9}$")
        private val PASSWORD_PATTERN = Regex("^(?![0-9]+$)(?![a-zA-Z]+$)[0-9A-Za-z]{6,16}$")
        private val VERIFICATION_CODE_PATTERN = Regex("^[0-9]{6}$")

        fun factory(
            authRepository: AuthRepository,
            rememberedCredentialsStorage: RememberedCredentialsStorage,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    LoginViewModel(authRepository, rememberedCredentialsStorage) as T
            }
    }
}

private fun RegistrationResult.toRegistrationMessage(): RegistrationMessage =
    when (this) {
        RegistrationResult.AlreadyRegistered -> RegistrationMessage.AlreadyRegistered
        RegistrationResult.VerificationRejected -> RegistrationMessage.VerificationRejected
        RegistrationResult.InvalidPhoneNumber -> RegistrationMessage.InvalidPhoneNumber
        RegistrationResult.InvalidPassword -> RegistrationMessage.InvalidPassword
        RegistrationResult.InvalidUserMode -> RegistrationMessage.InvalidResponse
        RegistrationResult.RateLimited -> RegistrationMessage.RateLimited
        RegistrationResult.InvalidResponse -> RegistrationMessage.InvalidResponse
        is RegistrationResult.Failure -> error.toRegistrationMessage()
        is RegistrationResult.Success,
        RegistrationResult.RegisteredButSignInFailed,
        -> RegistrationMessage.Unexpected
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

private fun AppError.toRegistrationMessage(): RegistrationMessage =
    when (this) {
        AppError.Offline -> RegistrationMessage.Offline
        AppError.Timeout -> RegistrationMessage.Timeout
        AppError.InvalidResponse -> RegistrationMessage.InvalidResponse
        is AppError.Http -> if (statusCode == 429) RegistrationMessage.RateLimited else RegistrationMessage.Unexpected
        AppError.Unexpected -> RegistrationMessage.Unexpected
    }
