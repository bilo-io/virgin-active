package com.bilo.vactive.testing

import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Shared test fixtures. Conventions (see CLAUDE.md, "Testing"):
 * - Tests never touch the network or `Clock.System`; inject [FixedClock] and fake data.
 * - Fake data mirrors real API responses (docs/2-API.md). Put it in a `<feature>Fixtures` object in this
 *   package, e.g. `HomeFixtures.avidRunnerManifest`, so unit and screenshot tests share it.
 */
object Fixtures {
    /** Friday 15 May 2026, 05:00 UTC (07:00 in Cape Town): the week shown in the mock-up. */
    val NOW: Instant = Instant.parse("2026-05-15T05:00:00Z")
}

/** A [Clock] that always returns [now]. Advance it by assigning a new value. */
class FixedClock(
    var now: Instant = Fixtures.NOW,
) : Clock {
    override fun now(): Instant = now
}
