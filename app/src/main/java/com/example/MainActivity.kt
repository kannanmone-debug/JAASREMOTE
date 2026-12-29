package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.jaasremote.data.repository.CustomizationRepository
import com.example.jaasremote.data.repository.TvRepository
import com.example.jaasremote.domain.connection.HardwareVolumeKeyHandler
import com.example.jaasremote.domain.model.AppSettings
import com.example.jaasremote.domain.model.AppThemeMode
import com.example.jaasremote.ui.navigation.JaasNavGraph
import com.example.jaasremote.ui.navigation.JaasRoutes
import com.example.jaasremote.widget.JaasWidgetHelper
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.JaasRemoteTheme
import com.example.ui.theme.LightBackground
import com.example.ui.theme.resolveEffectiveRemoteDark
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var tvRepository: TvRepository

    @Inject
    lateinit var customizationRepository: CustomizationRepository

    @Volatile
    private var latestSettings: AppSettings? = null

    private val isOnRemoteRouteState = mutableStateOf(true)

    @Volatile
    private var isAppForeground: Boolean = false

    private val pendingOpenTarget = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingOpenTarget.value = intent?.getStringExtra(JaasWidgetHelper.EXTRA_OPEN_TARGET)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            // Wait for the initial DataStore emission (<10ms) before drawing NavHost
            // to completely avoid flashing between dark and light during startup.
            val settings by tvRepository.settings.collectAsStateWithLifecycle(initialValue = null)
            val activeProfile by customizationRepository.activeProfileFlow.collectAsStateWithLifecycle(initialValue = null)
            latestSettings = settings
            val systemDark = isSystemInDarkTheme()
            val loadedSettings = settings

            if (loadedSettings == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (systemDark) AmoledBlack else LightBackground),
                )
            } else {
                val effectiveBarDark = resolveEffectiveRemoteDark(
                    surfaceTheme = loadedSettings.remoteSurfaceTheme,
                    customBackground = loadedSettings.customBackground,
                )

                DisposableEffect(effectiveBarDark) {
                    enableEdgeToEdge(
                        statusBarStyle = if (effectiveBarDark) {
                            SystemBarStyle.dark(Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                        },
                        navigationBarStyle = if (effectiveBarDark) {
                            SystemBarStyle.dark(Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                        },
                    )
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    controller.isAppearanceLightStatusBars = !effectiveBarDark
                    controller.isAppearanceLightNavigationBars = !effectiveBarDark
                    onDispose {}
                }

                JaasRemoteTheme(
                    themeMode = loadedSettings.themeMode,
                    surfaceTheme = loadedSettings.remoteSurfaceTheme,
                    customBackground = loadedSettings.customBackground,
                    accentColorHex = activeProfile?.customization?.accentColorHex,
                ) {
                    val target by pendingOpenTarget
                    JaasNavGraph(
                        openTarget = target,
                        onOpenTargetConsumed = { pendingOpenTarget.value = null },
                        onRouteChanged = { route ->
                            isOnRemoteRouteState.value = route == JaasRoutes.ROUTE_REMOTE
                        },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(JaasWidgetHelper.EXTRA_OPEN_TARGET)?.let {
            pendingOpenTarget.value = it
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val currentSettings = latestSettings
        if (currentSettings != null && ::tvRepository.isInitialized) {
            val isTvConnected = tvRepository.connectionState.value.isConnected ||
                tvRepository.bluetoothState.value.isConnected
            val shouldConsume = HardwareVolumeKeyHandler.shouldConsumeEvent(
                keyCode = event.keyCode,
                action = event.action,
                usePhoneVolumeKeys = currentSettings.usePhoneVolumeKeys,
                isAppForeground = isAppForeground,
                isOnRemoteScreen = isOnRemoteRouteState.value,
                isTvConnected = isTvConnected,
            )
            if (shouldConsume) {
                val command = HardwareVolumeKeyHandler.resolveCommand(
                    keyCode = event.keyCode,
                    action = event.action,
                    usePhoneVolumeKeys = currentSettings.usePhoneVolumeKeys,
                    isAppForeground = isAppForeground,
                    isOnRemoteScreen = isOnRemoteRouteState.value,
                    isTvConnected = isTvConnected,
                )
                if (command != null) {
                    if (currentSettings.vibrationEnabled) {
                        window?.decorView?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                    val preferredTransport = currentSettings.preferredTransport
                    lifecycleScope.launch {
                        tvRepository.sendRoutedVolumeCommand(command, preferredTransport)
                    }
                }
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onResume() {
        super.onResume()
        isAppForeground = true
        if (::tvRepository.isInitialized) {
            tvRepository.onAppResumed()
        }
    }

    override fun onPause() {
        isAppForeground = false
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        isAppForeground = false
        if (!isChangingConfigurations && ::tvRepository.isInitialized) {
            tvRepository.onAppStopped()
        }
    }

    override fun onDestroy() {
        if (!isChangingConfigurations && ::tvRepository.isInitialized) {
            tvRepository.onAppDestroyed()
        }
        super.onDestroy()
    }
}
