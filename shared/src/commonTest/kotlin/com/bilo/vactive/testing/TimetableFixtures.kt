package com.bilo.vactive.testing

import com.bilo.vactive.core.network.NetworkJson
import com.bilo.vactive.timetable.data.TimetableResponseDto
import com.bilo.vactive.timetable.data.toDomain
import com.bilo.vactive.timetable.domain.Timetable

/**
 * Real `GET /clubs/{clubId}/classes/timetable` responses captured on 2026-11-28, dates shifted to the week of
 * [Fixtures.NOW] (Mon 11 - Sun 17 May 2026). Classes within a day are **unsorted**, exactly as the API sends them.
 */
object TimetableFixtures {
    /** Sea Point (`+02:00`). Mon 11 as sent: power spin 06:00 (booked), HIIT lab 17:30 (waitlisted), yoga 07:00. */
    const val SEA_POINT_WEEK_JSON: String =
        """
{
  "clubId": "club_sea_point",
  "weekStart": "2026-05-11",
  "weekEnd": "2026-05-17",
  "selectedDate": "2026-05-15",
  "days": [
    {
      "date": "2026-05-11",
      "classes": [
        {
          "classId": "sp-power-spin::2026-05-11",
          "clubId": "club_sea_point",
          "title": "Power Spin",
          "trainer": "Thabo Ndlovu",
          "type": "spin",
          "startsAt": "2026-05-11T06:00:00+02:00",
          "endsAt": "2026-05-11T06:45:00+02:00",
          "timezone": "Africa/Johannesburg",
          "spots": 18,
          "available": 17,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "booked"
        },
        {
          "classId": "sp-hiit-lab::2026-05-11",
          "clubId": "club_sea_point",
          "title": "HIIT Lab",
          "trainer": "Sipho Dlamini",
          "type": "hiit",
          "startsAt": "2026-05-11T17:30:00+02:00",
          "endsAt": "2026-05-11T18:00:00+02:00",
          "timezone": "Africa/Johannesburg",
          "spots": 12,
          "available": 0,
          "waitlistCount": 1,
          "status": "full",
          "userBookingStatus": "waitlisted"
        },
        {
          "classId": "sp-sunrise-yoga::2026-05-11",
          "clubId": "club_sea_point",
          "title": "Sunrise Yoga",
          "trainer": "Lerato Molefe",
          "type": "yoga",
          "startsAt": "2026-05-11T07:00:00+02:00",
          "endsAt": "2026-05-11T08:00:00+02:00",
          "timezone": "Africa/Johannesburg",
          "spots": 20,
          "available": 19,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "booked"
        }
      ]
    },
    {
      "date": "2026-05-12",
      "classes": [
        {
          "classId": "sp-aqua-lanes::2026-05-12",
          "clubId": "club_sea_point",
          "title": "Aqua Lanes",
          "trainer": "Naledi Botha",
          "type": "swimming",
          "startsAt": "2026-05-12T06:30:00+02:00",
          "endsAt": "2026-05-12T07:15:00+02:00",
          "timezone": "Africa/Johannesburg",
          "spots": 25,
          "available": 3,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        },
        {
          "classId": "sp-pilates-core::2026-05-12",
          "clubId": "club_sea_point",
          "title": "Pilates Core",
          "trainer": "Zanele Khumalo",
          "type": "pilates",
          "startsAt": "2026-05-12T08:00:00+02:00",
          "endsAt": "2026-05-12T08:45:00+02:00",
          "timezone": "Africa/Johannesburg",
          "spots": 15,
          "available": 3,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        }
      ]
    },
    {
      "date": "2026-05-13",
      "classes": [
        {
          "classId": "sp-lunchtime-spin::2026-05-13",
          "clubId": "club_sea_point",
          "title": "Lunchtime Spin",
          "trainer": "Thabo Ndlovu",
          "type": "spin",
          "startsAt": "2026-05-13T12:00:00+02:00",
          "endsAt": "2026-05-13T12:45:00+02:00",
          "timezone": "Africa/Johannesburg",
          "spots": 18,
          "available": 2,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        },
        {
          "classId": "sp-evening-flow::2026-05-13",
          "clubId": "club_sea_point",
          "title": "Evening Flow Yoga",
          "trainer": "Lerato Molefe",
          "type": "yoga",
          "startsAt": "2026-05-13T17:00:00+02:00",
          "endsAt": "2026-05-13T18:00:00+02:00",
          "timezone": "Africa/Johannesburg",
          "spots": 20,
          "available": 20,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        }
      ]
    },
    {
      "date": "2026-05-14",
      "classes": [
        {
          "classId": "sp-total-body-hiit::2026-05-14",
          "clubId": "club_sea_point",
          "title": "Total Body HIIT",
          "trainer": "Sipho Dlamini",
          "type": "hiit",
          "startsAt": "2026-05-14T06:00:00+02:00",
          "endsAt": "2026-05-14T06:30:00+02:00",
          "timezone": "Africa/Johannesburg",
          "spots": 12,
          "available": 12,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        },
        {
          "classId": "sp-group-power::2026-05-14",
          "clubId": "club_sea_point",
          "title": "Group Power",
          "trainer": "Andile Mkhize",
          "type": "groupWorkout",
          "startsAt": "2026-05-14T12:00:00+02:00",
          "endsAt": "2026-05-14T12:45:00+02:00",
          "timezone": "Africa/Johannesburg",
          "spots": 20,
          "available": 20,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        }
      ]
    },
    {
      "date": "2026-05-15",
      "classes": [
        {
          "classId": "sp-rpm-spin::2026-05-15",
          "clubId": "club_sea_point",
          "title": "RPM Spin",
          "trainer": "Thabo Ndlovu",
          "type": "spin",
          "startsAt": "2026-05-15T17:30:00+02:00",
          "endsAt": "2026-05-15T18:15:00+02:00",
          "timezone": "Africa/Johannesburg",
          "spots": 18,
          "available": 18,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        },
        {
          "classId": "sp-deep-stretch::2026-05-15",
          "clubId": "club_sea_point",
          "title": "Deep Stretch Yoga",
          "trainer": "Lerato Molefe",
          "type": "yoga",
          "startsAt": "2026-05-15T07:00:00+02:00",
          "endsAt": "2026-05-15T08:00:00+02:00",
          "timezone": "Africa/Johannesburg",
          "spots": 20,
          "available": 0,
          "waitlistCount": 0,
          "status": "full",
          "userBookingStatus": "none"
        }
      ]
    },
    {
      "date": "2026-05-16",
      "classes": [
        {
          "classId": "sp-weekend-warrior::2026-05-16",
          "clubId": "club_sea_point",
          "title": "Weekend Warrior HIIT",
          "trainer": "Sipho Dlamini",
          "type": "hiit",
          "startsAt": "2026-05-16T09:00:00+02:00",
          "endsAt": "2026-05-16T09:30:00+02:00",
          "timezone": "Africa/Johannesburg",
          "spots": 12,
          "available": 0,
          "waitlistCount": 0,
          "status": "full",
          "userBookingStatus": "none"
        },
        {
          "classId": "sp-lane-swim::2026-05-16",
          "clubId": "club_sea_point",
          "title": "Lane Swim",
          "trainer": "Naledi Botha",
          "type": "swimming",
          "startsAt": "2026-05-16T07:00:00+02:00",
          "endsAt": "2026-05-16T08:00:00+02:00",
          "timezone": "Africa/Johannesburg",
          "spots": 25,
          "available": 25,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        }
      ]
    },
    {
      "date": "2026-05-17",
      "classes": [
        {
          "classId": "sp-strength-tone::2026-05-17",
          "clubId": "club_sea_point",
          "title": "Strength & Tone",
          "trainer": "Andile Mkhize",
          "type": "groupWorkout",
          "startsAt": "2026-05-17T08:00:00+02:00",
          "endsAt": "2026-05-17T08:45:00+02:00",
          "timezone": "Africa/Johannesburg",
          "spots": 20,
          "available": 20,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        },
        {
          "classId": "sp-restorative-yoga::2026-05-17",
          "clubId": "club_sea_point",
          "title": "Restorative Yoga",
          "trainer": "Lerato Molefe",
          "type": "yoga",
          "startsAt": "2026-05-17T10:00:00+02:00",
          "endsAt": "2026-05-17T11:00:00+02:00",
          "timezone": "Africa/Johannesburg",
          "spots": 20,
          "available": 20,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        }
      ]
    }
  ]
}
"""

