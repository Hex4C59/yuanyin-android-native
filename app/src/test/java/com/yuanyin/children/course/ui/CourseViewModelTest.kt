package com.yuanyin.children.course.ui

import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.course.data.CourseDetailResult
import com.yuanyin.children.course.data.CourseListResult
import com.yuanyin.children.course.data.CoursePurchaseResult
import com.yuanyin.children.course.data.CourseRepository
import com.yuanyin.children.course.model.CourseDetail
import com.yuanyin.children.course.model.CourseSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CourseViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeCourseRepository
    private lateinit var viewModel: CourseViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeCourseRepository()
        viewModel = CourseViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsAndDeduplicatesCourseListUntilManualRefresh() =
        runTest(dispatcher) {
            val courses = listOf(CourseSummary(1, "课程一", "", 0.0, 3))
            repository.listResult = CourseListResult.Success(courses)

            viewModel.loadCourses("1001", UserMode.Child)
            viewModel.loadCourses("1001", UserMode.Child)
            advanceUntilIdle()
            viewModel.loadCourses("1001", UserMode.Child)
            advanceUntilIdle()

            assertEquals(CourseListUiState(hasLoaded = true, courses = courses), viewModel.listUiState.value)
            assertEquals(1, repository.listCallCount)

            viewModel.loadCourses("1001", UserMode.Child, force = true)
            advanceUntilIdle()
            assertEquals(2, repository.listCallCount)
        }

    @Test
    fun mapsEmptyAndFailureStatesForExplicitRetry() =
        runTest(dispatcher) {
            repository.listResult = CourseListResult.Empty
            viewModel.loadCourses("1001", UserMode.Elder)
            advanceUntilIdle()
            assertFalse(viewModel.listUiState.value.isLoading)
            assertEquals(emptyList<CourseSummary>(), viewModel.listUiState.value.courses)

            repository.listResult = CourseListResult.Failure(AppError.Offline)
            viewModel.loadCourses("1001", UserMode.Elder, force = true)
            advanceUntilIdle()
            assertEquals(CourseMessage.Offline, viewModel.listUiState.value.message)
        }

    @Test
    fun loadsSelectedDetailAndAllowsManualRetry() =
        runTest(dispatcher) {
            val course = CourseDetail(2, "课程二", "", "介绍", "内容", 12.0, "2024")
            repository.detailResult = CourseDetailResult.Success(course)

            viewModel.loadCourseDetail("1001", 2)
            advanceUntilIdle()
            viewModel.loadCourseDetail("1001", 2)
            advanceUntilIdle()

            assertEquals(CourseDetailUiState(courseId = 2, course = course), viewModel.detailUiState.value)
            assertEquals(1, repository.detailCallCount)

            repository.detailResult = CourseDetailResult.NotFound
            viewModel.loadCourseDetail("1001", 2, force = true)
            advanceUntilIdle()
            assertEquals(CourseMessage.NotFound, viewModel.detailUiState.first().message)
            assertEquals(2, repository.detailCallCount)
        }

    @Test
    fun cancelsAnOldAccountRequestBeforeLoadingTheNewAccount() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Unit>()
            repository.listGate = gate
            repository.listResult = CourseListResult.Success(listOf(CourseSummary(1, "课程", "", 0.0, 1)))

            viewModel.loadCourses("old-user", UserMode.Child)
            runCurrent()
            viewModel.loadCourses("new-user", UserMode.Child)
            runCurrent()
            gate.complete(Unit)
            advanceUntilIdle()

            assertEquals(listOf("old-user", "new-user"), repository.requestedUserIds)
            assertEquals(2, repository.listCallCount)
            assertEquals(true, viewModel.listUiState.value.hasLoaded)
        }

    @Test
    fun managesCourseSelectionAndPurchaseConfirmation() =
        runTest(dispatcher) {
            viewModel.toggleCourseSelection(1)
            viewModel.toggleCourseSelection(2)
            viewModel.toggleCourseSelection(1)
            assertEquals(setOf(2), viewModel.purchaseUiState.value.selectedCourseIds)

            viewModel.setAllCoursesSelected(listOf(1, 2, 3), selected = true)
            assertEquals(setOf(1, 2, 3), viewModel.purchaseUiState.value.selectedCourseIds)
            viewModel.requestPurchase(listOf(3, 2, 3))
            assertEquals(listOf(3, 2), viewModel.purchaseUiState.value.confirmationCourseIds)

            viewModel.dismissPurchase()
            assertEquals(emptyList<Int>(), viewModel.purchaseUiState.value.confirmationCourseIds)
            viewModel.setAllCoursesSelected(emptyList(), selected = false)
            assertEquals(emptySet<Int>(), viewModel.purchaseUiState.value.selectedCourseIds)
        }

    @Test
    fun submitsPurchaseOnceThenClearsSelectionAndRefreshesCourses() =
        runTest(dispatcher) {
            val courses = listOf(CourseSummary(1, "课程一", "", 0.0, 1))
            repository.listResult = CourseListResult.Success(courses)
            repository.purchaseResult = CoursePurchaseResult.Success
            repository.purchaseGate = CompletableDeferred()
            viewModel.loadCourses("1001", UserMode.Child)
            advanceUntilIdle()
            viewModel.toggleCourseSelection(1)
            viewModel.requestPurchase(listOf(1))

            viewModel.purchaseCourses("1001", UserMode.Child)
            viewModel.purchaseCourses("1001", UserMode.Child)
            runCurrent()
            assertEquals(1, repository.purchaseCallCount)
            assertEquals(true, viewModel.purchaseUiState.value.isSubmitting)

            repository.purchaseGate?.complete(Unit)
            advanceUntilIdle()
            assertEquals(listOf(listOf(1)), repository.purchasedCourseIds)
            assertEquals(emptySet<Int>(), viewModel.purchaseUiState.value.selectedCourseIds)
            assertEquals(CoursePurchaseMessage.Success, viewModel.purchaseUiState.value.message)
            assertEquals(1, viewModel.purchaseUiState.value.completedPurchaseCount)
            assertEquals(2, repository.listCallCount)
        }

    @Test
    fun cancelsAnInFlightPurchaseWhenTheAuthenticatedSessionEnds() =
        runTest(dispatcher) {
            repository.purchaseGate = CompletableDeferred()
            repository.purchaseResult = CoursePurchaseResult.Success
            viewModel.requestPurchase(listOf(1))
            viewModel.purchaseCourses("user-a", UserMode.Child)
            runCurrent()

            viewModel.cancelSessionWork().join()
            runCurrent()

            assertEquals(1, repository.purchaseCallCount)
            assertTrue(repository.purchaseCancelled)
            assertEquals(0, viewModel.purchaseUiState.value.completedPurchaseCount)
        }

    @Test
    fun keepsConfirmationAvailableWhenPurchaseFails() =
        runTest(dispatcher) {
            repository.purchaseResult = CoursePurchaseResult.Failure(AppError.Offline)
            viewModel.requestPurchase(listOf(1, 2))
            viewModel.purchaseCourses("1001", UserMode.Child)
            advanceUntilIdle()

            assertEquals(listOf(1, 2), viewModel.purchaseUiState.value.confirmationCourseIds)
            assertEquals(CoursePurchaseMessage.Offline, viewModel.purchaseUiState.value.message)
            assertEquals(0, viewModel.purchaseUiState.value.completedPurchaseCount)
        }
}

