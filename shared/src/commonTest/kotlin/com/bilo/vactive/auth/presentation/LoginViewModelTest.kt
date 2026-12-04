package com.bilo.vactive.auth.presentation

import app.cash.turbine.test
import com.bilo.vactive.auth.domain.AuthRepository
import com.bilo.vactive.auth.domain.SessionManager
import com.bilo.vactive.auth.domain.SessionState
import com.bilo.vactive.auth.domain.User
import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.testing.AuthFixtures
import com.bilo.vactive.testing.FakeAuthRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    private val auth = FakeAuthRepository()
    private lateinit var viewModel: LoginViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = LoginViewModel(SessionManager(auth))
    }

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun fill(
        username: String = AuthFixtures.SWIMMER_USERNAME,
        password: String = AuthFixtures.PASSWORD,
    ) {
        viewModel.onUsernameChange(username)
        viewModel.onPasswordChange(password)
    }

    @Test
    fun emptyFormCannotSubmit() =
        runTest {
            viewModel.uiState.test {
                assertFalse(awaitItem().canSubmit)
            }
        }

    @Test
    fun blankUsernameOrEmptyPasswordCannotSubmit() {
        assertFalse(LoginUiState(username = "   ", password = "x").canSubmit)
        assertFalse(LoginUiState(username = "a", password = "").canSubmit)
        assertTrue(LoginUiState(username = "a", password = "x").canSubmit)
        assertFalse(LoginUiState(username = "a", password = "x", isLoading = true).canSubmit)
    }

    @Test
    fun invalidFormIsNotSubmitted() =
        runTest {
            viewModel.onUsernameChange("a")
            viewModel.onSubmit()
            assertTrue(auth.loginCalls.isEmpty())
        }

    @Test
    fun successLogsInWithTheTypedCredentials() =
        runTest {
            viewModel.uiState.test {
                awaitItem()
                fill(username = "  ${AuthFixtures.SWIMMER_USERNAME}  ")
                viewModel.onSubmit()
                cancelAndIgnoreRemainingEvents()
            }
            // Trimmed, never lower-cased; the password is untouched.
            assertEquals(listOf(AuthFixtures.SWIMMER_USERNAME to AuthFixtures.PASSWORD), auth.loginCalls)
            assertIs<SessionState.LoggedIn>(auth.sessionState.value)
        }

    @Test
    fun usernameCaseIsPreserved() =
        runTest {
            fill(username = "Competitive.Swimmer@VirginActive.mock")
            viewModel.onSubmit()
            assertEquals("Competitive.Swimmer@VirginActive.mock", auth.loginCalls.single().first)
        }

    @Test
    fun eachDomainErrorMapsToALoginError() =
        runTest {
            val cases =
                listOf(
                    DomainError.InvalidCredentials to LoginError.InvalidCredentials,
                    DomainError.RateLimited(7.seconds) to LoginError.RateLimited(7),
                    DomainError.RateLimited(null) to LoginError.RateLimited(null),
                    DomainError.RateLimited(0.seconds) to LoginError.RateLimited(null),
                    DomainError.Network to LoginError.Network,
                    DomainError.Timeout to LoginError.Timeout,
                    DomainError.Server("r") to LoginError.Server,
                    DomainError.Validation("x") to LoginError.Validation,
                    DomainError.AlreadyBooked to LoginError.Unknown,
                )
            for ((domain, expected) in cases) {
                val repo = FakeAuthRepository().apply { loginResult = AppResult.Failure(domain) }
                val vm = LoginViewModel(SessionManager(repo))
                vm.onUsernameChange("u")
                vm.onPasswordChange("p")
                vm.onSubmit()
                vm.uiState.test {
                    val state = awaitItem()
                    assertEquals(expected, state.error, "for $domain")
                    assertFalse(state.isLoading)
                }
            }
        }

    @Test
    fun retryableErrorsAreFlagged() {
        assertTrue(LoginError.Network.isRetryable)
        assertTrue(LoginError.Timeout.isRetryable)
        assertTrue(LoginError.Server.isRetryable)
        assertFalse(LoginError.InvalidCredentials.isRetryable)
        assertFalse(LoginError.RateLimited(3).isRetryable)
    }

    @Test
    fun editingAfterAnErrorClearsIt() =
        runTest {
            auth.loginResult = AppResult.Failure(DomainError.InvalidCredentials)
            fill()
            viewModel.onSubmit()
            viewModel.uiState.test {
                assertEquals(LoginError.InvalidCredentials, awaitItem().error)
                viewModel.onPasswordChange("other")
                assertEquals(null, awaitItem().error)
            }
        }

    @Test
    fun loadingWhileInFlightThenDoubleSubmitIsIgnored() =
        runTest {
            val gated = GatedAuthRepository()
            val vm = LoginViewModel(SessionManager(gated))
            vm.onUsernameChange("u")
            vm.onPasswordChange("p")
            vm.uiState.test {
                assertFalse(awaitItem().isLoading)
                vm.onSubmit()
                vm.onSubmit()
                val loading = awaitItem()
                assertTrue(loading.isLoading)
                assertFalse(loading.canSubmit)
                assertEquals(1, gated.calls)
                gated.release(AppResult.Failure(DomainError.Network))
                val done = awaitItem()
                assertFalse(done.isLoading)
                assertEquals(LoginError.Network, done.error)
            }
        }

    @Test
    fun successKeepsTheFormLockedWhileRoutingAway() =
        runTest {
            val gated = GatedAuthRepository()
            val vm = LoginViewModel(SessionManager(gated))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
            vm.onUsernameChange("u")
            vm.onPasswordChange("p")
            vm.onSubmit()
            gated.release(AppResult.Success(AuthFixtures.avidUser))
            testScheduler.advanceUntilIdle()
            assertTrue(vm.uiState.value.isLoading)
        }

    @Test
    fun togglesPasswordVisibility() =
        runTest {
            viewModel.uiState.test {
                assertFalse(awaitItem().passwordVisible)
                viewModel.onTogglePasswordVisibility()
                assertTrue(awaitItem().passwordVisible)
            }
        }

    @Test
    fun sessionExpiredShowsNoticeUntilSessionChanges() =
        runTest {
            auth.sessionState.value = SessionState.LoggedOut(expired = true)
            viewModel.uiState.test {
                assertTrue(awaitItem().sessionExpired)
                auth.sessionState.value = SessionState.LoggedOut(expired = false)
                assertFalse(awaitItem().sessionExpired)
            }
        }

    @Test
    fun expiredNoticeStaysGoneAfterAFailedAttemptIsEdited() =
        runTest {
            auth.sessionState.value = SessionState.LoggedOut(expired = true)
            auth.loginResult = AppResult.Failure(DomainError.InvalidCredentials)
            viewModel.uiState.test {
                assertTrue(awaitItem().sessionExpired)
                fill()
                viewModel.onSubmit()
                // Editing a field clears the error; the old "expired" notice must not come back in its place.
                viewModel.onPasswordChange("other")
                val state = expectMostRecentItem()
                assertEquals(null, state.error)
                assertFalse(state.sessionExpired)
            }
        }

    @Test
    fun stateDumpNeverContainsThePassword() {
        val dump = LoginUiState(username = "me", password = "hunter2-secret").toString()
        assertFalse("hunter2-secret" in dump)
        assertTrue("me" in dump)
    }
}

private class GatedAuthRepository : AuthRepository {
    override val sessionState: StateFlow<SessionState> = MutableStateFlow(SessionState.LoggedOut())
    private val gate = CompletableDeferred<AppResult<User>>()
    var calls = 0

    fun release(result: AppResult<User>) = gate.complete(result)

    override suspend fun restoreSession() = sessionState.value

    override suspend fun login(
        username: String,
        password: String,
    ): AppResult<User> {
        calls++
        return gate.await()
    }

    override suspend fun refresh(): AppResult<Unit> = AppResult.Success(Unit)

    override suspend fun logout() = Unit
}
