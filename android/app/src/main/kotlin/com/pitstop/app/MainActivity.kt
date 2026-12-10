package com.pitstop.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pitstop.app.ui.navigation.PitStopApp
import com.pitstop.app.ui.theme.PitStopTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as PitStopApplication).container

        setContent {
            PitStopTheme {
                PitStopApp(container = container)
            }
        }
    }
}
