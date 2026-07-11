package com.yuanyin.children.profile.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.profile.data.ProfileRepository
import com.yuanyin.children.profile.data.ProfileResult
import com.yuanyin.children.profile.model.UserProfile
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfileUiState(
    val userId: String? = null,
    val isLoading: Boolean = false,
    val profile: UserProfile? = null,
    val message: ProfileMessage? = null,
)

enum class ProfileMessage {
    Offline,
    Timeout,
    InvalidResponse,
    Unexpected,
}

class ProfileViewModel(
    private val profileRepository: ProfileRepository,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(ProfileUiState())
    private var loadJob: Job? = null
    val uiState: StateFlow<ProfileUiState> = mutableUiState.asStateFlow()

    fun loadProfile(
        userId: String,
        force: Boolean = false,
    ) {
        val state = mutableUiState.value
        if (!force && state.userId == userId && (state.profile != null || state.isLoading)) return
        loadJob?.cancel()
        mutableUiState.value = ProfileUiState(userId = userId, isLoading = true)
        loadJob =
            viewModelScope.launch {
                mutableUiState.value =
                    when (val result = profileRepository.getProfile(userId)) {
                        is ProfileResult.Success -> ProfileUiState(userId = userId, profile = result.profile)
                        ProfileResult.InvalidResponse ->
                            ProfileUiState(userId = userId, message = ProfileMessage.InvalidResponse)
                        is ProfileResult.Failure ->
                            ProfileUiState(userId = userId, message = result.error.toProfileMessage())
                    }
            }
    }

    companion object {
        fun factory(profileRepository: ProfileRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = ProfileViewModel(profileRepository) as T
            }
    }
}

private fun AppError.toProfileMessage(): ProfileMessage =
    when (this) {
        AppError.Offline -> ProfileMessage.Offline
        AppError.Timeout -> ProfileMessage.Timeout
        AppError.InvalidResponse -> ProfileMessage.InvalidResponse
        is AppError.Http,
        AppError.Unexpected,
        -> ProfileMessage.Unexpected
    }
