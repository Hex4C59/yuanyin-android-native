package com.yuanyin.children.training.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.training.data.TrainingCourseListResult
import com.yuanyin.children.training.data.TrainingRepository
import com.yuanyin.children.training.data.TrainingStageListResult
import com.yuanyin.children.training.model.TrainingCourse
import com.yuanyin.children.training.model.TrainingStageCatalog
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TrainingCourseUiState(
    val hasLoaded: Boolean = false,
    val isLoading: Boolean = false,
    val courses: List<TrainingCourse> = emptyList(),
    val message: TrainingMessage? = null,
)

data class TrainingStageUiState(
    val course: TrainingCourse? = null,
    val isLoading: Boolean = false,
    val catalog: TrainingStageCatalog? = null,
    val message: TrainingMessage? = null,
)

enum class TrainingMessage {
    Offline,
    Timeout,
    InvalidResponse,
    UnsupportedTemplate,
    Unexpected,
}

class TrainingViewModel(
    private val repository: TrainingRepository,
) : ViewModel() {
    private val mutableCourseState = MutableStateFlow(TrainingCourseUiState())
    private val mutableStageState = MutableStateFlow(TrainingStageUiState())
    private var loadedCourseKey: Pair<String, UserMode>? = null
    private var activeCourseKey: Pair<String, UserMode>? = null
    private var courseJob: Job? = null
    private var stageJob: Job? = null

    val courseState: StateFlow<TrainingCourseUiState> = mutableCourseState.asStateFlow()
    val stageState: StateFlow<TrainingStageUiState> = mutableStageState.asStateFlow()

    fun loadCourses(
        userId: String,
        userMode: UserMode,
        force: Boolean = false,
    ) {
        val key = userId to userMode
        if (!force && (loadedCourseKey == key || activeCourseKey == key)) return
        courseJob?.cancel()
        activeCourseKey = key
        val previous = mutableCourseState.value
        mutableCourseState.value =
            TrainingCourseUiState(
                hasLoaded = loadedCourseKey == key,
                isLoading = true,
                courses = previous.courses.takeIf { loadedCourseKey == key }.orEmpty(),
            )
        courseJob =
            viewModelScope.launch {
                mutableCourseState.value =
                    when (val result = repository.getOwnedCourses(userId, userMode)) {
                        is TrainingCourseListResult.Success ->
                            TrainingCourseUiState(hasLoaded = true, courses = result.courses)
                        TrainingCourseListResult.Empty -> TrainingCourseUiState(hasLoaded = true)
                        TrainingCourseListResult.InvalidResponse ->
                            TrainingCourseUiState(hasLoaded = true, message = TrainingMessage.InvalidResponse)
                        is TrainingCourseListResult.Failure ->
                            TrainingCourseUiState(hasLoaded = true, message = result.error.toTrainingMessage())
                    }
                val selectedId = mutableStageState.value.course?.id
                if (selectedId != null && mutableCourseState.value.courses.none { it.id == selectedId }) {
                    mutableStageState.value = TrainingStageUiState()
                }
                loadedCourseKey = key
                activeCourseKey = null
            }
    }

    fun loadStages(
        userId: String,
        course: TrainingCourse,
        force: Boolean = false,
    ) {
        val previous = mutableStageState.value
        if (!force && previous.course?.id == course.id && (previous.isLoading || previous.catalog != null)) return
        stageJob?.cancel()
        mutableStageState.value = TrainingStageUiState(course = course, isLoading = true)
        stageJob =
            viewModelScope.launch {
                mutableStageState.value =
                    when (val result = repository.getStages(userId, course)) {
                        is TrainingStageListResult.Success ->
                            TrainingStageUiState(course = course, catalog = result.catalog)
                        is TrainingStageListResult.UnsupportedTemplates ->
                            TrainingStageUiState(course = course, message = TrainingMessage.UnsupportedTemplate)
                        TrainingStageListResult.InvalidResponse ->
                            TrainingStageUiState(course = course, message = TrainingMessage.InvalidResponse)
                        is TrainingStageListResult.Failure ->
                            TrainingStageUiState(course = course, message = result.error.toTrainingMessage())
                    }
            }
    }

    fun clearSelectedCourse() {
        stageJob?.cancel()
        mutableStageState.value = TrainingStageUiState()
    }

    companion object {
        fun factory(repository: TrainingRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = TrainingViewModel(repository) as T
            }
    }
}

private fun AppError.toTrainingMessage(): TrainingMessage =
    when (this) {
        AppError.Offline -> TrainingMessage.Offline
        AppError.Timeout -> TrainingMessage.Timeout
        AppError.InvalidResponse -> TrainingMessage.InvalidResponse
        is AppError.Http,
        AppError.Unexpected,
        -> TrainingMessage.Unexpected
    }
