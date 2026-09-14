package com.yuanyin.children.course.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.session.SessionScopedViewModel
import com.yuanyin.children.course.data.CourseDetailResult
import com.yuanyin.children.course.data.CourseListResult
import com.yuanyin.children.course.data.CoursePurchaseResult
import com.yuanyin.children.course.data.CourseRepository
import com.yuanyin.children.course.model.CourseDetail
import com.yuanyin.children.course.model.CourseSummary
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CourseListUiState(
    val hasLoaded: Boolean = false,
    val isLoading: Boolean = false,
    val courses: List<CourseSummary> = emptyList(),
    val message: CourseMessage? = null,
)

data class CourseDetailUiState(
    val courseId: Int? = null,
    val isLoading: Boolean = false,
    val course: CourseDetail? = null,
    val message: CourseMessage? = null,
)

data class CoursePurchaseUiState(
    val selectedCourseIds: Set<Int> = emptySet(),
    val confirmationCourseIds: List<Int> = emptyList(),
    val isSubmitting: Boolean = false,
    val message: CoursePurchaseMessage? = null,
    val completedPurchaseCount: Int = 0,
)

enum class CourseMessage {
    NotFound,
    Offline,
    Timeout,
    InvalidResponse,
    Unexpected,
}

enum class CoursePurchaseMessage {
    Success,
    Offline,
    Timeout,
    Rejected,
    InvalidResponse,
    Unexpected,
}

