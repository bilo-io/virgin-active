package com.bilo.vactive.home.data

import com.bilo.vactive.core.network.LenientListSerializer
import com.bilo.vactive.core.network.TypeDiscriminatedSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/** `GET /home/manifest`. Block order and presence vary per user. */
@Serializable
data class ManifestResponseDto(
    @Serializable(with = LenientListSerializer::class)
    val blocks: List<ManifestBlockDto> = emptyList(),
)

/** One home block, keyed on `type`. Unseen types decode to [Unknown] instead of failing the manifest. */
@Serializable(with = ManifestBlockSerializer::class)
sealed interface ManifestBlockDto {
    @Serializable
    data class Greeting(
        val title: String,
    ) : ManifestBlockDto

    @Serializable
    data class Hero(
        val title: String,
        val subtitle: String? = null,
    ) : ManifestBlockDto

    @Serializable
    data class MyClub(
        val name: String,
        val addressLine: String? = null,
        val openingHoursToday: String? = null,
        val phoneNumber: String? = null,
    ) : ManifestBlockDto

    @Serializable
    data class ClassCarousel(
        val title: String? = null,
        val viewAllAction: ActionRefDto? = null,
        @Serializable(with = LenientListSerializer::class)
        val items: List<TileItemDto> = emptyList(),
    ) : ManifestBlockDto

    @Serializable
    data class MyRewards(
        val title: String? = null,
        @Serializable(with = LenientListSerializer::class)
        val items: List<TileItemDto> = emptyList(),
    ) : ManifestBlockDto

    @Serializable
    data class MyGoals(
        val title: String? = null,
        @Serializable(with = LenientListSerializer::class)
        val items: List<TileItemDto> = emptyList(),
    ) : ManifestBlockDto

    @Serializable
    data class Promotion(
        val title: String,
        val subtitle: String? = null,
        val imageRef: String? = null,
    ) : ManifestBlockDto

    /** Always sent by the mock with an arbitrary `payload`; the app ignores it. */
    @Serializable
    data class Experimental(
        val payload: JsonObject? = null,
    ) : ManifestBlockDto

    /** A block type this app version doesn't know, or a known one we couldn't decode. Skipped by the UI. */
    data class Unknown(
        val type: String?,
        val raw: JsonElement,
    ) : ManifestBlockDto
}

object ManifestBlockSerializer : TypeDiscriminatedSerializer<ManifestBlockDto>(
    serialName = "ManifestBlock",
    subtypes =
        mapOf(
            "greeting" to ManifestBlockDto.Greeting.serializer(),
            "hero" to ManifestBlockDto.Hero.serializer(),
            "myClub" to ManifestBlockDto.MyClub.serializer(),
            "classCarousel" to ManifestBlockDto.ClassCarousel.serializer(),
            "myRewards" to ManifestBlockDto.MyRewards.serializer(),
            "myGoals" to ManifestBlockDto.MyGoals.serializer(),
            "promotion" to ManifestBlockDto.Promotion.serializer(),
            "experimental" to ManifestBlockDto.Experimental.serializer(),
        ),
) {
    override fun unknown(
        type: String?,
        raw: JsonElement,
    ): ManifestBlockDto = ManifestBlockDto.Unknown(type, raw)
}

/** A carousel, reward or goal tile. Only `id` is guaranteed (user 2's goal has just `id` and `title`). */
@Serializable
data class TileItemDto(
    val id: String,
    val title: String = "",
    val subtitle: String? = null,
    val imageRef: String? = null,
    val badge: String? = null,
    val startsAt: String? = null,
    val actionLabel: String? = null,
    val actionRef: ActionRefDto? = null,
)

/** Where a tile or "view all" navigates, keyed on `type`. */
@Serializable(with = ActionRefSerializer::class)
sealed interface ActionRefDto {
    @Serializable
    data class OpenClass(
        val clubId: String,
        val classId: String,
    ) : ActionRefDto

    @Serializable
    data class OpenTimetable(
        val clubId: String,
    ) : ActionRefDto

    data class Unknown(
        val type: String?,
        val raw: JsonElement,
    ) : ActionRefDto
}

object ActionRefSerializer : TypeDiscriminatedSerializer<ActionRefDto>(
    serialName = "ActionRef",
    subtypes =
        mapOf(
            "openClass" to ActionRefDto.OpenClass.serializer(),
            "openTimetable" to ActionRefDto.OpenTimetable.serializer(),
        ),
) {
    override fun unknown(
        type: String?,
        raw: JsonElement,
    ): ActionRefDto = ActionRefDto.Unknown(type, raw)
}
