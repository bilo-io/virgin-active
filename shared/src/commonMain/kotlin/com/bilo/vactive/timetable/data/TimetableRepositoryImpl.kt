package com.bilo.vactive.timetable.data

import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.domain.map
import com.bilo.vactive.core.network.apiCall
import com.bilo.vactive.timetable.domain.Timetable
import com.bilo.vactive.timetable.domain.TimetableRepository
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.http.appendPathSegments
import kotlinx.datetime.LocalDate

class TimetableRepositoryImpl(
    private val client: HttpClient,
) : TimetableRepository {
    override suspend fun timetable(
        clubId: String,
        date: LocalDate?,
    ): AppResult<Timetable> =
        apiCall<TimetableResponseDto> {
            client.get {
                url {
                    appendPathSegments("clubs", clubId, "classes", "timetable")
                    if (date != null) parameters.append("date", date.toString())
                }
            }
        }.map { it.toDomain() }
}
