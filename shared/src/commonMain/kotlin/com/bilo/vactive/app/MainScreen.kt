package com.bilo.vactive.app

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.bilo.vactive.app.navigation.MainTabRoute
import com.bilo.vactive.home.presentation.HomeRoute
import com.bilo.vactive.resources.Res
import com.bilo.vactive.resources.app_name
import com.bilo.vactive.resources.ic_classes
import com.bilo.vactive.resources.ic_home
import com.bilo.vactive.resources.ic_more_vert
import com.bilo.vactive.resources.menu_more
import com.bilo.vactive.resources.menu_sign_out
import com.bilo.vactive.resources.tab_classes
import com.bilo.vactive.resources.tab_home
import com.bilo.vactive.timetable.presentation.TimetableRoute
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private enum class MainTab(
    val route: MainTabRoute,
    val label: StringResource,
    val icon: DrawableResource,
) {
    Home(MainTabRoute.Home, Res.string.tab_home, Res.drawable.ic_home),
    Classes(MainTabRoute.Classes(), Res.string.tab_classes, Res.drawable.ic_classes),
}

/**
 * The tabbed shell: a nested NavHost for Home and Classes under a bottom navigation bar. When [onLogout] is
 * set, a slim top bar offers "Sign out" in an overflow menu.
 */
@Composable
fun MainScreen(
    onOpenClass: (clubId: String, classId: String) -> Unit,
    modifier: Modifier = Modifier,
    tabNavController: NavHostController = rememberNavController(),
    onLogout: (() -> Unit)? = null,
) {
    val backStackEntry by tabNavController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination

    Scaffold(
        modifier = modifier,
        topBar = { if (onLogout != null) MainTopBar(onLogout) },
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { tab ->
                    val selected = destination?.hierarchy?.any { it.hasRoute(tab.route::class) } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            tabNavController.navigate(tab.route) {
                                popUpTo(tabNavController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                        label = { Text(stringResource(tab.label)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = tabNavController,
            startDestination = MainTabRoute.Home,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable<MainTabRoute.Home> {
                HomeRoute(
                    onOpenClass = onOpenClass,
                    // "View all" opens the Classes tab on that club, with the bottom-bar navigation options.
                    onOpenTimetable = { clubId ->
                        tabNavController.navigate(MainTabRoute.Classes(clubId)) {
                            popUpTo(tabNavController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            // Not restored: a saved Classes entry would bring back its old clubId.
                            restoreState = false
                        }
                    },
                )
            }
            composable<MainTabRoute.Classes> { entry ->
                TimetableRoute(clubId = entry.toRoute<MainTabRoute.Classes>().clubId, onOpenClass = onOpenClass)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainTopBar(onLogout: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    TopAppBar(
        title = { Text(stringResource(Res.string.app_name), color = MaterialTheme.colorScheme.primary) },
        actions = {
            IconButton(onClick = { menuOpen = true }) {
                Icon(
                    painterResource(Res.drawable.ic_more_vert),
                    contentDescription = stringResource(Res.string.menu_more),
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.menu_sign_out)) },
                    onClick = {
                        menuOpen = false
                        onLogout()
                    },
                )
            }
        },
    )
}
