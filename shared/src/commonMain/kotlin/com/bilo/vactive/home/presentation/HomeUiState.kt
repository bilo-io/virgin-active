package com.bilo.vactive.home.presentation

import androidx.compose.runtime.Immutable
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.home.domain.HomeBlock
import kotlin.time.Instant

/** What the Home screen shows. Immutable; the ViewModel replaces it wholesale. */
@Immutable
sealed interface HomeUiState {
    data object Loading : HomeUiState

    /**
     * [blocks] are in server order. [now] is the clock reading at the last successful load, used only to grey out
     * tiles that already started. [isRefreshing] is true during a pull-to-refresh.
     */
    data class Content(
        val blocks: List<HomeBlock>,
        val now: Instant,
        val isRefreshing: Boolean = false,
    ) : HomeUiState

    data class Error(
        val error: DomainError,
    ) : HomeUiState
}
