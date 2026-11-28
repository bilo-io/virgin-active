package com.bilo.vactive.timetable.data

import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.testing.AuthFixtures
import com.bilo.vactive.testing.TestApi
import com.bilo.vactive.testing.TimetableFixtures
import com.bilo.vactive.testing.respondError
import com.bilo.vactive.testing.respondJson
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TimetableRepositoryTest {
    @Test
    fun `requests the club's week with the date and returns it sorted`() =
        runTest {
            val api =
                TestApi { request ->
                    when {
                        request.url.encodedPath == "/auth/login" -> {
                            respondJson(AuthFixtures.loginJson())
                        }

                        request.url.parameters["date"] == "2099-01-01" -> {
                            respondError(
                                HttpStatusCode.BadRequest,
                                "DateOutOfRange",
                            )
                        }

                        else -> {
                            respondJson(TimetableFixtures.SEA_POINT_WEEK_JSON)
                        }
                    }
                }
            api.loginAvid()
            val result = api.timetableRepository.timetable("club_sea_point", LocalDate(2026, 5, 15))
            assertEquals(TimetableFixtures.seaPointWeek, (result as AppResult.Success).value)
            val request = api.requestsTo("/clubs/club_sea_point/classes/timetable").single()
            assertEquals("2026-05-15", request.url.parameters["date"])

            api.timetableRepository.timetable("club_sea_point")
            assertNull(
                api
                    .requestsTo("/clubs/club_sea_point/classes/timetable")
                    .last()
                    .url.parameters["date"],
            )

            assertEquals(
                AppResult.Failure(DomainError.DateOutOfRange),
                api.timetableRepository.timetable("club_sea_point", LocalDate(2099, 1, 1)),
            )
        }
}
