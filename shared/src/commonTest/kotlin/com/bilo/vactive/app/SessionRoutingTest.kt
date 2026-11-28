package com.bilo.vactive.app

import com.bilo.vactive.app.navigation.AppRoute
import com.bilo.vactive.auth.domain.SessionState
import com.bilo.vactive.testing.AuthFixtures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SessionRoutingTest {
    private val loggedIn = SessionState.LoggedIn(AuthFixtures.avidUser)

    @Test
    fun unknownNeverMoves() {
        AppArea.entries.forEach { assertNull(SessionState.Unknown.redirectFrom(it)) }
    }

    @Test
    fun loggedOutGoesToLoginFromSplashAndAuthenticated() {
        assertEquals(AppRoute.Login, SessionState.LoggedOut().redirectFrom(AppArea.Splash))
        assertEquals(AppRoute.Login, SessionState.LoggedOut().redirectFrom(AppArea.Authenticated))
        assertNull(SessionState.LoggedOut().redirectFrom(AppArea.Login))
    }

    @Test
    fun expiredWhileSignedInGoesBackToLogin() {
        assertEquals(AppRoute.Login, SessionState.LoggedOut(expired = true).redirectFrom(AppArea.Authenticated))
    }

    @Test
    fun loggedInGoesToMainUnlessAlreadyInside() {
        assertEquals(AppRoute.Main, loggedIn.redirectFrom(AppArea.Splash))
        assertEquals(AppRoute.Main, loggedIn.redirectFrom(AppArea.Login))
        assertNull(loggedIn.redirectFrom(AppArea.Authenticated))
    }
}
