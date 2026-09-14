package com.yuanyin.children.profile.ui

import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.storage.TemporaryFileCleanupResult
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeProfileRepository
    private lateinit var regionRepository: FakeRegionRepository
    private lateinit var avatarProcessor: FakeAvatarImageProcessor

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeProfileRepository()
        regionRepository = FakeRegionRepository()
        avatarProcessor = FakeAvatarImageProcessor()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsAndDeduplicatesProfileUntilForced() =
        runTest(dispatcher) {
            val profile = UserProfile(1001, "小元", "", "", "男", "广东", "2018-06-01", "")
            repository.result = ProfileResult.Success(profile)
            val viewModel = ProfileViewModel(repository, regionRepository, avatarProcessor)

            viewModel.loadProfile("1001")
            viewModel.loadProfile("1001")
            advanceUntilIdle()
            assertEquals(ProfileUiState(userId = "1001", profile = profile), viewModel.uiState.value)
            assertEquals(1, repository.callCount)

            viewModel.loadProfile("1001", force = true)
            advanceUntilIdle()
            assertEquals(2, repository.callCount)
        }

    @Test
    fun mapsProfileFailures() =
        runTest(dispatcher) {
            val viewModel = ProfileViewModel(repository, regionRepository, avatarProcessor)
            repository.result = ProfileResult.Failure(AppError.Offline)
            viewModel.loadProfile("1001")
            advanceUntilIdle()
            assertEquals(ProfileMessage.Offline, viewModel.uiState.value.message)

            repository.result = ProfileResult.InvalidResponse
            viewModel.loadProfile("1001", force = true)
            advanceUntilIdle()
            assertEquals(ProfileMessage.InvalidResponse, viewModel.uiState.value.message)
        }

    @Test
    fun savesProfileAndRefreshesSingleSourceOfTruth() =
        runTest(dispatcher) {
            val profile = UserProfile(1001, "新昵称", "", "", "女", "广东", "2018", "无")
            repository.updateResult = ProfileUpdateResult.Success(profile)
            val viewModel = ProfileViewModel(repository, regionRepository, avatarProcessor)

            viewModel.updateNickname("1001", "新昵称")
            viewModel.updateNickname("1001", "重复点击")
            advanceUntilIdle()

            assertEquals(ProfileEditUiState(isSaved = true), viewModel.editUiState.value)
            assertEquals(ProfileUiState("1001", profile = profile), viewModel.uiState.value)
            assertEquals(1, repository.updateCalls)
            viewModel.consumeSavedEdit()
            assertEquals(ProfileEditUiState(), viewModel.editUiState.value)
        }

    @Test
    fun mapsEditValidationAndNetworkFailures() =
        runTest(dispatcher) {
            val viewModel = ProfileViewModel(repository, regionRepository, avatarProcessor)
            repository.updateResult = ProfileUpdateResult.InvalidInput
            viewModel.updateSex("1001", "bad")
            advanceUntilIdle()
            assertEquals(ProfileEditMessage.InvalidInput, viewModel.editUiState.value.message)

            repository.updateResult = ProfileUpdateResult.Failure(AppError.Timeout)
            viewModel.updateBurdenType("1001", "无")
            advanceUntilIdle()
            assertEquals(ProfileEditMessage.Timeout, viewModel.editUiState.value.message)
        }

    @Test
    fun loadsRegionsOnceAndExposesInvalidCatalog() =
        runTest(dispatcher) {
            val province = RegionNode("广东省", listOf(RegionNode("深圳市", listOf(RegionNode("南山区")))))
            regionRepository.result = RegionResult.Success(listOf(province))
            val viewModel = ProfileViewModel(repository, regionRepository, avatarProcessor)

            viewModel.loadRegions()
            viewModel.loadRegions()
            advanceUntilIdle()
            assertEquals(RegionUiState(provinces = listOf(province)), viewModel.regionUiState.value)
            assertEquals(1, regionRepository.callCount)

            regionRepository.result = RegionResult.InvalidData
            viewModel.loadRegions(force = true)
            advanceUntilIdle()
            assertEquals(RegionUiState(isInvalid = true), viewModel.regionUiState.value)
        }

    @Test
    fun preparesCropsAndUploadsAvatar() =
        runTest(dispatcher) {
            val profile =
                UserProfile(1001, "小元", "", "https://emotionannotation.siat.ac.cn/avatar.jpg", "男", "", "", "")
            repository.updateResult = ProfileUpdateResult.Success(profile)
            val viewModel = ProfileViewModel(repository, regionRepository, avatarProcessor)

            viewModel.prepareAvatar("content://picker/avatar")
            advanceUntilIdle()
            assertEquals(avatarProcessor.draft, viewModel.avatarDraftUiState.value.draft)

            viewModel.updateAvatar("1001", AvatarCrop(0.5f, 0.5f, 1f))
            advanceUntilIdle()

            assertEquals(ProfileEditUiState(isSaved = true), viewModel.editUiState.value)
            assertEquals(1, repository.updateCalls)
            assertEquals(avatarProcessor.jpeg.toList(), repository.avatarBytes?.toList())
        }
}

private class FakeProfileRepository : ProfileRepository {
    var result: ProfileResult = ProfileResult.InvalidResponse
    var updateResult: ProfileUpdateResult = ProfileUpdateResult.InvalidResponse
    var callCount = 0
    var updateCalls = 0
    var avatarBytes: ByteArray? = null

    override suspend fun getProfile(userId: String): ProfileResult {
        callCount += 1
        return result
    }

    override suspend fun updateNickname(
        userId: String,
        nickname: String,
    ): ProfileUpdateResult = nextUpdate()

    override suspend fun updateSex(
        userId: String,
        sex: String,
    ): ProfileUpdateResult = nextUpdate()

    override suspend fun updateBurdenType(
        userId: String,
        burdenType: String,
    ): ProfileUpdateResult = nextUpdate()

    override suspend fun updateBirthday(
        userId: String,
        birthday: String,
    ): ProfileUpdateResult = nextUpdate()

    override suspend fun updateProvince(
        userId: String,
        province: String,
    ): ProfileUpdateResult = nextUpdate()

    override suspend fun updateAvatar(
        userId: String,
        jpeg: ByteArray,
    ): ProfileUpdateResult {
        avatarBytes = jpeg
        return nextUpdate()
    }

    private fun nextUpdate(): ProfileUpdateResult {
        updateCalls += 1
        return updateResult
    }
}

private class FakeAvatarImageProcessor : AvatarImageProcessor {
    val draft = AvatarDraft("/cache/avatar.jpg", 800, 600)
    val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())

    override suspend fun prepare(uri: String): AvatarImageResult<AvatarDraft> = AvatarImageResult.Success(draft)

    override suspend fun crop(
        draft: AvatarDraft,
        crop: AvatarCrop,
    ): AvatarImageResult<ByteArray> = AvatarImageResult.Success(jpeg)

    override suspend fun delete(draft: AvatarDraft) = Unit

    override suspend fun clearTemporary() = TemporaryFileCleanupResult(0, 0)
}

private class FakeRegionRepository : RegionRepository {
    var result: RegionResult = RegionResult.InvalidData
    var callCount = 0

    override suspend fun getRegions(): RegionResult {
        callCount += 1
        return result
    }
}
