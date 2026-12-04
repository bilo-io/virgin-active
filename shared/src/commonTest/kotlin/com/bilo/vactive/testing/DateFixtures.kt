package com.bilo.vactive.testing

import com.bilo.vactive.core.ui.format.DateNames
import com.bilo.vactive.core.ui.format.VenueDateFormat

/** The English names the app ships in `strings.xml`, so unit tests can format without loading resources. */
object DateFixtures {
    val english =
        DateNames(
            shortWeekdays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
            longWeekdays = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"),
            shortMonths = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"),
            longMonths =
                listOf(
                    "January",
                    "February",
                    "March",
                    "April",
                    "May",
                    "June",
                    "July",
                    "August",
                    "September",
                    "October",
                    "November",
                    "December",
                ),
            am = "AM",
            pm = "PM",
        )

    val format = VenueDateFormat(english)
}
