package com.bilo.vactive.home.data

import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.domain.map
import com.bilo.vactive.core.network.apiCall
import com.bilo.vactive.home.domain.HomeManifest
import com.bilo.vactive.home.domain.HomeRepository
import io.ktor.client.HttpClient
import io.ktor.client.request.get

class HomeRepositoryImpl(
    private val client: HttpClient,
) : HomeRepository {
    override suspend fun manifest(): AppResult<HomeManifest> =
        apiCall<ManifestResponseDto> { client.get("home/manifest") }.map { it.toDomain() }
}