    /** Aldersgate (`+01:00`). */
    const val ALDERSGATE_WEEK_JSON: String =
        """
{
  "clubId": "club_aldersgate",
  "weekStart": "2026-05-11",
  "weekEnd": "2026-05-17",
  "selectedDate": "2026-05-15",
  "days": [
    {
      "date": "2026-05-11",
      "classes": [
        {
          "classId": "ag-vinyasa-flow::2026-05-11",
          "clubId": "club_aldersgate",
          "title": "Vinyasa Flow",
          "trainer": "Emily Hartwell",
          "type": "yoga",
          "startsAt": "2026-05-11T08:00:00+01:00",
          "endsAt": "2026-05-11T09:00:00+01:00",
          "timezone": "Europe/London",
          "spots": 20,
          "available": 2,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        },
        {
          "classId": "ag-morning-spin::2026-05-11",
          "clubId": "club_aldersgate",
          "title": "Morning Spin",
          "trainer": "James Fletcher",
          "type": "spin",
          "startsAt": "2026-05-11T07:00:00+01:00",
          "endsAt": "2026-05-11T07:45:00+01:00",
          "timezone": "Europe/London",
          "spots": 18,
          "available": 18,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        },
        {
          "classId": "ag-express-hiit::2026-05-11",
          "clubId": "club_aldersgate",
          "title": "Express HIIT",
          "trainer": "Marcus Campbell",
          "type": "hiit",
          "startsAt": "2026-05-11T12:30:00+01:00",
          "endsAt": "2026-05-11T13:00:00+01:00",
          "timezone": "Europe/London",
          "spots": 12,
          "available": 12,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        }
      ]
    },
    {
      "date": "2026-05-12",
      "classes": [
        {
          "classId": "ag-lane-swimming::2026-05-12",
          "clubId": "club_aldersgate",
          "title": "Lane Swimming",
          "trainer": "Oliver Brooks",
          "type": "swimming",
          "startsAt": "2026-05-12T06:30:00+01:00",
          "endsAt": "2026-05-12T07:30:00+01:00",
          "timezone": "Europe/London",
          "spots": 25,
          "available": 25,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        },
        {
          "classId": "ag-reformer-pilates::2026-05-12",
          "clubId": "club_aldersgate",
          "title": "Reformer Pilates",
          "trainer": "Charlotte Webb",
          "type": "pilates",
          "startsAt": "2026-05-12T07:00:00+01:00",
          "endsAt": "2026-05-12T07:45:00+01:00",
          "timezone": "Europe/London",
          "spots": 15,
          "available": 2,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        }
      ]
    },
    {
      "date": "2026-05-13",
      "classes": [
        {
          "classId": "ag-spin-burn::2026-05-13",
          "clubId": "club_aldersgate",
          "title": "Spin & Burn",
          "trainer": "James Fletcher",
          "type": "spin",
          "startsAt": "2026-05-13T17:30:00+01:00",
          "endsAt": "2026-05-13T18:15:00+01:00",
          "timezone": "Europe/London",
          "spots": 18,
          "available": 18,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        },
        {
          "classId": "ag-power-yoga::2026-05-13",
          "clubId": "club_aldersgate",
          "title": "Power Yoga",
          "trainer": "Emily Hartwell",
          "type": "yoga",
          "startsAt": "2026-05-13T07:00:00+01:00",
          "endsAt": "2026-05-13T08:00:00+01:00",
          "timezone": "Europe/London",
          "spots": 20,
          "available": 0,
          "waitlistCount": 0,
          "status": "full",
          "userBookingStatus": "none"
        }
      ]
    },
    {
      "date": "2026-05-14",
      "classes": [
        {
          "classId": "ag-full-body-blast::2026-05-14",
          "clubId": "club_aldersgate",
          "title": "Full Body Blast",
          "trainer": "Marcus Campbell",
          "type": "groupWorkout",
          "startsAt": "2026-05-14T07:00:00+01:00",
          "endsAt": "2026-05-14T07:45:00+01:00",
          "timezone": "Europe/London",
          "spots": 20,
          "available": 0,
          "waitlistCount": 0,
          "status": "full",
          "userBookingStatus": "none"
        },
        {
          "classId": "ag-lunchtime-pilates::2026-05-14",
          "clubId": "club_aldersgate",
          "title": "Lunchtime Pilates",
          "trainer": "Charlotte Webb",
          "type": "pilates",
          "startsAt": "2026-05-14T12:00:00+01:00",
          "endsAt": "2026-05-14T12:45:00+01:00",
          "timezone": "Europe/London",
          "spots": 15,
          "available": 15,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        }
      ]
    },
    {
      "date": "2026-05-15",
      "classes": [
        {
          "classId": "ag-hiit-circuit::2026-05-15",
          "clubId": "club_aldersgate",
          "title": "HIIT Circuit",
          "trainer": "Marcus Campbell",
          "type": "hiit",
          "startsAt": "2026-05-15T06:30:00+01:00",
          "endsAt": "2026-05-15T07:00:00+01:00",
          "timezone": "Europe/London",
          "spots": 12,
          "available": 12,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        },
        {
          "classId": "ag-friday-flow::2026-05-15",
          "clubId": "club_aldersgate",
          "title": "Friday Flow",
          "trainer": "Emily Hartwell",
          "type": "yoga",
          "startsAt": "2026-05-15T17:00:00+01:00",
          "endsAt": "2026-05-15T18:00:00+01:00",
          "timezone": "Europe/London",
          "spots": 20,
          "available": 6,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        }
      ]
    },
    {
      "date": "2026-05-16",
      "classes": [
        {
          "classId": "ag-open-water-swim::2026-05-16",
          "clubId": "club_aldersgate",
          "title": "Open Water Swim",
          "trainer": "Oliver Brooks",
          "type": "swimming",
          "startsAt": "2026-05-16T09:00:00+01:00",
          "endsAt": "2026-05-16T10:00:00+01:00",
          "timezone": "Europe/London",
          "spots": 25,
          "available": 25,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        },
        {
          "classId": "ag-endurance-spin::2026-05-16",
          "clubId": "club_aldersgate",
          "title": "Endurance Spin",
          "trainer": "James Fletcher",
          "type": "spin",
          "startsAt": "2026-05-16T08:00:00+01:00",
          "endsAt": "2026-05-16T08:45:00+01:00",
          "timezone": "Europe/London",
          "spots": 18,
          "available": 18,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        }
      ]
    },
    {
      "date": "2026-05-17",
      "classes": [
        {
          "classId": "ag-yoga-restore::2026-05-17",
          "clubId": "club_aldersgate",
          "title": "Yoga Restore",
          "trainer": "Emily Hartwell",
          "type": "yoga",
          "startsAt": "2026-05-17T09:00:00+01:00",
          "endsAt": "2026-05-17T10:00:00+01:00",
          "timezone": "Europe/London",
          "spots": 20,
          "available": 20,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        },
        {
          "classId": "ag-sunday-strength::2026-05-17",
          "clubId": "club_aldersgate",
          "title": "Sunday Strength",
          "trainer": "Marcus Campbell",
          "type": "groupWorkout",
          "startsAt": "2026-05-17T10:00:00+01:00",
          "endsAt": "2026-05-17T10:45:00+01:00",
          "timezone": "Europe/London",
          "spots": 20,
          "available": 20,
          "waitlistCount": 0,
          "status": "available",
          "userBookingStatus": "none"
        }
      ]
    }
  ]
}
"""

    val seaPointWeek: Timetable by lazy { decode(SEA_POINT_WEEK_JSON) }

    val aldersgateWeek: Timetable by lazy { decode(ALDERSGATE_WEEK_JSON) }

    private fun decode(json: String): Timetable = NetworkJson.decodeFromString<TimetableResponseDto>(json).toDomain()
}
