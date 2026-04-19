package com.emergent.stryker.ui.nav

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.emergent.stryker.ui.screens.HomeScreen
import com.emergent.stryker.ui.screens.HistoryScreen
import com.emergent.stryker.ui.screens.LocalToolsScreen
import com.emergent.stryker.ui.screens.ModulesManagerScreen
import com.emergent.stryker.ui.screens.NetworkToolsScreen
import com.emergent.stryker.ui.screens.OsintScreen
import com.emergent.stryker.ui.screens.SettingsScreen

object Routes {
    const val HOME = "home"
    const val OSINT = "osint"
    const val NETWORK = "network"
    const val LOCAL = "local"
    const val MODULES = "modules"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val OSINT_DETAIL = "osint/detail/{scanId}"
    fun osintDetail(scanId: String) = "osint/detail/$scanId"
}

@Composable
fun StrykerNavHost() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = Routes.HOME) {
        composable(Routes.HOME) { HomeScreen(nav) }
        composable(Routes.OSINT) { OsintScreen(nav) }
        composable(Routes.NETWORK) { NetworkToolsScreen(nav) }
        composable(Routes.LOCAL) { LocalToolsScreen(nav) }
        composable(Routes.MODULES) { ModulesManagerScreen(nav) }
        composable(Routes.HISTORY) { HistoryScreen(nav) }
        composable(Routes.SETTINGS) { SettingsScreen(nav) }
        composable(
            Routes.OSINT_DETAIL,
            arguments = listOf(navArgument("scanId") { type = NavType.StringType }),
        ) { entry ->
            val id = entry.arguments?.getString("scanId").orEmpty()
            OsintScreen(nav, preloadScanId = id)
        }
    }
}
