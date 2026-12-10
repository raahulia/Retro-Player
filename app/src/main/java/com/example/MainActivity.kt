package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.model.ThemeModeOption
import com.example.ui.RetroAppRoot
import com.example.ui.RetroMainViewModel
import com.example.ui.RetroViewModelFactory
import com.example.ui.theme.RetroPlayerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as RetroPlayerApplication).container

        setContent {
            val viewModel: RetroMainViewModel = viewModel(
                factory = RetroViewModelFactory(appContainer),
            )
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val darkTheme = when (prefs.themeMode) {
                ThemeModeOption.WARM_IVORY -> false
                ThemeModeOption.DARK_CHASSIS -> true
                ThemeModeOption.SYSTEM -> isSystemInDarkTheme()
            }

            RetroPlayerTheme(darkTheme = darkTheme) {
                RetroAppRoot(viewModel = viewModel)
            }
        }
    }
}
