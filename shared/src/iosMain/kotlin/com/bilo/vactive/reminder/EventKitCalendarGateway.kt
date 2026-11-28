package com.bilo.vactive.reminder

import com.bilo.vactive.reminder.domain.CalendarGateway
import com.bilo.vactive.reminder.domain.CalendarOutcome
import com.bilo.vactive.reminder.domain.ReminderRequest
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import platform.EventKit.EKEntityType
import platform.EventKit.EKEvent
import platform.EventKit.EKEventStore
import platform.EventKit.EKSpan
import platform.Foundation.NSDate
import platform.Foundation.NSError
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeZoneWithName
import platform.UIKit.UIDevice
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.time.Instant

// UNVERIFIED: not compiled (no Xcode on the dev machine).

/** Writes the class straight into the default calendar with EventKit (write-only access is enough). */
@OptIn(ExperimentalForeignApi::class)
internal class EventKitCalendarGateway : CalendarGateway {
    private val store = EKEventStore()

    @Suppress("ReturnCount")
    override suspend fun addEvent(request: ReminderRequest): CalendarOutcome {
        if (!requestAccess()) return CalendarOutcome.PermissionDenied
        val calendar = store.defaultCalendarForNewEvents ?: return CalendarOutcome.Failed
        val event =
            EKEvent.eventWithEventStore(store).apply {
                title = request.title
                startDate = request.startsAt.toNsDate()
                endDate = request.endsAt.toNsDate()
                // The venue's zone, so the event reads 07:00 in Cape Town whatever zone the phone is in.
                timeZone = NSTimeZone.timeZoneWithName(request.timeZoneId)
                location = request.clubName
                notes = "Trainer: ${request.trainer}"
                this.calendar = calendar
            }
        return memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            if (store.saveEvent(
                    event,
                    EKSpan.EKSpanThisEvent,
                    true,
                    error.ptr,
                )
            ) {
                CalendarOutcome.Added
            } else {
                CalendarOutcome.Failed
            }
        }
    }

    private suspend fun requestAccess(): Boolean =
        suspendCoroutine { cont ->
            val onResult: (Boolean, NSError?) -> Unit = { granted, _ -> cont.resume(granted) }
            if (iosMajorVersion() >= WRITE_ONLY_MIN_IOS) {
                store.requestWriteOnlyAccessToEventsWithCompletion(onResult)
            } else {
                store.requestAccessToEntityType(EKEntityType.EKEntityTypeEvent, onResult)
            }
        }

    private fun iosMajorVersion(): Int =
        UIDevice.currentDevice.systemVersion
            .substringBefore('.')
            .toIntOrNull() ?: 0

    private companion object {
        const val WRITE_ONLY_MIN_IOS = 17
    }
}

private fun Instant.toNsDate(): NSDate = NSDate.dateWithTimeIntervalSince1970(toEpochMilliseconds() / MILLIS_PER_SECOND)

private const val MILLIS_PER_SECOND = 1000.0
