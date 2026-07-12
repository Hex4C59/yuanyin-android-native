package com.yuanyin.children.profile.ui

import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.profile.data.ProfileRepository
import com.yuanyin.children.profile.data.ProfileResult
import com.yuanyin.children.profile.data.ProfileUpdateResult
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

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeProfileRepository()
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
            val viewModel = ProfileViewModel(repository)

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
            val viewModel = ProfileViewModel(repository)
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
            val viewModel = ProfileViewModel(repository)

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
            val viewModel = ProfileViewModel(repository)
            repository.updateResult = ProfileUpdateResult.InvalidInput
            viewModel.updateSex("1001", "bad")
            advanceUntilIdle()
            assertEquals(ProfileEditMessage.InvalidInput, viewModel.editUiState.value.message)

            repository.updateResult = ProfileUpdateResult.Failure(AppError.Timeout)
            viewModel.updateBurdenType("1001", "无")
            advanceUntilIdle()
            assertEquals(ProfileEditMessage.Timeout, viewModel.editUiState.value.message)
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

    private fun nextUpdate(): ProfileUpdateResult {
        updateCalls += 1
        return updateResult
    }
}