class CourseViewModel(
    private val courseRepository: CourseRepository,
) : SessionScopedViewModel() {
    private val mutableListUiState = MutableStateFlow(CourseListUiState())
    private val mutableDetailUiState = MutableStateFlow(CourseDetailUiState())
    private val mutablePurchaseUiState = MutableStateFlow(CoursePurchaseUiState())
    private var loadedListKey: Pair<String, UserMode>? = null
    private var activeListKey: Pair<String, UserMode>? = null
    private var listJob: Job? = null
    private var detailJob: Job? = null
    private var purchaseJob: Job? = null

    val listUiState: StateFlow<CourseListUiState> = mutableListUiState.asStateFlow()
    val detailUiState: StateFlow<CourseDetailUiState> = mutableDetailUiState.asStateFlow()
    val purchaseUiState: StateFlow<CoursePurchaseUiState> = mutablePurchaseUiState.asStateFlow()

    fun loadCourses(
        userId: String,
        userMode: UserMode,
        force: Boolean = false,
    ) {
        val key = userId to userMode
        if (!force && (loadedListKey == key || activeListKey == key)) return
        listJob?.cancel()
        activeListKey = key
        mutableListUiState.value =
            CourseListUiState(
                isLoading = true,
                hasLoaded = loadedListKey == key,
                courses = if (loadedListKey == key) mutableListUiState.value.courses else emptyList(),
            )
        listJob =
            viewModelScope.launch {
                mutableListUiState.value =
                    when (val result = courseRepository.getCourses(userId, userMode)) {
                        is CourseListResult.Success -> CourseListUiState(hasLoaded = true, courses = result.courses)
                        CourseListResult.Empty -> CourseListUiState(hasLoaded = true)
                        CourseListResult.InvalidResponse ->
                            CourseListUiState(hasLoaded = true, message = CourseMessage.InvalidResponse)
                        is CourseListResult.Failure ->
                            CourseListUiState(hasLoaded = true, message = result.error.toCourseMessage())
                    }
                val availableIds = mutableListUiState.value.courses.mapTo(mutableSetOf(), CourseSummary::id)
                mutablePurchaseUiState.value =
                    mutablePurchaseUiState.value.copy(
                        selectedCourseIds = mutablePurchaseUiState.value.selectedCourseIds.intersect(availableIds),
                    )
                loadedListKey = key
                activeListKey = null
            }
    }

    fun loadCourseDetail(
        userId: String,
        courseId: Int,
        force: Boolean = false,
    ) {
        val state = mutableDetailUiState.value
        if (!force && (state.courseId == courseId && (state.course != null || state.isLoading))) return
        detailJob?.cancel()
        mutableDetailUiState.value = CourseDetailUiState(courseId = courseId, isLoading = true)
        detailJob =
            viewModelScope.launch {
                mutableDetailUiState.value =
                    when (val result = courseRepository.getCourseDetail(userId, courseId)) {
                        is CourseDetailResult.Success ->
                            CourseDetailUiState(courseId = courseId, course = result.course)
                        CourseDetailResult.NotFound ->
                            CourseDetailUiState(courseId = courseId, message = CourseMessage.NotFound)
                        CourseDetailResult.InvalidResponse ->
                            CourseDetailUiState(courseId = courseId, message = CourseMessage.InvalidResponse)
                        is CourseDetailResult.Failure ->
                            CourseDetailUiState(courseId = courseId, message = result.error.toCourseMessage())
                    }
            }
    }

    fun toggleCourseSelection(courseId: Int) {
        if (courseId <= 0 || mutablePurchaseUiState.value.isSubmitting) return
        val selected = mutablePurchaseUiState.value.selectedCourseIds.toMutableSet()
        if (!selected.add(courseId)) selected.remove(courseId)
        mutablePurchaseUiState.value = mutablePurchaseUiState.value.copy(selectedCourseIds = selected)
    }

    fun setAllCoursesSelected(
        courseIds: List<Int>,
        selected: Boolean,
    ) {
        if (mutablePurchaseUiState.value.isSubmitting) return
        mutablePurchaseUiState.value =
            mutablePurchaseUiState.value.copy(
                selectedCourseIds = if (selected) courseIds.filter { it > 0 }.toSet() else emptySet(),
            )
    }

    fun requestPurchase(courseIds: List<Int>) {
        if (mutablePurchaseUiState.value.isSubmitting) return
        val validCourseIds = courseIds.filter { it > 0 }.distinct()
        if (validCourseIds.isEmpty()) return
        mutablePurchaseUiState.value =
            mutablePurchaseUiState.value.copy(
                confirmationCourseIds = validCourseIds,
                message = null,
            )
    }

    fun dismissPurchase() {
        if (mutablePurchaseUiState.value.isSubmitting) return
        mutablePurchaseUiState.value =
            mutablePurchaseUiState.value.copy(
                confirmationCourseIds = emptyList(),
                message = null,
            )
    }

    fun clearPurchaseMessage() {
        mutablePurchaseUiState.value = mutablePurchaseUiState.value.copy(message = null)
    }

    fun purchaseCourses(
        userId: String,
        userMode: UserMode,
    ) {
        val courseIds = mutablePurchaseUiState.value.confirmationCourseIds
        if (courseIds.isEmpty() || purchaseJob?.isActive == true) return
        mutablePurchaseUiState.value = mutablePurchaseUiState.value.copy(isSubmitting = true, message = null)
        purchaseJob =
            viewModelScope.launch {
                val result = courseRepository.purchaseCourses(userId, courseIds)
                val current = mutablePurchaseUiState.value
                mutablePurchaseUiState.value =
                    when (result) {
                        CoursePurchaseResult.Success ->
                            current.copy(
                                selectedCourseIds = current.selectedCourseIds - courseIds.toSet(),
                                confirmationCourseIds = emptyList(),
                                isSubmitting = false,
                                message = CoursePurchaseMessage.Success,
                                completedPurchaseCount = current.completedPurchaseCount + 1,
                            )
                        CoursePurchaseResult.InvalidRequest,
                        CoursePurchaseResult.InvalidResponse,
                        CoursePurchaseResult.Rejected,
                        is CoursePurchaseResult.Failure,
                        -> current.copy(isSubmitting = false, message = result.toPurchaseMessage())
                    }
                if (result == CoursePurchaseResult.Success) {
                    loadCourses(userId, userMode, force = true)
                }
            }
    }

    companion object {
        fun factory(courseRepository: CourseRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = CourseViewModel(courseRepository) as T
            }
    }
}

private fun AppError.toCourseMessage(): CourseMessage =
    when (this) {
        AppError.Offline -> CourseMessage.Offline
        AppError.Timeout -> CourseMessage.Timeout
        AppError.InvalidResponse -> CourseMessage.InvalidResponse
        is AppError.Http,
        AppError.Unexpected,
        -> CourseMessage.Unexpected
    }

private fun CoursePurchaseResult.toPurchaseMessage(): CoursePurchaseMessage =
    when (this) {
        CoursePurchaseResult.Success -> CoursePurchaseMessage.Success
        CoursePurchaseResult.InvalidRequest,
        CoursePurchaseResult.InvalidResponse,
        -> CoursePurchaseMessage.InvalidResponse
        CoursePurchaseResult.Rejected -> CoursePurchaseMessage.Rejected
        is CoursePurchaseResult.Failure ->
            when (error) {
                AppError.Offline -> CoursePurchaseMessage.Offline
                AppError.Timeout -> CoursePurchaseMessage.Timeout
                AppError.InvalidResponse -> CoursePurchaseMessage.InvalidResponse
                is AppError.Http,
                AppError.Unexpected,
                -> CoursePurchaseMessage.Unexpected
            }
    }
