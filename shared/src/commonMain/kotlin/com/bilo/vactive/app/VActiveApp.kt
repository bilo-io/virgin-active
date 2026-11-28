package com.bilo.vactive.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.bilo.vactive.app.navigation.AppRoute
import com.bilo.vactive.auth.LoginScreen
import com.bilo.vactive.booking.presentation.ClassDetailsRoute
import com.bilo.vactive.core.ui.theme.VActiveTheme

/** Root composable shared by Android (`MainActivity`) and iOS (`MainViewController`). */
@Composable
fun VActiveApp(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: AppRoute = AppRoute.Login,
) {
    VActiveTheme {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = modifier,
        ) {
            composable<AppRoute.Login> {
                LoginScreen(
                    onSignedIn = {
                        navController.navigate(AppRoute.Main) {
                            popUpTo<AppRoute.Login> { inclusive = true }
                        }
                    },
                )
            }
            composable<AppRoute.Main> {
                MainScreen(
                    onOpenClass = { clubId, classId ->
                        navController.navigate(AppRoute.ClassDetails(clubId = clubId, classId = classId))
                    },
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
