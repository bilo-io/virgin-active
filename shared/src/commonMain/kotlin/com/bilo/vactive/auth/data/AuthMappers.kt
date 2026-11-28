package com.bilo.vactive.auth.data

import com.bilo.vactive.auth.domain.Club
import com.bilo.vactive.auth.domain.MembershipTier
import com.bilo.vactive.auth.domain.User

fun UserProfileDto.toDomain(): User =
    User(
        id = id,
        firstName = firstName,
        lastName = lastName,
        email = email,
        membershipTier = MembershipTier.fromApi(membershipTier),
        homeClub = homeClub?.toDomain(),
    )

fun ClubSummaryDto.toDomain(): Club = Club(id = id, name = name)
