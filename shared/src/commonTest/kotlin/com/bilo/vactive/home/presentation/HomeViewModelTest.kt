package com.bilo.vactive.home.presentation

import app.cash.turbine.test
import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.home.domain.HomeAction
import com.bilo.vactive.testing.FakeHomeRepository
import com.bilo.vactive.testing.FixedClock
import com.bilo.vactive.testing.Fixtures
import com.bilo.vactive.testing.HomeFixtures
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val repository = FakeHomeRepository()

    private fun viewModel() = HomeViewModel(repository, FixedClock())

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun startsLoadingWithoutFetching() {
        val vm = viewModel()
        assertEquals(HomeUiState.Loading, vm.state.value)
        assertEquals(0, repository.calls)
    }

    @Test
    fun firstVisibleLoadsBlocksInServerOrder() {
        val vm = viewModel()
        vm.onScreenVisible()
        val content = assertIs<HomeUiState.Content>(vm.state.value)
        assertEquals(HomeFixtures.avidRunnerManifest.blocks, content.blocks)
        assertEquals(Fixtures.NOW, content.now)
        assertEquals(false, content.isRefreshing)
    }

    @Test
    fun loadsTheOtherUsersManifestToo() {
        repository.result = AppResult.Success(HomeFixtures.competitiveSwimmerManifest)
        val vm = viewModel()
        vm.onScreenVisible()
        assertEquals(
            HomeFixtures.competitiveSwimmerManifest.blocks,
            assertIs<HomeUiState.Content>(vm.state.value).blocks,
        )
    }

    @Test
    fun failureShowsErrorAndRetryRecovers() =
        runTest {
            repository.result = AppResult.Failure(DomainError.Network)
            val vm = viewModel()
            vm.state.test {
                assertEquals(HomeUiState.Loading, awaitItem())
                vm.onScreenVisible()
                assertEquals(HomeUiState.Error(DomainError.Network), awaitItem())
                repository.result = AppResult.Success(HomeFixtures.avidRunnerManifest)
                vm.retry()
                assertEquals(HomeUiState.Loading, awaitItem())
                assertIs<HomeUiState.Content>(awaitItem())
            }
        }

    @Test
    fun returningToTheScreenRefreshesSilently() {
        val vm = viewModel()
        vm.onScreenVisible()
        repository.result = AppResult.Success(HomeFixtures.competitiveSwimmerManifest)
        vm.onScreenVisible()
        assertEquals(2, repository.calls)
        assertEquals(
            HomeFixtures.competitiveSwimmerManifest.blocks,
            assertIs<HomeUiState.Content>(vm.state.value).blocks,
        )
    }

    @Test
    fun pullToRefreshShowsIndicatorThenNewContent() =
        runTest {
            val vm = viewModel()
            vm.onScreenVisible()
            vm.state.test {
                assertIs<HomeUiState.Content>(awaitItem())
                repository.result = AppResult.Success(HomeFixtures.competitiveSwimmerManifest)
                vm.refresh()
                assertEquals(true, assertIs<HomeUiState.Content>(awaitItem()).isRefreshing)
                val done = assertIs<HomeUiState.Content>(awaitItem())
                assertEquals(false, done.isRefreshing)
                assertEquals(HomeFixtures.competitiveSwimmerManifest.blocks, done.blocks)
            }
        }

    @Test
    fun failedPullToRefreshKeepsStaleContentAndReportsIt() =
        runTest {
            val vm = viewModel()
            vm.onScreenVisible()
            val before = vm.state.value
            repository.result = AppResult.Failure(DomainError.Timeout)
            vm.effects.test {
                vm.refresh()
                assertEquals(HomeEffect.RefreshFailed(DomainError.Timeout), awaitItem())
            }
            assertEquals(before, vm.state.value)
        }

    @Test
    fun failedSilentRefreshKeepsStaleContentQuietly() =
        runTest {
            val vm = viewModel()
            vm.onScreenVisible()
            val before = vm.state.value
            repository.result = AppResult.Failure(DomainError.Timeout)
            vm.effects.test {
                vm.onScreenVisible()
                expectNoEvents()
            }
            assertEquals(before, vm.state.value)
        }

    @Test
    fun endedSessionReplacesStaleContentAndCannotBeRetried() {
        val vm = viewModel()
        vm.onScreenVisible()
        repository.result = AppResult.Failure(DomainError.SessionExpired)
        vm.onScreenVisible()
        val error = assertIs<HomeUiState.Error>(vm.state.value)
        assertFalse(error.canRetry)
        assertTrue(HomeUiState.Error(DomainError.Network).canRetry)
    }

    @Test
    fun tileActionsBecomeEffects() =
        runTest {
            val vm = viewModel()
            vm.effects.test {
                vm.onAction(HomeAction.OpenClass("club_sea_point", "c1"))
                assertEquals(HomeEffect.OpenClass("club_sea_point", "c1"), awaitItem())
                vm.onAction(HomeAction.OpenTimetable("club_sea_point"))
                assertEquals(HomeEffect.OpenTimetable("club_sea_point"), awaitItem())
            }
        }

    @Test
    fun nullActionEmitsNothing() =
        runTest {
            val vm = viewModel()
            vm.effects.test {
                vm.onAction(null)
                expectNoEvents()
            }
        }
}
