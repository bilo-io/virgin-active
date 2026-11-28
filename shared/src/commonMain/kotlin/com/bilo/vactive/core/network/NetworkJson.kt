package com.bilo.vactive.core.network

import kotlinx.serialization.json.Json

/**
 * The one [Json] the app decodes API responses with. Defensive on purpose (docs/2-API.md says the docs drift):
 * unknown keys are ignored, absent optionals use defaults, and an invalid value for a field with a default
 * (e.g. `null` for a non-null field) falls back to that default instead of failing the whole response.
 */
val NetworkJson: Json =
    Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
        encodeDefaults = true
    }
