package com.yuanyin.children.ui.session

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.yuanyin.children.MainActivity
import com.yuanyin.children.YuanyinApplication
import com.yuanyin.children.core.audio.AudioContainer
import com.yuanyin.children.core.audio.AudioFilePurpose
import com.yuanyin.children.core.audio.AudioFileResult
import com.yuanyin.children.core.audio.AudioOperationResult
import com.yuanyin.children.core.audio.AudioPlaybackState
import com.yuanyin.children.core.audio.AudioSource
import com.yuanyin.children.rehab.model.RehabVowel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class RealAuthenticatedSessionInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun logoutDuringSharedAudioPlaybackStopsAudioAndClearsOnlySessionFiles() {
        ensureSignedOut()
        signIn("privatePhoneA", "privatePasswordA")
        val container = appContainer()
        val sessionFile =
            runBlocking {
                container.sessionResourceCleaner.clearTemporaryResources()
                val created =
                    container.audioFileStore.createTemporary(
                        AudioFilePurpose.AlgorithmIntermediate,
                        AudioContainer.Wav,
                    ) as AudioFileResult.Success
                InstrumentationRegistry
                    .getInstrumentation()
                    .context
                    .assets
                    .open("audio/matrix/duration-long.wav")
                    .use { input -> File(created.file.absolutePath).outputStream().use(input::copyTo) }
                created.file
            }

        assertEquals(
            AudioOperationResult.Accepted,
            runBlocking { container.audioPlayback.play(AudioSource.Local(sessionFile)) },
        )
        composeRule.waitUntil(timeoutMillis = 10_000) {
            container.audioPlayback.state.value !is AudioPlaybackState.Idle
        }
        logoutAndWait()

        assertTrue(container.audioPlayback.state.value is AudioPlaybackState.Idle)
        assertTrue(sessionTemporaryDirectoriesAreEmpty())
        assertTrue(container.authenticatedHttpClient.dispatcher.runningCallsCount() == 0)
        assertTrue(container.authenticatedHttpClient.dispatcher.queuedCallsCount() == 0)
    }

    @Test
    fun switchingFromChildToElderReplacesEveryFeatureViewModelAndState() {
        ensureSignedOut()
        signIn("privatePhoneA", "privatePasswordA")
        val first = activeSession()
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            first.viewModels.rehab.markDemoCompleted(RehabVowel.A)
        }
        assertTrue(RehabVowel.A in first.viewModels.rehab.uiState.value.demoCompletedVowels)

        logoutAndWait()
        signIn("privatePhoneB", "privatePasswordB")
        val second = activeSession()

        assertTrue(first.userId != second.userId)
        assertNotSame(first.session, second.session)
        val firstViewModels = first.viewModels
        val secondViewModels = second.viewModels
        listOf(
            firstViewModels.training to secondViewModels.training,
            firstViewModels.evaluation to secondViewModels.evaluation,
            firstViewModels.course to secondViewModels.course,
            firstViewModels.news to secondViewModels.news,
            firstViewModels.profile to secondViewModels.profile,
            firstViewModels.history to secondViewModels.history,
            firstViewModels.rehab to secondViewModels.rehab,
            firstViewModels.settings to secondViewModels.settings,
        ).forEach { (old, new) -> assertTrue(old !== new) }
        assertEquals(emptySet<RehabVowel>(), secondViewModels.rehab.uiState.value.demoCompletedVowels)

        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            secondViewModels.profile.loadProfile(second.userId)
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            secondViewModels.profile.uiState.value.userId == second.userId
        }
        assertTrue(secondViewModels.profile.uiState.value.userId == second.userId)
        logoutAndWait()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            appContainer().authenticatedHttpClient.dispatcher.runningCallsCount() == 0 &&
                appContainer().authenticatedHttpClient.dispatcher.queuedCallsCount() == 0
        }
    }

    private fun signIn(
        phoneArgument: String,
        passwordArgument: String,
    ) {
        val arguments = InstrumentationRegistry.getArguments()
        val phone = arguments.getString(phoneArgument).orEmpty()
        val password = arguments.getString(passwordArgument).orEmpty()
        assumeTrue("Private synthetic credentials were not supplied", phone.isNotBlank() && password.isNotBlank())
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            composeRule.activity.loginViewModel.updatePhoneNumber(phone)
            composeRule.activity.loginViewModel.updatePassword(password)
            composeRule.activity.loginViewModel.updateRememberPassword(false)
            composeRule.activity.loginViewModel.signIn()
        }
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.activity.loginViewModel.uiState.value.isAuthenticated &&
                composeRule.activity.authenticatedSessionViewModel.state.value is AuthenticatedSessionState.Active
        }
    }

    private fun ensureSignedOut() {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            !composeRule.activity.loginViewModel.uiState.value.isRestoringSession
        }
        if (composeRule.activity.loginViewModel.uiState.value.isAuthenticated) logoutAndWait()
    }

    private fun logoutAndWait() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            composeRule.activity.requestLogout()
        }
        composeRule.waitUntil(timeoutMillis = 30_000) {
            !composeRule.activity.loginViewModel.uiState.value.isAuthenticated &&
                composeRule.activity.authenticatedSessionViewModel.state.value == AuthenticatedSessionState.Inactive
        }
    }

    private fun activeSession(): AuthenticatedSessionState.Active =
        composeRule.activity.authenticatedSessionViewModel.state.value as AuthenticatedSessionState.Active

    private fun appContainer() = (composeRule.activity.application as YuanyinApplication).appContainer

    private fun sessionTemporaryDirectoriesAreEmpty(): Boolean {
        val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val audioFiles =
            File(cache, "audio")
                .listFiles()
                .orEmpty()
                .filter { it.name.startsWith("recording-") || it.name.startsWith("algorithmintermediate-") }
        return audioFiles.isEmpty() &&
            File(cache, "plp-features").listFiles().orEmpty().isEmpty() &&
            File(cache, "avatar-draft").listFiles().orEmpty().isEmpty()
    }
}
