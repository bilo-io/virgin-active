package com.bilo.vactive.home.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bilo.vactive.home.domain.HomeAction
import com.bilo.vactive.home.domain.HomeBlock
import com.bilo.vactive.resources.Res
import com.bilo.vactive.resources.home_error_title
import com.bilo.vactive.resources.home_retry
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Stateful entry point: wires the ViewModel, refresh-on-resume and the navigation callbacks. */
@Composable
fun HomeRoute(
    onOpenClass: (clubId: String, classId: String) -> Unit,
    onOpenTimetable: (clubId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    // Fires on first display and again when returning from a pushed screen (e.g. class details).
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onScreenVisible() }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is HomeEffect.OpenClass -> onOpenClass(effect.clubId, effect.classId)
                is HomeEffect.OpenTimetable -> onOpenTimetable(effect.clubId)
            }
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.refreshFailures.collect { error ->
            // The newest failure replaces one still showing, so repeated pulls don't queue a backlog.
            snackbar.currentSnackbarData?.dismiss()
            launch { snackbar.showSnackbar(getString(error.messageRes())) }
        }
    }
    HomeScreen(
        state = state,
        onAction = viewModel::onAction,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
        modifier = modifier,
        snackbarHostState = snackbar,
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onAction: (HomeAction?) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Box(modifier.fillMaxSize()) {
        HomeBody(state, onAction, onRefresh, onRetry)
        SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun HomeBody(
    state: HomeUiState,
    onAction: (HomeAction?) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        HomeUiState.Loading -> {
            Box(modifier.fillMaxSize().testTag("home.loading"), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        is HomeUiState.Error -> {
            ErrorContent(state, onRetry, modifier)
        }

        is HomeUiState.Content -> {
            HomeContent(state, onAction, onRefresh, modifier)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeContent(
    state: HomeUiState.Content,
    onAction: (HomeAction?) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier,
) {
    PullToRefreshBox(isRefreshing = state.isRefreshing, onRefresh = onRefresh, modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("home.list"),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Server order is the layout; the index keeps keys unique if a block type repeats.
            itemsIndexed(state.blocks, key = { index, _ -> index }) { _, block ->
                HomeBlockItem(block, state, onAction)
            }
        }
    }
}

@Composable
private fun HomeBlockItem(
    block: HomeBlock,
    state: HomeUiState.Content,
    onAction: (HomeAction?) -> Unit,
) {
    when (block) {
        is HomeBlock.Greeting -> GreetingBlock(block)
        is HomeBlock.Hero -> HeroBlock(block)
        is HomeBlock.MyClub -> MyClubBlock(block)
        is HomeBlock.ClassCarousel -> ClassCarouselBlock(block, state.now, onAction)
        is HomeBlock.Rewards -> RewardsBlock(block)
        is HomeBlock.Goals -> GoalsBlock(block)
        is HomeBlock.Promotion -> PromotionBlock(block)
    }
}

@Composable
private fun ErrorContent(
    state: HomeUiState.Error,
    onRetry: () -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier.fillMaxSize().padding(32.dp).testTag("home.error"),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(Res.string.home_error_title),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(state.error.messageRes()),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        if (state.canRetry) Button(onClick = onRetry) { Text(stringResource(Res.string.home_retry)) }
    }
}
