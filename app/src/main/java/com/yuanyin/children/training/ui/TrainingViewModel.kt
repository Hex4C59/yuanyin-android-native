package com.yuanyin.children.training.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.training.data.TrainingCourseListResult
import com.yuanyin.children.training.data.TrainingQuestionResult
import com.yuanyin.children.training.data.TrainingRepository
import com.yuanyin.children.training.data.TrainingStageListResult
import com.yuanyin.children.training.model.TrainingCourse
import com.yuanyin.children.training.model.TrainingQuestion
import com.yuanyin.children.training.model.TrainingStage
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

data class TrainingQuestionUiState(
    val course: TrainingCourse? = null,
    val stage: TrainingStage? = null,
    val requestedPage: Int = 1,
    val isLoading: Boolean = false,
    val question: TrainingQuestion? = null,
    val isEmpty: Boolean = false,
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
    private val mutableQuestionState = MutableStateFlow(TrainingQuestionUiState())
    private var loadedCourseKey: Pair<String, UserMode>? = null
    private var activeCourseKey: Pair<String, UserMode>? = null
    private var courseJob: Job? = null
    private var stageJob: Job? = null
    private var questionJob: Job? = null
    private val restoredPageByStage = mutableMapOf<Int, Int>()

    val courseState: StateFlow<TrainingCourseUiState> = mutableCourseState.asStateFlow()
    val stageState: StateFlow<TrainingStageUiState> = mutableStageState.asStateFlow()
    val questionState: StateFlow<TrainingQuestionUiState> = mutableQuestionState.asStateFlow()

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
                    clearQuestion()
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
        clearQuestion()
        mutableStageState.value = TrainingStageUiState()
    }

    fun openStage(
        userId: String,
        stage: TrainingStage,
    ) {
        val course = mutableStageState.value.course ?: return
        if (!stage.isUnlocked || stage.totalParts == 0) return
        val page = restoredPageByStage[stage.id]?.coerceIn(1, stage.totalParts) ?: 1
        loadQuestion(userId, course, stage, page)
    }

    fun previousQuestion(userId: String) {
        val state = mutableQuestionState.value
        val course = state.course ?: return
        val stage = state.stage ?: return
        if (state.isLoading || state.requestedPage <= 1) return
        loadQuestion(userId, course, stage, state.requestedPage - 1)
    }

    fun nextQuestion(userId: String) {
        val state = mutableQuestionState.value
        val course = state.course ?: return
        val stage = state.stage ?: return
        if (state.isLoading || state.requestedPage >= stage.totalParts) return
        loadQuestion(userId, course, stage, state.requestedPage + 1)
    }

    fun retryQuestion(userId: String) {
        val state = mutableQuestionState.value
        val course = state.course ?: return
        val stage = state.stage ?: return
        loadQuestion(userId, course, stage, state.requestedPage)
    }

    fun clearQuestion() {
        questionJob?.cancel()
        mutableQuestionState.value = TrainingQuestionUiState()
    }

    private fun loadQuestion(
        userId: String,
        course: TrainingCourse,
        stage: TrainingStage,
        page: Int,
    ) {
        if (page !in 1..stage.totalParts) return
        questionJob?.cancel()
        mutableQuestionState.value =
            TrainingQuestionUiState(course = course, stage = stage, requestedPage = page, isLoading = true)
        questionJob =
            viewModelScope.launch {
                mutableQuestionState.value =
                    when (val result = repository.getQuestion(userId, course, stage, page)) {
                        is TrainingQuestionResult.Success -> {
                            restoredPageByStage[stage.id] = page
                            TrainingQuestionUiState(
                                course = course,
                                stage = stage,
                                requestedPage = page,
                                question = result.question,
                            )
                        }
                        TrainingQuestionResult.Empty ->
                            TrainingQuestionUiState(
                                course = course,
                                stage = stage,
                                requestedPage = page,
                                isEmpty = true,
                            )
                        TrainingQuestionResult.InvalidResponse ->
                            TrainingQuestionUiState(
                                course = course,
                                stage = stage,
                                requestedPage = page,
                                message = TrainingMessage.InvalidResponse,
                            )
                        is TrainingQuestionResult.Failure ->
                            TrainingQuestionUiState(
                                course = course,
                                stage = stage,
                                requestedPage = page,
                                message = result.error.toTrainingMessage(),
                            )
                    }
            }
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
