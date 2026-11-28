package com.bilo.vactive.reminder

import android.content.Context
import com.bilo.vactive.reminder.domain.CalendarGateway
import com.bilo.vactive.reminder.domain.NotificationPermissions
import com.bilo.vactive.reminder.domain.ReminderScheduler
import com.russhwolf.settings.Settings
import com.russhwolf.settings.SharedPreferencesSettings
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun reminderPlatformModule(): Module =
    module {
        single<ReminderScheduler> { WorkManagerReminderScheduler(androidContext(), get()) }
        single<CalendarGateway> { CalendarIntentGateway(androidContext()) }
        single<NotificationPermissions> { AndroidNotificationPermissions(androidContext()) }
        single<Settings>(ReminderSettingsQualifier) {
            SharedPreferencesSettings(androidContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE))
        }
    }

internal const val PREFS = "vactive_reminders"
