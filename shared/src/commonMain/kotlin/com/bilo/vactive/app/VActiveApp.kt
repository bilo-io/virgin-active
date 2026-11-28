package com.bilo.vactive.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.bilo.vactive.app.navigation.AppRoute
import com.bilo.vactive.auth.domain.SessionManager
import com.bilo.vactive.auth.presentation.LoginRoute
import com.bilo.vactive.booking.presentation.ClassDetailsRoute
import com.bilo.vactive.core.ui.theme.VActiveTheme
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * Root composable shared by Android (`MainActivity`) and iOS (`MainViewController`).
 *
 * Session routing: the app starts on [AppRoute.Splash] and reads the stored session once. From then on
 * [SessionManager.state] decides the screen (see [redirectFrom]): `LoggedOut` shows Login (with an "expired"
 * notice when the server ended the session), `LoggedIn` shows Main. Each switch clears the back stack, so
 * Back from Main leaves the app instead of returning to Login.
 */
@Composable
fun VActiveApp(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    sessionManager: SessionManager = koinInject(),
) {
    val session by sessionManager.state.collectAsStateWithLifecycle()
    val entry by navController.currentBackStackEntryAsState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(sessionManager) { sessionManager.restore() }
    LaunchedEffect(session, entry) {
        val destination = entry?.destination ?: return@LaunchedEffect
        val area =
            when {
                destination.hasRoute<AppRoute.Splash>() -> AppArea.Splash
                destination.hasRoute<AppRoute.Login>() -> AppArea.Login
                else -> AppArea.Authenticated
            }
        session.redirectFrom(area)?.let { target ->
            navController.navigate(target) { popUpTo(navController.graph.id) { inclusive = true } }
        }
    }

    VActiveTheme {
        NavHost(
            navController = navController,
            startDestination = AppRoute.Splash,
            modifier = modifier,
        ) {
            composable<AppRoute.Splash> { SplashScreen() }
            composable<AppRoute.Login> { LoginRoute() }
            composable<AppRoute.Main> {
                MainScreen(
                    onOpenClass = { clubId, classId ->
                        navController.navigate(AppRoute.ClassDetails(clubId = clubId, classId = classId))
                    },
                    onLogout = { scope.launch { sessionManager.logout() } },
                )
            }
            composable<AppRoute.ClassDetails> { entry ->
                val route = entry.toRoute<AppRoute.ClassDetails>()
                ClassDetailsRoute(
                    clubId = route.clubId,
                    classId = route.classId,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
