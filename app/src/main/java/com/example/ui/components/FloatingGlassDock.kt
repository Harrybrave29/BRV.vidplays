package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GlassConfig
import com.example.model.GlassQuality
import com.example.model.VideoPlayerUiState
import com.example.ui.theme.LocalLuminaPalette
import java.util.Locale

@Composable
fun FloatingGlassDock(
    state: VideoPlayerUiState,
    onToggleExpanded: () -> Unit,
    onBlurRadiusChange: (Float) -> Unit,
    onQualityChange: (GlassQuality) -> Unit,
    onCycleQuality: () -> Unit,
    onMotionSpeedChange: (Float) -> Unit,
    onResetDefaults: () -> Unit,
    onCopyJson: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLuminaPalette.current
    val speed = state.config.clampedMotionSpeed
    val stiffness = (Spring.StiffnessMediumLow * speed).coerceIn(140f, 640f)
    val chevronRotation by animateFloatAsState(
        targetValue = if (state.isDockExpanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = stiffness),
        label = "dock_chevron"
    )

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .testTag("floating_glass_dock"),
        shape = RoundedCornerShape(28.dp),
        cornerRadius = 28.dp,
        isEmphasized = true,
        tintAlphaScale = 1.08f
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AnimatedVisibility(
                visible = state.isDockExpanded,
                enter = fadeIn(spring(stiffness = stiffness)) +
                    expandVertically(
                        expandFrom = Alignment.Bottom,
                        animationSpec = spring(dampingRatio = 0.8f, stiffness = stiffness)
                    ),
                exit = fadeOut(spring(stiffness = stiffness)) +
                    shrinkVertically(
                        shrinkTowards = Alignment.Bottom,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = stiffness)
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(palette.textTertiary.copy(alpha = 0.45f))
                    )

                    // 1. glass.blurRadius (0..40 px)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.BlurOn,
                                    contentDescription = null,
                                    tint = palette.accentPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.label_blur_radius),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary
                                )
                            }
                            DockValueBadge(
                                text = "${String.format(Locale.US, "%.0f", state.config.clampedBlurRadius)} px",
                                accent = palette.accentPrimary
                            )
                        }
                        Slider(
                            value = state.config.clampedBlurRadius,
                            onValueChange = onBlurRadiusChange,
                            valueRange = GlassConfig.MIN_BLUR_RADIUS_PX..GlassConfig.MAX_BLUR_RADIUS_PX,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dock_blur_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = palette.accentPrimary,
                                activeTrackColor = palette.accentPrimary,
                                inactiveTrackColor = palette.controlTrackBg
                            )
                        )
                    }

                    // 2. glass.quality (off / low / medium / high / auto)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = palette.accentSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.label_glass_quality),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary
                                )
                            }
                            Text(
                                text = if (state.config.quality == GlassQuality.AUTO) {
                                    "auto → ${state.effectiveQuality.wireValue}"
                                } else {
                                    state.config.quality.wireValue
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentSecondary
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.chipFill)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            GlassQuality.entries.forEach { quality ->
                                val isSelected = state.config.quality == quality
                                val bg by animateColorAsState(
                                    targetValue = if (isSelected) {
                                        palette.accentSecondary.copy(alpha = 0.24f)
                                    } else {
                                        Color.Transparent
                                    },
                                    label = "quality_pill_bg"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(bg)
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(
                                                    1.dp,
                                                    palette.accentSecondary.copy(alpha = 0.7f),
                                                    RoundedCornerShape(12.dp)
                                                )
                                            } else Modifier
                                        )
                                        .testTag("dock_quality_${quality.wireValue}")
                                        .clickable { onQualityChange(quality) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = quality.shortLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (isSelected) palette.textPrimary else palette.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Text(
                            text = state.config.quality.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // 3. motion.speed (0.5..1.5)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Speed,
                                    contentDescription = null,
                                    tint = palette.accentTertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.label_motion_speed),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary
                                )
                            }
                            DockValueBadge(
                                text = "${String.format(Locale.US, "%.2f", state.config.clampedMotionSpeed)}×",
                                accent = palette.accentTertiary
                            )
                        }
                        Slider(
                            value = state.config.clampedMotionSpeed,
                            onValueChange = onMotionSpeedChange,
                            valueRange = GlassConfig.MIN_MOTION_SPEED..GlassConfig.MAX_MOTION_SPEED,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dock_motion_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = palette.accentTertiary,
                                activeTrackColor = palette.accentTertiary,
                                inactiveTrackColor = palette.controlTrackBg
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.chipFill)
                                .border(1.dp, palette.textTertiary.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                                .testTag("dock_reset_button")
                                .clickable(onClick = onResetDefaults),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = null,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text("Reset", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            palette.accentPrimary.copy(alpha = 0.22f),
                                            palette.accentSecondary.copy(alpha = 0.22f)
                                        )
                                    )
                                )
                                .border(1.dp, palette.accentPrimary.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                .testTag("dock_copy_json_button")
                                .clickable(onClick = onCopyJson),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = null,
                                    tint = palette.accentPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.action_copy_json),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    HorizontalDivider(color = palette.textTertiary.copy(alpha = 0.20f))
                }
            }

            // Always-visible compact floating dock bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .testTag("dock_summary_toggle")
                        .clickable(onClick = onToggleExpanded)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        palette.accentPrimary.copy(alpha = 0.28f),
                                        palette.accentTertiary.copy(alpha = 0.26f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (state.isDockExpanded) "Glass Controls" else "Liquid Glass Dock",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary,
                            maxLines = 1
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${String.format(Locale.US, "%.0f", state.config.clampedBlurRadius)}px",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentPrimary
                            )
                            Text("·", style = MaterialTheme.typography.labelSmall, color = palette.textTertiary)
                            Text(
                                text = if (state.config.quality == GlassQuality.AUTO) {
                                    "AUTO(${state.effectiveQuality.shortLabel})"
                                } else {
                                    state.config.quality.shortLabel
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentSecondary
                            )
                            Text("·", style = MaterialTheme.typography.labelSmall, color = palette.textTertiary)
                            Text(
                                text = "${String.format(Locale.US, "%.2f", state.config.clampedMotionSpeed)}×",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentTertiary
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onCycleQuality,
                    modifier = Modifier.testTag("dock_cycle_quality_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = stringResource(R.string.action_cycle_quality),
                        tint = palette.accentSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onToggleExpanded,
                    modifier = Modifier.testTag("dock_expand_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = if (state.isDockExpanded) {
                            stringResource(R.string.action_collapse_dock)
                        } else {
                            stringResource(R.string.action_expand_dock)
                        },
                        tint = palette.textPrimary,
                        modifier = Modifier
                            .size(24.dp)
                            .rotate(chevronRotation)
                    )
                }
            }
        }
    }
}

@Composable
private fun DockValueBadge(
    text: String,
    accent: Color
) {
    val palette = LocalLuminaPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textPrimary
        )
    }
}
