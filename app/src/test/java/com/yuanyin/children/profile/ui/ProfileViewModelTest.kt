package com.yuanyin.children.profile.ui

import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.profile.data.ProfileRepository
import com.yuanyin.children.profile.data.ProfileResult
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
}

private class FakeProfileRepository : ProfileRepository {
    var result: ProfileResult = ProfileResult.InvalidResponse
    var callCount = 0

    override suspend fun getProfile(userId: String): ProfileResult {
        callCount += 1
        return result
    }
}
