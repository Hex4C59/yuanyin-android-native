package com.yuanyin.children.history.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.session.SessionScopedViewModel
import com.yuanyin.children.history.data.EvaluationHistoryResult
import com.yuanyin.children.history.data.HistoryRepository
import com.yuanyin.children.history.data.LearningHistoryResult
import com.yuanyin.children.history.model.EvaluationHistoryItem
import com.yuanyin.children.history.model.LearningHistoryItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LearningHistoryUiState(
    val userId: String? = null,
    val hasLoaded: Boolean = false,
    val isLoading: Boolean = false,
    val items: List<LearningHistoryItem> = emptyList(),
    val message: HistoryMessage? = null,
)

data class EvaluationHistoryUiState(
    val userId: String? = null,
    val hasLoaded: Boolean = false,
    val isLoading: Boolean = false,
    val items: List<EvaluationHistoryItem> = emptyList(),
    val message: HistoryMessage? = null,
)

enum class HistoryMessage {
    Offline,
    Timeout,
    InvalidResponse,
    Unexpected,
}

class HistoryViewModel(
    private val repository: HistoryRepository,
) : SessionScopedViewModel() {
    private val mutableLearningState = MutableStateFlow(LearningHistoryUiState())
    private val mutableEvaluationState = MutableStateFlow(EvaluationHistoryUiState())
    private var learningJob: Job? = null
    private var evaluationJob: Job? = null
    val learningState: StateFlow<LearningHistoryUiState> = mutableLearningState.asStateFlow()
    val evaluationState: StateFlow<EvaluationHistoryUiState> = mutableEvaluationState.asStateFlow()

    fun loadLearning(
        userId: String,
        force: Boolean = false,
    ) {
        val state = mutableLearningState.value
        if (!force && state.userId == userId && (state.hasLoaded || state.isLoading)) return
        learningJob?.cancel()
        mutableLearningState.value = LearningHistoryUiState(userId = userId, isLoading = true)
        learningJob =
            viewModelScope.launch {
                mutableLearningState.value =
                    when (val result = repository.getLearningHistory(userId)) {
                        is LearningHistoryResult.Success ->
                            LearningHistoryUiState(userId, hasLoaded = true, items = result.items)
                        LearningHistoryResult.Empty -> LearningHistoryUiState(userId, hasLoaded = true)
                        LearningHistoryResult.InvalidResponse ->
                            LearningHistoryUiState(userId, hasLoaded = true, message = HistoryMessage.InvalidResponse)
                        is LearningHistoryResult.Failure ->
                            LearningHistoryUiState(userId, hasLoaded = true, message = result.error.toMessage())
                    }
            }
    }

    fun loadEvaluation(
        userId: String,
        force: Boolean = false,
    ) {
        val state = mutableEvaluationState.value
        if (!force && state.userId == userId && (state.hasLoaded || state.isLoading)) return
        evaluationJob?.cancel()
        mutableEvaluationState.value = EvaluationHistoryUiState(userId = userId, isLoading = true)
        evaluationJob =
            viewModelScope.launch {
                mutableEvaluationState.value =
                    when (val result = repository.getEvaluationHistory(userId)) {
                        is EvaluationHistoryResult.Success ->
                            EvaluationHistoryUiState(userId, hasLoaded = true, items = result.items)
                        EvaluationHistoryResult.Empty -> EvaluationHistoryUiState(userId, hasLoaded = true)
                        EvaluationHistoryResult.InvalidResponse ->
                            EvaluationHistoryUiState(userId, hasLoaded = true, message = HistoryMessage.InvalidResponse)
                        is EvaluationHistoryResult.Failure ->
                            EvaluationHistoryUiState(userId, hasLoaded = true, message = result.error.toMessage())
                    }
            }
    }

    companion object {
        fun factory(repository: HistoryRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = HistoryViewModel(repository) as T
            }
    }
}

private fun AppError.toMessage(): HistoryMessage =
    when (this) {
        AppError.Offline -> HistoryMessage.Offline
        AppError.Timeout -> HistoryMessage.Timeout
        AppError.InvalidResponse -> HistoryMessage.InvalidResponse
        is AppError.Http,
        AppError.Unexpected,
        -> HistoryMessage.Unexpected
    }
