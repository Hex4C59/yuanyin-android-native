package com.yuanyin.children.profile.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.session.SessionScopedViewModel
import com.yuanyin.children.profile.data.AvatarCrop
import com.yuanyin.children.profile.data.AvatarDraft
import com.yuanyin.children.profile.data.AvatarImageProcessor
import com.yuanyin.children.profile.data.AvatarImageResult
import com.yuanyin.children.profile.data.ProfileRepository
import com.yuanyin.children.profile.data.ProfileResult
import com.yuanyin.children.profile.data.ProfileUpdateResult
import com.yuanyin.children.profile.data.RegionNode
import com.yuanyin.children.profile.data.RegionRepository
import com.yuanyin.children.profile.data.RegionResult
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

data class ProfileEditUiState(
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val message: ProfileEditMessage? = null,
)

data class AvatarDraftUiState(
    val isPreparing: Boolean = false,
    val draft: AvatarDraft? = null,
    val message: AvatarDraftMessage? = null,
)

data class RegionUiState(
    val isLoading: Boolean = false,
    val provinces: List<RegionNode> = emptyList(),
    val isInvalid: Boolean = false,
)

enum class ProfileMessage {
    Offline,
    Timeout,
    InvalidResponse,
    Unexpected,
}

enum class ProfileEditMessage {
    InvalidInput,
    Offline,
    Timeout,
    InvalidResponse,
    Unexpected,
}

enum class AvatarDraftMessage {
    InvalidImage,
    FileFailure,
}

class ProfileViewModel(
    private val profileRepository: ProfileRepository,
    private val regionRepository: RegionRepository,
    private val avatarImageProcessor: AvatarImageProcessor,
) : SessionScopedViewModel() {
    private val mutableUiState = MutableStateFlow(ProfileUiState())
    private val mutableEditUiState = MutableStateFlow(ProfileEditUiState())
    private val mutableRegionUiState = MutableStateFlow(RegionUiState())
    private val mutableAvatarDraftUiState = MutableStateFlow(AvatarDraftUiState())
    private var loadJob: Job? = null
    private var updateJob: Job? = null
    private var regionJob: Job? = null
    private var avatarJob: Job? = null
    val uiState: StateFlow<ProfileUiState> = mutableUiState.asStateFlow()
    val editUiState: StateFlow<ProfileEditUiState> = mutableEditUiState.asStateFlow()
    val regionUiState: StateFlow<RegionUiState> = mutableRegionUiState.asStateFlow()
    val avatarDraftUiState: StateFlow<AvatarDraftUiState> = mutableAvatarDraftUiState.asStateFlow()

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

    fun beginEdit() {
        if (!mutableEditUiState.value.isSaving) {
            mutableEditUiState.value = ProfileEditUiState()
        }
    }

    fun consumeSavedEdit() {
        if (mutableEditUiState.value.isSaved) {
            mutableEditUiState.value = ProfileEditUiState()
        }
    }

    fun updateNickname(
        userId: String,
        nickname: String,
    ) {
        saveProfile { profileRepository.updateNickname(userId, nickname) }
    }

    fun updateSex(
        userId: String,
        sex: String,
    ) {
        saveProfile { profileRepository.updateSex(userId, sex) }
    }

    fun updateBurdenType(
        userId: String,
        burdenType: String,
    ) {
        saveProfile { profileRepository.updateBurdenType(userId, burdenType) }
    }

    fun updateBirthday(
        userId: String,
        birthday: String,
    ) {
        saveProfile { profileRepository.updateBirthday(userId, birthday) }
    }

    fun updateProvince(
        userId: String,
        province: String,
    ) {
        saveProfile { profileRepository.updateProvince(userId, province) }
    }

    fun prepareAvatar(uri: String) {
        if (mutableEditUiState.value.isSaving) return
        avatarJob?.cancel()
        val previous = mutableAvatarDraftUiState.value.draft
        mutableAvatarDraftUiState.value = AvatarDraftUiState(isPreparing = true)
        avatarJob =
            viewModelScope.launch {
                previous?.let { avatarImageProcessor.delete(it) }
                mutableAvatarDraftUiState.value =
                    when (val result = avatarImageProcessor.prepare(uri)) {
                        is AvatarImageResult.Success -> AvatarDraftUiState(draft = result.value)
                        AvatarImageResult.InvalidImage ->
                            AvatarDraftUiState(message = AvatarDraftMessage.InvalidImage)
                        AvatarImageResult.FileFailure ->
                            AvatarDraftUiState(message = AvatarDraftMessage.FileFailure)
                    }
            }
    }

    fun updateAvatar(
        userId: String,
        crop: AvatarCrop,
    ) {
        val draft = mutableAvatarDraftUiState.value.draft ?: return
        saveProfile {
            when (val result = avatarImageProcessor.crop(draft, crop)) {
                is AvatarImageResult.Success -> profileRepository.updateAvatar(userId, result.value)
                AvatarImageResult.InvalidImage,
                AvatarImageResult.FileFailure,
                -> ProfileUpdateResult.InvalidInput
            }
        }
    }

    fun discardAvatarDraft() {
        avatarJob?.cancel()
        val draft = mutableAvatarDraftUiState.value.draft
        mutableAvatarDraftUiState.value = AvatarDraftUiState()
        if (draft != null) viewModelScope.launch { avatarImageProcessor.delete(draft) }
    }

    fun loadRegions(force: Boolean = false) {
        if (!force && (regionJob?.isActive == true || mutableRegionUiState.value.provinces.isNotEmpty())) return
        regionJob?.cancel()
        mutableRegionUiState.value = RegionUiState(isLoading = true)
        regionJob =
            viewModelScope.launch {
                mutableRegionUiState.value =
                    when (val result = regionRepository.getRegions()) {
                        is RegionResult.Success -> RegionUiState(provinces = result.provinces)
                        RegionResult.InvalidData -> RegionUiState(isInvalid = true)
                    }
            }
    }

    private fun saveProfile(block: suspend () -> ProfileUpdateResult) {
        if (mutableEditUiState.value.isSaving) return
        updateJob?.cancel()
        mutableEditUiState.value = ProfileEditUiState(isSaving = true)
        updateJob =
            viewModelScope.launch {
                mutableEditUiState.value =
                    when (val result = block()) {
                        is ProfileUpdateResult.Success -> {
                            mutableUiState.value =
                                ProfileUiState(
                                    userId = result.profile.id.toString(),
                                    profile = result.profile,
                                )
                            ProfileEditUiState(isSaved = true)
                        }
                        ProfileUpdateResult.InvalidInput ->
                            ProfileEditUiState(message = ProfileEditMessage.InvalidInput)
                        ProfileUpdateResult.InvalidResponse ->
                            ProfileEditUiState(message = ProfileEditMessage.InvalidResponse)
                        is ProfileUpdateResult.Failure ->
                            ProfileEditUiState(message = result.error.toProfileEditMessage())
                    }
            }
    }

    companion object {
        fun factory(
            profileRepository: ProfileRepository,
            regionRepository: RegionRepository,
            avatarImageProcessor: AvatarImageProcessor,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    ProfileViewModel(profileRepository, regionRepository, avatarImageProcessor) as T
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

private fun AppError.toProfileEditMessage(): ProfileEditMessage =
    when (this) {
        AppError.Offline -> ProfileEditMessage.Offline
        AppError.Timeout -> ProfileEditMessage.Timeout
        AppError.InvalidResponse -> ProfileEditMessage.InvalidResponse
        is AppError.Http,
        AppError.Unexpected,
        -> ProfileEditMessage.Unexpected
    }
