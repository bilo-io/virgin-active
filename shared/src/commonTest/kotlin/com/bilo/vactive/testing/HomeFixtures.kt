package com.bilo.vactive.testing

import com.bilo.vactive.core.network.NetworkJson
import com.bilo.vactive.home.data.ManifestResponseDto
import com.bilo.vactive.home.data.toDomain
import com.bilo.vactive.home.domain.HomeManifest

/**
 * Real `GET /home/manifest` responses captured from the mock on 2026-11-28, with dates shifted to the
 * week of [Fixtures.NOW] (Mon 11 - Sun 17 May 2026; London in BST, so `+01:00`).
 */
object HomeFixtures {
    /** `avid.runner` (premium, Sea Point): 8 blocks incl. rewards, 3 goals, bookings in the carousel, experimental. */
    const val AVID_RUNNER_MANIFEST_JSON: String =
        """
{
  "blocks": [
    {
      "type": "greeting",
      "title": "Good morning, Avid"
    },
    {
      "type": "hero",
      "title": "Crush your goals this week",
      "subtitle": "You've attended 3 classes — 1 more to hit your weekly target."
    },
    {
      "type": "myClub",
      "name": "Virgin Active Sea Point",
      "addressLine": "96 Beach Rd, Sea Point, Cape Town, 8005",
      "openingHoursToday": "05:00 – 22:00",
      "phoneNumber": "+27 21 439 1240"
    },
    {
      "type": "classCarousel",
      "title": "Your week",
      "viewAllAction": {
        "type": "openTimetable",
        "clubId": "club_sea_point"
      },
      "items": [
        {
          "id": "sp-power-spin::2026-05-11",
          "title": "Power Spin",
          "subtitle": "Thabo Ndlovu",
          "imageRef": "spin",
          "badge": "Booked",
          "startsAt": "2026-05-11T06:00:00+02:00",
          "actionLabel": "View",
          "actionRef": {
            "type": "openClass",
            "clubId": "club_sea_point",
            "classId": "sp-power-spin::2026-05-11"
          }
        },
        {
          "id": "sp-sunrise-yoga::2026-05-11",
          "title": "Sunrise Yoga",
          "subtitle": "Lerato Molefe",
          "imageRef": "yoga",
          "badge": "Booked",
          "startsAt": "2026-05-11T07:00:00+02:00",
          "actionLabel": "View",
          "actionRef": {
            "type": "openClass",
            "clubId": "club_sea_point",
            "classId": "sp-sunrise-yoga::2026-05-11"
          }
        },
        {
          "id": "sp-hiit-lab::2026-05-11",
          "title": "HIIT Lab",
          "subtitle": "Sipho Dlamini",
          "imageRef": "hiit",
          "badge": "Waitlisted",
          "startsAt": "2026-05-11T17:30:00+02:00",
          "actionLabel": "View",
          "actionRef": {
            "type": "openClass",
            "clubId": "club_sea_point",
            "classId": "sp-hiit-lab::2026-05-11"
          }
        },
        {
          "id": "sp-strength-tone::2026-05-17",
          "title": "Strength & Tone",
          "subtitle": "Andile Mkhize",
          "imageRef": "groupWorkout",
          "startsAt": "2026-05-17T08:00:00+02:00",
          "actionLabel": "View",
          "actionRef": {
            "type": "openClass",
            "clubId": "club_sea_point",
            "classId": "sp-strength-tone::2026-05-17"
          }
        },
        {
          "id": "sp-restorative-yoga::2026-05-17",
          "title": "Restorative Yoga",
          "subtitle": "Lerato Molefe",
          "imageRef": "yoga",
          "startsAt": "2026-05-17T10:00:00+02:00",
          "actionLabel": "View",
          "actionRef": {
            "type": "openClass",
            "clubId": "club_sea_point",
            "classId": "sp-restorative-yoga::2026-05-17"
          }
        }
      ]
    },
    {
      "type": "myRewards",
      "title": "Your rewards",
      "items": [
        {
          "id": "reward_001",
          "title": "Free smoothie at the juice bar",
          "subtitle": "Show this at any Virgin Active café",
          "imageRef": "reward_smoothie",
          "badge": "Expires Sunday"
        },
        {
          "id": "reward_002",
          "title": "20% off retail at any club",
          "subtitle": "Valid on apparel and accessories",
          "imageRef": "reward_retail"
        },
        {
          "id": "reward_003",
          "title": "Bring a friend free this month",
          "subtitle": "One guest pass, any location",
          "imageRef": "reward_guest",
          "badge": "Limited time"
        }
      ]
    },
    {
      "type": "myGoals",
      "title": "Your goals",
      "items": [
        {
          "id": "goal_001",
          "title": "Attend 4 classes per week",
          "subtitle": "3 of 4 this week",
          "imageRef": "goal_classes"
        },
        {
          "id": "goal_002",
          "title": "Complete 10 spin classes this month",
          "subtitle": "7 of 10 completed",
          "imageRef": "goal_spin"
        },
        {
          "id": "goal_003",
          "title": "Try a new class type",
          "subtitle": "You haven't tried Pilates yet!",
          "imageRef": "goal_explore"
        }
      ]
    },
    {
      "type": "promotion",
      "title": "Summer Shape-Up Challenge",
      "subtitle": "Join 12 classes in 4 weeks and earn bonus rewards. Starts 1 June.",
      "imageRef": "promo_summer_challenge"
    },
    {
      "type": "experimental",
      "payload": {
        "kind": "futureFeature",
        "title": "Coming soon",
        "data": {
          "foo": "bar"
        }
      }
    }
  ]
}
"""

