package com.example

import android.graphics.Color
import android.os.Bundle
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
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.jaasremote.data.repository.TvRepository
import com.example.jaasremote.domain.model.AppThemeMode
import com.example.jaasremote.ui.navigation.JaasNavGraph
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.JaasRemoteTheme
import com.example.ui.theme.LightBackground
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var tvRepository: TvRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            // Wait for the initial DataStore emission (<10ms) before drawing NavHost
            // to completely avoid flashing between dark and light during startup.
            val settings by tvRepository.settings.collectAsStateWithLifecycle(initialValue = null)
            val systemDark = isSystemInDarkTheme()
            val loadedSettings = settings

            if (loadedSettings == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (systemDark) AmoledBlack else LightBackground),
                )
            } else {
                val isDark = when (loadedSettings.themeMode) {
                    AppThemeMode.SYSTEM -> systemDark
                    AppThemeMode.LIGHT -> false
                    AppThemeMode.DARK -> true
                }

                DisposableEffect(isDark) {
                    enableEdgeToEdge(
                        statusBarStyle = if (isDark) {
                            SystemBarStyle.dark(Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                        },
                        navigationBarStyle = if (isDark) {
                            SystemBarStyle.dark(Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                        },
                    )
                    onDispose {}
                }

                JaasRemoteTheme(themeMode = loadedSettings.themeMode) {
                    JaasNavGraph()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::tvRepository.isInitialized) {
            tvRepository.onAppResumed()
        }
    }

    override fun onStop() {
        super.onStop()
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
