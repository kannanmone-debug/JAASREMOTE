package com.example.jaasremote.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.jaasremote.ui.screens.apps.AppLibraryScreen
import com.example.jaasremote.ui.screens.customize.RemoteCustomizationScreen
import com.example.jaasremote.ui.screens.customize.RemoteLayoutEditorScreen
import com.example.jaasremote.ui.screens.remote.RemoteHostScreen
import com.example.jaasremote.ui.screens.settings.SettingsScreen
import com.example.jaasremote.ui.screens.setup.TvSetupScreen
import com.example.jaasremote.ui.screens.studio.InputStudioSettingsScreen

object JaasRoutes {
    const val ROUTE_REMOTE = "remote"
    const val ROUTE_SETUP = "setup"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_APPS = "apps"
    const val ROUTE_CUSTOMIZE = "customize"
    const val ROUTE_LAYOUT_EDITOR = "layout_editor"
    const val ROUTE_INPUT_STUDIO = "input_studio"
}

@Composable
fun JaasNavGraph() {
    val navController = rememberNavController()

    // Always launch directly into the Remote screen so UI renders instantaneously
    // before any network/reconnect operation runs.
    NavHost(
        navController = navController,
        startDestination = JaasRoutes.ROUTE_REMOTE,
    ) {
        composable(JaasRoutes.ROUTE_REMOTE) {
            RemoteHostScreen(
                onOpenSetup = { navController.navigate(JaasRoutes.ROUTE_SETUP) },
                onOpenSettings = { navController.navigate(JaasRoutes.ROUTE_SETTINGS) },
                onOpenApps = { navController.navigate(JaasRoutes.ROUTE_APPS) },
                onOpenLayoutEditor = { navController.navigate(JaasRoutes.ROUTE_LAYOUT_EDITOR) },
                onOpenCustomize = { navController.navigate(JaasRoutes.ROUTE_CUSTOMIZE) },
                onOpenInputStudio = { navController.navigate(JaasRoutes.ROUTE_INPUT_STUDIO) },
            )
        }
        composable(JaasRoutes.ROUTE_SETUP) {
            TvSetupScreen(
                onBack = { navController.popBackStack() },
                onDeviceSaved = {
                    navController.popBackStack(JaasRoutes.ROUTE_REMOTE, inclusive = false)
                },
            )
        }
        composable(JaasRoutes.ROUTE_SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenSetup = { navController.navigate(JaasRoutes.ROUTE_SETUP) },
                onOpenCustomize = { navController.navigate(JaasRoutes.ROUTE_CUSTOMIZE) },
                onOpenInputStudio = { navController.navigate(JaasRoutes.ROUTE_INPUT_STUDIO) },
            )
        }
        composable(JaasRoutes.ROUTE_APPS) {
            AppLibraryScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable(JaasRoutes.ROUTE_CUSTOMIZE) {
            RemoteCustomizationScreen(
                onBack = { navController.popBackStack() },
                onOpenLayoutEditor = { navController.navigate(JaasRoutes.ROUTE_LAYOUT_EDITOR) },
            )
        }
        composable(JaasRoutes.ROUTE_LAYOUT_EDITOR) {
            RemoteLayoutEditorScreen(
                onDone = { navController.popBackStack() },
            )
        }
        composable(JaasRoutes.ROUTE_INPUT_STUDIO) {
            InputStudioSettingsScreen(
                onBack = { navController.popBackStack() },
            )
        }
    }
}
