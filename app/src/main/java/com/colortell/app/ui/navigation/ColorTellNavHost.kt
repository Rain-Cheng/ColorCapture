package com.colortell.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import com.colortell.app.feature.library.LibraryScreen
import com.colortell.app.feature.palette.PaletteScreen
import com.colortell.app.feature.picker.PickerScreen
import com.colortell.app.feature.tools.ToolsScreen
import com.colortell.app.ui.icons.CalculateIcon
import com.colortell.app.ui.icons.ColorizeIcon
import com.colortell.app.ui.icons.MenuBookIcon
import com.colortell.app.ui.icons.PaletteIcon

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("picker", "取色", ColorizeIcon),
    Tab("palette", "配色", PaletteIcon),
    Tab("tools", "工具", CalculateIcon),
    Tab("library", "色库", MenuBookIcon),
)

@Composable
fun ColorTellApp() {
    val navController = rememberNavController()
    Scaffold(
        bottomBar = {
            NavigationBar {
                val backStack by navController.currentBackStackEntryAsState()
                val currentRoute = backStack?.destination?.route
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "picker",
            modifier = Modifier.padding(padding),
        ) {
            composable("picker") { PickerScreen() }
            composable("palette") { PaletteScreen() }
            composable("tools") { ToolsScreen() }
            composable("library") { LibraryScreen() }
        }
    }
}
