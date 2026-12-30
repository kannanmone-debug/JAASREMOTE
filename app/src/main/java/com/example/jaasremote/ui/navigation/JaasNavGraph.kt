package com.example.jaasremote.ui.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.jaasremote.ui.screens.apps.AppLibraryScreen
import com.example.jaasremote.ui.screens.customize.RemoteCustomizationScreen
import com.example.jaasremote.ui.screens.customize.RemoteLayoutEditorScreen
import com.example.jaasremote.ui.screens.remote.RemoteHostScreen
import com.example.jaasremote.ui.screens.settings.BluetoothRemoteSettingsScreen
import com.example.jaasremote.ui.screens.settings.ControlsAndHapticsSettingsScreen
import com.example.jaasremote.ui.screens.settings.SettingsDestination
import com.example.jaasremote.ui.screens.settings.SettingsScreen
import com.example.jaasremote.ui.screens.settings.ThemesAndBackgroundSettingsScreen
import com.example.jaasremote.ui.screens.settings.TvConnectionSettingsScreen
import com.example.jaasremote.ui.screens.setup.TvSetupScreen
import com.example.jaasremote.ui.screens.studio.InputStudioSettingsScreen

object JaasRoutes {
    const val ROUTE_REMOTE = "remote"
    const val ROUTE_SETUP = "setup"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_SETTINGS_TV = "settings/tv_connection"
    const val ROUTE_SETTINGS_BT = "settings/bluetooth_remote"
    const val ROUTE_SETTINGS_THEMES = "settings/themes_background"
    const val ROUTE_SETTINGS_CONTROLS = "settings/controls_haptics"
    const val ROUTE_APPS = "apps"
    const val ROUTE_CUSTOMIZE = "customize"
    const val ROUTE_LAYOUT_EDITOR = "layout_editor"
    const val ROUTE_INPUT_STUDIO = "input_studio"

    const val KEY_OPEN_EDIT_MODE = "open_edit_mode"
}

@Composable
fun JaasNavGraph(
    openTarget: String? = null,
    onOpenTargetConsumed: () -> Unit = {},
    onRouteChanged: (String?) -> Unit = {},
) {
    val navController = rememberNavController()

    LaunchedEffect(openTarget) {
        if (openTarget == "apps") {
            navController.navigate(JaasRoutes.ROUTE_APPS) { launchSingleTop = true }
            onOpenTargetConsumed()
        } else if (openTarget == "keyboard") {
            navController.popBackStack(JaasRoutes.ROUTE_REMOTE, inclusive = false)
        }
    }

    DisposableEffect(navController, onRouteChanged) {
        val listener = NavController.OnDestinationChangedListener { _, destination, _ ->
            onRouteChanged(destination.route)
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose {
            navController.removeOnDestinationChangedListener(listener)
        }
    }

    NavHost(
        navController = navController,
        startDestination = JaasRoutes.ROUTE_REMOTE,
        enterTransition = {
            slideInHorizontally(
                animationSpec = tween(280, easing = FastOutSlowInEasing),
                initialOffsetX = { (it * 0.12f).toInt() },
            ) + fadeIn(tween(260)) + scaleIn(
                animationSpec = tween(280, easing = FastOutSlowInEasing),
                initialScale = 0.97f,
            )
        },
        exitTransition = {
            fadeOut(tween(220)) + scaleOut(
                animationSpec = tween(260, easing = FastOutSlowInEasing),
                targetScale = 0.96f,
            )
        },
        popEnterTransition = {
            fadeIn(tween(240)) + scaleIn(
                animationSpec = tween(260, easing = FastOutSlowInEasing),
                initialScale = 0.96f,
            )
        },
        popExitTransition = {
            slideOutHorizontally(
                animationSpec = tween(240, easing = FastOutSlowInEasing),
                targetOffsetX = { (it * 0.12f).toInt() },
            ) + fadeOut(tween(220))
        },
    ) {
        composable(JaasRoutes.ROUTE_REMOTE) { entry ->
            val openEditRequested by entry.savedStateHandle
                .getStateFlow(JaasRoutes.KEY_OPEN_EDIT_MODE, false)
                .collectAsStateWithLifecycle()

            RemoteHostScreen(
                openKeyboardRequested = openTarget == "keyboard",
                onOpenKeyboardConsumed = onOpenTargetConsumed,
                openEditModeRequested = openEditRequested,
                onOpenEditModeConsumed = {
                    entry.savedStateHandle[JaasRoutes.KEY_OPEN_EDIT_MODE] = false
                },
                onOpenSetup = { navController.navigate(JaasRoutes.ROUTE_SETUP) },
                onOpenSettings = { navController.navigate(JaasRoutes.ROUTE_SETTINGS) },
                onOpenBluetoothSettings = {
                    navController.navigate(SettingsDestination.BLUETOOTH_REMOTE.route) { launchSingleTop = true }
                },
                onOpenThemes = {
                    navController.navigate(SettingsDestination.THEMES_BACKGROUND.route) { launchSingleTop = true }
                },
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
                onOpenTvConnection = { navController.navigate(SettingsDestination.TV_CONNECTION.route) },
                onOpenBluetoothRemote = { navController.navigate(SettingsDestination.BLUETOOTH_REMOTE.route) },
                onOpenThemesBackground = { navController.navigate(SettingsDestination.THEMES_BACKGROUND.route) },
                onOpenControlsHaptics = { navController.navigate(SettingsDestination.CONTROLS_HAPTICS.route) },
                onOpenEditRemoteLayout = {
                    navController.getBackStackEntry(JaasRoutes.ROUTE_REMOTE)
                        .savedStateHandle[JaasRoutes.KEY_OPEN_EDIT_MODE] = true
                    navController.popBackStack(JaasRoutes.ROUTE_REMOTE, inclusive = false)
                },
                onOpenInputStudio = { navController.navigate(JaasRoutes.ROUTE_INPUT_STUDIO) },
            )
        }
        composable(JaasRoutes.ROUTE_SETTINGS_TV) {
            TvConnectionSettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenSetup = { navController.navigate(JaasRoutes.ROUTE_SETUP) },
            )
        }
        composable(JaasRoutes.ROUTE_SETTINGS_BT) {
            BluetoothRemoteSettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenTvConnection = { navController.navigate(SettingsDestination.TV_CONNECTION.route) },
            )
        }
        composable(JaasRoutes.ROUTE_SETTINGS_THEMES) {
            ThemesAndBackgroundSettingsScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable(JaasRoutes.ROUTE_SETTINGS_CONTROLS) {
            ControlsAndHapticsSettingsScreen(
                onBack = { navController.popBackStack() },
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
