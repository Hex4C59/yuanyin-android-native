package com.yuanyin.children.course.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.course.data.CourseDetailResult
import com.yuanyin.children.course.data.CourseListResult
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

enum class CourseMessage {
    NotFound,
    Offline,
    Timeout,
    InvalidResponse,
    Unexpected,
}

class CourseViewModel(
    private val courseRepository: CourseRepository,
) : ViewModel() {
    private val mutableListUiState = MutableStateFlow(CourseListUiState())
    private val mutableDetailUiState = MutableStateFlow(CourseDetailUiState())
    private var loadedListKey: Pair<String, UserMode>? = null
    private var activeListKey: Pair<String, UserMode>? = null
    private var listJob: Job? = null
    private var detailJob: Job? = null

    val listUiState: StateFlow<CourseListUiState> = mutableListUiState.asStateFlow()
    val detailUiState: StateFlow<CourseDetailUiState> = mutableDetailUiState.asStateFlow()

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
