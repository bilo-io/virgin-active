package com.bilo.vactive.reminder

import com.bilo.vactive.reminder.domain.NotificationPermissions
import com.bilo.vactive.reminder.domain.PermissionStatus
import com.bilo.vactive.reminder.domain.ReminderNotification
import com.bilo.vactive.reminder.domain.ReminderScheduler
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.time.Clock
import kotlin.time.DurationUnit

// UNVERIFIED: not compiled (no Xcode on the dev machine).

/** Schedules a local notification with a time-interval trigger; the id makes re-scheduling a replace. */
internal class UserNotificationScheduler(
    private val clock: Clock,
) : ReminderScheduler {
    private val center get() = UNUserNotificationCenter.currentNotificationCenter()

    override suspend fun schedule(notification: ReminderNotification) {
        val content =
            UNMutableNotificationContent().apply {
                setTitle(notification.title)
                setBody(notification.body)
                setSound(UNNotificationSound.defaultSound())
            }
        val seconds = (notification.fireAt - clock.now()).toDouble(DurationUnit.SECONDS).coerceAtLeast(1.0)
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(seconds, repeats = false)
        val request = UNNotificationRequest.requestWithIdentifier(notification.reminderId, content, trigger)
        suspendCoroutine { cont -> center.addNotificationRequest(request) { _ -> cont.resume(Unit) } }
    }

    override suspend fun cancel(reminderId: String) {
        center.removePendingNotificationRequestsWithIdentifiers(listOf(reminderId))
    }
}

internal class IosNotificationPermissions : NotificationPermissions {
    private val center get() = UNUserNotificationCenter.currentNotificationCenter()

    override suspend fun status(): PermissionStatus =
        suspendCoroutine { cont ->
            center.getNotificationSettingsWithCompletionHandler { settings ->
                cont.resume(
                    when (settings?.authorizationStatus) {
                        UNAuthorizationStatusNotDetermined -> PermissionStatus.NotDetermined

                        UNAuthorizationStatusAuthorized,
                        UNAuthorizationStatusProvisional,
                        UNAuthorizationStatusEphemeral,
                        -> PermissionStatus.Granted

                        // iOS never re-prompts after a denial: only Settings can change it.
                        else -> PermissionStatus.Denied
                    },
                )
            }
        }

    override suspend fun request(): PermissionStatus {
        val granted =
            suspendCoroutine { cont ->
                center.requestAuthorizationWithOptions(
                    UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge,
                ) { ok, _ -> cont.resume(ok) }
            }
        return if (granted) PermissionStatus.Granted else PermissionStatus.Denied
    }

    override fun openSettings() {
        val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return
        UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any?>(), completionHandler = null)
    }
}
