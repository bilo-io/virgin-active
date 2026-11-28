package com.bilo.vactive.reminder

import com.bilo.vactive.reminder.data.SettingsReminderRepository
import com.bilo.vactive.reminder.domain.ReminderRepository
import com.bilo.vactive.reminder.domain.ReminderRequest
import com.bilo.vactive.reminder.presentation.ReminderViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Reminder feature bindings. Platform pieces (scheduler, calendar, permissions, settings) come from [reminderPlatformModule]. */
fun reminderModule(): Module =
    module {
        includes(reminderPlatformModule())
        single<ReminderRepository> {
            SettingsReminderRepository(
                scheduler = get(),
                calendar = get(),
                permissions = get(),
                settings = get(ReminderSettingsQualifier),
                clock = get(),
            )
        }
        viewModel { (request: ReminderRequest) -> ReminderViewModel(request, get(), get()) }
    }

/** Binds `ReminderScheduler`, `CalendarGateway`, `NotificationPermissions` and the named reminder `Settings`. */
expect fun reminderPlatformModule(): Module
