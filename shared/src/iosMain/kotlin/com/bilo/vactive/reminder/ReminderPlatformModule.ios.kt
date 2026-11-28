package com.bilo.vactive.reminder

import com.bilo.vactive.reminder.domain.CalendarGateway
import com.bilo.vactive.reminder.domain.NotificationPermissions
import com.bilo.vactive.reminder.domain.ReminderScheduler
import com.russhwolf.settings.NSUserDefaultsSettings
import com.russhwolf.settings.Settings
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSUserDefaults

// UNVERIFIED: written against the Kotlin/Native platform bindings, never compiled (no Xcode on the dev machine).
actual fun reminderPlatformModule(): Module =
    module {
        single<ReminderScheduler> { UserNotificationScheduler(get()) }
        single<CalendarGateway> { EventKitCalendarGateway() }
        single<NotificationPermissions> { IosNotificationPermissions() }
        single<Settings>(ReminderSettingsQualifier) {
            NSUserDefaultsSettings(NSUserDefaults(suiteName = "vactive_reminders"))
        }
    }
