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
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.yuanyin.children.auth.ui.LoginScreen
import com.yuanyin.children.auth.ui.LoginViewModel
import com.yuanyin.children.ui.theme.YuanyinTheme

@Composable
fun YuanyinApp(loginViewModel: LoginViewModel) {
    val loginUiState by loginViewModel.uiState.collectAsState()

    YuanyinTheme {
        if (loginUiState.isAuthenticated) {
            YuanyinMainShell()
        } else {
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
fun YuanyinMainShell() {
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
        DestinationScreen(selectedDestination)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DestinationScreen(destination: TopLevelDestination) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("缘音") },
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
                Spacer(Modifier.height(YuanyinLayout.sectionSpacing))
                Text(
                    text = destination.label,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(YuanyinLayout.sectionSpacing))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                EmptyDestination(destination)
            }
        }
    }
}

@Composable
private fun EmptyDestination(destination: TopLevelDestination) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(YuanyinLayout.emptyStateHeight),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
}

@Preview(name = "Compact phone", widthDp = 360, heightDp = 800, showBackground = true)
@Preview(name = "Expanded tablet", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
private fun YuanyinAppPreview() {
    YuanyinTheme {
        YuanyinMainShell()
    }
}
