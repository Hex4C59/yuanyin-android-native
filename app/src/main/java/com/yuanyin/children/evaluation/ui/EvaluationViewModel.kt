package com.yuanyin.children.evaluation.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.audio.AudioPlayback
import com.yuanyin.children.core.audio.AudioPlaybackState
import com.yuanyin.children.core.audio.AudioSource
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.evaluation.data.CognitiveQuestionsResult
import com.yuanyin.children.evaluation.data.EvaluationCatalogResult
import com.yuanyin.children.evaluation.data.EvaluationRepository
import com.yuanyin.children.evaluation.data.EvaluationStagesResult
import com.yuanyin.children.evaluation.model.CognitiveGroup
import com.yuanyin.children.evaluation.model.CognitiveQuestion
import com.yuanyin.children.evaluation.model.CognitiveQuestionSet
import com.yuanyin.children.evaluation.model.EvaluationStageCatalog
import com.yuanyin.children.evaluation.model.EvaluationTemplate
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class EvaluationCatalogUiState(
    val hasLoaded: Boolean = false,
    val isLoading: Boolean = false,
    val templates: List<EvaluationTemplate> = emptyList(),
    val cognitiveGroups: List<CognitiveGroup> = emptyList(),
    val message: EvaluationMessage? = null,
)

data class EvaluationStageUiState(
    val template: EvaluationTemplate? = null,
    val isLoading: Boolean = false,
    val catalog: EvaluationStageCatalog? = null,
    val message: EvaluationMessage? = null,
)

data class CognitiveUiState(
    val group: CognitiveGroup? = null,
    val isLoading: Boolean = false,
    val questionSet: CognitiveQuestionSet? = null,
    val currentIndex: Int = 0,
    val activeAudioUrl: String? = null,
    val isAudioActive: Boolean = false,
    val message: EvaluationMessage? = null,
) {
    val currentQuestion: CognitiveQuestion?
        get() = questionSet?.questions?.getOrNull(currentIndex)
}

enum class EvaluationMessage {
    Offline,
    Timeout,
    InvalidResponse,
    AudioPlaybackFailed,
    Unexpected,
}

