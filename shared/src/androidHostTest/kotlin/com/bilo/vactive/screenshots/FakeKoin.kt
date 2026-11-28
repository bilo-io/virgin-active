package com.bilo.vactive.screenshots

import androidx.compose.runtime.Composable
import com.bilo.vactive.auth.domain.SessionState
import com.bilo.vactive.home.presentation.homePresentationModule
import com.bilo.vactive.testing.AuthFixtures
import com.bilo.vactive.testing.FakeAuthRepository
import com.bilo.vactive.testing.FakeTimetableRepository
import com.bilo.vactive.testing.FixedClock
import com.bilo.vactive.testing.fakeDataModule
import com.bilo.vactive.timetable.presentation.timetablePresentationModule
import org.koin.compose.KoinApplication
import org.koin.dsl.module
import kotlin.time.Clock

/**
 * An isolated Koin context for tests that compose whole routes: fake repositories, the avid runner signed in,
 * and a fixed clock. Real time and the network never come into play.
 */
@Composable
fun FakeKoin(
    timetable: FakeTimetableRepository = FakeTimetableRepository(),
    content: @Composable () -> Unit,
) {
    KoinApplication(
        application = {
            modules(
                fakeDataModule(
                    auth = FakeAuthRepository(SessionState.LoggedIn(AuthFixtures.avidUser)),
                    timetable = timetable,
                ),
                module { single<Clock> { FixedClock() } },
                timetablePresentationModule,
                homePresentationModule,
            )
        },
        content = content,
    )
}
