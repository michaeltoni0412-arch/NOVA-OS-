package com.novaos.desktop

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import com.novaos.desktop.system.NovaPreferences
import com.novaos.desktop.ui.NovaDesktopScreen
import com.novaos.desktop.ui.NovaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferences = NovaPreferences(this)
        setContent {
            var settings by remember { mutableStateOf(preferences.loadSettings()) }
            LaunchedEffect(settings.darkMode) {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !settings.darkMode
                    isAppearanceLightNavigationBars = !settings.darkMode
                }
            }
            NovaTheme(darkMode = settings.darkMode, accentIndex = settings.accentIndex) {
                NovaDesktopScreen(
                    settings = settings,
                    preferences = preferences,
                    onUpdateSettings = { updated ->
                        settings = updated
                        preferences.saveSettings(updated)
                    },
                )
            }
        }
    }
}