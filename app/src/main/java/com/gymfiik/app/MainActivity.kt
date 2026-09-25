package com.gymfiik.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.gymfiik.app.ui.components.GymFiikBackground
import com.gymfiik.app.ui.navigation.AppNavHost
import com.gymfiik.app.ui.theme.GymFiikTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GymFiikTheme {
                GymFiikBackground {
                    AppNavHost()
                }
            }
        }
    }
}