class EvaluationViewModel(
    private val repository: EvaluationRepository,
    private val audioPlayback: AudioPlayback,
) : ViewModel() {
    private val mutableCatalogState = MutableStateFlow(EvaluationCatalogUiState())
    private val mutableStageState = MutableStateFlow(EvaluationStageUiState())
    private val mutableCognitiveState = MutableStateFlow(CognitiveUiState())
    private var loadedCatalogKey: Pair<String, UserMode>? = null
    private var catalogJob: Job? = null
    private var stageJob: Job? = null
    private var cognitiveJob: Job? = null

    val catalogState: StateFlow<EvaluationCatalogUiState> = mutableCatalogState.asStateFlow()
    val stageState: StateFlow<EvaluationStageUiState> = mutableStageState.asStateFlow()
    val cognitiveState: StateFlow<CognitiveUiState> = mutableCognitiveState.asStateFlow()

    init {
        viewModelScope.launch {
            audioPlayback.state.collect { playbackState ->
                val source = playbackState.sourceOrNull() as? AudioSource.Remote
                mutableCognitiveState.value =
                    mutableCognitiveState.value.copy(
                        activeAudioUrl = source?.url,
                        isAudioActive =
                            playbackState is AudioPlaybackState.Preparing ||
                                playbackState is AudioPlaybackState.Playing ||
                                playbackState is AudioPlaybackState.Paused,
                        message =
                            if (playbackState is AudioPlaybackState.Failed && source?.url in currentAudioUrls()) {
                                EvaluationMessage.AudioPlaybackFailed
                            } else {
                                mutableCognitiveState.value.message
                            },
                    )
            }
        }
    }

    fun loadCatalog(
        userId: String,
        userMode: UserMode,
        force: Boolean = false,
    ) {
        val key = userId to userMode
        if (!force && (key == loadedCatalogKey || catalogJob?.isActive == true)) return
        catalogJob?.cancel()
        catalogJob =
            viewModelScope.launch {
                mutableCatalogState.value = mutableCatalogState.value.copy(isLoading = true, message = null)
                mutableCatalogState.value =
                    when (val result = repository.getCatalog(userId, userMode)) {
                        is EvaluationCatalogResult.Success -> {
                            loadedCatalogKey = key
                            EvaluationCatalogUiState(
                                hasLoaded = true,
                                templates = result.templates,
                                cognitiveGroups = result.cognitiveGroups,
                            )
                        }
                        EvaluationCatalogResult.Empty -> {
                            loadedCatalogKey = key
                            EvaluationCatalogUiState(hasLoaded = true)
                        }
                        EvaluationCatalogResult.InvalidResponse ->
                            EvaluationCatalogUiState(hasLoaded = true, message = EvaluationMessage.InvalidResponse)
                        is EvaluationCatalogResult.Failure ->
                            EvaluationCatalogUiState(hasLoaded = true, message = result.error.toMessage())
                    }
            }
    }

    fun openTemplate(
        userId: String,
        template: EvaluationTemplate,
        force: Boolean = false,
    ) {
        if (!force &&
            mutableStageState.value.template?.id == template.id &&
            mutableStageState.value.catalog != null
        ) {
            return
        }
        stageJob?.cancel()
        stageJob =
            viewModelScope.launch {
                mutableStageState.value = EvaluationStageUiState(template = template, isLoading = true)
                mutableStageState.value =
                    when (val result = repository.getStages(userId, template.id)) {
                        is EvaluationStagesResult.Success -> EvaluationStageUiState(template, catalog = result.catalog)
                        EvaluationStagesResult.Empty -> EvaluationStageUiState(template)
                        EvaluationStagesResult.InvalidResponse ->
                            EvaluationStageUiState(template, message = EvaluationMessage.InvalidResponse)
                        is EvaluationStagesResult.Failure ->
                            EvaluationStageUiState(template, message = result.error.toMessage())
                    }
            }
    }

    fun closeTemplate() {
        stageJob?.cancel()
        mutableStageState.value = EvaluationStageUiState()
    }

    fun openCognitiveGroup(
        userId: String,
        group: CognitiveGroup,
        force: Boolean = false,
    ) {
        if (!force &&
            mutableCognitiveState.value.group?.id == group.id &&
            mutableCognitiveState.value.questionSet != null
        ) {
            return
        }
        cognitiveJob?.cancel()
        cognitiveJob =
            viewModelScope.launch {
                audioPlayback.stop()
                mutableCognitiveState.value = CognitiveUiState(group = group, isLoading = true)
                mutableCognitiveState.value =
                    when (val result = repository.getCognitiveQuestions(userId, group.id)) {
                        is CognitiveQuestionsResult.Success -> CognitiveUiState(group, questionSet = result.questionSet)
                        CognitiveQuestionsResult.Empty -> CognitiveUiState(group)
                        CognitiveQuestionsResult.InvalidResponse ->
                            CognitiveUiState(group, message = EvaluationMessage.InvalidResponse)
                        is CognitiveQuestionsResult.Failure ->
                            CognitiveUiState(group, message = result.error.toMessage())
                    }
            }
    }

    fun closeCognitiveGroup() {
        cognitiveJob?.cancel()
        mutableCognitiveState.value = CognitiveUiState()
        viewModelScope.launch { audioPlayback.stop() }
    }

    fun previousQuestion() = moveQuestion(-1)

    fun nextQuestion() = moveQuestion(1)

    fun playTitleAudio() = playAudio(mutableCognitiveState.value.currentQuestion?.titleAudioUrl)

    fun playQuestionAudio() = playAudio(mutableCognitiveState.value.currentQuestion?.questionAudioUrl)

    fun leaveEvaluation() {
        closeTemplate()
        closeCognitiveGroup()
    }

    private fun moveQuestion(delta: Int) {
        val state = mutableCognitiveState.value
        val lastIndex = state.questionSet?.questions?.lastIndex ?: return
        val target = (state.currentIndex + delta).coerceIn(0, lastIndex)
        if (target == state.currentIndex) return
        mutableCognitiveState.value = state.copy(currentIndex = target, message = null)
        viewModelScope.launch { audioPlayback.stop() }
    }

    private fun playAudio(url: String?) {
        if (url.isNullOrBlank()) return
        viewModelScope.launch { audioPlayback.play(AudioSource.Remote(url)) }
    }

    private fun currentAudioUrls(): Set<String> =
        mutableCognitiveState.value.currentQuestion
            ?.let { setOf(it.titleAudioUrl, it.questionAudioUrl) }
            .orEmpty()

    private fun AppError.toMessage(): EvaluationMessage =
        when (this) {
            AppError.Offline -> EvaluationMessage.Offline
            AppError.Timeout -> EvaluationMessage.Timeout
            AppError.InvalidResponse -> EvaluationMessage.InvalidResponse
            else -> EvaluationMessage.Unexpected
        }

    companion object {
        fun factory(
            repository: EvaluationRepository,
            audioPlayback: AudioPlayback,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    EvaluationViewModel(repository, audioPlayback) as T
            }
    }
}

private fun AudioPlaybackState.sourceOrNull(): AudioSource? =
    when (this) {
        AudioPlaybackState.Idle -> null
        is AudioPlaybackState.Preparing -> source
        is AudioPlaybackState.Playing -> source
        is AudioPlaybackState.Paused -> source
        is AudioPlaybackState.Failed -> source
    }
