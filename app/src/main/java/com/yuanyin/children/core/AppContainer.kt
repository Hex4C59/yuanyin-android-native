package com.yuanyin.children.core

import android.content.Context
import com.yuanyin.children.BuildConfig
import com.yuanyin.children.R
import com.yuanyin.children.auth.credentials.AndroidKeystoreRememberedCredentialsStorage
import com.yuanyin.children.auth.credentials.RememberedCredentialsStorage
import com.yuanyin.children.auth.data.AuthApi
import com.yuanyin.children.auth.data.AuthRepository
import com.yuanyin.children.auth.data.DefaultAuthRepository
import com.yuanyin.children.auth.session.AndroidKeystoreSessionStorage
import com.yuanyin.children.auth.session.SessionExpiryInterceptor
import com.yuanyin.children.auth.session.SessionManager
import com.yuanyin.children.core.audio.AndroidAudioFileStore
import com.yuanyin.children.core.audio.AndroidAudioPermissionChecker
import com.yuanyin.children.core.audio.AndroidAudioRecordDriverFactory
import com.yuanyin.children.core.audio.AudioFileStore
import com.yuanyin.children.core.audio.AudioOperationResult
import com.yuanyin.children.core.audio.AudioPlayback
import com.yuanyin.children.core.audio.AudioRecordDriverFactory
import com.yuanyin.children.core.audio.DefaultAudioCapture
import com.yuanyin.children.core.audio.DefaultAudioPlayback
import com.yuanyin.children.core.audio.DefaultAudioSourceResolver
import com.yuanyin.children.core.audio.LeveledAudioCapture
import com.yuanyin.children.core.audio.Media3PlaybackEngine
import com.yuanyin.children.core.audio.PcmWavUploadPreparer
import com.yuanyin.children.core.audio.WavUploadPreparer
import com.yuanyin.children.core.audio.analysis.AndroidToneAnalysisFiles
import com.yuanyin.children.core.audio.analysis.DefaultPlpExtractor
import com.yuanyin.children.core.audio.analysis.DefaultVoiceAnalyzer
import com.yuanyin.children.core.audio.analysis.JniVoiceAnalysisBindings
import com.yuanyin.children.core.audio.analysis.PlpExtractor
import com.yuanyin.children.core.audio.analysis.VoiceAnalyzer
import com.yuanyin.children.core.media.Media3VideoPlayerFactory
import com.yuanyin.children.core.media.MediaVideoPlayerFactory
import com.yuanyin.children.core.network.AndroidNetworkLogSink
import com.yuanyin.children.core.network.AndroidWifiConnectionChecker
import com.yuanyin.children.core.network.BackendHealthApi
import com.yuanyin.children.core.network.NetworkLogSink
import com.yuanyin.children.core.network.NetworkModule
import com.yuanyin.children.core.network.NoOpNetworkLogSink
import com.yuanyin.children.core.network.WifiOnlyInterceptor
import com.yuanyin.children.core.session.DefaultSessionResourceCleaner
import com.yuanyin.children.core.session.SessionResourceCleaner
import com.yuanyin.children.course.data.CourseApi
import com.yuanyin.children.course.data.CourseRepository
import com.yuanyin.children.course.data.DefaultCourseRepository
import com.yuanyin.children.evaluation.data.DefaultEvaluationRepository
import com.yuanyin.children.evaluation.data.EvaluationApi
import com.yuanyin.children.evaluation.data.EvaluationRepository
import com.yuanyin.children.history.data.DefaultHistoryRepository
import com.yuanyin.children.history.data.HistoryApi
import com.yuanyin.children.history.data.HistoryRepository
import com.yuanyin.children.news.data.DefaultNewsRepository
import com.yuanyin.children.news.data.NewsApi
import com.yuanyin.children.news.data.NewsRepository
import com.yuanyin.children.profile.data.AndroidAvatarImageProcessor
import com.yuanyin.children.profile.data.AvatarImageProcessor
import com.yuanyin.children.profile.data.DefaultProfileRepository
import com.yuanyin.children.profile.data.DefaultRegionRepository
import com.yuanyin.children.profile.data.ProfileApi
import com.yuanyin.children.profile.data.ProfileRepository
import com.yuanyin.children.profile.data.RegionRepository
import com.yuanyin.children.rehab.data.DefaultRehabRepository
import com.yuanyin.children.rehab.data.RehabApi
import com.yuanyin.children.rehab.data.RehabRepository
import com.yuanyin.children.settings.data.DefaultSettingsRepository
import com.yuanyin.children.settings.data.SettingsRepository
import com.yuanyin.children.training.data.DefaultTrainingRepository
import com.yuanyin.children.training.data.TrainingApi
import com.yuanyin.children.training.data.TrainingRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.util.concurrent.Executors

