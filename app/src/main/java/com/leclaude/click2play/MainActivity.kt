package com.leclaude.click2play

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.leclaude.click2play.ui.NotificationPermissionEffect
import com.leclaude.click2play.ui.navigation.Click2PlayNavHost
import com.leclaude.click2play.ui.theme.Click2PlayTheme
import dagger.hilt.android.AndroidEntryPoint

/** Activité principale : bibliothèque audio et liste des widgets. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Click2PlayTheme {
                NotificationPermissionEffect()
                Click2PlayNavHost()
            }
        }
    }
}
