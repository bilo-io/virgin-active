package com.bilo.vactive.reminder.data

import com.bilo.vactive.reminder.domain.CalendarGateway
import com.bilo.vactive.reminder.domain.CalendarOutcome
import com.bilo.vactive.reminder.domain.LeadTime
import com.bilo.vactive.reminder.domain.NotificationPermissions
import com.bilo.vactive.reminder.domain.PermissionStatus
import com.bilo.vactive.reminder.domain.ReminderNotification
import com.bilo.vactive.reminder.domain.ReminderRepository
import com.bilo.vactive.reminder.domain.ReminderRequest
import com.bilo.vactive.reminder.domain.ReminderScheduler
import com.bilo.vactive.reminder.domain.ScheduleResult
import com.bilo.vactive.reminder.domain.ScheduledReminder
import com.russhwolf.settings.Settings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Keeps scheduled reminders in [Settings] (one JSON map under [KEY]) so they survive restarts and can be
 * cancelled later. All time maths uses the injected [clock].
 */
class SettingsReminderRepository(
    private val scheduler: ReminderScheduler,
    private val calendar: CalendarGateway,
    private val permissions: NotificationPermissions,
    private val settings: Settings,
    private val clock: Clock,
) : ReminderRepository {
    private val stored = MutableStateFlow(load())
    private val mutex = Mutex() // schedule/cancel are read-modify-write on the persisted map

    override fun observeReminder(classId: String): Flow<ScheduledReminder?> =
        stored.map { it[classId]?.toDomain()?.takeIf { reminder -> reminder.remindAt > clock.now() } }

    override fun isReminderSet(classId: String): Flow<Boolean> = observeReminder(classId).map { it != null }

    override fun availableLeadTimes(request: ReminderRequest): List<LeadTime> =
        LeadTime.entries.filter { request.startsAt - it.duration > clock.now() }

    @Suppress("ReturnCount")
    override suspend fun scheduleReminder(
        request: ReminderRequest,
        leadTime: LeadTime,
    ): ScheduleResult {
        // Strictly in the future: a reminder due exactly now would already be late.
        val remindAt = request.startsAt - leadTime.duration
        if (remindAt <= clock.now()) {
            return ScheduleResult.LeadTimeInPast(nextValid = availableLeadTimes(request).maxByOrNull { it.duration })
        }
        val status = permissions.status()
        if (status != PermissionStatus.Granted) return ScheduleResult.PermissionRequired(status)

        val reminder = ScheduledReminder(request.classId, remindAt, leadTime, request.timeZoneId)
        return mutex.withLock {
            try {
                scheduler.schedule(
                    ReminderNotification(
                        reminderId = request.classId,
                        title = request.title,
                        body = notificationBody(request),
                        fireAt = remindAt,
                    ),
                )
                persist(stored.value + (request.classId to reminder.toStored()))
                ScheduleResult.Scheduled(reminder)
            } catch (e: CancellationException) {
                throw e
            } catch (
                @Suppress("TooGenericExceptionCaught", "SwallowedException") e: Exception,
            ) {
                ScheduleResult.Failed
            }
        }
    }

    override suspend fun cancelReminder(classId: String) {
        mutex.withLock {
            runCatching { scheduler.cancel(classId) }.onFailure { if (it is CancellationException) throw it }
            if (classId in stored.value) persist(stored.value - classId)
        }
    }

    override suspend fun addToCalendar(request: ReminderRequest): CalendarOutcome =
        try {
            calendar.addEvent(request)
        } catch (e: CancellationException) {
            throw e
        } catch (
            @Suppress("TooGenericExceptionCaught", "SwallowedException") e: Exception,
        ) {
            CalendarOutcome.Failed
        }

    private fun notificationBody(request: ReminderRequest): String =
        listOfNotNull(request.startsAtDisplay, request.trainer.takeIf { it.isNotBlank() }, request.clubName)
            .joinToString(" · ")

    private fun persist(map: Map<String, StoredReminder>) {
        settings.putString(KEY, Json.encodeToString(map))
        stored.value = map
    }

    // Reminders that already fired are dropped on load.
    private fun load(): Map<String, StoredReminder> =
        settings
            .getStringOrNull(KEY)
            ?.let { raw ->
                runCatching { Json.decodeFromString<Map<String, StoredReminder>>(raw) }.getOrNull()
            }?.filterValues { it.remindAtEpochMillis > clock.now().toEpochMilliseconds() }
            ?: emptyMap()

    private companion object {
        const val KEY = "reminder.scheduled"
    }
}

@Serializable
private data class StoredReminder(
    val classId: String,
    val remindAtEpochMillis: Long,
    val leadTime: String,
    val timeZoneId: String,
)

private fun ScheduledReminder.toStored() =
    StoredReminder(classId, remindAt.toEpochMilliseconds(), leadTime.name, timeZoneId)

private fun StoredReminder.toDomain() =
    ScheduledReminder(
        classId = classId,
        remindAt = Instant.fromEpochMilliseconds(remindAtEpochMillis),
        leadTime = LeadTime.entries.firstOrNull { it.name == leadTime } ?: LeadTime.Default,
        timeZoneId = timeZoneId,
    )
