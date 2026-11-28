package com.bilo.vactive.app

import com.bilo.vactive.app.navigation.AppRoute
import com.bilo.vactive.auth.domain.SessionState

/** Which part of the app the NavHost is showing, for session routing. */
enum class AppArea { Splash, Login, Authenticated }

/**
 * The route to switch to (clearing the back stack) when the session is [this] and the app is in [area],
 * or `null` to stay. `Unknown` never moves the user: the splash shows until the stored session is read.
 */
fun SessionState.redirectFrom(area: AppArea): AppRoute? =
    when (this) {
        SessionState.Unknown -> null
        is SessionState.LoggedOut -> if (area == AppArea.Login) null else AppRoute.Login
        is SessionState.LoggedIn -> if (area == AppArea.Authenticated) null else AppRoute.Main
    }
