package com.bilo.vactive.android.e2e.robots

import com.bilo.vactive.android.e2e.E2eRule
import com.bilo.vactive.android.e2e.TestUser

/** Launches the app, signs in as [user] through the login form and waits for Home. */
fun E2eRule.launchSignedIn(user: TestUser): HomeRobot {
    launch()
    LoginRobot(this).signIn(user)
    return HomeRobot(this).awaitLoaded()
}
