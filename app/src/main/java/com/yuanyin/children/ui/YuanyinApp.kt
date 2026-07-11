package com.yuanyin.children.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.yuanyin.children.course.ui.CourseDetailScreen
import com.yuanyin.children.course.ui.CourseListScreen
import com.yuanyin.children.course.ui.CourseListUiState
import com.yuanyin.children.course.ui.CourseViewModel
import com.yuanyin.children.history.ui.EvaluationHistoryScreen
import com.yuanyin.children.history.ui.HistoryViewModel
import com.yuanyin.children.history.ui.LearningHistoryScreen
import com.yuanyin.children.news.ui.NewsDetailScreen
import com.yuanyin.children.news.ui.NewsListScreen
import com.yuanyin.children.news.ui.NewsListUiState
import com.yuanyin.children.news.ui.NewsViewModel
import com.yuanyin.children.profile.ui.ProfileDetailScreen
import com.yuanyin.children.profile.ui.ProfileHomeScreen
import com.yuanyin.children.profile.ui.ProfileUiState
import com.yuanyin.children.profile.ui.ProfileViewModel
import com.yuanyin.children.ui.theme.YuanyinTheme
import kotlinx.serialization.Serializable

private val LegacyLogoutCoral = Color(0xFFF96D73)
private val LegacyShellBlue = Color(0xFF03A9F4)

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
private data object LearningHistoryRoute

@Serializable
private data object EvaluationHistoryRoute

@Composable
fun YuanyinApp(
    loginViewModel: LoginViewModel,
    courseViewModel: CourseViewModel,
    newsViewModel: NewsViewModel,
    profileViewModel: ProfileViewModel,
    historyViewModel: HistoryViewModel,
) {
    val loginUiState by loginViewModel.uiState.collectAsState()
    val userId = loginUiState.userId
    val userMode = loginUiState.userMode

    YuanyinTheme {
        when {
            loginUiState.isRestoringSession -> SessionLoadingScreen()
            loginUiState.isAuthenticated && userId != null && userMode != null ->
                AuthenticatedApp(
                    userId = userId,
                    userMode = userMode,
                    courseViewModel = courseViewModel,
                    newsViewModel = newsViewModel,
                    profileViewModel = profileViewModel,
                    historyViewModel = historyViewModel,
                    onLogout = loginViewModel::logout,
                    isSigningOut = loginUiState.isSigningOut,
                )
            else ->
                LoginScreen(
                    uiState = loginUiState,
                    onPhoneNumberChange = loginViewModel::updatePhoneNumber,
                    onPasswordChange = loginViewModel::updatePassword,
                    onTogglePasswordVisibility = loginViewModel::togglePasswordVisibility,
                    onSignIn = loginViewModel::signIn,
                )
        }
    }
}

