package com.bilo.vactive.reminder

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import com.bilo.vactive.reminder.domain.NotificationPermissions
import com.bilo.vactive.reminder.domain.PermissionStatus
import kotlinx.coroutines.CompletableDeferred

internal class AndroidNotificationPermissions(
    private val context: Context,
) : NotificationPermissions {
    private val prefs get() = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override suspend fun status(): PermissionStatus =
        when {
            context
                .getSystemService(
                    NotificationManager::class.java,
                ).areNotificationsEnabled() -> PermissionStatus.Granted

            // Before API 33 there is no prompt: notifications are simply switched off in settings.
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU -> PermissionStatus.Denied

            else -> prefs.getString(KEY_LAST, null)?.let(PermissionStatus::valueOf) ?: PermissionStatus.NotDetermined
        }

    @Suppress("ReturnCount")
    override suspend fun request(): PermissionStatus {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return status()
        // A dialog is already up (double tap): wait for it instead of orphaning its caller.
        pending?.let { return it.await() }
        val result = CompletableDeferred<PermissionStatus>()
        pending = result
        context.startActivity(
            Intent(context, NotificationPermissionActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        val status =
            try {
                result.await()
            } finally {
                pending = null
            }
        prefs.edit().putString(KEY_LAST, status.name).apply()
        return status
    }

    override fun openSettings() {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    internal companion object {
        const val KEY_LAST = "notification_permission_last"

        @Volatile
        var pending: CompletableDeferred<PermissionStatus>? = null
    }
}

/** Transparent activity that shows the POST_NOTIFICATIONS system dialog and reports back. */
internal class NotificationPermissionActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return // permission dialog already showing; its result is still coming
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            finishWith(PermissionStatus.Granted)
        } else {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_CODE)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val granted = grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
        finishWith(
            when {
                granted -> PermissionStatus.Granted

                shouldShowRequestPermissionRationale(
                    Manifest.permission.POST_NOTIFICATIONS,
                ) -> PermissionStatus.NeedsRationale

                else -> PermissionStatus.Denied
            },
        )
    }

    // Closed without a result (back, task removed): report what we know so the caller never hangs.
    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) AndroidNotificationPermissions.pending?.complete(currentStatus())
    }

    private fun currentStatus(): PermissionStatus =
        when {
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED -> {
                PermissionStatus.Granted
            }

            shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) -> {
                PermissionStatus.NeedsRationale
            }

            else -> {
                PermissionStatus.Denied
            }
        }

    private fun finishWith(status: PermissionStatus) {
        AndroidNotificationPermissions.pending?.complete(status)
        finish()
    }

    private companion object {
        const val REQUEST_CODE = 1
    }
}
