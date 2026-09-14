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
import com.yuanyin.children.ui.YuanyinApp
import com.yuanyin.children.ui.session.AuthenticatedSessionViewModel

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
    internal val loginViewModel: LoginViewModel by viewModels {
        (application as YuanyinApplication).appContainer.let { container ->
            LoginViewModel.factory(container.authRepository, container.rememberedCredentialsStorage)
        }
    }
    internal val authenticatedSessionViewModel: AuthenticatedSessionViewModel by viewModels {
        AuthenticatedSessionViewModel.factory((application as YuanyinApplication).appContainer)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycle.addObserver(audioCaptureBoundary)
        lifecycle.addObserver(audioPlaybackBoundary)
        enableEdgeToEdge()
        setContent {
            YuanyinApp(
                loginViewModel = loginViewModel,
                sessionViewModel = authenticatedSessionViewModel,
                authenticatedMediaHttpClient =
                    (application as YuanyinApplication).appContainer.authenticatedHttpClient,
                onLogout = ::requestLogout,
            )
        }
    }

    internal fun requestLogout() {
        authenticatedSessionViewModel.endSession()
        loginViewModel.logout()
    }
}
