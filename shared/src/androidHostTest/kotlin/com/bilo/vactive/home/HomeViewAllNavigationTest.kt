package com.bilo.vactive.home

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.bilo.vactive.app.MainScreen
import com.bilo.vactive.app.navigation.MainTabRoute
import com.bilo.vactive.core.ui.theme.VActiveTheme
import com.bilo.vactive.screenshots.FakeKoin
import com.bilo.vactive.testing.KoinIsolationRule
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

/** Home's "View all" lands on the Classes tab with that club's id. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
class HomeViewAllNavigationTest {
    @get:Rule(order = 0)
    val koin = KoinIsolationRule()

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    @Test
    fun viewAllOpensClassesTabForThatClub() {
        lateinit var nav: NavHostController
        composeRule.setContent {
            FakeKoin {
                nav = rememberNavController()
                VActiveTheme { MainScreen(onOpenClass = { _, _ -> }, tabNavController = nav) }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("View all").performClick()
        composeRule.waitForIdle()
        val route = nav.currentBackStackEntry!!.toRoute<MainTabRoute.Classes>()
        assertEquals("club_sea_point", route.clubId)
    }
}
