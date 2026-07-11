package com.yuanyin.children.ui

import androidx.compose.foundation.layout.Arrangement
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
import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.auth.ui.LoginScreen
import com.yuanyin.children.auth.ui.LoginViewModel
import com.yuanyin.children.ui.theme.YuanyinTheme

private val LegacyLogoutCoral = Color(0xFFF96D73)
private val LegacyShellBlue = Color(0xFF03A9F4)

@Composable
fun YuanyinApp(loginViewModel: LoginViewModel) {
    val loginUiState by loginViewModel.uiState.collectAsState()
    val userMode = loginUiState.userMode

    YuanyinTheme {
        when {
            loginUiState.isRestoringSession -> SessionLoadingScreen()
            loginUiState.isAuthenticated && userMode != null ->
                YuanyinMainShell(
                    userMode = userMode,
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
fun YuanyinMainShell(
    userMode: UserMode = UserMode.Elder,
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
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .padding(horizontal = YuanyinLayout.pageHorizontalPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier =
                    Modifier
                        .widthIn(max = YuanyinLayout.contentMaxWidth)
                        .fillMaxWidth(),
            ) {
                EmptyDestination(
                    destination = destination,
                    onLogout = onLogout,
                    isSigningOut = isSigningOut,
                )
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
