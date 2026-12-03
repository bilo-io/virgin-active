package com.bilo.vactive.booking.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bilo.vactive.reminder.domain.ReminderRequest
import com.bilo.vactive.reminder.presentation.ReminderRoute
import com.bilo.vactive.resources.Res
import com.bilo.vactive.resources.class_details_cancel_body
import com.bilo.vactive.resources.class_details_cancel_confirm
import com.bilo.vactive.resources.class_details_cancel_title
import com.bilo.vactive.resources.class_details_cancel_warning_body
import com.bilo.vactive.resources.class_details_cancel_warning_title
import com.bilo.vactive.resources.class_details_error_unknown
import com.bilo.vactive.resources.class_details_go_back
import com.bilo.vactive.resources.class_details_keep_booking
import com.bilo.vactive.resources.class_details_leave_body
import com.bilo.vactive.resources.class_details_leave_confirm
import com.bilo.vactive.resources.class_details_leave_title
import com.bilo.vactive.resources.class_details_loading
import com.bilo.vactive.resources.class_details_not_found
import com.bilo.vactive.resources.class_details_stay_waitlisted
import com.bilo.vactive.resources.class_details_title
import com.bilo.vactive.resources.ic_arrow_back
import com.bilo.vactive.resources.navigate_back
import com.bilo.vactive.resources.timetable_error_network
import com.bilo.vactive.resources.timetable_error_rate_limited
import com.bilo.vactive.resources.timetable_error_server
import com.bilo.vactive.resources.timetable_error_session_expired
import com.bilo.vactive.resources.timetable_error_timeout
import com.bilo.vactive.resources.timetable_retry
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Stateful entry point for `AppRoute.ClassDetails`. [onBack] pops back to where the class was opened from. */
@Composable
fun ClassDetailsRoute(
    clubId: String,
    classId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ClassDetailsViewModel =
        koinViewModel(key = "$clubId/$classId") { parametersOf(clubId, classId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ClassDetailsScreen(
        state = state,
        actions =
            ClassDetailsActions(
                onBack = onBack,
                onRetry = viewModel::onRetry,
                onBook = viewModel::onBook,
                onCancel = viewModel::onCancelClick,
                onCancelConfirm = viewModel::onCancelConfirm,
                onCancelDismiss = viewModel::onCancelDismiss,
                onRetryNotice = viewModel::onRetryNotice,
            ),
        modifier = modifier,
        notices = viewModel.notices,
        reminderContent = { request -> ReminderRoute(request) },
    )
}

/** Every event the screen reports. Grouped so the stateless screen keeps a short signature. */
data class ClassDetailsActions(
    val onBack: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onBook: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val onCancelConfirm: () -> Unit = {},
    val onCancelDismiss: () -> Unit = {},
    val onRetryNotice: () -> Unit = {},
)

/**
 * Stateless: renders [state] and reports taps through [actions]. [reminderContent] is the reminder block on the
 * booking confirmation (the real [ReminderRoute] in the app; a fixed rendering in screenshot tests).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassDetailsScreen(
    state: ClassDetailsUiState,
    actions: ClassDetailsActions,
    modifier: Modifier = Modifier,
    notices: Flow<Notice>? = null,
    reminderContent: @Composable (ReminderRequest) -> Unit = {},
) {
    val snackbar = remember { SnackbarHostState() }
    NoticeEffect(notices, snackbar, actions)
    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.class_details_title)) },
                navigationIcon = {
                    IconButton(onClick = actions.onBack, modifier = Modifier.testTag("back")) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_arrow_back),
                            contentDescription = stringResource(Res.string.navigate_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            val details = state.details
            when {
                state.phase == ClassDetailsUiState.Phase.Loading -> LoadingBody()
                state.phase == ClassDetailsUiState.Phase.NotFound -> NotFoundBody(actions.onBack)
                state.phase == ClassDetailsUiState.Phase.Error || details == null -> ErrorBody(state.error, actions)
                else -> ContentBody(state, details, actions, reminderContent)
            }
        }
    }
    state.cancelPrompt?.let { CancelDialog(it, actions) }
}

@Composable
private fun ContentBody(
    state: ClassDetailsUiState,
    details: ClassDetailsUi,
    actions: ClassDetailsActions,
    reminderContent: @Composable (ReminderRequest) -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .testTag("class_details_content"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ClassHeader(details)
        DetailsCard(details)
        StatusSection(state, details, actions, reminderContent)
    }
}

@Composable
private fun NoticeEffect(
    notices: Flow<Notice>?,
    snackbar: SnackbarHostState,
    actions: ClassDetailsActions,
) {
    val retryLabel = stringResource(Res.string.timetable_retry)
    val onRetry by rememberUpdatedState(actions.onRetryNotice)
    LaunchedEffect(notices) {
        notices?.collect { notice ->
            val result = snackbar.showSnackbar(noticeText(notice), actionLabel = retryLabel.takeIf { notice.canRetry })
            if (result == SnackbarResult.ActionPerformed) onRetry()
        }
    }
}

@Composable
private fun CancelDialog(
    prompt: CancelPrompt,
    actions: ClassDetailsActions,
) {
    val title =
        when {
            prompt.leavingWaitlist -> Res.string.class_details_leave_title
            prompt.withinWarningWindow -> Res.string.class_details_cancel_warning_title
            else -> Res.string.class_details_cancel_title
        }
    val body =
        when {
            prompt.leavingWaitlist -> Res.string.class_details_leave_body
            prompt.withinWarningWindow -> Res.string.class_details_cancel_warning_body
            else -> Res.string.class_details_cancel_body
        }
    val confirmLabel =
        if (prompt.leavingWaitlist) Res.string.class_details_leave_confirm else Res.string.class_details_cancel_confirm
    val dismissLabel =
        if (prompt.leavingWaitlist) Res.string.class_details_stay_waitlisted else Res.string.class_details_keep_booking
    AlertDialog(
        onDismissRequest = actions.onCancelDismiss,
        modifier = Modifier.testTag(if (prompt.withinWarningWindow) "cancel_warning_dialog" else "cancel_dialog"),
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(body)) },
        confirmButton = {
            TextButton(onClick = actions.onCancelConfirm, modifier = Modifier.testTag("cancel_confirm")) {
                Text(stringResource(confirmLabel), color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = actions.onCancelDismiss, modifier = Modifier.testTag("cancel_dismiss")) {
                Text(stringResource(dismissLabel))
            }
        },
    )
}

@Composable
private fun LoadingBody() {
    val description = stringResource(Res.string.class_details_loading)
    Box(
        modifier = Modifier.fillMaxSize().semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun NotFoundBody(onBack: () -> Unit) {
    CenteredMessage(stringResource(Res.string.class_details_not_found)) {
        Button(onClick = onBack, modifier = Modifier.testTag("go_back")) {
            Text(stringResource(Res.string.class_details_go_back))
        }
    }
}

@Composable
private fun ErrorBody(
    error: ClassDetailsError?,
    actions: ClassDetailsActions,
) {
    val shown = error ?: ClassDetailsError.Unknown
    CenteredMessage(stringResource(errorMessage(shown))) {
        if (shown.canRetry) {
            Button(onClick = actions.onRetry, modifier = Modifier.testTag("retry")) {
                Text(stringResource(Res.string.timetable_retry))
            }
        }
    }
}

@Composable
private fun CenteredMessage(
    message: String,
    action: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        action()
    }
}

internal fun errorMessage(error: ClassDetailsError): StringResource =
    when (error) {
        ClassDetailsError.Network -> Res.string.timetable_error_network
        ClassDetailsError.Timeout -> Res.string.timetable_error_timeout
        ClassDetailsError.Server -> Res.string.timetable_error_server
        ClassDetailsError.RateLimited -> Res.string.timetable_error_rate_limited
        ClassDetailsError.SessionExpired -> Res.string.timetable_error_session_expired
        ClassDetailsError.Unknown -> Res.string.class_details_error_unknown
    }