    /** `competitive.swimmer` (essential, Aldersgate): 6 blocks, promotion before the carousel, a bare goal. */
    const val COMPETITIVE_SWIMMER_MANIFEST_JSON: String =
        """
{
  "blocks": [
    {
      "type": "greeting",
      "title": "Welcome, Competitive"
    },
    {
      "type": "hero",
      "title": "Your fitness journey starts here",
      "subtitle": "Explore classes at your club and book your first session."
    },
    {
      "type": "myClub",
      "name": "Virgin Active Aldersgate",
      "addressLine": "1 Aldersgate St, Barbican, London EC1A 4JQ",
      "openingHoursToday": "06:30 – 22:00",
      "phoneNumber": "+44 20 7600 5130"
    },
    {
      "type": "promotion",
      "title": "Welcome to Virgin Active",
      "subtitle": "Your first month bonus — attend 3 classes and unlock a free guest pass.",
      "imageRef": "promo_welcome_bonus"
    },
    {
      "type": "classCarousel",
      "title": "Your week",
      "viewAllAction": {
        "type": "openTimetable",
        "clubId": "club_aldersgate"
      },
      "items": [
        {
          "id": "ag-yoga-restore::2026-05-17",
          "title": "Yoga Restore",
          "subtitle": "Emily Hartwell",
          "imageRef": "yoga",
          "startsAt": "2026-05-17T09:00:00+01:00",
          "actionLabel": "View",
          "actionRef": {
            "type": "openClass",
            "clubId": "club_aldersgate",
            "classId": "ag-yoga-restore::2026-05-17"
          }
        },
        {
          "id": "ag-sunday-strength::2026-05-17",
          "title": "Sunday Strength",
          "subtitle": "Marcus Campbell",
          "imageRef": "groupWorkout",
          "startsAt": "2026-05-17T10:00:00+01:00",
          "actionLabel": "View",
          "actionRef": {
            "type": "openClass",
            "clubId": "club_aldersgate",
            "classId": "ag-sunday-strength::2026-05-17"
          }
        }
      ]
    },
    {
      "type": "myGoals",
      "title": "Your goals",
      "items": [
        {
          "id": "goal_get_started",
          "title": "Set your first goal"
        }
      ]
    },
    {
      "type": "experimental",
      "payload": {
        "kind": "futureFeature",
        "title": "Coming soon",
        "data": {
          "foo": "bar"
        }
      }
    }
  ]
}
"""

    val avidRunnerManifest: HomeManifest by lazy { decode(AVID_RUNNER_MANIFEST_JSON) }

    val competitiveSwimmerManifest: HomeManifest by lazy { decode(COMPETITIVE_SWIMMER_MANIFEST_JSON) }

    private fun decode(json: String): HomeManifest = NetworkJson.decodeFromString<ManifestResponseDto>(json).toDomain()
}
