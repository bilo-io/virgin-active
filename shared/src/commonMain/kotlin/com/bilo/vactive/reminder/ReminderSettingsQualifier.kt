package com.bilo.vactive.reminder

import org.koin.core.qualifier.named

/** Koin qualifier for the `Settings` store that holds scheduled reminders (separate from any other store). */
val ReminderSettingsQualifier = named("reminder.settings")
