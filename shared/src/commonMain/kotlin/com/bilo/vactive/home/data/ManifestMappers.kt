package com.bilo.vactive.home.data

import com.bilo.vactive.core.domain.VenueDateTime
import com.bilo.vactive.home.domain.HomeAction
import com.bilo.vactive.home.domain.HomeBlock
import com.bilo.vactive.home.domain.HomeManifest
import com.bilo.vactive.home.domain.Tile

fun ManifestResponseDto.toDomain(): HomeManifest = HomeManifest(blocks.mapNotNull { it.toDomain() })

/** `null` for blocks the UI should skip (experimental, unknown). */
fun ManifestBlockDto.toDomain(): HomeBlock? =
    when (this) {
        is ManifestBlockDto.Greeting -> {
            HomeBlock.Greeting(title)
        }

        is ManifestBlockDto.Hero -> {
            HomeBlock.Hero(title, subtitle)
        }

        is ManifestBlockDto.MyClub -> {
            HomeBlock.MyClub(name, addressLine, openingHoursToday, phoneNumber)
        }

        is ManifestBlockDto.ClassCarousel -> {
            HomeBlock.ClassCarousel(title, viewAllAction?.toDomain(), items.map { it.toDomain() })
        }

        is ManifestBlockDto.MyRewards -> {
            HomeBlock.Rewards(title, items.map { it.toDomain() })
        }

        is ManifestBlockDto.MyGoals -> {
            HomeBlock.Goals(title, items.map { it.toDomain() })
        }

        is ManifestBlockDto.Promotion -> {
            HomeBlock.Promotion(title, subtitle, imageRef)
        }

        is ManifestBlockDto.Experimental, is ManifestBlockDto.Unknown -> {
            null
        }
    }

fun TileItemDto.toDomain(): Tile =
    Tile(
        id = id,
        title = title,
        subtitle = subtitle,
        imageRef = imageRef,
        badge = badge,
        startsAt = VenueDateTime.parseOrNull(startsAt),
        actionLabel = actionLabel,
        action = actionRef?.toDomain(),
    )

fun ActionRefDto.toDomain(): HomeAction? =
    when (this) {
        is ActionRefDto.OpenClass -> HomeAction.OpenClass(clubId, classId)
        is ActionRefDto.OpenTimetable -> HomeAction.OpenTimetable(clubId)
        is ActionRefDto.Unknown -> null
    }
