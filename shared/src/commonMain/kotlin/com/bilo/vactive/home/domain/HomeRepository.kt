package com.bilo.vactive.home.domain

import com.bilo.vactive.core.domain.AppResult

interface HomeRepository {
    /** `GET /home/manifest`, with unknown and experimental blocks removed. */
    suspend fun manifest(): AppResult<HomeManifest>
}
