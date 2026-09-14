package com.yuanyin.children.ui.session

import com.yuanyin.children.core.session.SessionCleanupFailure
import com.yuanyin.children.core.session.SessionCleanupResult
import com.yuanyin.children.core.session.SessionResourceCleaner
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthenticatedSessionViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var sessionFactory: FakeAuthenticatedSessionFactory
    private lateinit var cleaner: FakeSessionResourceCleaner

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        sessionFactory = FakeAuthenticatedSessionFactory(CoroutineScope(dispatcher + Job()))
        cleaner = FakeSessionResourceCleaner()
    }

    @After
    fun tearDown() {
        sessionFactory.scope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun `creates one store per login and replaces every feature scope after logout`() =
        runTest(dispatcher) {
            val viewModel = AuthenticatedSessionViewModel(sessionFactory, cleaner)

            viewModel.activate("user-a")
            advanceUntilIdle()
            val first = viewModel.state.value as AuthenticatedSessionState.Active
            viewModel.activate("user-a")
            advanceUntilIdle()

            assertEquals(listOf("user-a"), sessionFactory.createdUserIds)

            viewModel.endSession()
            advanceUntilIdle()
            assertEquals(AuthenticatedSessionState.Inactive, viewModel.state.value)
            assertEquals(1, sessionFactory.sessions.single().clearCalls)
            assertTrue(sessionFactory.sessions.single().workCancelled)

            viewModel.activate("user-a")
            advanceUntilIdle()
            val second = viewModel.state.value as AuthenticatedSessionState.Active

            assertNotSame(first.session, second.session)
            assertEquals(listOf("user-a", "user-a"), sessionFactory.createdUserIds)
        }

    @Test
    fun `holds a new identity behind cleanup of the previous identity`() =
        runTest(dispatcher) {
            val viewModel = AuthenticatedSessionViewModel(sessionFactory, cleaner)
            viewModel.activate("user-a")
            advanceUntilIdle()
            cleaner.clearGate = CompletableDeferred()

            viewModel.activate("user-b")
            runCurrent()

            assertEquals(AuthenticatedSessionState.Closing, viewModel.state.value)
            assertEquals(listOf("user-a"), sessionFactory.createdUserIds)

            cleaner.clearGate?.complete(Unit)
            advanceUntilIdle()

            val active = viewModel.state.value as AuthenticatedSessionState.Active
            assertEquals("user-b", active.userId)
            assertEquals(listOf("user-a", "user-b"), sessionFactory.createdUserIds)
        }

    @Test
    fun `cleanup failure blocks the requested identity until retry succeeds`() =
        runTest(dispatcher) {
            val viewModel = AuthenticatedSessionViewModel(sessionFactory, cleaner)
            viewModel.activate("user-a")
            advanceUntilIdle()
            cleaner.nextClearResult =
                SessionCleanupResult(setOf(SessionCleanupFailure.AudioFiles))

            viewModel.endSession()
            viewModel.activate("user-b")
            advanceUntilIdle()

            val failed = viewModel.state.value as AuthenticatedSessionState.CleanupFailed
            assertEquals(setOf(SessionCleanupFailure.AudioFiles), failed.failures)
            assertEquals(listOf("user-a"), sessionFactory.createdUserIds)

            cleaner.nextClearResult = SessionCleanupResult()
            viewModel.retryCleanup()
            advanceUntilIdle()

            assertEquals("user-b", (viewModel.state.value as AuthenticatedSessionState.Active).userId)
        }

    @Test
    fun `cleanup timeout remains closed and does not create the next identity`() =
        runTest(dispatcher) {
            val viewModel = AuthenticatedSessionViewModel(sessionFactory, cleaner, cleanupTimeoutMillis = 100)
            viewModel.activate("user-a")
            advanceUntilIdle()
            cleaner.clearGate = CompletableDeferred()

            viewModel.activate("user-b")
            runCurrent()
            advanceTimeBy(101)
            runCurrent()

            val failed = viewModel.state.value as AuthenticatedSessionState.CleanupFailed
            assertEquals(setOf(SessionCleanupFailure.Timeout), failed.failures)
            assertEquals(listOf("user-a"), sessionFactory.createdUserIds)
        }

    @Test
    fun `repeated session end notifications run one close flow`() =
        runTest(dispatcher) {
            val viewModel = AuthenticatedSessionViewModel(sessionFactory, cleaner)
            viewModel.activate("user-a")
            advanceUntilIdle()
            val initialStopCalls = cleaner.stopCalls
            val initialClearCalls = cleaner.clearCalls
            cleaner.clearGate = CompletableDeferred()

            viewModel.endSession()
            viewModel.endSession()
            runCurrent()

            assertEquals(AuthenticatedSessionState.Closing, viewModel.state.value)
            assertEquals(initialStopCalls + 1, cleaner.stopCalls)
            assertEquals(initialClearCalls + 1, cleaner.clearCalls)

            cleaner.clearGate?.complete(Unit)
            advanceUntilIdle()

            assertEquals(AuthenticatedSessionState.Inactive, viewModel.state.value)
            assertEquals(initialStopCalls + 1, cleaner.stopCalls)
            assertEquals(initialClearCalls + 1, cleaner.clearCalls)
        }
}

private class FakeAuthenticatedSessionFactory(
    val scope: CoroutineScope,
) : AuthenticatedSessionFactory {
    val createdUserIds = mutableListOf<String>()
    val sessions = mutableListOf<FakeAuthenticatedSession>()

    override fun create(userId: String): AuthenticatedSessionHandle {
        createdUserIds += userId
        return FakeAuthenticatedSession(userId, scope).also(sessions::add)
    }
}

private class FakeAuthenticatedSession(
    override val userId: String,
    scope: CoroutineScope,
) : AuthenticatedSessionHandle {
    private val work = scope.launch { awaitCancellation() }
    override val viewModels: AuthenticatedFeatureViewModels
        get() = error("Feature ViewModels are not needed by this lifecycle test")
    var clearCalls = 0
    val workCancelled: Boolean get() = work.isCancelled

    override fun cancelWork(): List<Job> {
        work.cancel()
        return listOf(work)
    }

    override fun clear() {
        clearCalls += 1
    }
}

private class FakeSessionResourceCleaner : SessionResourceCleaner {
    var clearGate: CompletableDeferred<Unit>? = null
    var nextStopResult = SessionCleanupResult()
    var nextClearResult = SessionCleanupResult()
    var stopCalls = 0
    var clearCalls = 0

    override suspend fun stopActiveMedia(): SessionCleanupResult {
        stopCalls += 1
        return nextStopResult
    }

    override suspend fun clearTemporaryResources(): SessionCleanupResult {
        clearCalls += 1
        clearGate?.await()
        return nextClearResult
    }
}
