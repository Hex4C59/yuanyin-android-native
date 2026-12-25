package com.yuanyin.children.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.auth.ui.LoginScreen
import com.yuanyin.children.auth.ui.LoginViewModel
import com.yuanyin.children.core.media.MediaVideoPlayerFactory
import com.yuanyin.children.course.ui.CourseDetailScreen
import com.yuanyin.children.course.ui.CourseDetailUiState
import com.yuanyin.children.course.ui.CourseListScreen
import com.yuanyin.children.course.ui.CourseListUiState
import com.yuanyin.children.course.ui.CoursePurchaseUiState
import com.yuanyin.children.course.ui.CourseViewModel
import com.yuanyin.children.course.ui.ExpandedCourseBrowser
import com.yuanyin.children.evaluation.model.CognitiveGroup
import com.yuanyin.children.evaluation.model.EvaluationTemplate
import com.yuanyin.children.evaluation.ui.CognitiveUiState
import com.yuanyin.children.evaluation.ui.EvaluationCatalogUiState
import com.yuanyin.children.evaluation.ui.EvaluationScreen
import com.yuanyin.children.evaluation.ui.EvaluationStageUiState
import com.yuanyin.children.evaluation.ui.EvaluationViewModel
import com.yuanyin.children.history.ui.EvaluationHistoryScreen
import com.yuanyin.children.history.ui.HistoryViewModel
import com.yuanyin.children.history.ui.LearningHistoryScreen
import com.yuanyin.children.news.ui.ExpandedNewsBrowser
import com.yuanyin.children.news.ui.NewsDetailScreen
import com.yuanyin.children.news.ui.NewsDetailUiState
import com.yuanyin.children.news.ui.NewsListScreen
import com.yuanyin.children.news.ui.NewsListUiState
import com.yuanyin.children.news.ui.NewsViewModel
import com.yuanyin.children.profile.ui.AvatarEditScreen
import com.yuanyin.children.profile.ui.BirthdayEditScreen
import com.yuanyin.children.profile.ui.BurdenTypeEditScreen
import com.yuanyin.children.profile.ui.NicknameEditScreen
import com.yuanyin.children.profile.ui.ProfileDetailScreen
import com.yuanyin.children.profile.ui.ProfileHomeScreen
import com.yuanyin.children.profile.ui.ProfileUiState
import com.yuanyin.children.profile.ui.ProfileViewModel
import com.yuanyin.children.profile.ui.ProvinceEditScreen
import com.yuanyin.children.profile.ui.SexEditScreen
import com.yuanyin.children.rehab.model.RehabVowel
import com.yuanyin.children.rehab.ui.RehabScreen
import com.yuanyin.children.rehab.ui.RehabUiState
import com.yuanyin.children.rehab.ui.RehabViewModel
import com.yuanyin.children.settings.ui.AboutScreen
import com.yuanyin.children.settings.ui.SettingsScreen
import com.yuanyin.children.settings.ui.SettingsViewModel
import com.yuanyin.children.training.model.TrainingCourse
import com.yuanyin.children.training.model.TrainingStage
import com.yuanyin.children.training.ui.TrainingCatalogScreen
import com.yuanyin.children.training.ui.TrainingCourseFilter
import com.yuanyin.children.training.ui.TrainingCourseUiState
import com.yuanyin.children.training.ui.TrainingPlaybackUiState
import com.yuanyin.children.training.ui.TrainingQuestionUiState
import com.yuanyin.children.training.ui.TrainingStageUiState
import com.yuanyin.children.training.ui.TrainingViewModel
import com.yuanyin.children.training.ui.availableTrainingCourseFilters
import com.yuanyin.children.training.ui.filterTrainingCourses
import com.yuanyin.children.ui.session.AuthenticatedSessionState
import com.yuanyin.children.ui.session.AuthenticatedSessionViewModel
import com.yuanyin.children.ui.theme.YuanyinMotion
import com.yuanyin.children.ui.theme.YuanyinTheme
import kotlinx.serialization.Serializable

private enum class TrainingHubSection(
    val label: String,
) {
    Courses("训练课程"),
    Evaluation("系统评估"),
}

@Serializable
private data object MainShellRoute

@Serializable
private data class CourseDetailRoute(
    val courseId: Int,
)

@Serializable
private data class NewsDetailRoute(
    val newsId: Int,
)

@Serializable
private data object ProfileDetailRoute

@Serializable
private data object AvatarEditRoute

@Serializable
private data object LearningHistoryRoute

@Serializable
private data object EvaluationHistoryRoute

@Serializable
private data object NicknameEditRoute

@Serializable
private data object SexEditRoute

@Serializable
private data object BurdenTypeEditRoute

@Serializable
private data object BirthdayEditRoute

@Serializable
private data object ProvinceEditRoute

@Serializable
private data object SettingsRoute

@Serializable
private data object AboutRoute

