package com.leclaude.click2play.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.leclaude.click2play.R
import com.leclaude.click2play.domain.model.ThemeMode
import com.leclaude.click2play.feature.library.LibraryRoute
import com.leclaude.click2play.feature.trim.TrimRoute
import com.leclaude.click2play.feature.trim.TrimViewModel
import com.leclaude.click2play.feature.widgetconfig.WidgetConfigActivity
import com.leclaude.click2play.feature.widgets.WidgetsRoute
import com.leclaude.click2play.ui.components.AboutButton
import com.leclaude.click2play.ui.components.ThemeModeButton
import kotlinx.coroutines.launch

/** Onglets de la barre de navigation inférieure. */
private enum class TopLevel(val route: String, val labelRes: Int, val titleRes: Int, val icon: ImageVector) {
    LIBRARY(Destinations.LIBRARY, R.string.tab_library, R.string.title_library, Icons.Rounded.LibraryMusic),
    WIDGETS(Destinations.WIDGETS, R.string.tab_widgets, R.string.title_widgets, Icons.Rounded.Widgets),
}

/**
 * Graphe de navigation : deux onglets (Sons, Widgets) et l'écran de découpage.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Click2PlayNavHost(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    navController: NavHostController = rememberNavController(),
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    NavHost(navController = navController, startDestination = Destinations.LIBRARY) {
        TopLevel.entries.forEach { tab ->
            composable(tab.route) {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text(stringResource(tab.titleRes)) },
                            actions = {
                                ThemeModeButton(themeMode, onThemeModeChange)
                                AboutButton()
                            },
                        )
                    },
                    bottomBar = {
                        NavigationBar {
                            TopLevel.entries.forEach { item ->
                                NavigationBarItem(
                                    selected = currentRoute == item.route,
                                    onClick = {
                                        navController.navigate(item.route) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(item.icon, contentDescription = null) },
                                    label = { Text(stringResource(item.labelRes)) },
                                )
                            }
                        }
                    },
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                ) { padding ->
                    when (tab) {
                        TopLevel.LIBRARY ->
                            LibraryRoute(
                                snackbarHostState = snackbarHostState,
                                onTrim = { navController.navigate(Destinations.trim(it)) },
                                contentPadding = padding,
                            )

                        TopLevel.WIDGETS ->
                            WidgetsRoute(
                                contentPadding = padding,
                                onEditWidget = { id ->
                                    context.startActivity(WidgetConfigActivity.intent(context, id))
                                },
                            )
                    }
                }
            }
        }
        composable(
            route = Destinations.TRIM,
            arguments = listOf(navArgument(TrimViewModel.ARG_CLIP_ID) { type = NavType.LongType }),
        ) {
            TrimRoute(
                onBack = { navController.popBackStack() },
                onSaved = { newName ->
                    navController.popBackStack()
                    scope.launch {
                        snackbarHostState.showSnackbar(resources.getString(R.string.trim_saved, newName))
                    }
                },
            )
        }
    }
}