@Composable
private fun AuthenticatedApp(
    userId: String,
    userMode: UserMode,
    courseViewModel: CourseViewModel,
    newsViewModel: NewsViewModel,
    profileViewModel: ProfileViewModel,
    historyViewModel: HistoryViewModel,
    onLogout: () -> Unit,
    isSigningOut: Boolean,
    navController: NavHostController = rememberNavController(),
) {
    val courseListUiState by courseViewModel.listUiState.collectAsState()
    val courseDetailUiState by courseViewModel.detailUiState.collectAsState()
    val newsListUiState by newsViewModel.listUiState.collectAsState()
    val newsDetailUiState by newsViewModel.detailUiState.collectAsState()
    val profileUiState by profileViewModel.uiState.collectAsState()
    val learningHistoryUiState by historyViewModel.learningState.collectAsState()
    val evaluationHistoryUiState by historyViewModel.evaluationState.collectAsState()

    NavHost(navController = navController, startDestination = MainShellRoute) {
        composable<MainShellRoute> {
            YuanyinMainShell(
                userMode = userMode,
                courseListUiState = courseListUiState,
                onCoursesVisible = { courseViewModel.loadCourses(userId, userMode) },
                onCourseClick = { courseId -> navController.navigate(CourseDetailRoute(courseId)) },
                newsListUiState = newsListUiState,
                onNewsVisible = { newsViewModel.loadNews(userId) },
                onNewsClick = { newsId -> navController.navigate(NewsDetailRoute(newsId)) },
                profileUiState = profileUiState,
                onProfileVisible = { profileViewModel.loadProfile(userId) },
                onProfileRetry = { profileViewModel.loadProfile(userId, force = true) },
                onProfileClick = { navController.navigate(ProfileDetailRoute) },
                onLearningHistoryClick = { navController.navigate(LearningHistoryRoute) },
                onEvaluationHistoryClick = { navController.navigate(EvaluationHistoryRoute) },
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
    }
}

@Composable
fun YuanyinMainShell(
    userMode: UserMode = UserMode.Elder,
    courseListUiState: CourseListUiState? = null,
    onCoursesVisible: () -> Unit = {},
    onCourseClick: (Int) -> Unit = {},
    newsListUiState: NewsListUiState? = null,
    onNewsVisible: () -> Unit = {},
    onNewsClick: (Int) -> Unit = {},
    profileUiState: ProfileUiState? = null,
    onProfileVisible: () -> Unit = {},
    onProfileRetry: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onLearningHistoryClick: () -> Unit = {},
    onEvaluationHistoryClick: () -> Unit = {},
    onLogout: () -> Unit = {},
    isSigningOut: Boolean = false,
) {
    var selectedDestination by rememberSaveable {
        mutableStateOf(TopLevelDestination.Training)
    }

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            TopLevelDestination.entries.forEach { destination ->
                item(
                    selected = selectedDestination == destination,
                    onClick = { selectedDestination = destination },
                    icon = {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = destination.label,
                        )
                    },
                    label = { Text(destination.label) },
                )
            }
        },
    ) {
        DestinationScreen(
            destination = selectedDestination,
            userMode = userMode,
            courseListUiState = courseListUiState,
            onCoursesVisible = onCoursesVisible,
            onCourseClick = onCourseClick,
            newsListUiState = newsListUiState,
            onNewsVisible = onNewsVisible,
            onNewsClick = onNewsClick,
            profileUiState = profileUiState,
            onProfileVisible = onProfileVisible,
            onProfileRetry = onProfileRetry,
            onProfileClick = onProfileClick,
            onLearningHistoryClick = onLearningHistoryClick,
            onEvaluationHistoryClick = onEvaluationHistoryClick,
            onLogout = onLogout,
            isSigningOut = isSigningOut,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DestinationScreen(
    destination: TopLevelDestination,
    userMode: UserMode,
    courseListUiState: CourseListUiState?,
    onCoursesVisible: () -> Unit,
    onCourseClick: (Int) -> Unit,
    newsListUiState: NewsListUiState?,
    onNewsVisible: () -> Unit,
    onNewsClick: (Int) -> Unit,
    profileUiState: ProfileUiState?,
    onProfileVisible: () -> Unit,
    onProfileRetry: () -> Unit,
    onProfileClick: () -> Unit,
    onLearningHistoryClick: () -> Unit,
    onEvaluationHistoryClick: () -> Unit,
    onLogout: () -> Unit,
    isSigningOut: Boolean,
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(userMode.displayLabel) },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = LegacyShellBlue,
                        titleContentColor = Color.White,
                    ),
            )
        },
    ) { contentPadding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .padding(
                        horizontal =
                            if (destination == TopLevelDestination.Profile) {
                                0.dp
                            } else {
                                YuanyinLayout.pageHorizontalPadding
                            },
                    ),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier =
                    Modifier
                        .widthIn(max = YuanyinLayout.contentMaxWidth)
                        .fillMaxSize(),
            ) {
                when {
                    destination == TopLevelDestination.Courses && courseListUiState != null -> {
                        LaunchedEffect(Unit) {
                            onCoursesVisible()
                        }
                        CourseListScreen(
                            uiState = courseListUiState,
                            onRetry = onCoursesVisible,
                            onCourseClick = onCourseClick,
                        )
                    }
                    destination == TopLevelDestination.News && newsListUiState != null -> {
                        LaunchedEffect(Unit) {
                            onNewsVisible()
                        }
                        NewsListScreen(
                            uiState = newsListUiState,
                            onRetry = onNewsVisible,
                            onNewsClick = onNewsClick,
                        )
                    }
                    destination == TopLevelDestination.Profile && profileUiState != null -> {
                        LaunchedEffect(Unit) {
                            onProfileVisible()
                        }
                        ProfileHomeScreen(
                            uiState = profileUiState,
                            onRetry = onProfileRetry,
                            onProfileClick = onProfileClick,
                            onLearningHistoryClick = onLearningHistoryClick,
                            onEvaluationHistoryClick = onEvaluationHistoryClick,
                            onLogout = onLogout,
                            isSigningOut = isSigningOut,
                        )
                    }
                    else ->
                        EmptyDestination(
                            destination = destination,
                            onLogout = onLogout,
                            isSigningOut = isSigningOut,
                        )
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
                        .fillMaxWidth(0.8f)
                        .widthIn(max = 480.dp),
                enabled = !isSigningOut,
                colors = ButtonDefaults.buttonColors(containerColor = LegacyLogoutCoral),
                shape = RoundedCornerShape(4.dp),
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

@Preview(name = "Compact phone", widthDp = 360, heightDp = 800, showBackground = true)
@Preview(name = "Expanded tablet", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
private fun YuanyinAppPreview() {
    YuanyinTheme {
        YuanyinMainShell()
    }
}
