package com.bilo.vactive.screenshots

import androidx.compose.runtime.Composable
import com.bilo.vactive.auth.domain.SessionState
import com.bilo.vactive.booking.presentation.bookingPresentationModule
import com.bilo.vactive.home.presentation.homePresentationModule
import com.bilo.vactive.reminder.domain.NotificationPermissions
import com.bilo.vactive.reminder.domain.ReminderRepository
import com.bilo.vactive.reminder.domain.ReminderRequest
import com.bilo.vactive.reminder.presentation.ReminderViewModel
import com.bilo.vactive.testing.AuthFixtures
import com.bilo.vactive.testing.FakeAuthRepository
import com.bilo.vactive.testing.FakeBookingRepository
import com.bilo.vactive.testing.FakeNotificationPermissions
import com.bilo.vactive.testing.FakeReminderRepository
import com.bilo.vactive.testing.FakeTimetableRepository
import com.bilo.vactive.testing.FixedClock
import com.bilo.vactive.testing.fakeDataModule
import com.bilo.vactive.timetable.presentation.timetablePresentationModule
import org.koin.compose.KoinApplication
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import kotlin.time.Clock

/**
 * An isolated Koin context for tests that compose whole routes: fake repositories, the avid runner signed in,
 * and a fixed clock. Real time and the network never come into play.
 */
@Composable
fun FakeKoin(
    timetable: FakeTimetableRepository = FakeTimetableRepository(),
    booking: FakeBookingRepository = FakeBookingRepository(),
    reminders: FakeReminderRepository = FakeReminderRepository(),
    content: @Composable () -> Unit,
) {
    KoinApplication(
        application = {
            modules(
                fakeDataModule(
                    auth = FakeAuthRepository(SessionState.LoggedIn(AuthFixtures.avidUser)),
                    timetable = timetable,
                    booking = booking,
                ),
                module {
                    single<Clock> { FixedClock() }
                    single<ReminderRepository> { reminders }
                    single<NotificationPermissions> { FakeNotificationPermissions() }
                    viewModel { (request: ReminderRequest) -> ReminderViewModel(request, get(), get()) }
                },
                timetablePresentationModule,
                bookingPresentationModule,
                homePresentationModule,
            )
        },
        content = content,
    )
}
