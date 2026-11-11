package com.yuanyin.children.ui.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import com.yuanyin.children.core.AppContainer
import com.yuanyin.children.core.session.SessionCleanupFailure
import com.yuanyin.children.core.session.SessionCleanupResult
import com.yuanyin.children.core.session.SessionResourceCleaner
import com.yuanyin.children.core.session.SessionScopedViewModel
import com.yuanyin.children.course.ui.CourseViewModel
import com.yuanyin.children.evaluation.ui.EvaluationViewModel
import com.yuanyin.children.history.ui.HistoryViewModel
import com.yuanyin.children.news.ui.NewsViewModel
import com.yuanyin.children.profile.ui.ProfileViewModel
import com.yuanyin.children.rehab.ui.RehabViewModel
import com.yuanyin.children.settings.ui.SettingsViewModel
import com.yuanyin.children.training.ui.TrainingViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal sealed interface AuthenticatedSessionState {
    data object Inactive : AuthenticatedSessionState

    data object Closing : AuthenticatedSessionState

    data class Active(
        val userId: String,
        internal val session: AuthenticatedSessionHandle,
    ) : AuthenticatedSessionState {
        val viewModels: AuthenticatedFeatureViewModels get() = session.viewModels
    }

    data class CleanupFailed(
        val failures: Set<SessionCleanupFailure>,
    ) : AuthenticatedSessionState
}

internal data class AuthenticatedFeatureViewModels(
    val training: TrainingViewModel,
    val evaluation: EvaluationViewModel,
    val course: CourseViewModel,
    val news: NewsViewModel,
    val profile: ProfileViewModel,
    val history: HistoryViewModel,
    val rehab: RehabViewModel,
    val settings: SettingsViewModel,
)

internal class AuthenticatedSessionViewModel(
    private val sessionFactory: AuthenticatedSessionFactory,
    private val resourceCleaner: SessionResourceCleaner,
    private val cleanupTimeoutMillis: Long = SESSION_CLEANUP_TIMEOUT_MILLIS,
) : ViewModel() {
    private val mutableState = MutableStateFlow<AuthenticatedSessionState>(AuthenticatedSessionState.Inactive)
    val state: StateFlow<AuthenticatedSessionState> = mutableState.asStateFlow()

    private var desiredUserId: String? = null
    private var activeSession: AuthenticatedSessionHandle? = null
    private var pendingJobs: List<Job> = emptyList()
    private var cleanupFailed = false
    private var hasPreparedResources = false
    private var transitionJob: Job? = null

    fun activate(userId: String) {
        require(userId.isNotBlank())
        desiredUserId = userId
        scheduleTransition()
    }

    fun endSession() {
        desiredUserId = null
        if (activeSession != null || pendingJobs.isNotEmpty()) {
            mutableState.value = AuthenticatedSessionState.Closing
        }
        scheduleTransition()
    }

    fun retryCleanup() {
        if (!cleanupFailed) return
        cleanupFailed = false
        mutableState.value = AuthenticatedSessionState.Closing
        scheduleTransition()
    }

    override fun onCleared() {
        activeSession?.cancelWork()
        activeSession?.clear()
        activeSession = null
        super.onCleared()
    }

    private fun scheduleTransition() {
        if (cleanupFailed || transitionJob?.isActive == true) return
        transitionJob =
            viewModelScope.launch {
                try {
                    reconcileUntilStable()
                } finally {
                    transitionJob = null
                    if (!cleanupFailed && activeSession?.userId != desiredUserId) scheduleTransition()
                }
            }
    }

    private suspend fun reconcileUntilStable() {
        while (!cleanupFailed) {
            val targetUserId = desiredUserId
            val current = activeSession
            if (current?.userId == targetUserId) {
                mutableState.value =
                    current?.let {
                        AuthenticatedSessionState.Active(it.userId, it)
                    } ?: AuthenticatedSessionState.Inactive
                return
            }

            if (current != null) {
                mutableState.value = AuthenticatedSessionState.Closing
                activeSession = null
                pendingJobs = current.cancelWork()
                val result =
                    try {
                        cleanupResources(pendingJobs)
                    } finally {
                        current.clear()
                    }
                if (!handleCleanupResult(result)) return
                continue
            }

            if (pendingJobs.isNotEmpty() || !hasPreparedResources) {
                mutableState.value = AuthenticatedSessionState.Closing
                val result = cleanupResources(pendingJobs)
                if (!handleCleanupResult(result)) return
                hasPreparedResources = true
                continue
            }

            if (targetUserId == null) {
                mutableState.value = AuthenticatedSessionState.Inactive
                return
            }
            if (desiredUserId != targetUserId) continue
            activeSession = sessionFactory.create(targetUserId)
        }
    }

    private suspend fun cleanupResources(jobs: List<Job>): SessionCleanupResult =
        try {
            withTimeoutOrNull(cleanupTimeoutMillis) {
                val failures = mutableSetOf<SessionCleanupFailure>()
                failures += resourceCleaner.stopActiveMedia().failures
                jobs.joinAll()
                failures += resourceCleaner.clearTemporaryResources().failures
                SessionCleanupResult(failures)
            } ?: SessionCleanupResult(setOf(SessionCleanupFailure.Timeout))
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Throwable) {
            SessionCleanupResult(setOf(SessionCleanupFailure.Unexpected))
        }

    private fun handleCleanupResult(result: SessionCleanupResult): Boolean {
        if (!result.isSuccessful) {
            cleanupFailed = true
            mutableState.value = AuthenticatedSessionState.CleanupFailed(result.failures)
            return false
        }
        pendingJobs = emptyList()
        return true
    }

    companion object {
        private const val SESSION_CLEANUP_TIMEOUT_MILLIS = 15_000L

        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    AuthenticatedSessionViewModel(
                        sessionFactory = AppContainerAuthenticatedSessionFactory(container),
                        resourceCleaner = container.sessionResourceCleaner,
                    ) as T
            }
    }
}

