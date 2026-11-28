package com.bilo.vactive.testing

import com.bilo.vactive.auth.domain.AuthRepository
import com.bilo.vactive.auth.domain.ProfileRepository
import com.bilo.vactive.auth.domain.SessionManager
import com.bilo.vactive.auth.domain.SessionState
import com.bilo.vactive.auth.domain.User
import com.bilo.vactive.booking.domain.BookingRepository
import com.bilo.vactive.booking.domain.BookingResult
import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.home.domain.HomeManifest
import com.bilo.vactive.home.domain.HomeRepository
import com.bilo.vactive.timetable.domain.Timetable
import com.bilo.vactive.timetable.domain.TimetableRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * In-memory repositories for ViewModel tests and screenshot tests. Set the `*Result` fields to script
 * outcomes; calls are recorded for assertions.
 */
class FakeAuthRepository(
    initial: SessionState = SessionState.LoggedOut(),
) : AuthRepository {
    override val sessionState = MutableStateFlow(initial)
    var loginResult: AppResult<User> = AppResult.Success(AuthFixtures.avidUser)
    var refreshResult: AppResult<Unit> = AppResult.Success(Unit)
    val loginCalls = mutableListOf<Pair<String, String>>()

    override suspend fun restoreSession(): SessionState {
        if (sessionState.value == SessionState.Unknown) sessionState.value = SessionState.LoggedOut()
        return sessionState.value
    }

    override suspend fun login(
        username: String,
        password: String,
    ): AppResult<User> {
        loginCalls += username to password
        val result = loginResult
        if (result is AppResult.Success) sessionState.value = SessionState.LoggedIn(result.value)
        return result
    }

    override suspend fun refresh(): AppResult<Unit> = refreshResult

    override suspend fun logout() {
        sessionState.value = SessionState.LoggedOut()
    }
}

class FakeProfileRepository(
    var result: AppResult<User> = AppResult.Success(AuthFixtures.avidUser),
) : ProfileRepository {
    override suspend fun me(): AppResult<User> = result
}

class FakeHomeRepository(
    var result: AppResult<HomeManifest> = AppResult.Success(HomeFixtures.avidRunnerManifest),
) : HomeRepository {
    var calls = 0

    override suspend fun manifest(): AppResult<HomeManifest> {
        calls++
        return result
    }
}

class FakeTimetableRepository(
    var result: AppResult<Timetable> = AppResult.Success(TimetableFixtures.seaPointWeek),
) : TimetableRepository {
    val calls = mutableListOf<Pair<String, LocalDate?>>()

    /** When set, `timetable` suspends until it completes, then returns the result as it was when called. */
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun timetable(
        clubId: String,
        date: LocalDate?,
    ): AppResult<Timetable> {
        calls += clubId to date
        val answer = result
        gate?.await()
        return answer
    }
}

class FakeBookingRepository(
    var bookResult: AppResult<BookingResult> = AppResult.Success(BookingResult.Booked("booking-1", null)),
    var cancelResult: AppResult<Unit> = AppResult.Success(Unit),
) : BookingRepository {
    val bookCalls = mutableListOf<Pair<String, String>>()
    val cancelCalls = mutableListOf<Pair<String, String>>()

    /** When set, `book` and `cancel` suspend until it completes: lets a test tap again mid-request. */
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun book(
        clubId: String,
        classId: String,
    ): AppResult<BookingResult> {
        bookCalls += clubId to classId
        gate?.await()
        return bookResult
    }

    override suspend fun cancel(
        clubId: String,
        classId: String,
    ): AppResult<Unit> {
        cancelCalls += clubId to classId
        gate?.await()
        return cancelResult
    }
}

/** Binds the fakes in place of `dataModules()`, for Koin-based tests. */
fun fakeDataModule(
    auth: FakeAuthRepository = FakeAuthRepository(),
    profile: FakeProfileRepository = FakeProfileRepository(),
    home: FakeHomeRepository = FakeHomeRepository(),
    timetable: FakeTimetableRepository = FakeTimetableRepository(),
    booking: FakeBookingRepository = FakeBookingRepository(),
): Module =
    module {
        single<AuthRepository> { auth }
        single<ProfileRepository> { profile }
        single<HomeRepository> { home }
        single<TimetableRepository> { timetable }
        single<BookingRepository> { booking }
        single { SessionManager(get()) }
    }