private class FakeCourseRepository : CourseRepository {
    var listResult: CourseListResult = CourseListResult.Empty
    var detailResult: CourseDetailResult = CourseDetailResult.NotFound
    var purchaseResult: CoursePurchaseResult = CoursePurchaseResult.InvalidRequest
    var listCallCount = 0
    var detailCallCount = 0
    var purchaseCallCount = 0
    var purchaseCancelled = false
    var listGate: CompletableDeferred<Unit>? = null
    var purchaseGate: CompletableDeferred<Unit>? = null
    val requestedUserIds = mutableListOf<String>()
    val purchasedCourseIds = mutableListOf<List<Int>>()

    override suspend fun getCourses(
        userId: String,
        userMode: UserMode,
    ): CourseListResult {
        listCallCount += 1
        requestedUserIds += userId
        listGate?.await()
        return listResult
    }

    override suspend fun getCourseDetail(
        userId: String,
        courseId: Int,
    ): CourseDetailResult {
        detailCallCount += 1
        return detailResult
    }

    override suspend fun purchaseCourses(
        userId: String,
        courseIds: List<Int>,
    ): CoursePurchaseResult {
        purchaseCallCount += 1
        purchasedCourseIds += courseIds
        try {
            purchaseGate?.await()
        } catch (cancellation: CancellationException) {
            purchaseCancelled = true
            throw cancellation
        }
        return purchaseResult
    }
}
