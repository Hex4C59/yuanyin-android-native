package com.yuanyin.children.profile.ui

import com.yuanyin.children.core.network.AppError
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

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeProfileRepository()
        regionRepository = FakeRegionRepository()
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
            val viewModel = ProfileViewModel(repository, regionRepository)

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
            val viewModel = ProfileViewModel(repository, regionRepository)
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
            val viewModel = ProfileViewModel(repository, regionRepository)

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
            val viewModel = ProfileViewModel(repository, regionRepository)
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
            val viewModel = ProfileViewModel(repository, regionRepository)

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
}

private class FakeProfileRepository : ProfileRepository {
    var result: ProfileResult = ProfileResult.InvalidResponse
    var updateResult: ProfileUpdateResult = ProfileUpdateResult.InvalidResponse
    var callCount = 0
    var updateCalls = 0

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

    private fun nextUpdate(): ProfileUpdateResult {
        updateCalls += 1
        return updateResult
    }
}

private class FakeRegionRepository : RegionRepository {
    var result: RegionResult = RegionResult.InvalidData
    var callCount = 0

    override suspend fun getRegions(): RegionResult {
        callCount += 1
        return result
    }
}
