package com.mymangalite.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mymangalite.ui.library.CategoriesScreen
import com.mymangalite.ui.library.LibraryScreen
import com.mymangalite.ui.settings.SettingsScreen
import com.mymangalite.ui.theme.LocalAccent

private enum class Tab(val route: String, val label:String, val icon: ImageVector) {
    Library("library", "Biblioteca", Icons.Default.Home),
    Categories("categories", "Categorías", Icons.AutoMirrored.Filled.List),
    Recent("recent", "Recientes", Icons.Default.DateRange),
    Browse("browse", "Explorar", Icons.Default.Search),
    Settings("settings", "Ajustes", Icons.Default.Settings),
}
@Composable
fun AppNavigation(){
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = current == tab.route,
                        onClick = {
                            nav.navigate(tab.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        colors = LocalAccent.current?.let {
                            NavigationBarItemDefaults.colors(
                                selectedIconColor = it,
                                unselectedIconColor = it,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurface,
                            )
                        } ?: NavigationBarItemDefaults.colors(),
                        label = {
                            Text(
                                tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap =  false
                            )
                        },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Tab.Library.route,
            modifier = Modifier.padding(padding),
        ){
            Tab.entries.forEach { tab ->
                composable(tab.route) {
                    when (tab) {
                        Tab.Library -> LibraryScreen()
                        Tab.Categories -> CategoriesScreen()
                        Tab.Settings -> SettingsScreen()
                        // Las demás se irán cambiando por su pantalla real en cada fase.
                        else -> ProximamenteScreen(tab.label)
                    }
                }
            }
        }
    }
}
