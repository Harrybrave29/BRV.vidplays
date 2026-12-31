package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GlassQuality
import com.example.model.PlayerTab
import com.example.model.VideoPlayerUiState
import com.example.ui.components.FloatingGlassDock
import com.example.ui.components.GlassRenderContext
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.PlayerTab
import com.example.ui.components.ProvideGlassRenderContext
import com.example.ui.components.RootBoundsHolder
import com.example.ui.components.SavePresetDialog
import com.example.ui.components.SettingsTab
import com.example.ui.components.ThemeBackdropCanvas
import com.example.ui.components.VideosTab
import com.example.ui.components.rememberAuroraPhaseState
import com.example.ui.components.rememberThemeBackdropBuffers
import com.example.ui.theme.LocalLuminaPalette
import com.example.ui.viewmodel.VideoPlayerViewModel

@Composable
fun BrvVideoPlayerScreen(
    state: VideoPlayerUiState,
    viewModel: VideoPlayerViewModel
) {
    val palette = LocalLuminaPalette.current
    val context = LocalContext.current
    val phaseState = rememberAuroraPhaseState(state.config.clampedMotionSpeed)
    val backdropBuffers = rememberThemeBackdropBuffers(state.themeMode, state.config.clampedBlurRadius)
    val rootBounds = remember { RootBoundsHolder() }

    // Zero-permission Android Photo Picker restricted to videos only (Play Policy compliant)
    val pickVideosLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importVideos(uris)
        }
    }

    val openVideoPicker: () -> Unit = {
        pickVideosLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }

    // Back gesture exits fullscreen -> collapses dock -> returns to Videos tab
    BackHandler(
        enabled = state.isFullscreenPlayer || state.isDockExpanded || state.activeTab != PlayerTab.VIDEOS
    ) {
        when {
            state.isFullscreenPlayer -> viewModel.exitFullscreenPlayer()
            state.isDockExpanded -> viewModel.setDockExpanded(false)
            else -> viewModel.selectTab(PlayerTab.VIDEOS)
        }
    }

    val copyJsonToClipboard: () -> Unit = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("BRV Glass Config", state.config.toFormattedJson()))
        viewModel.notifyJsonCopied()
    }

    val renderContext = GlassRenderContext(
        themeMode = state.themeMode,
        config = state.config,
        effectiveQuality = state.effectiveQuality,
        phaseState = phaseState,
        causticsEnabled = state.isCausticsEnabled,
        specularSweepEnabled = state.isSpecularSweepEnabled,
        backdropGlowBoosted = state.isBackdropGlowBoosted,
        rootBounds = rootBounds,
        blurredBackdrop = backdropBuffers.blurred,
        sharpBackdrop = backdropBuffers.sharp
    )

    ProvideGlassRenderContext(renderContext) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { intSize ->
                    rootBounds.size = Size(intSize.width.toFloat(), intSize.height.toFloat())
                }
        ) {
            ThemeBackdropCanvas(
                themeMode = state.themeMode,
                phaseState = phaseState,
                glowBoost = state.isBackdropGlowBoosted
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header & Tabs (hidden while fullscreen video playback is active)
                AnimatedVisibility(visible = !state.isFullscreenPlayer) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    palette.accentPrimary.copy(alpha = 0.35f),
                                                    palette.accentTertiary.copy(alpha = 0.38f)
                                                )
                                            )
                                        )
                                        .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = if (palette.isDark) Color.White else palette.textPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = state.themeMode.displayLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }

                            LiquidGlassSurface(
                                shape = RoundedCornerShape(50),
                                cornerRadius = 50.dp,
                                tintAlphaScale = 0.85f
                            ) {
                                Text(
                                    text = if (state.config.quality == GlassQuality.AUTO) {
                                        "AUTO · ${state.effectiveQuality.shortLabel}"
                                    } else {
                                        state.config.quality.shortLabel
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentPrimary,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // Segmented Liquid Glass Navigation Tabs: Videos / Player / Settings
                        LiquidGlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp)
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(20.dp),
                            cornerRadius = 20.dp,
                            tintAlphaScale = 0.85f
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                PlayerTab.entries.forEach { tab ->
                                    val isSelected = state.activeTab == tab
                                    val icon = when (tab) {
                                        PlayerTab.VIDEOS -> Icons.Rounded.VideoLibrary
                                        PlayerTab.PLAYER -> Icons.Rounded.Videocam
                                        PlayerTab.SETTINGS -> Icons.Rounded.Settings
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(
                                                if (isSelected) {
                                                    Brush.horizontalGradient(
                                                        listOf(
                                                            palette.accentPrimary.copy(alpha = 0.24f),
                                                            palette.accentSecondary.copy(alpha = 0.20f)
                                                        )
                                                    )
                                                } else {
                                                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                                }
                                            )
                                            .then(
                                                if (isSelected) {
                                                    Modifier.border(
                                                        1.dp,
                                                        palette.accentPrimary.copy(alpha = 0.55f),
                                                        RoundedCornerShape(16.dp)
                                                    )
                                                } else Modifier
                                            )
                                            .testTag("tab_${tab.name.lowercase()}")
                                            .clickable { viewModel.selectTab(tab) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = if (isSelected) palette.accentPrimary else palette.textSecondary,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                                ),
                                                color = if (isSelected) palette.textPrimary else palette.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }

                // Main scrollable content area
                val scrollState = rememberScrollState()
                val bottomClearance = when {
                    state.isFullscreenPlayer -> 24.dp
                    state.isDockExpanded -> 396.dp
                    else -> 118.dp
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val stiffness = (Spring.StiffnessMediumLow * state.config.clampedMotionSpeed)
                        .coerceIn(140f, 600f)
                    AnimatedContent(
                        targetState = state.activeTab,
                        transitionSpec = {
                            fadeIn(spring(stiffness = stiffness)) togetherWith
                                fadeOut(spring(stiffness = stiffness))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .padding(
                                PaddingValues(
                                    start = if (state.isFullscreenPlayer) 8.dp else 16.dp,
                                    end = if (state.isFullscreenPlayer) 8.dp else 16.dp,
                                    top = if (state.isFullscreenPlayer) 8.dp else 2.dp,
                                    bottom = bottomClearance
                                )
                            ),
                        label = "brv_tab_content"
                    ) { tab ->
                        when (tab) {
                            PlayerTab.VIDEOS -> VideosTab(
                                state = state,
                                onAddVideosClick = openVideoPicker,
                                onPlayVideo = viewModel::selectAndPlayVideo,
                                onRemoveVideo = viewModel::removeVideo,
                                onSearchQueryChange = viewModel::updateSearchQuery
                            )
                            PlayerTab.PLAYER -> PlayerTab(
                                state = state,
                                onAddVideosClick = openVideoPicker,
                                onSelectVideo = viewModel::selectAndPlayVideo,
                                onPreviousVideo = viewModel::playPreviousVideo,
                                onNextVideo = viewModel::playNextVideo,
                                onToggleLoop = viewModel::toggleLoop,
                                onToggleMute = viewModel::toggleMute,
                                onSpeedChange = viewModel::updatePlaybackSpeed,
                                onToggleFullscreen = viewModel::toggleFullscreenPlayer,
                                onProgressUpdate = viewModel::updateVideoPosition
                            )
                            PlayerTab.SETTINGS -> SettingsTab(
                                state = state,
                                onSelectTheme = viewModel::selectTheme,
                                onBlurRadiusChange = viewModel::updateBlurRadius,
                                onQualityChange = viewModel::updateQuality,
                                onMotionSpeedChange = viewModel::updateMotionSpeed,
                                onToggleCaustics = viewModel::toggleCaustics,
                                onToggleSpecularSweep = viewModel::toggleSpecularSweep,
                                onToggleBackdropGlow = viewModel::toggleBackdropGlowBoost,
                                onToggleLoop = viewModel::toggleLoop,
                                onToggleKeepScreenOn = viewModel::toggleKeepScreenOn,
                                onApplyPreset = viewModel::applyPreset,
                                onDeletePreset = viewModel::deleteCustomPreset,
                                onOpenSaveDialog = viewModel::openSavePresetDialog,
                                onCopyJson = copyJsonToClipboard,
                                onResetDefaults = viewModel::resetDefaults
                            )
                        }
                    }
                }
            }

            // Floating Frosted Toast Confirmation
            AnimatedVisibility(
                visible = state.toastMessage != null,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 72.dp, start = 20.dp, end = 20.dp)
            ) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(50),
                    cornerRadius = 50.dp,
                    isEmphasized = true
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = palette.accentSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = state.toastMessage.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary
                        )
                    }
                }
            }

            // Floating Liquid Glass Control Dock (hidden during fullscreen playback)
            AnimatedVisibility(
                visible = !state.isFullscreenPlayer,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                FloatingGlassDock(
                    state = state,
                    onToggleExpanded = viewModel::toggleDockExpanded,
                    onBlurRadiusChange = viewModel::updateBlurRadius,
                    onQualityChange = viewModel::updateQuality,
                    onCycleQuality = viewModel::cycleQuality,
                    onMotionSpeedChange = viewModel::updateMotionSpeed,
                    onResetDefaults = viewModel::resetDefaults,
                    onCopyJson = copyJsonToClipboard
                )
            }

            if (state.isSavePresetDialogOpen) {
                SavePresetDialog(
                    onDismiss = viewModel::dismissSavePresetDialog,
                    onSave = viewModel::saveCustomPreset
                )
            }
        }
    }
}
