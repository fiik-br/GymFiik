package com.gymfiik.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.gymfiik.app.ui.components.GymFiikBackground
import com.gymfiik.app.ui.navigation.AppNavHost
import com.gymfiik.app.ui.theme.AccentOptions
import com.gymfiik.app.ui.theme.GymFiikTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as GymFiikApplication).container
        setContent {
            val accentArgb by container.settingsRepository.accentArgb
                .collectAsState(initial = AccentOptions.CYAN.argb)
            GymFiikTheme(accentColor = AccentOptions.resolve(accentArgb).color) {
                GymFiikBackground {
                    AppNavHost()
                }
            }
        }
    }
}
