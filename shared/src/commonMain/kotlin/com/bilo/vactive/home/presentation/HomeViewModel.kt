package com.bilo.vactive.home.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.home.domain.HomeAction
import com.bilo.vactive.home.domain.HomeRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlin.time.Clock

/**
 * Loads the server-driven manifest. There is no `init` load: the route calls [onScreenVisible] on every
 * `ON_RESUME`, so the first call loads (with a spinner) and later ones (returning from a class) refresh silently.
 * A failed refresh keeps the stale content rather than replacing it with an error; a pull-to-refresh also reports it
 * on [refreshFailures]. A session the server ended always replaces the content with the error.
 */
class HomeViewModel(
    private val repository: HomeRepository,
    private val clock: Clock,
) : ViewModel() {
    private val _state = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private val _effects = Channel<HomeEffect>(Channel.BUFFERED)
    val effects: Flow<HomeEffect> = _effects.receiveAsFlow()

    /**
     * Pull-to-refresh failures, for a snackbar worded like the error screen. Not replayed and not buffered without a
     * collector: a failure nobody saw (the user had already left the screen) is dropped, not shown on return.
     */
    private val _refreshFailures = MutableSharedFlow<DomainError>(extraBufferCapacity = 1)
    val refreshFailures: Flow<DomainError> = _refreshFailures

    private var loadJob: Job? = null

    /** Screen became visible (first time or back from another screen). */
    fun onScreenVisible() = load(showRefreshing = false)

    /** Pull-to-refresh. */
    fun refresh() = load(showRefreshing = true)

    /** Retry after an error: back to the loading state. */
    fun retry() {
        if (loadJob?.isActive == true) return
        _state.value = HomeUiState.Loading
        load(showRefreshing = false)
    }

    /** A tile or "view all" was tapped. `null` (no action in the manifest) does nothing. */
    fun onAction(action: HomeAction?) {
        val effect =
            when (action) {
                is HomeAction.OpenClass -> HomeEffect.OpenClass(action.clubId, action.classId)
                is HomeAction.OpenTimetable -> HomeEffect.OpenTimetable(action.clubId)
                null -> return
            }
        _effects.trySend(effect)
    }

    private fun load(showRefreshing: Boolean) {
        if (loadJob?.isActive == true) return
        if (showRefreshing) (_state.value as? HomeUiState.Content)?.let { _state.value = it.copy(isRefreshing = true) }
        loadJob =
            viewModelScope.launch {
                when (val result = repository.manifest()) {
                    is AppResult.Success -> {
                        _state.value = HomeUiState.Content(result.value.blocks, clock.now())
                    }

                    is AppResult.Failure -> {
                        fail(result.error, report = showRefreshing)
                    }
                }
            }
    }

    private fun fail(
        error: DomainError,
        report: Boolean,
    ) {
        val current = _state.value
        // Stale tiles are fine to keep for a passing failure, not for a session that has ended.
        if (current is HomeUiState.Content && error != DomainError.SessionExpired) {
            _state.value = current.copy(isRefreshing = false)
            if (report) _refreshFailures.tryEmit(error)
        } else {
            _state.value = HomeUiState.Error(error)
        }
    }
}