internal interface AuthenticatedSessionFactory {
    fun create(userId: String): AuthenticatedSessionHandle
}

internal interface AuthenticatedSessionHandle {
    val userId: String
    val viewModels: AuthenticatedFeatureViewModels

    fun cancelWork(): List<Job>

    fun clear()
}

internal class AuthenticatedSession(
    override val userId: String,
    override val viewModels: AuthenticatedFeatureViewModels,
    private val store: ViewModelStore,
) : AuthenticatedSessionHandle {
    private val sessionViewModels: List<SessionScopedViewModel> =
        listOf(
            viewModels.training,
            viewModels.evaluation,
            viewModels.course,
            viewModels.news,
            viewModels.profile,
            viewModels.history,
            viewModels.rehab,
            viewModels.settings,
        )

    override fun cancelWork(): List<Job> = sessionViewModels.map(SessionScopedViewModel::cancelSessionWork)

    override fun clear() {
        store.clear()
    }
}

private class AppContainerAuthenticatedSessionFactory(
    private val container: AppContainer,
) : AuthenticatedSessionFactory {
    override fun create(userId: String): AuthenticatedSession {
        val store = ViewModelStore()
        val viewModels =
            AuthenticatedFeatureViewModels(
                training =
                    store.get(
                        TrainingViewModel.factory(
                            container.trainingRepository,
                            container.audioPlayback,
                            container.audioCapture,
                            container.audioFileStore,
                            container.wavUploadPreparer,
                            container.voiceAnalyzer,
                            container.plpExtractor,
                        ),
                    ),
                evaluation =
                    store.get(
                        EvaluationViewModel.factory(
                            repository = container.evaluationRepository,
                            audioPlayback = container.audioPlayback,
                            audioCapture = container.audioCapture,
                            audioFileStore = container.audioFileStore,
                            wavUploadPreparer = container.wavUploadPreparer,
                            voiceAnalyzer = container.voiceAnalyzer,
                            plpExtractor = container.plpExtractor,
                        ),
                    ),
                course = store.get(CourseViewModel.factory(container.courseRepository)),
                news = store.get(NewsViewModel.factory(container.newsRepository)),
                profile =
                    store.get(
                        ProfileViewModel.factory(
                            container.profileRepository,
                            container.regionRepository,
                            container.avatarImageProcessor,
                        ),
                    ),
                history = store.get(HistoryViewModel.factory(container.historyRepository)),
                rehab =
                    store.get(
                        RehabViewModel.factory(
                            container.rehabRepository,
                            container.audioCapture,
                            container.audioFileStore,
                            container.wavUploadPreparer,
                            container.audioPlayback,
                            container.rehabReferenceAudio,
                        ),
                    ),
                settings = store.get(SettingsViewModel.factory(container.settingsRepository)),
            )
        return AuthenticatedSession(userId, viewModels, store)
    }

    private inline fun <reified T : ViewModel> ViewModelStore.get(factory: ViewModelProvider.Factory): T =
        ViewModelProvider(this, factory)[T::class.java]
}
