package com.example.ui.components

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.model.VideoItem
import com.example.model.VideoPlayerUiState
import com.example.model.formatDuration
import com.example.ui.theme.LocalLuminaPalette
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun PlayerTab(
    state: VideoPlayerUiState,
    onAddVideosClick: () -> Unit,
    onSelectVideo: (VideoItem) -> Unit,
    onPreviousVideo: () -> Unit,
    onNextVideo: () -> Unit,
    onToggleLoop: () -> Unit,
    onToggleMute: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onToggleFullscreen: () -> Unit,
    onProgressUpdate: (videoId: String, positionMs: Long, durationMs: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLuminaPalette.current
    val video = state.currentVideo

    if (video == null) {
        LiquidGlassSurface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("player_empty_state"),
            cornerRadius = 28.dp,
            shape = RoundedCornerShape(28.dp),
            isEmphasized = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 44.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(palette.accentPrimary.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = palette.accentPrimary,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(
                    text = "Select a video to play",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Import any clip from your device to watch it inside the BRV liquid glass player.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(palette.accentPrimary, palette.accentSecondary)
                            )
                        )
                        .testTag("player_pick_video_button")
                        .clickable(onClick = onAddVideosClick)
                        .padding(horizontal = 22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.action_pick_video),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.onAccent
                    )
                }
            }
        }
        return
    }

    val context = LocalContext.current
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPrepared by remember(video.id) { mutableStateOf(false) }
    var isPlaying by remember(video.id) { mutableStateOf(false) }
    var hasError by remember(video.id) { mutableStateOf<String?>(null) }
    var showOverlay by remember { mutableStateOf(true) }
    var positionMs by remember(video.id) { mutableLongStateOf(video.lastPositionMs) }
    var durationMs by remember(video.id) { mutableLongStateOf(video.durationMs) }
    var videoW by remember(video.id) { mutableIntStateOf(video.width) }
    var videoH by remember(video.id) { mutableIntStateOf(video.height) }

    // Keep TextureView aspect-ratio transform synced
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }

    fun applyAspectFit(view: TextureView, vW: Int, vH: Int) {
        if (vW <= 0 || vH <= 0 || view.width <= 0 || view.height <= 0) return
        val viewW = view.width.toFloat()
        val viewH = view.height.toFloat()
        val videoAspect = vW.toFloat() / vH.toFloat()
        val viewAspect = viewW / viewH
        val scaleX: Float
        val scaleY: Float
        if (videoAspect > viewAspect) {
            scaleX = 1f
            scaleY = viewAspect / videoAspect
        } else {
            scaleX = videoAspect / viewAspect
            scaleY = 1f
        }
        val matrix = Matrix()
        matrix.setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
        view.setTransform(matrix)
    }

    // Apply live mute / loop / speed changes
    LaunchedEffect(mediaPlayerRef, isPrepared, state.isMuted) {
        val mp = mediaPlayerRef ?: return@LaunchedEffect
        if (!isPrepared) return@LaunchedEffect
        val vol = if (state.isMuted) 0f else 1f
        runCatching { mp.setVolume(vol, vol) }
    }

    LaunchedEffect(mediaPlayerRef, isPrepared, state.isLoopEnabled) {
        val mp = mediaPlayerRef ?: return@LaunchedEffect
        if (!isPrepared) return@LaunchedEffect
        runCatching { mp.isLooping = state.isLoopEnabled }
    }

    LaunchedEffect(mediaPlayerRef, isPrepared, state.playbackSpeed) {
        val mp = mediaPlayerRef ?: return@LaunchedEffect
        if (!isPrepared) return@LaunchedEffect
        runCatching {
            val params = PlaybackParams().setSpeed(state.playbackSpeed)
            mp.playbackParams = params
            if (!isPlaying) mp.pause()
        }
    }

    // Poll current playback position
    LaunchedEffect(mediaPlayerRef, isPrepared, isPlaying, video.id) {
        while (isPrepared && isPlaying) {
            val mp = mediaPlayerRef ?: break
            val cur = runCatching { mp.currentPosition.toLong() }.getOrDefault(positionMs)
            val dur = runCatching { mp.duration.toLong() }.getOrDefault(durationMs)
            positionMs = cur
            if (dur > 0L) durationMs = dur
            onProgressUpdate(video.id, cur, dur)
            delay(400L)
        }
    }

    // Safely release MediaPlayer when changing video or leaving tab
    DisposableEffect(video.id) {
        onDispose {
            val mp = mediaPlayerRef
            mediaPlayerRef = null
            if (mp != null) {
                runCatching {
                    val cur = mp.currentPosition.toLong()
                    val dur = mp.duration.toLong()
                    onProgressUpdate(video.id, cur, dur)
                    if (mp.isPlaying) mp.stop()
                    mp.release()
                }
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Real Video Surface Card inside Liquid Glass Bezel
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("video_player_viewport"),
            cornerRadius = 26.dp,
            shape = RoundedCornerShape(26.dp),
            isEmphasized = true
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                val viewportAspect = if (state.isFullscreenPlayer) 4f / 5f else 16f / 9f
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(viewportAspect)
                        .padding(if (state.isFullscreenPlayer) 6.dp else 10.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black)
                        .clickable { showOverlay = !showOverlay }
                ) {
                    AndroidView(
                        factory = { ctx ->
                            TextureView(ctx).apply {
                                keepScreenOn = state.keepScreenOn
                                textureViewRef = this
                            }
                        },
                        update = { view ->
                            view.keepScreenOn = state.keepScreenOn
                            view.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                override fun onSurfaceTextureAvailable(
                                    surfaceTexture: SurfaceTexture,
                                    width: Int,
                                    height: Int
                                ) {
                                    hasError = null
                                    runCatching { mediaPlayerRef?.release() }
                                    val mp = MediaPlayer()
                                    mediaPlayerRef = mp
                                    runCatching {
                                        mp.setDataSource(context, Uri.parse(video.uriString))
                                        mp.setSurface(Surface(surfaceTexture))
                                        mp.isLooping = state.isLoopEnabled
                                        val vol = if (state.isMuted) 0f else 1f
                                        mp.setVolume(vol, vol)
                                        mp.setOnVideoSizeChangedListener { _, vw, vh ->
                                            videoW = vw
                                            videoH = vh
                                            applyAspectFit(view, vw, vh)
                                        }
                                        mp.setOnPreparedListener { player ->
                                            isPrepared = true
                                            durationMs = player.duration.toLong()
                                            if (video.lastPositionMs > 1000L &&
                                                video.lastPositionMs < player.duration - 1500L
                                            ) {
                                                player.seekTo(video.lastPositionMs.toInt())
                                            }
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && state.playbackSpeed != 1f) {
                                                runCatching {
                                                    player.playbackParams = PlaybackParams().setSpeed(state.playbackSpeed)
                                                }
                                            }
                                            player.start()
                                            isPlaying = true
                                            applyAspectFit(view, player.videoWidth, player.videoHeight)
                                        }
                                        mp.setOnCompletionListener {
                                            if (!state.isLoopEnabled) {
                                                isPlaying = false
                                                onProgressUpdate(video.id, durationMs, durationMs)
                                            }
                                        }
                                        mp.setOnErrorListener { _, _, _ ->
                                            hasError = "Unable to play this video source. If it was picked in an earlier session, re-add it from your device."
                                            isPlaying = false
                                            true
                                        }
                                        mp.prepareAsync()
                                    }.onFailure {
                                        hasError = "Video permission expired or unsupported format. Re-pick from device."
                                    }
                                }

                                override fun onSurfaceTextureSizeChanged(
                                    surface: SurfaceTexture,
                                    width: Int,
                                    height: Int
                                ) {
                                    applyAspectFit(view, videoW, videoH)
                                }

                                override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                                    mediaPlayerRef?.let { mp ->
                                        runCatching {
                                            if (mp.isPlaying) mp.stop()
                                            mp.release()
                                        }
                                    }
                                    mediaPlayerRef = null
                                    isPrepared = false
                                    isPlaying = false
                                    return true
                                }

                                override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                            }
                            if (view.isAvailable && mediaPlayerRef == null && hasError == null) {
                                view.surfaceTexture?.let { st ->
                                    view.surfaceTextureListener?.onSurfaceTextureAvailable(
                                        st,
                                        view.width,
                                        view.height
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Buffering or Error overlay
                    if (!isPrepared && hasError == null) {
                        CircularProgressIndicator(
                            color = palette.accentPrimary,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else if (hasError != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.78f))
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = hasError.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.accentPrimary)
                                    .clickable(onClick = onAddVideosClick)
                                    .padding(horizontal = 20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Re-pick Video",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.onAccent
                                )
                            }
                        }
                    }

                    // Overlay center play/pause + top fullscreen chip
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showOverlay && hasError == null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.28f))
                        ) {
                            IconButton(
                                onClick = onToggleFullscreen,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .testTag("player_fullscreen_button")
                            ) {
                                Icon(
                                    imageVector = if (state.isFullscreenPlayer) {
                                        Icons.Rounded.FullscreenExit
                                    } else {
                                        Icons.Rounded.Fullscreen
                                    },
                                    contentDescription = stringResource(R.string.cd_fullscreen),
                                    tint = Color.White
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.48f))
                                    .border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                                    .clickable(enabled = isPrepared) {
                                        val mp = mediaPlayerRef ?: return@clickable
                                        if (isPlaying) {
                                            mp.pause()
                                            isPlaying = false
                                        } else {
                                            mp.start()
                                            isPlaying = true
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.cd_play_pause),
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                }

                // Title & Metadata Row
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOfNotNull(
                            video.resolutionLabel,
                            if (video.sizeLabel.isNotEmpty()) video.sizeLabel else null,
                            String.format(Locale.US, "%.2g× speed", state.playbackSpeed)
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }

                // Seek Bar
                val safeDur = durationMs.coerceAtLeast(1L).toFloat()
                val progress = (positionMs.toFloat() / safeDur).coerceIn(0f, 1f)
                Column(modifier = Modifier.padding(horizontal = 14.dp)) {
                    Slider(
                        value = progress,
                        enabled = isPrepared,
                        onValueChange = { frac ->
                            val target = (frac * safeDur).toLong()
                            positionMs = target
                            mediaPlayerRef?.seekTo(target.toInt())
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accentPrimary,
                            activeTrackColor = palette.accentPrimary,
                            inactiveTrackColor = palette.controlTrackBg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_seek_slider")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDuration(positionMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                        Text(
                            text = formatDuration(durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                }

                // Transport Controls Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPreviousVideo, modifier = Modifier.testTag("player_prev_button")) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(R.string.cd_previous_video),
                            tint = palette.textPrimary
                        )
                    }
                    IconButton(
                        enabled = isPrepared,
                        onClick = {
                            val nextPos = (positionMs - 10_000L).coerceAtLeast(0L)
                            positionMs = nextPos
                            mediaPlayerRef?.seekTo(nextPos.toInt())
                        },
                        modifier = Modifier.testTag("player_rewind_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay10,
                            contentDescription = "Rewind 10 seconds",
                            tint = palette.textPrimary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(palette.accentPrimary, palette.accentSecondary)
                                )
                            )
                            .testTag("player_play_pause_button")
                            .clickable(enabled = isPrepared) {
                                val mp = mediaPlayerRef ?: return@clickable
                                if (isPlaying) {
                                    mp.pause()
                                    isPlaying = false
                                } else {
                                    mp.start()
                                    isPlaying = true
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = palette.onAccent,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    IconButton(
                        enabled = isPrepared,
                        onClick = {
                            val nextPos = (positionMs + 10_000L).coerceAtMost(durationMs)
                            positionMs = nextPos
                            mediaPlayerRef?.seekTo(nextPos.toInt())
                        },
                        modifier = Modifier.testTag("player_forward_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forward10,
                            contentDescription = "Forward 10 seconds",
                            tint = palette.textPrimary
                        )
                    }
                    IconButton(onClick = onNextVideo, modifier = Modifier.testTag("player_next_button")) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.cd_next_video),
                            tint = palette.textPrimary
                        )
                    }
                }

                // Speed, Mute & Loop Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState())
                    ) {
                        listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                            val active = kotlin.math.abs(state.playbackSpeed - spd) < 0.05f
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (active) palette.accentPrimary.copy(alpha = 0.22f)
                                        else palette.chipFill
                                    )
                                    .border(
                                        1.dp,
                                        if (active) palette.accentPrimary else Color.Transparent,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onSpeedChange(spd) }
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${if (spd % 1f == 0f) spd.toInt() else spd}×",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) palette.accentPrimary else palette.textSecondary
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = onToggleMute, modifier = Modifier.testTag("player_mute_button")) {
                            Icon(
                                imageVector = if (state.isMuted) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                                contentDescription = stringResource(R.string.cd_mute),
                                tint = if (state.isMuted) palette.danger else palette.textSecondary
                            )
                        }
                        IconButton(onClick = onToggleLoop, modifier = Modifier.testTag("player_loop_button")) {
                            Icon(
                                imageVector = if (state.isLoopEnabled) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                contentDescription = "Toggle loop",
                                tint = if (state.isLoopEnabled) palette.accentSecondary else palette.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // Up Next Thumbnail Queue Rail (hidden during expanded view)
        if (!state.isFullscreenPlayer && state.videos.size > 1) {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Up Next",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        state.videos.forEach { item ->
                            val isActive = item.id == video.id
                            Column(
                                modifier = Modifier
                                    .width(152.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectVideo(item) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(
                                            width = if (isActive) 2.dp else 1.dp,
                                            color = if (isActive) palette.accentPrimary else Color.White.copy(alpha = 0.25f),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                ) {
                                    VideoThumbnailImage(
                                        thumbnailPath = item.thumbnailPath,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (item.durationMs > 0L) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(6.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color.Black.copy(alpha = 0.64f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = item.durationLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (isActive) palette.accentPrimary else palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
