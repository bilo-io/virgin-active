package com.bilo.vactive.auth.domain

/** The signed-in member. */
data class User(
    val id: String,
    val firstName: String,
    val lastName: String,
    val email: String,
    val membershipTier: MembershipTier,
    val homeClub: Club?,
) {
    val fullName: String get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")
}

/** A club reference (id + display name). */
data class Club(
    val id: String,
    val name: String,
)

enum class MembershipTier(
    val apiValue: String,
) {
    ESSENTIAL("essential"),
    PREMIUM("premium"),
    CLUB("club"),

    /** A tier this app version doesn't know yet. */
    UNKNOWN("unknown"),
    ;

    companion object {
        fun fromApi(value: String?): MembershipTier = entries.firstOrNull { it.apiValue == value } ?: UNKNOWN
    }
}
