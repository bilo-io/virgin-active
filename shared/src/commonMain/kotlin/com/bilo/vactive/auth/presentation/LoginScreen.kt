package com.bilo.vactive.auth.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bilo.vactive.resources.Res
import com.bilo.vactive.resources.login_error_invalid_credentials
import com.bilo.vactive.resources.login_error_network
import com.bilo.vactive.resources.login_error_rate_limited
import com.bilo.vactive.resources.login_error_rate_limited_generic
import com.bilo.vactive.resources.login_error_server
import com.bilo.vactive.resources.login_error_timeout
import com.bilo.vactive.resources.login_error_unknown
import com.bilo.vactive.resources.login_error_validation
import com.bilo.vactive.resources.login_hide_password
import com.bilo.vactive.resources.login_password_label
import com.bilo.vactive.resources.login_session_expired
import com.bilo.vactive.resources.login_show_password
import com.bilo.vactive.resources.login_sign_in
import com.bilo.vactive.resources.login_signing_in
import com.bilo.vactive.resources.login_subtitle
import com.bilo.vactive.resources.login_title
import com.bilo.vactive.resources.login_try_again
import com.bilo.vactive.resources.login_username_label
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

object LoginTags {
    const val USERNAME = "login_username"
    const val PASSWORD = "login_password"
    const val SUBMIT = "login_submit"
    const val ERROR = "login_error"
    const val EXPIRED = "login_expired"
}

/** Stateful entry: reads [LoginViewModel]. Navigation happens elsewhere, on the session state. */
@Composable
fun LoginRoute(
    modifier: Modifier = Modifier,
    viewModel: LoginViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LoginScreen(
        state = state,
        onUsernameChange = viewModel::onUsernameChange,
        onPasswordChange = viewModel::onPasswordChange,
        onTogglePasswordVisibility = viewModel::onTogglePasswordVisibility,
        onSubmit = viewModel::onSubmit,
        modifier = modifier,
    )
}

@Composable
fun LoginScreen(
    state: LoginUiState,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier =
                Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(Res.string.login_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(Res.string.login_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(32.dp))

            if (state.sessionExpired && state.error == null) {
                Notice(
                    text = stringResource(Res.string.login_session_expired),
                    tag = LoginTags.EXPIRED,
                    isError = false,
                )
                Spacer(Modifier.height(16.dp))
            }
            state.error?.let { error ->
                Notice(
                    text = error.message(),
                    tag = LoginTags.ERROR,
                    isError = true,
                    action = if (error.isRetryable) stringResource(Res.string.login_try_again) else null,
                    onAction = onSubmit,
                )
                Spacer(Modifier.height(16.dp))
            }

            OutlinedTextField(
                value = state.username,
                onValueChange = onUsernameChange,
                label = { Text(stringResource(Res.string.login_username_label)) },
                singleLine = true,
                enabled = !state.isLoading,
                shape = MaterialTheme.shapes.extraSmall,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth().testTag(LoginTags.USERNAME),
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = state.password,
                onValueChange = onPasswordChange,
                label = { Text(stringResource(Res.string.login_password_label)) },
                singleLine = true,
                enabled = !state.isLoading,
                shape = MaterialTheme.shapes.extraSmall,
                visualTransformation =
                    if (state.passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                trailingIcon = {
                    val toggleLabel =
                        if (state.passwordVisible) Res.string.login_hide_password else Res.string.login_show_password
                    TextButton(onClick = onTogglePasswordVisibility) {
                        Text(
                            stringResource(toggleLabel),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag(LoginTags.PASSWORD),
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onSubmit,
                enabled = state.canSubmit,
                shape = MaterialTheme.shapes.extraSmall,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag(LoginTags.SUBMIT),
            ) {
                if (state.isLoading) {
                    val label = stringResource(Res.string.login_signing_in)
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp).semantics { contentDescription = label },
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(stringResource(Res.string.login_sign_in))
                }
            }
        }
    }
}

@Composable
private fun Notice(
    text: String,
    tag: String,
    isError: Boolean,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val container = if (isError) colors.errorContainer else colors.primaryContainer
    val content = if (isError) colors.onErrorContainer else colors.onPrimaryContainer
    Surface(
        color = container,
        contentColor = content,
        shape = MaterialTheme.shapes.extraSmall,
        // Announced when it appears, so a screen-reader user hears why sign-in failed without hunting for it.
        modifier =
            Modifier.fillMaxWidth().testTag(tag).semantics {
                liveRegion = if (isError) LiveRegionMode.Assertive else LiveRegionMode.Polite
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            if (action != null) TextButton(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
private fun LoginError.message(): String =
    when (this) {
        LoginError.InvalidCredentials -> {
            stringResource(Res.string.login_error_invalid_credentials)
        }

        is LoginError.RateLimited -> {
            if (retryAfterSeconds != null) {
                stringResource(Res.string.login_error_rate_limited, retryAfterSeconds)
            } else {
                stringResource(Res.string.login_error_rate_limited_generic)
            }
        }

        LoginError.Network -> {
            stringResource(Res.string.login_error_network)
        }

        LoginError.Timeout -> {
            stringResource(Res.string.login_error_timeout)
        }

        LoginError.Server -> {
            stringResource(Res.string.login_error_server)
        }

        LoginError.Validation -> {
            stringResource(Res.string.login_error_validation)
        }

        LoginError.Unknown -> {
            stringResource(Res.string.login_error_unknown)
        }
    }
