package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.GlassSettingsRepository
import com.example.data.VideoMetadataLoader
import com.example.model.AppThemeMode
import com.example.ui.BrvVideoPlayerScreen
import com.example.ui.theme.LuminaGlassTheme
import com.example.ui.viewmodel.VideoPlayerViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val repository = GlassSettingsRepository(applicationContext)
        val metadataLoader = VideoMetadataLoader(applicationContext)

        setContent {
            val playerViewModel: VideoPlayerViewModel = viewModel(
                factory = VideoPlayerViewModel.Factory(repository, metadataLoader)
            )
            val state by playerViewModel.uiState.collectAsStateWithLifecycle()

            // Dynamically flip status/nav bar icon contrast when switching between dark & pearl themes
            LaunchedEffect(state.themeMode) {
                val style = if (state.themeMode == AppThemeMode.DEEP_OCEAN_AURORA) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            LuminaGlassTheme(themeMode = state.themeMode) {
                BrvVideoPlayerScreen(state = state, viewModel = playerViewModel)
            }
        }
    }
}