@Composable
internal fun YuanyinApp(
    loginViewModel: LoginViewModel,
    sessionViewModel: AuthenticatedSessionViewModel,
    mediaVideoPlayerFactory: MediaVideoPlayerFactory,
    onLogout: () -> Unit,
) {
    val loginUiState by loginViewModel.uiState.collectAsState()
    val sessionState by sessionViewModel.state.collectAsState()
    val userId = loginUiState.userId
    val userMode = loginUiState.userMode
    val activeIdentity =
        userId.takeIf {
            loginUiState.isAuthenticated &&
                !loginUiState.isSigningOut &&
                userMode != null
        }
    val activeSession = sessionState as? AuthenticatedSessionState.Active

    LaunchedEffect(activeIdentity) {
        if (activeIdentity == null) {
            sessionViewModel.endSession()
        } else {
            sessionViewModel.activate(activeIdentity)
        }
    }

    CompositionLocalProvider(LocalMediaVideoPlayerFactory provides mediaVideoPlayerFactory) {
        YuanyinTheme {
            val rootStage =
                when {
                    sessionState is AuthenticatedSessionState.CleanupFailed -> "cleanup_failed"
                    loginUiState.isRestoringSession || loginUiState.isSigningOut -> "loading"
                    activeSession != null && activeSession.userId == activeIdentity && userMode != null ->
                        "authenticated:${activeSession.userId}"
                    activeIdentity != null || sessionState is AuthenticatedSessionState.Closing -> "loading"
                    else -> "login"
                }
            AnimatedContent(
                targetState = rootStage,
                transitionSpec = { YuanyinMotion.tabTransition() },
                label = "yuanyin-root",
            ) { stage ->
                when {
                    stage == "cleanup_failed" ->
                        SessionCleanupFailedScreen(onRetry = sessionViewModel::retryCleanup)
                    stage == "loading" -> SessionLoadingScreen()
                    stage.startsWith("authenticated:") && activeSession != null && userMode != null ->
                        AuthenticatedApp(
                            userId = activeSession.userId,
                            userMode = userMode,
                            trainingViewModel = activeSession.viewModels.training,
                            evaluationViewModel = activeSession.viewModels.evaluation,
                            courseViewModel = activeSession.viewModels.course,
                            newsViewModel = activeSession.viewModels.news,
                            profileViewModel = activeSession.viewModels.profile,
                            historyViewModel = activeSession.viewModels.history,
                            rehabViewModel = activeSession.viewModels.rehab,
                            settingsViewModel = activeSession.viewModels.settings,
                            onUserModeChange = loginViewModel::selectUserMode,
                            isSelectingUserMode = loginUiState.isSelectingUserMode,
                            userModeSelectionFailed = loginUiState.userModeSelectionFailed,
                            onDismissUserModeSelectionFailure = loginViewModel::dismissUserModeSelectionFailure,
                            onLogout = onLogout,
                            isSigningOut = loginUiState.isSigningOut,
                        )
                    else ->
                        LoginScreen(
                            uiState = loginUiState,
                            onPhoneNumberChange = loginViewModel::updatePhoneNumber,
                            onPasswordChange = loginViewModel::updatePassword,
                            onRememberPasswordChange = loginViewModel::updateRememberPassword,
                            onTogglePasswordVisibility = loginViewModel::togglePasswordVisibility,
                            onSignIn = loginViewModel::signIn,
                            onShowRegistration = loginViewModel::showRegistration,
                            onShowSignIn = loginViewModel::showSignIn,
                            onRegistrationPhoneChange = loginViewModel::updateRegistrationPhoneNumber,
                            onRegistrationCodeChange = loginViewModel::updateRegistrationCode,
                            onRegistrationPasswordChange = loginViewModel::updateRegistrationPassword,
                            onRegistrationConfirmationChange = loginViewModel::updateRegistrationConfirmation,
                            onRegistrationUserModeChange = loginViewModel::updateRegistrationUserMode,
                            onRegistrationAgreementChange = loginViewModel::updateRegistrationAgreement,
                            onRequestRegistrationCode = loginViewModel::requestRegistrationCode,
                            onRegister = loginViewModel::register,
                            onShowAgreement = loginViewModel::showAgreement,
                            onHideAgreement = loginViewModel::hideAgreement,
                        )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedApp(
    userId: String,
    userMode: UserMode,
    trainingViewModel: TrainingViewModel,
    evaluationViewModel: EvaluationViewModel,
    courseViewModel: CourseViewModel,
    newsViewModel: NewsViewModel,
    profileViewModel: ProfileViewModel,
    historyViewModel: HistoryViewModel,
    rehabViewModel: RehabViewModel,
    settingsViewModel: SettingsViewModel,
    onUserModeChange: (UserMode) -> Unit,
    isSelectingUserMode: Boolean,
    userModeSelectionFailed: Boolean,
    onDismissUserModeSelectionFailure: () -> Unit,
    onLogout: () -> Unit,
    isSigningOut: Boolean,
    navController: NavHostController = rememberNavController(),
) {
    val trainingCourseState by trainingViewModel.courseState.collectAsState()
    val trainingStageState by trainingViewModel.stageState.collectAsState()
    val trainingQuestionState by trainingViewModel.questionState.collectAsState()
    val trainingPlaybackState by trainingViewModel.playbackState.collectAsState()
    val evaluationCatalogState by evaluationViewModel.catalogState.collectAsState()
    val evaluationStageState by evaluationViewModel.stageState.collectAsState()
    val cognitiveState by evaluationViewModel.cognitiveState.collectAsState()
    val courseListUiState by courseViewModel.listUiState.collectAsState()
    val courseDetailUiState by courseViewModel.detailUiState.collectAsState()
    val coursePurchaseUiState by courseViewModel.purchaseUiState.collectAsState()
    val newsListUiState by newsViewModel.listUiState.collectAsState()
    val newsDetailUiState by newsViewModel.detailUiState.collectAsState()
    val profileUiState by profileViewModel.uiState.collectAsState()
    val profileEditUiState by profileViewModel.editUiState.collectAsState()
    val avatarDraftUiState by profileViewModel.avatarDraftUiState.collectAsState()
    val regionUiState by profileViewModel.regionUiState.collectAsState()
    val learningHistoryUiState by historyViewModel.learningState.collectAsState()
    val evaluationHistoryUiState by historyViewModel.evaluationState.collectAsState()
    val rehabUiState by rehabViewModel.uiState.collectAsState()
    val settingsUiState by settingsViewModel.uiState.collectAsState()
    var previousUserMode by remember(userId) { mutableStateOf(userMode) }

    LaunchedEffect(userId, userMode) {
        if (previousUserMode != userMode) {
            trainingViewModel.clearSelectedCourse()
            trainingViewModel.loadCourses(userId, userMode, force = true)
            evaluationViewModel.leaveEvaluation()
            evaluationViewModel.loadCatalog(userId, userMode, force = true)
            courseViewModel.loadCourses(userId, userMode, force = true)
            previousUserMode = userMode
        }
    }

    LaunchedEffect(coursePurchaseUiState.completedPurchaseCount) {
        if (coursePurchaseUiState.completedPurchaseCount > 0) {
            trainingViewModel.loadCourses(userId, userMode, force = true)
        }
    }

    NavHost(
        navController = navController,
        startDestination = MainShellRoute,
        enterTransition = { YuanyinMotion.navEnterTransition() },
        exitTransition = { YuanyinMotion.navExitTransition() },
        popEnterTransition = { YuanyinMotion.navPopEnterTransition() },
        popExitTransition = { YuanyinMotion.navPopExitTransition() },
    ) {
        composable<MainShellRoute> {
            YuanyinMainShell(
                userMode = userMode,
                trainingCourseState = trainingCourseState,
                trainingStageState = trainingStageState,
                trainingQuestionState = trainingQuestionState,
                trainingPlaybackState = trainingPlaybackState,
                evaluationCatalogState = evaluationCatalogState,
                evaluationStageState = evaluationStageState,
                cognitiveState = cognitiveState,
                onTrainingVisible = { trainingViewModel.loadCourses(userId, userMode) },
                onTrainingCourseClick = { course -> trainingViewModel.loadStages(userId, course) },
                onTrainingCourseBack = trainingViewModel::clearSelectedCourse,
                onTrainingCourseRetry = { trainingViewModel.loadCourses(userId, userMode, force = true) },
                onTrainingStageRetry = { course -> trainingViewModel.loadStages(userId, course, force = true) },
                onTrainingStageClick = { stage -> trainingViewModel.openStage(userId, stage) },
                onTrainingQuestionBack = trainingViewModel::clearQuestion,
                onTrainingQuestionPrevious = { trainingViewModel.previousQuestion(userId) },
                onTrainingQuestionNext = { trainingViewModel.nextQuestion(userId) },
                onTrainingQuestionRetry = { trainingViewModel.retryQuestion(userId) },
                onTrainingChoiceAudioClick = trainingViewModel::playAuditoryChoice,
                onTrainingToggleSequence = trainingViewModel::toggleAuditorySequence,
                onTrainingToggleIdentificationPrompt = trainingViewModel::toggleAuditoryIdentificationPrompt,
                onTrainingIdentificationChoice = trainingViewModel::chooseAuditoryIdentification,
                onTrainingCompleteAuditoryChoice = { trainingViewModel.completeAuditoryChoice(userId) },
                onTrainingTogglePracticePrompt = trainingViewModel::togglePracticePrompt,
                onTrainingStartPracticeRecording = trainingViewModel::startPracticeRecording,
                onTrainingStopPracticeRecording = trainingViewModel::stopPracticeRecording,
                onTrainingTogglePracticeRecordingPlayback = trainingViewModel::togglePracticeRecordingPlayback,
                onTrainingPlayPracticeGuide = trainingViewModel::playPracticeGuide,
                onTrainingPermissionDenied = trainingViewModel::reportTrainingPermissionDenied,
                onTrainingCompletePractice = { trainingViewModel.completePracticeTraining(userId) },
                onTrainingLeave = trainingViewModel::clearQuestion,
                onEvaluationVisible = { evaluationViewModel.loadCatalog(userId, userMode) },
                onEvaluationRetry = { evaluationViewModel.loadCatalog(userId, userMode, force = true) },
                onEvaluationTemplateClick = { template -> evaluationViewModel.openTemplate(userId, template) },
                onEvaluationTemplateBack = evaluationViewModel::closeTemplate,
                onEvaluationTemplateRetry = { template ->
                    evaluationViewModel.openTemplate(userId, template, force = true)
                },
                onEvaluationPlaySample = evaluationViewModel::playEvaluationSample,
                onEvaluationStartRecording = evaluationViewModel::startEvaluationRecording,
                onEvaluationStopRecording = evaluationViewModel::stopEvaluationRecording,
                onEvaluationPermissionDenied = evaluationViewModel::reportEvaluationPermissionDenied,
                onEvaluationRetrySubmission = { evaluationViewModel.retryEvaluationSubmission(userId) },
                onCognitiveGroupClick = { group -> evaluationViewModel.openCognitiveGroup(userId, group) },
                onCognitiveBack = evaluationViewModel::closeCognitiveGroup,
                onCognitiveRetry = { group -> evaluationViewModel.openCognitiveGroup(userId, group, force = true) },
                onCognitivePrevious = evaluationViewModel::previousQuestion,
                onCognitiveNext = evaluationViewModel::nextQuestion,
                onCognitivePlayTitleAudio = evaluationViewModel::playTitleAudio,
                onCognitivePlayQuestionAudio = evaluationViewModel::playQuestionAudio,
                onEvaluationLeave = evaluationViewModel::leaveEvaluation,
                rehabUiState = rehabUiState,
                onRehabDemoCompleted = rehabViewModel::markDemoCompleted,
                onRehabPlayback = rehabViewModel::onPlaybackAction,
                onRehabVowelSelected = rehabViewModel::selectVowel,
                onRehabNextVowel = rehabViewModel::advanceToNextVowel,
                onRehabRecord = rehabViewModel::startRecording,
                onRehabStopRecording = rehabViewModel::stopRecording,
                onRehabPermissionDenied = rehabViewModel::reportPermissionDenied,
                onRehabRetryUpload = rehabViewModel::retryUpload,
                onRehabLeave = rehabViewModel::leaveScreen,
                courseListUiState = courseListUiState,
                courseDetailUiState = courseDetailUiState,
                coursePurchaseUiState = coursePurchaseUiState,
                onCoursesVisible = { courseViewModel.loadCourses(userId, userMode) },
                onCoursesRefresh = { courseViewModel.loadCourses(userId, userMode, force = true) },
                onCourseClick = { courseId -> navController.navigate(CourseDetailRoute(courseId)) },
                onExpandedCourseClick = { courseId -> courseViewModel.loadCourseDetail(userId, courseId) },
                onExpandedCourseRetry = { courseId ->
                    courseViewModel.loadCourseDetail(userId, courseId, force = true)
                },
                onCourseToggleSelection = courseViewModel::toggleCourseSelection,
                onCourseSelectAll = { selected ->
                    courseViewModel.setAllCoursesSelected(
                        courseListUiState.courses.map { it.id },
                        selected,
                    )
                },
                onCourseRequestPurchase = courseViewModel::requestPurchase,
                onCourseConfirmPurchase = { courseViewModel.purchaseCourses(userId, userMode) },
                onCourseDismissPurchase = courseViewModel::dismissPurchase,
                onCourseClearPurchaseMessage = courseViewModel::clearPurchaseMessage,
                newsListUiState = newsListUiState,
                newsDetailUiState = newsDetailUiState,
                onNewsVisible = { newsViewModel.loadNews(userId) },
                onNewsRefresh = { newsViewModel.loadNews(userId, force = true) },
                onNewsClick = { newsId -> navController.navigate(NewsDetailRoute(newsId)) },
                onExpandedNewsClick = newsViewModel::loadNewsDetail,
                onExpandedNewsRetry = { newsId -> newsViewModel.loadNewsDetail(newsId, force = true) },
                profileUiState = profileUiState,
                onProfileVisible = { profileViewModel.loadProfile(userId) },
                onProfileRetry = { profileViewModel.loadProfile(userId, force = true) },
                onProfileClick = { navController.navigate(ProfileDetailRoute) },
                onLearningHistoryClick = { navController.navigate(LearningHistoryRoute) },
                onEvaluationHistoryClick = { navController.navigate(EvaluationHistoryRoute) },
                onSettingsClick = { navController.navigate(SettingsRoute) },
                onUserModeChange = onUserModeChange,
                isSelectingUserMode = isSelectingUserMode,
                userModeSelectionFailed = userModeSelectionFailed,
                onDismissUserModeSelectionFailure = onDismissUserModeSelectionFailure,
                onLogout = onLogout,
                isSigningOut = isSigningOut,
            )
        }
        composable<CourseDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<CourseDetailRoute>()
            LaunchedEffect(userId, route.courseId) {
                courseViewModel.loadCourseDetail(userId, route.courseId)
            }
            CourseDetailScreen(
                uiState = courseDetailUiState,
                onBack = { navController.popBackStack() },
                onRetry = { courseViewModel.loadCourseDetail(userId, route.courseId, force = true) },
                purchaseUiState = coursePurchaseUiState,
                onRequestPurchase = courseViewModel::requestPurchase,
                onConfirmPurchase = { courseViewModel.purchaseCourses(userId, userMode) },
                onDismissPurchase = courseViewModel::dismissPurchase,
                onClearPurchaseMessage = courseViewModel::clearPurchaseMessage,
            )
        }
        composable<NewsDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<NewsDetailRoute>()
            LaunchedEffect(route.newsId) {
                newsViewModel.loadNewsDetail(route.newsId)
            }
            NewsDetailScreen(
                uiState = newsDetailUiState,
                onBack = { navController.popBackStack() },
                onRetry = { newsViewModel.loadNewsDetail(route.newsId, force = true) },
            )
        }
        composable<ProfileDetailRoute> {
            ProfileDetailScreen(
                uiState = profileUiState,
                onBack = { navController.popBackStack() },
                onRetry = { profileViewModel.loadProfile(userId, force = true) },
                onAvatarClick = {
                    profileViewModel.beginEdit()
                    navController.navigate(AvatarEditRoute)
                },
                onNicknameClick = {
                    profileViewModel.beginEdit()
                    navController.navigate(NicknameEditRoute)
                },
                onSexClick = {
                    profileViewModel.beginEdit()
                    navController.navigate(SexEditRoute)
                },
                onBurdenTypeClick = {
                    profileViewModel.beginEdit()
                    navController.navigate(BurdenTypeEditRoute)
                },
                onBirthdayClick = {
                    profileViewModel.beginEdit()
                    navController.navigate(BirthdayEditRoute)
                },
                onProvinceClick = {
                    profileViewModel.beginEdit()
                    navController.navigate(ProvinceEditRoute)
                },
            )
        }
        composable<AvatarEditRoute> {
            AvatarEditScreen(
                currentAvatarUrl = profileUiState.profile?.avatarUrl.orEmpty(),
                draftUiState = avatarDraftUiState,
                editUiState = profileEditUiState,
                onBack = {
                    profileViewModel.discardAvatarDraft()
                    navController.popBackStack()
                },
                onImageSelected = { uri -> profileViewModel.prepareAvatar(uri.toString()) },
                onSave = { crop -> profileViewModel.updateAvatar(userId, crop) },
                onSaved = {
                    profileViewModel.discardAvatarDraft()
                    profileViewModel.consumeSavedEdit()
                    navController.popBackStack()
                },
            )
        }
        composable<LearningHistoryRoute> {
            LaunchedEffect(userId) {
                historyViewModel.loadLearning(userId)
            }
            LearningHistoryScreen(
                uiState = learningHistoryUiState,
                onBack = { navController.popBackStack() },
                onRetry = { historyViewModel.loadLearning(userId, force = true) },
            )
        }
        composable<EvaluationHistoryRoute> {
            LaunchedEffect(userId) {
                historyViewModel.loadEvaluation(userId)
            }
            EvaluationHistoryScreen(
                uiState = evaluationHistoryUiState,
                onBack = { navController.popBackStack() },
                onRetry = { historyViewModel.loadEvaluation(userId, force = true) },
            )
        }
        composable<NicknameEditRoute> {
            NicknameEditScreen(
                initialValue = profileUiState.profile?.name.orEmpty(),
                editUiState = profileEditUiState,
                onBack = { navController.popBackStack() },
                onSave = { nickname -> profileViewModel.updateNickname(userId, nickname) },
                onSaved = {
                    profileViewModel.consumeSavedEdit()
                    navController.popBackStack()
                },
            )
        }
        composable<SexEditRoute> {
            SexEditScreen(
                initialValue = profileUiState.profile?.sex.orEmpty(),
                editUiState = profileEditUiState,
                onBack = { navController.popBackStack() },
                onSave = { sex -> profileViewModel.updateSex(userId, sex) },
                onSaved = {
                    profileViewModel.consumeSavedEdit()
                    navController.popBackStack()
                },
            )
        }
        composable<BurdenTypeEditRoute> {
            BurdenTypeEditScreen(
                initialValue = profileUiState.profile?.burdenType.orEmpty(),
                editUiState = profileEditUiState,
                onBack = { navController.popBackStack() },
                onSave = { burdenType -> profileViewModel.updateBurdenType(userId, burdenType) },
                onSaved = {
                    profileViewModel.consumeSavedEdit()
                    navController.popBackStack()
                },
            )
        }
        composable<BirthdayEditRoute> {
            BirthdayEditScreen(
                initialValue = profileUiState.profile?.birthday.orEmpty(),
                editUiState = profileEditUiState,
                onBack = { navController.popBackStack() },
                onSave = { birthday -> profileViewModel.updateBirthday(userId, birthday) },
                onSaved = {
                    profileViewModel.consumeSavedEdit()
                    navController.popBackStack()
                },
            )
        }
        composable<ProvinceEditRoute> {
            LaunchedEffect(Unit) { profileViewModel.loadRegions() }
            ProvinceEditScreen(
                initialValue = profileUiState.profile?.province.orEmpty(),
                regionUiState = regionUiState,
                editUiState = profileEditUiState,
                onBack = { navController.popBackStack() },
                onRetry = { profileViewModel.loadRegions(force = true) },
                onSave = { province -> profileViewModel.updateProvince(userId, province) },
                onSaved = {
                    profileViewModel.consumeSavedEdit()
                    navController.popBackStack()
                },
            )
        }
        composable<SettingsRoute> {
            LaunchedEffect(Unit) { settingsViewModel.loadCacheSize() }
            SettingsScreen(
                uiState = settingsUiState,
                onBack = { navController.popBackStack() },
                onWifiOnlyChange = settingsViewModel::setWifiOnly,
                onClearCache = settingsViewModel::clearCache,
                onAbout = { navController.navigate(AboutRoute) },
            )
        }
        composable<AboutRoute> {
            AboutScreen(onBack = { navController.popBackStack() })
        }
    }
}

@Composable
fun YuanyinMainShell(
    userMode: UserMode = UserMode.Elder,
    visibleDestinations: List<TopLevelDestination> = TopLevelDestination.visible,
    trainingCourseState: TrainingCourseUiState? = null,
    trainingStageState: TrainingStageUiState? = null,
    trainingQuestionState: TrainingQuestionUiState? = null,
    trainingPlaybackState: TrainingPlaybackUiState? = null,
    evaluationCatalogState: EvaluationCatalogUiState? = null,
    evaluationStageState: EvaluationStageUiState? = null,
    cognitiveState: CognitiveUiState? = null,
    onTrainingVisible: () -> Unit = {},
    onTrainingCourseClick: (TrainingCourse) -> Unit = {},
    onTrainingCourseBack: () -> Unit = {},
    onTrainingCourseRetry: () -> Unit = {},
    onTrainingStageRetry: (TrainingCourse) -> Unit = {},
    onTrainingStageClick: (TrainingStage) -> Unit = {},
    onTrainingQuestionBack: () -> Unit = {},
    onTrainingQuestionPrevious: () -> Unit = {},
    onTrainingQuestionNext: () -> Unit = {},
    onTrainingQuestionRetry: () -> Unit = {},
    onTrainingChoiceAudioClick: (String) -> Unit = {},
    onTrainingToggleSequence: () -> Unit = {},
    onTrainingToggleIdentificationPrompt: () -> Unit = {},
    onTrainingIdentificationChoice: (Int) -> Unit = {},
    onTrainingCompleteAuditoryChoice: () -> Unit = {},
    onTrainingTogglePracticePrompt: () -> Unit = {},
    onTrainingStartPracticeRecording: () -> Unit = {},
    onTrainingStopPracticeRecording: () -> Unit = {},
    onTrainingTogglePracticeRecordingPlayback: () -> Unit = {},
    onTrainingPlayPracticeGuide: () -> Unit = {},
    onTrainingPermissionDenied: () -> Unit = {},
    onTrainingCompletePractice: () -> Unit = {},
    onTrainingLeave: () -> Unit = {},
    onEvaluationVisible: () -> Unit = {},
    onEvaluationRetry: () -> Unit = {},
    onEvaluationTemplateClick: (EvaluationTemplate) -> Unit = {},
    onEvaluationTemplateBack: () -> Unit = {},
    onEvaluationTemplateRetry: (EvaluationTemplate) -> Unit = {},
    onEvaluationPlaySample: () -> Unit = {},
    onEvaluationStartRecording: () -> Unit = {},
    onEvaluationStopRecording: () -> Unit = {},
    onEvaluationPermissionDenied: () -> Unit = {},
    onEvaluationRetrySubmission: () -> Unit = {},
    onCognitiveGroupClick: (CognitiveGroup) -> Unit = {},
    onCognitiveBack: () -> Unit = {},
    onCognitiveRetry: (CognitiveGroup) -> Unit = {},
    onCognitivePrevious: () -> Unit = {},
    onCognitiveNext: () -> Unit = {},
    onCognitivePlayTitleAudio: () -> Unit = {},
    onCognitivePlayQuestionAudio: () -> Unit = {},
    onEvaluationLeave: () -> Unit = {},
    rehabUiState: RehabUiState? = null,
    onRehabDemoCompleted: () -> Unit = {},
    onRehabPlayback: (com.yuanyin.children.rehab.ui.RehabPlaybackAction) -> Unit = {},
    onRehabVowelSelected: (RehabVowel) -> Unit = {},
    onRehabNextVowel: () -> Unit = {},
    onRehabRecord: () -> Unit = {},
    onRehabStopRecording: () -> Unit = {},
    onRehabPermissionDenied: () -> Unit = {},
    onRehabRetryUpload: () -> Unit = {},
    onRehabLeave: () -> Unit = {},
    courseListUiState: CourseListUiState? = null,
    courseDetailUiState: CourseDetailUiState? = null,
    coursePurchaseUiState: CoursePurchaseUiState = CoursePurchaseUiState(),
    onCoursesVisible: () -> Unit = {},
    onCoursesRefresh: () -> Unit = onCoursesVisible,
    onCourseClick: (Int) -> Unit = {},
    onExpandedCourseClick: (Int) -> Unit = {},
    onExpandedCourseRetry: (Int) -> Unit = {},
    onCourseToggleSelection: (Int) -> Unit = {},
    onCourseSelectAll: (Boolean) -> Unit = {},
    onCourseRequestPurchase: (List<Int>) -> Unit = {},
    onCourseConfirmPurchase: () -> Unit = {},
    onCourseDismissPurchase: () -> Unit = {},
    onCourseClearPurchaseMessage: () -> Unit = {},
    newsListUiState: NewsListUiState? = null,
    newsDetailUiState: NewsDetailUiState? = null,
    onNewsVisible: () -> Unit = {},
    onNewsRefresh: () -> Unit = onNewsVisible,
    onNewsClick: (Int) -> Unit = {},
    onExpandedNewsClick: (Int) -> Unit = {},
    onExpandedNewsRetry: (Int) -> Unit = {},
    profileUiState: ProfileUiState? = null,
    onProfileVisible: () -> Unit = {},
    onProfileRetry: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onLearningHistoryClick: () -> Unit = {},
    onEvaluationHistoryClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onUserModeChange: (UserMode) -> Unit = {},
    isSelectingUserMode: Boolean = false,
    userModeSelectionFailed: Boolean = false,
    onDismissUserModeSelectionFailure: () -> Unit = {},
    onLogout: () -> Unit = {},
    isSigningOut: Boolean = false,
) {
    var savedDestination by rememberSaveable {
        mutableStateOf(TopLevelDestination.Training)
    }
    val selectedDestination = savedDestination.takeIf { it in visibleDestinations } ?: TopLevelDestination.Training
    var selectedCourseId by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedNewsId by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedTrainingSection by rememberSaveable { mutableStateOf(TrainingHubSection.Courses) }
    var selectedCourseFilter by rememberSaveable { mutableStateOf(TrainingCourseFilter.All) }
    var previousDestination by remember { mutableStateOf(selectedDestination) }
    var previousShellUserMode by remember { mutableStateOf(userMode) }
    val isTrainingCourseSubpage =
        selectedDestination == TopLevelDestination.Training &&
            (trainingStageState?.course != null || trainingQuestionState?.stage != null)
    val isEvaluationSubpage =
        selectedDestination == TopLevelDestination.Training &&
            (evaluationStageState?.template != null || cognitiveState?.group != null)
    val isTrainingSubpage = isTrainingCourseSubpage || isEvaluationSubpage

    LaunchedEffect(selectedDestination) {
        if (
            previousDestination == TopLevelDestination.Training &&
            selectedDestination != TopLevelDestination.Training
        ) {
            onTrainingLeave()
            onEvaluationLeave()
        }
        if (
            previousDestination == TopLevelDestination.Rehabilitation &&
            selectedDestination != TopLevelDestination.Rehabilitation
        ) {
            onRehabLeave()
        }
        previousDestination = selectedDestination
    }

    LaunchedEffect(userMode) {
        if (previousShellUserMode != userMode) {
            selectedCourseId = null
            selectedCourseFilter = TrainingCourseFilter.All
            previousShellUserMode = userMode
        }
    }

    LaunchedEffect(trainingCourseState?.courses) {
        val courses = trainingCourseState?.courses.orEmpty()
        val available = availableTrainingCourseFilters(courses).map { it.first }
        if (selectedCourseFilter !in available) {
            selectedCourseFilter = TrainingCourseFilter.All
        }
    }

    val scheme = MaterialTheme.colorScheme
    Scaffold(
        containerColor = scheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (!isTrainingSubpage) {
                Column(Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.65f))
                    NavigationBar(
                        containerColor = scheme.surfaceContainerLowest,
                        tonalElevation = 0.dp,
                    ) {
                        visibleDestinations.forEach { destination ->
                            NavigationBarItem(
                                selected = selectedDestination == destination,
                                onClick = { savedDestination = destination },
                                icon = {
                                    Icon(
                                        imageVector = destination.icon,
                                        contentDescription = destination.label,
                                    )
                                },
                                label = { Text(destination.label) },
                                colors =
                                    NavigationBarItemDefaults.colors(
                                        selectedIconColor = scheme.onPrimaryContainer,
                                        selectedTextColor = scheme.primary,
                                        indicatorColor = scheme.primaryContainer,
                                        unselectedIconColor = scheme.onSurfaceVariant,
                                        unselectedTextColor = scheme.onSurfaceVariant,
                                    ),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            DestinationScreen(
                destination = selectedDestination,
                userMode = userMode,
                trainingCourseState = trainingCourseState,
                trainingStageState = trainingStageState,
                trainingQuestionState = trainingQuestionState,
                trainingPlaybackState = trainingPlaybackState,
                evaluationCatalogState = evaluationCatalogState,
                evaluationStageState = evaluationStageState,
                cognitiveState = cognitiveState,
                selectedTrainingSection = selectedTrainingSection,
                selectedCourseFilter = selectedCourseFilter,
                onTrainingSectionChange = { section ->
                    if (section != selectedTrainingSection) {
                        onTrainingLeave()
                        onEvaluationLeave()
                        selectedTrainingSection = section
                    }
                },
                onCourseFilterChange = { selectedCourseFilter = it },
                onTrainingVisible = onTrainingVisible,
                onTrainingCourseClick = onTrainingCourseClick,
                onTrainingCourseBack = onTrainingCourseBack,
                onTrainingCourseRetry = onTrainingCourseRetry,
                onTrainingStageRetry = onTrainingStageRetry,
                onTrainingStageClick = onTrainingStageClick,
                onTrainingQuestionBack = onTrainingQuestionBack,
                onTrainingQuestionPrevious = onTrainingQuestionPrevious,
                onTrainingQuestionNext = onTrainingQuestionNext,
                onTrainingQuestionRetry = onTrainingQuestionRetry,
                onTrainingChoiceAudioClick = onTrainingChoiceAudioClick,
                onTrainingToggleSequence = onTrainingToggleSequence,
                onTrainingToggleIdentificationPrompt = onTrainingToggleIdentificationPrompt,
                onTrainingIdentificationChoice = onTrainingIdentificationChoice,
                onTrainingCompleteAuditoryChoice = onTrainingCompleteAuditoryChoice,
                onTrainingTogglePracticePrompt = onTrainingTogglePracticePrompt,
                onTrainingStartPracticeRecording = onTrainingStartPracticeRecording,
                onTrainingStopPracticeRecording = onTrainingStopPracticeRecording,
                onTrainingTogglePracticeRecordingPlayback = onTrainingTogglePracticeRecordingPlayback,
                onTrainingPlayPracticeGuide = onTrainingPlayPracticeGuide,
                onTrainingPermissionDenied = onTrainingPermissionDenied,
                onTrainingCompletePractice = onTrainingCompletePractice,
                onEvaluationVisible = onEvaluationVisible,
                onEvaluationRetry = onEvaluationRetry,
                onEvaluationTemplateClick = onEvaluationTemplateClick,
                onEvaluationTemplateBack = onEvaluationTemplateBack,
                onEvaluationTemplateRetry = onEvaluationTemplateRetry,
                onEvaluationPlaySample = onEvaluationPlaySample,
                onEvaluationStartRecording = onEvaluationStartRecording,
                onEvaluationStopRecording = onEvaluationStopRecording,
                onEvaluationPermissionDenied = onEvaluationPermissionDenied,
                onEvaluationRetrySubmission = onEvaluationRetrySubmission,
                onCognitiveGroupClick = onCognitiveGroupClick,
                onCognitiveBack = onCognitiveBack,
                onCognitiveRetry = onCognitiveRetry,
                onCognitivePrevious = onCognitivePrevious,
                onCognitiveNext = onCognitiveNext,
                onCognitivePlayTitleAudio = onCognitivePlayTitleAudio,
                onCognitivePlayQuestionAudio = onCognitivePlayQuestionAudio,
                rehabUiState = rehabUiState,
                onRehabDemoCompleted = onRehabDemoCompleted,
                onRehabPlayback = onRehabPlayback,
                onRehabVowelSelected = onRehabVowelSelected,
                onRehabNextVowel = onRehabNextVowel,
                onRehabRecord = onRehabRecord,
                onRehabStopRecording = onRehabStopRecording,
                onRehabPermissionDenied = onRehabPermissionDenied,
                onRehabRetryUpload = onRehabRetryUpload,
                courseListUiState = courseListUiState,
                courseDetailUiState = courseDetailUiState,
                coursePurchaseUiState = coursePurchaseUiState,
                onCoursesVisible = onCoursesVisible,
                onCoursesRefresh = onCoursesRefresh,
                onCourseClick = onCourseClick,
                selectedCourseId = selectedCourseId,
                onExpandedCourseSelect = { courseId ->
                    selectedCourseId = courseId
                },
                onExpandedCourseLoad = onExpandedCourseClick,
                onExpandedCourseRetry = onExpandedCourseRetry,
                onCourseToggleSelection = onCourseToggleSelection,
                onCourseSelectAll = onCourseSelectAll,
                onCourseRequestPurchase = onCourseRequestPurchase,
                onCourseConfirmPurchase = onCourseConfirmPurchase,
                onCourseDismissPurchase = onCourseDismissPurchase,
                onCourseClearPurchaseMessage = onCourseClearPurchaseMessage,
                onExpandedCourseClose = { selectedCourseId = null },
                newsListUiState = newsListUiState,
                newsDetailUiState = newsDetailUiState,
                onNewsVisible = onNewsVisible,
                onNewsRefresh = onNewsRefresh,
                onNewsClick = onNewsClick,
                selectedNewsId = selectedNewsId,
                onExpandedNewsSelect = { newsId ->
                    selectedNewsId = newsId
                },
                onExpandedNewsLoad = onExpandedNewsClick,
                onExpandedNewsRetry = onExpandedNewsRetry,
                onExpandedNewsClose = { selectedNewsId = null },
                profileUiState = profileUiState,
                onProfileVisible = onProfileVisible,
                onProfileRetry = onProfileRetry,
                onProfileClick = onProfileClick,
                onLearningHistoryClick = onLearningHistoryClick,
                onEvaluationHistoryClick = onEvaluationHistoryClick,
                onSettingsClick = onSettingsClick,
                onUserModeChange = onUserModeChange,
                isSelectingUserMode = isSelectingUserMode,
                userModeSelectionFailed = userModeSelectionFailed,
                onDismissUserModeSelectionFailure = onDismissUserModeSelectionFailure,
                onLogout = onLogout,
                isSigningOut = isSigningOut,
            )
        }
    }
}

@Composable
private fun TrainingSideRail(
    selectedSection: TrainingHubSection,
    onSectionSelected: (TrainingHubSection) -> Unit,
    courses: List<TrainingCourse>,
    selectedFilter: TrainingCourseFilter,
    onFilterSelected: (TrainingCourseFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val filters = availableTrainingCourseFilters(courses)
    val inProgressCount = filterTrainingCourses(courses, TrainingCourseFilter.InProgress).size

    Column(
        modifier =
            modifier
                .width(228.dp)
                .fillMaxHeight()
                .background(scheme.surfaceContainerLow)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(
            text = "训练",
            modifier = Modifier.padding(horizontal = 8.dp),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface,
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            TrainingRailSectionItem(
                label = TrainingHubSection.Courses.label,
                icon = Icons.Outlined.School,
                selected = selectedSection == TrainingHubSection.Courses,
                showTrailingChevron = false,
                onClick = { onSectionSelected(TrainingHubSection.Courses) },
            )
            TrainingRailSectionItem(
                label = TrainingHubSection.Evaluation.label,
                icon = Icons.AutoMirrored.Outlined.FactCheck,
                selected = selectedSection == TrainingHubSection.Evaluation,
                showTrailingChevron = true,
                onClick = { onSectionSelected(TrainingHubSection.Evaluation) },
            )
        }

        if (selectedSection == TrainingHubSection.Courses && courses.isNotEmpty()) {
            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.55f))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "课程筛选",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
                filters.forEach { (filter, count) ->
                    val active = filter == selectedFilter
                    Surface(
                        onClick = { onFilterSelected(filter) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) scheme.surfaceContainerLowest else Color.Transparent,
                        border =
                            if (active) {
                                BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f))
                            } else {
                                null
                            },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                                color = if (active) scheme.onSurface else scheme.onSurfaceVariant,
                            )
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (active) scheme.primary else scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))

        if (courses.isNotEmpty()) {
            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.5f))
            Text(
                text = "进行中 $inProgressCount 门 · 共 ${courses.size} 门课程",
                modifier = Modifier.padding(horizontal = 6.dp),
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TrainingRailSectionItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    showTrailingChevron: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) scheme.primaryContainer else Color.Transparent,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                )
            }
            if (showTrailingChevron && !selected) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = scheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CompactTrainingSectionBar(
    selected: TrainingHubSection,
    onSelected: (TrainingHubSection) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = scheme.surfaceContainerLow,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TrainingHubSection.entries.forEach { section ->
                val isSelected = section == selected
                Surface(
                    onClick = { onSelected(section) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(9.dp),
                    color = if (isSelected) scheme.primaryContainer else Color.Transparent,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector =
                                if (section == TrainingHubSection.Courses) {
                                    Icons.Outlined.School
                                } else {
                                    Icons.AutoMirrored.Outlined.FactCheck
                                },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = if (isSelected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                        )
                        Text(
                            text = section.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DestinationScreen(
    destination: TopLevelDestination,
    userMode: UserMode,
    trainingCourseState: TrainingCourseUiState?,
    trainingStageState: TrainingStageUiState?,
    trainingQuestionState: TrainingQuestionUiState?,
    trainingPlaybackState: TrainingPlaybackUiState?,
    evaluationCatalogState: EvaluationCatalogUiState?,
    evaluationStageState: EvaluationStageUiState?,
    cognitiveState: CognitiveUiState?,
    selectedTrainingSection: TrainingHubSection,
    selectedCourseFilter: TrainingCourseFilter,
    onTrainingSectionChange: (TrainingHubSection) -> Unit,
    onCourseFilterChange: (TrainingCourseFilter) -> Unit,
    onTrainingVisible: () -> Unit,
    onTrainingCourseClick: (TrainingCourse) -> Unit,
    onTrainingCourseBack: () -> Unit,
    onTrainingCourseRetry: () -> Unit,
    onTrainingStageRetry: (TrainingCourse) -> Unit,
    onTrainingStageClick: (TrainingStage) -> Unit,
    onTrainingQuestionBack: () -> Unit,
    onTrainingQuestionPrevious: () -> Unit,
    onTrainingQuestionNext: () -> Unit,
    onTrainingQuestionRetry: () -> Unit,
    onTrainingChoiceAudioClick: (String) -> Unit,
    onTrainingToggleSequence: () -> Unit,
    onTrainingToggleIdentificationPrompt: () -> Unit,
    onTrainingIdentificationChoice: (Int) -> Unit,
    onTrainingCompleteAuditoryChoice: () -> Unit,
    onTrainingTogglePracticePrompt: () -> Unit,
    onTrainingStartPracticeRecording: () -> Unit,
    onTrainingStopPracticeRecording: () -> Unit,
    onTrainingTogglePracticeRecordingPlayback: () -> Unit,
    onTrainingPlayPracticeGuide: () -> Unit,
    onTrainingPermissionDenied: () -> Unit,
    onTrainingCompletePractice: () -> Unit,
    onEvaluationVisible: () -> Unit,
    onEvaluationRetry: () -> Unit,
    onEvaluationTemplateClick: (EvaluationTemplate) -> Unit,
    onEvaluationTemplateBack: () -> Unit,
    onEvaluationTemplateRetry: (EvaluationTemplate) -> Unit,
    onEvaluationPlaySample: () -> Unit,
    onEvaluationStartRecording: () -> Unit,
    onEvaluationStopRecording: () -> Unit,
    onEvaluationPermissionDenied: () -> Unit,
    onEvaluationRetrySubmission: () -> Unit,
    onCognitiveGroupClick: (CognitiveGroup) -> Unit,
    onCognitiveBack: () -> Unit,
    onCognitiveRetry: (CognitiveGroup) -> Unit,
    onCognitivePrevious: () -> Unit,
    onCognitiveNext: () -> Unit,
    onCognitivePlayTitleAudio: () -> Unit,
    onCognitivePlayQuestionAudio: () -> Unit,
    rehabUiState: RehabUiState?,
    onRehabDemoCompleted: () -> Unit,
    onRehabPlayback: (com.yuanyin.children.rehab.ui.RehabPlaybackAction) -> Unit,
    onRehabVowelSelected: (RehabVowel) -> Unit,
    onRehabNextVowel: () -> Unit,
    onRehabRecord: () -> Unit,
    onRehabStopRecording: () -> Unit,
    onRehabPermissionDenied: () -> Unit,
    onRehabRetryUpload: () -> Unit,
    courseListUiState: CourseListUiState?,
    courseDetailUiState: CourseDetailUiState?,
    coursePurchaseUiState: CoursePurchaseUiState,
    onCoursesVisible: () -> Unit,
    onCoursesRefresh: () -> Unit,
    onCourseClick: (Int) -> Unit,
    selectedCourseId: Int?,
    onExpandedCourseSelect: (Int) -> Unit,
    onExpandedCourseLoad: (Int) -> Unit,
    onExpandedCourseRetry: (Int) -> Unit,
    onExpandedCourseClose: () -> Unit,
    onCourseToggleSelection: (Int) -> Unit,
    onCourseSelectAll: (Boolean) -> Unit,
    onCourseRequestPurchase: (List<Int>) -> Unit,
    onCourseConfirmPurchase: () -> Unit,
    onCourseDismissPurchase: () -> Unit,
    onCourseClearPurchaseMessage: () -> Unit,
    newsListUiState: NewsListUiState?,
    newsDetailUiState: NewsDetailUiState?,
    onNewsVisible: () -> Unit,
    onNewsRefresh: () -> Unit,
    onNewsClick: (Int) -> Unit,
    selectedNewsId: Int?,
    onExpandedNewsSelect: (Int) -> Unit,
    onExpandedNewsLoad: (Int) -> Unit,
    onExpandedNewsRetry: (Int) -> Unit,
    onExpandedNewsClose: () -> Unit,
    profileUiState: ProfileUiState?,
    onProfileVisible: () -> Unit,
    onProfileRetry: () -> Unit,
    onProfileClick: () -> Unit,
    onLearningHistoryClick: () -> Unit,
    onEvaluationHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onUserModeChange: (UserMode) -> Unit,
    isSelectingUserMode: Boolean,
    userModeSelectionFailed: Boolean,
    onDismissUserModeSelectionFailure: () -> Unit,
    onLogout: () -> Unit,
    isSigningOut: Boolean,
) {
    val showTrainingDetail =
        destination == TopLevelDestination.Training &&
            (trainingStageState?.course != null || trainingQuestionState?.stage != null)
    val showEvaluationDetail =
        destination == TopLevelDestination.Training &&
            (evaluationStageState?.template != null || cognitiveState?.group != null)
    val isFocusedSubpage = showTrainingDetail || showEvaluationDetail
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val useListDetail = maxWidth >= YuanyinLayout.listDetailMinWidth
        val useTrainingSideRail =
            destination == TopLevelDestination.Training &&
                trainingCourseState != null &&
                trainingStageState != null &&
                !isFocusedSubpage &&
                useListDetail
        val useTrainingStageSidePanel =
            destination == TopLevelDestination.Training &&
                trainingStageState?.course != null &&
                trainingQuestionState?.stage == null &&
                useListDetail &&
                maxHeight >= 520.dp
        Column(Modifier.fillMaxSize()) {
            if (!isFocusedSubpage && !useTrainingSideRail) {
                YuanyinTopBar(title = destination.label)
            }
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(
                            horizontal =
                                if (
                                    destination == TopLevelDestination.Profile ||
                                    useTrainingSideRail ||
                                    useTrainingStageSidePanel
                                ) {
                                    0.dp
                                } else {
                                    YuanyinLayout.pageHorizontalPadding
                                },
                        ),
                contentAlignment = Alignment.TopCenter,
            ) {
                val fillsAvailableWidth =
                    destination == TopLevelDestination.Training ||
                        destination == TopLevelDestination.Rehabilitation ||
                        destination == TopLevelDestination.Courses ||
                        destination == TopLevelDestination.News ||
                        destination == TopLevelDestination.Profile
                Box(
                    modifier =
                        if (fillsAvailableWidth) {
                            Modifier.fillMaxSize()
                        } else {
                            Modifier
                                .widthIn(max = YuanyinLayout.contentMaxWidth)
                                .fillMaxSize()
                        },
                ) {
                    AnimatedContent(
                        targetState = destination,
                        transitionSpec = { YuanyinMotion.tabTransition() },
                        label = "top-level-destination",
                    ) { activeDestination ->
                        when {
                            activeDestination == TopLevelDestination.Training &&
                                trainingCourseState != null &&
                                trainingStageState != null -> {
                                val activeSection =
                                    if (showTrainingDetail) {
                                        TrainingHubSection.Courses
                                    } else if (showEvaluationDetail) {
                                        TrainingHubSection.Evaluation
                                    } else {
                                        selectedTrainingSection
                                    }
                                val hubContent: @Composable (Modifier) -> Unit = { contentModifier ->
                                    AnimatedContent(
                                        targetState = activeSection,
                                        transitionSpec = { YuanyinMotion.tabTransition() },
                                        modifier = contentModifier,
                                        label = "training-hub-section",
                                    ) { section ->
                                        when {
                                            section == TrainingHubSection.Courses ->
                                                TrainingCatalogScreen(
                                                    courseState = trainingCourseState,
                                                    stageState = trainingStageState,
                                                    questionState = trainingQuestionState ?: TrainingQuestionUiState(),
                                                    playbackState = trainingPlaybackState ?: TrainingPlaybackUiState(),
                                                    expanded = useListDetail,
                                                    selectedFilter = selectedCourseFilter,
                                                    showCompactFilterRow = !useTrainingSideRail && !showTrainingDetail,
                                                    onFilterSelected = onCourseFilterChange,
                                                    onCoursesVisible = onTrainingVisible,
                                                    onCourseClick = onTrainingCourseClick,
                                                    onCourseBack = onTrainingCourseBack,
                                                    onCourseRetry = onTrainingCourseRetry,
                                                    onStageRetry = onTrainingStageRetry,
                                                    onStageClick = onTrainingStageClick,
                                                    onQuestionBack = onTrainingQuestionBack,
                                                    onQuestionPrevious = onTrainingQuestionPrevious,
                                                    onQuestionNext = onTrainingQuestionNext,
                                                    onQuestionRetry = onTrainingQuestionRetry,
                                                    onChoiceAudioClick = onTrainingChoiceAudioClick,
                                                    onToggleSequence = onTrainingToggleSequence,
                                                    onToggleIdentificationPrompt = onTrainingToggleIdentificationPrompt,
                                                    onIdentificationChoice = onTrainingIdentificationChoice,
                                                    onCompleteAuditoryChoice = onTrainingCompleteAuditoryChoice,
                                                    onTogglePracticePrompt = onTrainingTogglePracticePrompt,
                                                    onStartPracticeRecording = onTrainingStartPracticeRecording,
                                                    onStopPracticeRecording = onTrainingStopPracticeRecording,
                                                    onTogglePracticeRecordingPlayback =
                                                    onTrainingTogglePracticeRecordingPlayback,
                                                    onPlayPracticeGuide = onTrainingPlayPracticeGuide,
                                                    onTrainingPermissionDenied = onTrainingPermissionDenied,
                                                    onCompletePracticeTraining = onTrainingCompletePractice,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            evaluationCatalogState != null &&
                                                evaluationStageState != null &&
                                                cognitiveState != null ->
                                                EvaluationScreen(
                                                    catalogState = evaluationCatalogState,
                                                    stageState = evaluationStageState,
                                                    cognitiveState = cognitiveState,
                                                    onVisible = onEvaluationVisible,
                                                    onRetryCatalog = onEvaluationRetry,
                                                    onTemplateClick = onEvaluationTemplateClick,
                                                    onTemplateBack = onEvaluationTemplateBack,
                                                    onTemplateRetry = onEvaluationTemplateRetry,
                                                    onPlayEvaluationSample = onEvaluationPlaySample,
                                                    onStartEvaluationRecording = onEvaluationStartRecording,
                                                    onStopEvaluationRecording = onEvaluationStopRecording,
                                                    onEvaluationPermissionDenied = onEvaluationPermissionDenied,
                                                    onRetryEvaluationSubmission = onEvaluationRetrySubmission,
                                                    onCognitiveClick = onCognitiveGroupClick,
                                                    onCognitiveBack = onCognitiveBack,
                                                    onCognitiveRetry = onCognitiveRetry,
                                                    onPreviousQuestion = onCognitivePrevious,
                                                    onNextQuestion = onCognitiveNext,
                                                    onPlayTitleAudio = onCognitivePlayTitleAudio,
                                                    onPlayQuestionAudio = onCognitivePlayQuestionAudio,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                        }
                                    }
                                }
                                if (useTrainingSideRail) {
                                    Row(Modifier.fillMaxSize()) {
                                        TrainingSideRail(
                                            selectedSection = activeSection,
                                            onSectionSelected = onTrainingSectionChange,
                                            courses = trainingCourseState.courses,
                                            selectedFilter = selectedCourseFilter,
                                            onFilterSelected = onCourseFilterChange,
                                        )
                                        VerticalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                        )
                                        hubContent(
                                            Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .statusBarsPadding()
                                                .padding(horizontal = YuanyinLayout.pageHorizontalPadding),
                                        )
                                    }
                                } else {
                                    Column(Modifier.fillMaxSize()) {
                                        if (!showTrainingDetail && !showEvaluationDetail) {
                                            CompactTrainingSectionBar(
                                                selected = selectedTrainingSection,
                                                onSelected = onTrainingSectionChange,
                                            )
                                        }
                                        hubContent(Modifier.fillMaxWidth().weight(1f))
                                    }
                                }
                            }
                            activeDestination == TopLevelDestination.Rehabilitation && rehabUiState != null -> {
                                RehabScreen(
                                    uiState = rehabUiState,
                                    onDemoCompleted = onRehabDemoCompleted,
                                    onPlaybackAction = onRehabPlayback,
                                    onVowelSelected = onRehabVowelSelected,
                                    onNextVowel = onRehabNextVowel,
                                    onRecord = onRehabRecord,
                                    onStopRecording = onRehabStopRecording,
                                    onPermissionDenied = onRehabPermissionDenied,
                                    onRetryUpload = onRehabRetryUpload,
                                )
                            }
                            activeDestination == TopLevelDestination.Courses && courseListUiState != null -> {
                                LaunchedEffect(Unit) {
                                    onCoursesVisible()
                                }
                                if (useListDetail && courseDetailUiState != null) {
                                    val availableCourseIds = courseListUiState.courses.map { it.id }
                                    val hasSelectedCourse = selectedCourseId in availableCourseIds
                                    LaunchedEffect(
                                        availableCourseIds,
                                        selectedCourseId,
                                        courseDetailUiState.courseId,
                                    ) {
                                        if (
                                            shouldCloseListDetailSelection(
                                                hasLoaded = courseListUiState.hasLoaded,
                                                availableIds = availableCourseIds,
                                                selectedId = selectedCourseId,
                                            )
                                        ) {
                                            onExpandedCourseClose()
                                        } else {
                                            resolveListDetailTarget(
                                                availableIds = availableCourseIds,
                                                selectedId = selectedCourseId,
                                                loadedDetailId = courseDetailUiState.courseId,
                                            )?.let(onExpandedCourseLoad)
                                        }
                                    }
                                    ExpandedCourseBrowser(
                                        listUiState = courseListUiState,
                                        detailUiState = courseDetailUiState.takeIf { hasSelectedCourse },
                                        onListRetry = onCoursesRefresh,
                                        onCourseClick = onExpandedCourseSelect,
                                        onDetailRetry = {
                                            selectedCourseId?.let(onExpandedCourseRetry)
                                        },
                                        onCloseDetail = onExpandedCourseClose,
                                        purchaseUiState = coursePurchaseUiState,
                                        onToggleCourseSelection = onCourseToggleSelection,
                                        onSelectAll = onCourseSelectAll,
                                        onRequestPurchase = onCourseRequestPurchase,
                                        onConfirmPurchase = onCourseConfirmPurchase,
                                        onDismissPurchase = onCourseDismissPurchase,
                                        onClearPurchaseMessage = onCourseClearPurchaseMessage,
                                    )
                                } else {
                                    CourseListScreen(
                                        uiState = courseListUiState,
                                        onRetry = onCoursesRefresh,
                                        onCourseClick = onCourseClick,
                                        purchaseUiState = coursePurchaseUiState,
                                        onToggleCourseSelection = onCourseToggleSelection,
                                        onSelectAll = onCourseSelectAll,
                                        onRequestPurchase = onCourseRequestPurchase,
                                        onConfirmPurchase = onCourseConfirmPurchase,
                                        onDismissPurchase = onCourseDismissPurchase,
                                        onClearPurchaseMessage = onCourseClearPurchaseMessage,
                                    )
                                }
                            }
                            activeDestination == TopLevelDestination.News && newsListUiState != null -> {
                                LaunchedEffect(Unit) {
                                    onNewsVisible()
                                }
                                if (useListDetail && newsDetailUiState != null) {
                                    val availableNewsIds = newsListUiState.news.map { it.id }
                                    val hasSelectedNews = selectedNewsId in availableNewsIds
                                    LaunchedEffect(
                                        availableNewsIds,
                                        selectedNewsId,
                                        newsDetailUiState.newsId,
                                    ) {
                                        if (
                                            shouldCloseListDetailSelection(
                                                hasLoaded = newsListUiState.hasLoaded,
                                                availableIds = availableNewsIds,
                                                selectedId = selectedNewsId,
                                            )
                                        ) {
                                            onExpandedNewsClose()
                                        } else {
                                            resolveListDetailTarget(
                                                availableIds = availableNewsIds,
                                                selectedId = selectedNewsId,
                                                loadedDetailId = newsDetailUiState.newsId,
                                            )?.let(onExpandedNewsLoad)
                                        }
                                    }
                                    ExpandedNewsBrowser(
                                        listUiState = newsListUiState,
                                        detailUiState = newsDetailUiState.takeIf { hasSelectedNews },
                                        onListRetry = onNewsRefresh,
                                        onNewsClick = onExpandedNewsSelect,
                                        onDetailRetry = {
                                            selectedNewsId?.let(onExpandedNewsRetry)
                                        },
                                        onCloseDetail = onExpandedNewsClose,
                                    )
                                } else {
                                    NewsListScreen(
                                        uiState = newsListUiState,
                                        onRetry = onNewsRefresh,
                                        onNewsClick = onNewsClick,
                                    )
                                }
                            }
                            activeDestination == TopLevelDestination.Profile && profileUiState != null -> {
                                LaunchedEffect(Unit) {
                                    onProfileVisible()
                                }
                                ProfileHomeScreen(
                                    uiState = profileUiState,
                                    userMode = userMode,
                                    onRetry = onProfileRetry,
                                    onProfileClick = onProfileClick,
                                    onLearningHistoryClick = onLearningHistoryClick,
                                    onEvaluationHistoryClick = onEvaluationHistoryClick,
                                    onSettingsClick = onSettingsClick,
                                    onUserModeChange = onUserModeChange,
                                    isSelectingUserMode = isSelectingUserMode,
                                    userModeSelectionFailed = userModeSelectionFailed,
                                    onDismissUserModeSelectionFailure = onDismissUserModeSelectionFailure,
                                    onLogout = onLogout,
                                    isSigningOut = isSigningOut,
                                )
                            }
                            else ->
                                EmptyDestination(
                                    destination = activeDestination,
                                    onLogout = onLogout,
                                    isSigningOut = isSigningOut,
                                )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDestination(
    destination: TopLevelDestination,
    onLogout: () -> Unit,
    isSigningOut: Boolean,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(YuanyinLayout.emptyStateHeight),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = destination.icon,
                contentDescription = null,
                modifier = Modifier.size(YuanyinLayout.emptyStateIconSize),
                tint = MaterialTheme.colorScheme.secondary,
            )
            Text(
                text = destination.emptyLabel,
                modifier = Modifier.padding(start = YuanyinLayout.inlineSpacing),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (destination == TopLevelDestination.Profile) {
            Spacer(Modifier.height(YuanyinLayout.sectionSpacing))
            Button(
                onClick = onLogout,
                modifier =
                    Modifier
                        .widthIn(max = 480.dp)
                        .fillMaxWidth(),
                enabled = !isSigningOut,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = MaterialTheme.shapes.small,
            ) {
                if (isSigningOut) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(YuanyinLayout.inlineSpacing),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text("退出登录")
                }
            }
        }
    }
}

@Composable
private fun SessionLoadingScreen() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun SessionCleanupFailedScreen(onRetry: () -> Unit) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = YuanyinLayout.pageHorizontalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("会话清理未完成，请重试后继续。")
        Spacer(Modifier.height(YuanyinLayout.sectionSpacing))
        Button(onClick = onRetry, shape = MaterialTheme.shapes.small) {
            Text("重试")
        }
    }
}

internal fun resolveListDetailTarget(
    availableIds: List<Int>,
    selectedId: Int?,
    loadedDetailId: Int?,
): Int? {
    val targetId = selectedId?.takeIf(availableIds::contains)
    return targetId?.takeIf { loadedDetailId != it }
}

internal fun shouldCloseListDetailSelection(
    hasLoaded: Boolean,
    availableIds: List<Int>,
    selectedId: Int?,
): Boolean = hasLoaded && selectedId != null && selectedId !in availableIds

@Preview(name = "Compact phone - Training B4", widthDp = 360, heightDp = 800, showBackground = true)
@Preview(name = "Expanded tablet - Training B4", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
private fun YuanyinAppPreview() {
    val previewCourses =
        listOf(
            TrainingCourse(
                id = 1,
                templateId = 1,
                title = "1.【a】基础训练",
                imageUrl = "https://emotionannotation.siat.ac.cn/lansys/local-media/preview-a.png",
                learnedStageCount = 7,
                totalStageCount = 9,
            ),
            TrainingCourse(
                id = 2,
                templateId = 2,
                title = "2.【o】基础训练",
                imageUrl = "https://emotionannotation.siat.ac.cn/lansys/local-media/preview-o.png",
                learnedStageCount = 0,
                totalStageCount = 9,
            ),
            TrainingCourse(
                id = 3,
                templateId = 3,
                title = "3.【e】基础训练",
                imageUrl = "https://emotionannotation.siat.ac.cn/lansys/local-media/preview-e.png",
                learnedStageCount = 0,
                totalStageCount = 9,
            ),
            TrainingCourse(
                id = 4,
                templateId = 4,
                title = "4.【i】基础训练",
                imageUrl = "https://emotionannotation.siat.ac.cn/lansys/local-media/preview-i.png",
                learnedStageCount = 0,
                totalStageCount = 9,
            ),
            TrainingCourse(
                id = 5,
                templateId = 5,
                title = "5.【u】基础训练",
                imageUrl = "https://emotionannotation.siat.ac.cn/lansys/local-media/preview-u.png",
                learnedStageCount = 0,
                totalStageCount = 9,
            ),
            TrainingCourse(
                id = 6,
                templateId = 6,
                title = "6.【b、p】基础训练",
                imageUrl = "https://emotionannotation.siat.ac.cn/lansys/local-media/preview-bp.png",
                learnedStageCount = 0,
                totalStageCount = 9,
            ),
            TrainingCourse(
                id = 7,
                templateId = 7,
                title = "呼吸训练",
                imageUrl = "https://emotionannotation.siat.ac.cn/lansys/local-media/preview-breath.png",
                learnedStageCount = 2,
                totalStageCount = 6,
            ),
            TrainingCourse(
                id = 8,
                templateId = 8,
                title = "老人专项训练",
                imageUrl = "https://emotionannotation.siat.ac.cn/lansys/local-media/preview-elder.png",
                learnedStageCount = 0,
                totalStageCount = 8,
            ),
        )
    val previewEvaluations =
        EvaluationCatalogUiState(
            hasLoaded = true,
            templates =
                listOf(
                    EvaluationTemplate(
                        id = 101,
                        name = "声强评估",
                        imageUrl = "https://emotionannotation.siat.ac.cn/lansys/local-media/preview-eval-1.png",
                        isCompleted = true,
                    ),
                    EvaluationTemplate(
                        id = 102,
                        name = "持续音长评估",
                        imageUrl = "https://emotionannotation.siat.ac.cn/lansys/local-media/preview-eval-2.png",
                        isCompleted = false,
                    ),
                    EvaluationTemplate(
                        id = 103,
                        name = "发音清晰度评估",
                        imageUrl = "https://emotionannotation.siat.ac.cn/lansys/local-media/preview-eval-3.png",
                        isCompleted = false,
                    ),
                ),
            cognitiveGroups =
                listOf(
                    CognitiveGroup(
                        id = 4,
                        name = "MoCA 认知评估",
                        estimatedMinutes = 10,
                        questionCount = 8,
                        description = "量表总分 30 分，涵盖视空间、记忆与语言表达",
                    ),
                ),
        )
    YuanyinTheme {
        YuanyinMainShell(
            trainingCourseState = TrainingCourseUiState(hasLoaded = true, courses = previewCourses),
            trainingStageState = TrainingStageUiState(),
            evaluationCatalogState = previewEvaluations,
            evaluationStageState = EvaluationStageUiState(),
            cognitiveState = CognitiveUiState(),
        )
    }
}
