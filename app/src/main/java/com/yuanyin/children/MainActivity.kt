package com.yuanyin.children

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.yuanyin.children.auth.ui.LoginViewModel
import com.yuanyin.children.core.audio.VisibleAudioCaptureBoundary
import com.yuanyin.children.core.audio.VisibleAudioPlaybackBoundary
import com.yuanyin.children.course.ui.CourseViewModel
import com.yuanyin.children.evaluation.ui.EvaluationViewModel
import com.yuanyin.children.history.ui.HistoryViewModel
import com.yuanyin.children.news.ui.NewsViewModel
import com.yuanyin.children.profile.ui.ProfileViewModel
import com.yuanyin.children.rehab.ui.RehabViewModel
import com.yuanyin.children.settings.ui.SettingsViewModel
import com.yuanyin.children.training.ui.TrainingViewModel
import com.yuanyin.children.ui.YuanyinApp

class MainActivity : ComponentActivity() {
    private val audioCaptureBoundary: VisibleAudioCaptureBoundary by lazy {
        VisibleAudioCaptureBoundary(
            audioCapture = (application as YuanyinApplication).appContainer.audioCapture,
            scope = lifecycleScope,
        )
    }
    private val audioPlaybackBoundary: VisibleAudioPlaybackBoundary by lazy {
        VisibleAudioPlaybackBoundary(
            audioPlayback = (application as YuanyinApplication).appContainer.audioPlayback,
            scope = lifecycleScope,
        )
    }
    private val loginViewModel: LoginViewModel by viewModels {
        (application as YuanyinApplication).appContainer.let { container ->
            LoginViewModel.factory(container.authRepository, container.rememberedCredentialsStorage)
        }
    }
    private val courseViewModel: CourseViewModel by viewModels {
        CourseViewModel.factory((application as YuanyinApplication).appContainer.courseRepository)
    }
    private val trainingViewModel: TrainingViewModel by viewModels {
        (application as YuanyinApplication).appContainer.let { container ->
            TrainingViewModel.factory(
                container.trainingRepository,
                container.audioPlayback,
                container.audioCapture,
                container.audioFileStore,
                container.wavUploadPreparer,
                container.voiceAnalyzer,
                container.plpExtractor,
            )
        }
    }
    private val evaluationViewModel: EvaluationViewModel by viewModels {
        (application as YuanyinApplication).appContainer.let { container ->
            EvaluationViewModel.factory(
                repository = container.evaluationRepository,
                audioPlayback = container.audioPlayback,
                audioCapture = container.audioCapture,
                audioFileStore = container.audioFileStore,
                wavUploadPreparer = container.wavUploadPreparer,
                voiceAnalyzer = container.voiceAnalyzer,
                plpExtractor = container.plpExtractor,
            )
        }
    }
    private val newsViewModel: NewsViewModel by viewModels {
        NewsViewModel.factory((application as YuanyinApplication).appContainer.newsRepository)
    }
    private val profileViewModel: ProfileViewModel by viewModels {
        (application as YuanyinApplication).appContainer.let { container ->
            ProfileViewModel.factory(
                container.profileRepository,
                container.regionRepository,
                container.avatarImageProcessor,
            )
        }
    }
    private val historyViewModel: HistoryViewModel by viewModels {
        HistoryViewModel.factory((application as YuanyinApplication).appContainer.historyRepository)
    }
    private val rehabViewModel: RehabViewModel by viewModels {
        (application as YuanyinApplication).appContainer.let { container ->
            RehabViewModel.factory(
                container.rehabRepository,
                container.audioCapture,
                container.audioFileStore,
                container.wavUploadPreparer,
            )
        }
    }
    private val settingsViewModel: SettingsViewModel by viewModels {
        SettingsViewModel.factory((application as YuanyinApplication).appContainer.settingsRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycle.addObserver(audioCaptureBoundary)
        lifecycle.addObserver(audioPlaybackBoundary)
        enableEdgeToEdge()
        setContent {
            YuanyinApp(
                loginViewModel,
                trainingViewModel,
                evaluationViewModel,
                courseViewModel,
                newsViewModel,
                profileViewModel,
                historyViewModel,
                rehabViewModel,
                settingsViewModel,
                (application as YuanyinApplication).appContainer.authenticatedHttpClient,
            )
        }
    }
}