class AppContainer(
    context: Context,
) {
    private lateinit var playbackCacheCleaner: suspend () -> Boolean
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val audioCallbackExecutor = Executors.newSingleThreadExecutor()
    private val logSink: NetworkLogSink =
        if (BuildConfig.DEBUG) {
            AndroidNetworkLogSink
        } else {
            NoOpNetworkLogSink
        }

    private val sessionManager =
        SessionManager(
            baseUrl = BuildConfig.API_BASE_URL,
            storage = AndroidKeystoreSessionStorage(context),
        )

    val settingsRepository: SettingsRepository =
        DefaultSettingsRepository(context) {
            if (::playbackCacheCleaner.isInitialized) playbackCacheCleaner() else true
        }
    val audioFileStore: AudioFileStore = AndroidAudioFileStore(context)
    private val defaultAudioRecordDriverFactory: AudioRecordDriverFactory =
        AndroidAudioRecordDriverFactory(context, audioCallbackExecutor)

    @Volatile
    internal var debugAudioRecordDriverFactoryOverride: AudioRecordDriverFactory? = null

    val audioCapture: LeveledAudioCapture =
        DefaultAudioCapture(
            fileStore = audioFileStore,
            permissionChecker = AndroidAudioPermissionChecker(context),
            driverFactory = { configuration, onInterrupted ->
                val factory =
                    if (BuildConfig.DEBUG) {
                        debugAudioRecordDriverFactoryOverride ?: defaultAudioRecordDriverFactory
                    } else {
                        defaultAudioRecordDriverFactory
                    }
                factory.create(configuration, onInterrupted)
            },
            scope = applicationScope,
        )
    val wavUploadPreparer: WavUploadPreparer = PcmWavUploadPreparer(audioFileStore)
    val rehabReferenceAudio =
        com.yuanyin.children.rehab.data
            .AssetRehabReferenceAudio(context, audioFileStore)
    val voiceAnalyzer: VoiceAnalyzer by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        DefaultVoiceAnalyzer(
            fileStore = audioFileStore,
            bindings = JniVoiceAnalysisBindings(),
            toneFiles = AndroidToneAnalysisFiles(context),
        )
    }
    val plpExtractor: PlpExtractor by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        DefaultPlpExtractor(context, audioFileStore)
    }

    private val networkModule =
        NetworkModule(
            baseUrl = BuildConfig.API_BASE_URL,
            logSink = logSink,
            cookieJar = sessionManager,
            interceptors =
                listOf(
                    WifiOnlyInterceptor(
                        isWifiOnlyEnabled = settingsRepository::isWifiOnlyEnabled,
                        connectionChecker = AndroidWifiConnectionChecker(context),
                    ),
                    SessionExpiryInterceptor(sessionManager),
                ),
        )
    val authenticatedHttpClient get() = networkModule.okHttpClient
    val mediaVideoPlayerFactory: MediaVideoPlayerFactory =
        Media3VideoPlayerFactory(context, networkModule.okHttpClient)

    val audioPlayback: AudioPlayback =
        DefaultAudioPlayback(
            resolver = DefaultAudioSourceResolver(audioFileStore),
            engine = Media3PlaybackEngine(context, networkModule.okHttpClient),
            scope = applicationScope,
        )

    init {
        playbackCacheCleaner = { audioPlayback.clearCache() == AudioOperationResult.Accepted }
    }

    val backendHealthApi: BackendHealthApi = networkModule.backendHealthApi
    val authRepository: AuthRepository =
        DefaultAuthRepository(networkModule.createApi(AuthApi::class.java), sessionManager)
    val rememberedCredentialsStorage: RememberedCredentialsStorage =
        AndroidKeystoreRememberedCredentialsStorage(context)
    val courseRepository: CourseRepository =
        DefaultCourseRepository(networkModule.createApi(CourseApi::class.java))
    val evaluationRepository: EvaluationRepository =
        DefaultEvaluationRepository(networkModule.createApi(EvaluationApi::class.java))
    val newsRepository: NewsRepository =
        DefaultNewsRepository(networkModule.createApi(NewsApi::class.java))
    val profileRepository: ProfileRepository =
        DefaultProfileRepository(networkModule.createApi(ProfileApi::class.java))
    val avatarImageProcessor: AvatarImageProcessor = AndroidAvatarImageProcessor(context)
    val regionRepository: RegionRepository =
        DefaultRegionRepository(
            jsonProvider = {
                context.resources
                    .openRawResource(R.raw.china_city_picker)
                    .bufferedReader()
                    .use { it.readText() }
            },
        )
    val historyRepository: HistoryRepository =
        DefaultHistoryRepository(networkModule.createApi(HistoryApi::class.java))
    val trainingRepository: TrainingRepository =
        DefaultTrainingRepository(networkModule.createApi(TrainingApi::class.java))
    val rehabRepository: RehabRepository =
        DefaultRehabRepository(networkModule.createRehabApi(RehabApi::class.java))
    val sessionResourceCleaner: SessionResourceCleaner =
        DefaultSessionResourceCleaner(
            audioCapture = audioCapture,
            audioPlayback = audioPlayback,
            audioFileStore = audioFileStore,
            plpExtractor = plpExtractor,
            avatarImageProcessor = avatarImageProcessor,
        )
}
