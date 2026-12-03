package com.bilo.vactive.android.e2e.robots

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.bilo.vactive.android.e2e.E2eRule
import com.bilo.vactive.android.e2e.TestUser
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

/**
 * A class row as the timetable shows it, read back from the semantics tree. Dates are relative to now, so
 * journeys pick their classes from this rather than from fixed ids.
 */
data class TimetableRow(
    val classId: String,
    val texts: List<String>,
    val enabled: Boolean,
    /** Venue wall-clock start in the club's zone, parsed from the "6:00 AM – 6:45 AM" label. */
    val startsAt: ZonedDateTime,
) {
    val date: LocalDate get() = startsAt.toLocalDate()

    /** "12 spots" → 12; `null` for full, booked, waitlisted or cancelled rows. */
    val spotsLeft: Int? get() =
        texts.firstNotNullOfOrNull {
            SPOTS
                .matchEntire(it)
                ?.groupValues
                ?.get(1)
                ?.toInt()
        }

    val isFull: Boolean get() = texts.any { it == FULL_JOIN_WAITLIST }

    val isPast: Boolean get() = texts.any { it == PAST_DESCRIPTION }

    fun startsWithin(window: Duration): Boolean = Duration.between(ZonedDateTime.now(), startsAt) < window

    /** Starts far enough ahead that it can't start while a journey books and cancels it. */
    val isComfortablyAhead: Boolean get() = !startsWithin(MIN_NOTICE)

    companion object {
        private val SPOTS = Regex("""(\d+) spots?""")
        private val MIN_NOTICE: Duration = Duration.ofMinutes(10)
        const val FULL_JOIN_WAITLIST = "Full · Join waitlist"
        const val PAST_DESCRIPTION = "Class has already started"
    }
}

/** The Classes tab (F5): day chips, the week list, and opening a class. */
class TimetableRobot(
    private val e2e: E2eRule,
    private val user: TestUser,
) {
    private val rule get() = e2e.compose

    /**
     * Monday to Sunday of the week the mock is serving, read from the day chips on screen. The mock decides what
     * "this week" is, so near Monday midnight the device clock can disagree; the clock is only the fallback.
     */
    val week: List<LocalDate>
        get() {
            val shown =
                rule.nodes(hasTestTagPrefix(CHIP_PREFIX)).mapNotNull { node ->
                    node.testTag?.removePrefix(CHIP_PREFIX)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                }
            val anyDay = shown.minOrNull() ?: today
            val monday = anyDay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            return (0L..6L).map(monday::plusDays)
        }

    val today: LocalDate get() = LocalDate.now(user.clubZone)

    fun awaitLoaded() =
        apply {
            rule.waitFor(hasTestTag(LIST))
            rule.await("timetable rows") {
                rule.nodes(isRow).isNotEmpty() || rule.nodes(hasTestTag(EMPTY)).isNotEmpty()
            }
        }

    fun assertClubHeader() = apply { rule.waitFor(hasText(user.clubName, substring = true)) }

    fun selectDay(date: LocalDate) = selectChip("$CHIP_PREFIX$date") { row -> row.date == date }

    fun selectAll() = selectChip("${CHIP_PREFIX}all") { true }

    /** The rows composed right now (the list is lazy: only what is on screen, plus a little). */
    fun visibleRows(): List<TimetableRow> =
        rule.nodes(isRow).mapNotNull { node ->
            val classId = node.testTag?.removePrefix(ROW_PREFIX) ?: return@mapNotNull null
            val start = node.texts.firstNotNullOfOrNull { START.find(it) } ?: return@mapNotNull null
            TimetableRow(
                classId = classId,
                texts = node.texts,
                enabled = node.isEnabled,
                startsAt = startsAt(classId, start),
            )
        }

    /** Walks the day chips from [from] to Sunday and returns the first row matching [predicate], left selected. */
    fun findRow(
        from: LocalDate = today,
        predicate: (TimetableRow) -> Boolean,
    ): TimetableRow? =
        week.filter { it >= from }.firstNotNullOfOrNull { day ->
            selectDay(day)
            visibleRows().firstOrNull(predicate)
        }

    /** Every row in the club's week, collected day by day. */
    fun allRows(): List<TimetableRow> = week.flatMap { day -> selectDay(day).visibleRows() }

    fun scrollToRow(classId: String) =
        apply { rule.onNodeWithTag(LIST).performScrollToNode(hasTestTag("$ROW_PREFIX$classId")) }

    fun open(row: TimetableRow) =
        apply {
            scrollToRow(row.classId)
            rule.onNodeWithTag("$ROW_PREFIX${row.classId}").performClick()
        }

    fun row(classId: String): TimetableRow? = visibleRows().firstOrNull { it.classId == classId }

    private fun selectChip(
        tag: String,
        rowsMatch: (TimetableRow) -> Boolean,
    ) = apply {
        awaitLoaded()
        // The chip row is a LazyRow wider than the screen: bring the chip into composition first.
        rule
            .onNode(hasScrollAction() and hasAnyDescendant(hasTestTagPrefix(CHIP_PREFIX)))
            .performScrollToNode(hasTestTag(tag))
        rule.onNodeWithTag(tag).performClick()
        rule.await("rows for $tag") {
            val rows = visibleRows()
            rule.nodes(hasTestTag(tag) and isChosen).isNotEmpty() &&
                (rule.nodes(hasTestTag(EMPTY)).isNotEmpty() || (rows.isNotEmpty() && rows.all(rowsMatch)))
        }
    }

    private fun startsAt(
        classId: String,
        start: MatchResult,
    ): ZonedDateTime {
        val (hour, minute, meridiem) = start.destructured
        val hour24 = hour.toInt() % HOURS_ON_CLOCK + if (meridiem == "PM") HOURS_ON_CLOCK else 0
        // classId is "{definitionId}::{yyyy-MM-dd}" (docs/2-API.md §5).
        val date = LocalDate.parse(classId.substringAfterLast("::"))
        return ZonedDateTime.of(date, LocalTime.of(hour24, minute.toInt()), user.clubZone)
    }

    private companion object {
        const val LIST = "timetable_list"
        const val EMPTY = "empty"
        const val ROW_PREFIX = "class_"
        const val CHIP_PREFIX = "chip_"
        const val HOURS_ON_CLOCK = 12

        fun hasTestTagPrefix(prefix: String) =
            SemanticsMatcher("testTag starts with $prefix") {
                it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true
            }

        val isRow =
            SemanticsMatcher("timetable row") {
                val tag = it.config.getOrNull(SemanticsProperties.TestTag)
                tag != null && tag.startsWith(ROW_PREFIX) && "::" in tag
            }
        val isChosen =
            SemanticsMatcher("selected") {
                it.config.getOrNull(SemanticsProperties.Selected) == true ||
                    it.config.getOrNull(SemanticsProperties.ToggleableState) == ToggleableState.On
            }
        val START = Regex("""^(\d{1,2}):(\d{2}) (AM|PM)""")
    }
}
