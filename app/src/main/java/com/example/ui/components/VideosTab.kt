package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.VideoItem
import com.example.model.VideoPlayerUiState
import com.example.ui.theme.LocalLuminaPalette
import java.io.File

@Composable
fun VideosTab(
    state: VideoPlayerUiState,
    onAddVideosClick: () -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
    onRemoveVideo: (VideoItem) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLuminaPalette.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Library Action Header Card
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            shape = RoundedCornerShape(24.dp),
            isEmphasized = state.videos.isEmpty()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.videos.isEmpty()) "Video Library" else "Your Videos",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    Text(
                        text = when {
                            state.isImportingVideos -> "Extracting video thumbnails…"
                            state.videos.isEmpty() -> "Pick local clips to generate thumbnails"
                            state.videos.size == 1 -> "1 video ready to play"
                            else -> "${state.videos.size} videos ready to play"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(palette.accentPrimary, palette.accentSecondary)
                            )
                        )
                        .testTag("add_videos_button")
                        .clickable(enabled = !state.isImportingVideos, onClick = onAddVideosClick)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (state.isImportingVideos) {
                            CircularProgressIndicator(
                                color = palette.onAccent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = palette.onAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.action_add_videos),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.onAccent
                        )
                    }
                }
            }
        }

        // Empty State when no videos are imported yet
        if (state.videos.isEmpty()) {
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("videos_empty_state"),
                cornerRadius = 28.dp,
                shape = RoundedCornerShape(28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 38.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        palette.accentPrimary.copy(alpha = 0.24f),
                                        palette.accentTertiary.copy(alpha = 0.24f)
                                    )
                                )
                            )
                            .border(
                                1.dp,
                                palette.accentPrimary.copy(alpha = 0.45f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VideoLibrary,
                            contentDescription = null,
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Text(
                        text = "No videos added yet",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Select videos from your device using Android's secure Photo Picker. BRV Video Player generates real thumbnails, durations, and resolutions with zero storage permissions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(palette.accentPrimary, palette.accentSecondary)
                                )
                            )
                            .testTag("empty_pick_videos_button")
                            .clickable(onClick = onAddVideosClick)
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = null,
                                tint = palette.onAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.action_pick_video),
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.onAccent
                            )
                        }
                    }
                }
            }
            return@Column
        }

        // Search filter bar when library has multiple videos
        if (state.videos.size >= 2) {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                shape = RoundedCornerShape(18.dp)
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = "Search videos or resolution…",
                            color = palette.textTertiary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = palette.accentPrimary
                        )
                    },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear search",
                                    tint = palette.textSecondary
                                )
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        cursorColor = palette.accentPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_search_input")
                )
            }
        }

        val displayed = state.filteredVideos
        if (displayed.isEmpty()) {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                shape = RoundedCornerShape(22.dp)
            ) {
                Text(
                    text = "No videos match \"${state.searchQuery}\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                )
            }
        } else {
            displayed.forEach { video ->
                val isSelected = video.id == state.selectedVideoId
                VideoThumbnailCard(
                    video = video,
                    isSelected = isSelected,
                    onPlay = { onPlayVideo(video) },
                    onRemove = { onRemoveVideo(video) }
                )
            }
        }
    }
}

@Composable
private fun VideoThumbnailCard(
    video: VideoItem,
    isSelected: Boolean,
    onPlay: () -> Unit,
    onRemove: () -> Unit
) {
    val palette = LocalLuminaPalette.current

    LiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("video_card_${video.id}")
            .clickable(onClick = onPlay),
        cornerRadius = 24.dp,
        shape = RoundedCornerShape(24.dp),
        isEmphasized = isSelected
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 16:9 Real Video Thumbnail Slot
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = if (palette.isDark) 0.45f else 0.14f))
            ) {
                VideoThumbnailImage(
                    thumbnailPath = video.thumbnailPath,
                    modifier = Modifier.fillMaxSize()
                )

                // Subtle bottom vignette for readable overlay pills
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.56f)
                                )
                            )
                        )
                )

                // Play button badge
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.42f))
                        .border(1.5.dp, Color.White.copy(alpha = 0.78f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }

                // Top-left resolution badge
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.56f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = video.resolutionLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                }

                // Bottom-right duration pill
                if (video.durationMs > 0L) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.64f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = video.durationLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = Color.White
                        )
                    }
                }

                // Resume progress bar at bottom edge of thumbnail
                if (video.progressFraction > 0.01f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(Color.White.copy(alpha = 0.25f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(video.progressFraction)
                                .height(4.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(palette.accentPrimary, palette.accentSecondary)
                                    )
                                )
                        )
                    }
                }
            }

            // Card metadata row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, bottom = 12.dp, top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isSelected) {
                            Text(
                                text = "Selected",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentPrimary
                            )
                        }
                        if (video.width > 0 && video.height > 0) {
                            Text(
                                text = "${video.width}×${video.height}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        if (video.sizeLabel.isNotEmpty()) {
                            Text(
                                text = video.sizeLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("remove_video_${video.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_remove_video),
                        tint = palette.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun VideoThumbnailImage(
    thumbnailPath: String?,
    modifier: Modifier = Modifier
) {
    val palette = LocalLuminaPalette.current
    val thumbFile = thumbnailPath?.let { File(it) }?.takeIf { it.exists() }
    if (thumbFile != null) {
        AsyncImage(
            model = thumbFile,
            contentDescription = stringResource(R.string.cd_video_thumbnail),
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(
                Brush.linearGradient(
                    listOf(
                        palette.accentPrimary.copy(alpha = 0.22f),
                        palette.accentTertiary.copy(alpha = 0.24f)
                    )
                )
            ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Videocam,
                contentDescription = stringResource(R.string.cd_video_thumbnail),
                tint = palette.textSecondary,
                modifier = Modifier.size(34.dp)
            )
        }
    }
}
