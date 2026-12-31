package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AppThemeMode
import com.example.model.GlassConfig
import com.example.model.GlassPreset
import com.example.model.GlassQuality
import com.example.model.VideoPlayerUiState
import com.example.ui.theme.LocalLuminaPalette
import java.util.Locale

@Composable
fun SettingsTab(
    state: VideoPlayerUiState,
    onSelectTheme: (AppThemeMode) -> Unit,
    onBlurRadiusChange: (Float) -> Unit,
    onQualityChange: (GlassQuality) -> Unit,
    onMotionSpeedChange: (Float) -> Unit,
    onToggleCaustics: () -> Unit,
    onToggleSpecularSweep: () -> Unit,
    onToggleBackdropGlow: () -> Unit,
    onToggleLoop: () -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onApplyPreset: (GlassPreset) -> Unit,
    onDeletePreset: (GlassPreset) -> Unit,
    onOpenSaveDialog: () -> Unit,
    onCopyJson: () -> Unit,
    onResetDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLuminaPalette.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Switchable Visual Theme Picker (Deep Ocean Aurora <-> Liquid Glass Style)
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("theme_switcher_card"),
            cornerRadius = 26.dp,
            shape = RoundedCornerShape(26.dp),
            isEmphasized = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = palette.accentPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.label_theme_mode),
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Switch instantly between dark aurora & pearl liquid glass",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ThemePreviewOptionCard(
                        mode = AppThemeMode.DEEP_OCEAN_AURORA,
                        isSelected = state.themeMode == AppThemeMode.DEEP_OCEAN_AURORA,
                        previewRes = R.drawable.img_aurora_backdrop,
                        onClick = { onSelectTheme(AppThemeMode.DEEP_OCEAN_AURORA) },
                        modifier = Modifier.weight(1f)
                    )
                    ThemePreviewOptionCard(
                        mode = AppThemeMode.LIQUID_GLASS_STYLE,
                        isSelected = state.themeMode == AppThemeMode.LIQUID_GLASS_STYLE,
                        previewRes = R.drawable.img_liquid_glass_bg,
                        onClick = { onSelectTheme(AppThemeMode.LIQUID_GLASS_STYLE) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 2. Liquid Glass & Motion Controls (synced with Floating Dock)
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            shape = RoundedCornerShape(26.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Liquid Glass Optics",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    IconButton(
                        onClick = onResetDefaults,
                        modifier = Modifier.testTag("settings_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = stringResource(R.string.action_reset),
                            tint = palette.textSecondary
                        )
                    }
                }

                // Blur Radius
                SettingSliderRow(
                    icon = Icons.Outlined.BlurOn,
                    label = stringResource(R.string.label_blur_radius),
                    valueLabel = "${String.format(Locale.US, "%.0f", state.config.clampedBlurRadius)} px",
                    value = state.config.clampedBlurRadius,
                    valueRange = GlassConfig.MIN_BLUR_RADIUS_PX..GlassConfig.MAX_BLUR_RADIUS_PX,
                    accent = palette.accentPrimary,
                    testTag = "settings_blur_slider",
                    onValueChange = onBlurRadiusChange
                )

                // Quality Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.label_glass_quality),
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary
                        )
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
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.chipFill)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        GlassQuality.entries.forEach { quality ->
                            val selected = state.config.quality == quality
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) palette.accentSecondary.copy(alpha = 0.24f)
                                        else Color.Transparent
                                    )
                                    .then(
                                        if (selected) {
                                            Modifier.border(
                                                1.dp,
                                                palette.accentSecondary,
                                                RoundedCornerShape(10.dp)
                                            )
                                        } else Modifier
                                    )
                                    .testTag("settings_quality_${quality.wireValue}")
                                    .clickable { onQualityChange(quality) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = quality.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) palette.textPrimary else palette.textSecondary
                                )
                            }
                        }
                    }
                }

                // Motion Speed
                SettingSliderRow(
                    icon = Icons.Rounded.Speed,
                    label = stringResource(R.string.label_motion_speed),
                    valueLabel = "${String.format(Locale.US, "%.2f", state.config.clampedMotionSpeed)}×",
                    value = state.config.clampedMotionSpeed,
                    valueRange = GlassConfig.MIN_MOTION_SPEED..GlassConfig.MAX_MOTION_SPEED,
                    accent = palette.accentTertiary,
                    testTag = "settings_motion_slider",
                    onValueChange = onMotionSpeedChange
                )

                // Optical Effect Switches
                SettingSwitchRow(
                    icon = Icons.Outlined.WaterDrop,
                    title = "Caustics Pool Glow",
                    subtitle = "Soft shifting underwater refraction glow",
                    checked = state.isCausticsEnabled,
                    onCheckedChange = { onToggleCaustics() },
                    testTag = "settings_toggle_caustics"
                )
                SettingSwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Specular Light Sweep",
                    subtitle = "Animated prism gleam across glass surfaces",
                    checked = state.isSpecularSweepEnabled,
                    onCheckedChange = { onToggleSpecularSweep() },
                    testTag = "settings_toggle_specular"
                )
                SettingSwitchRow(
                    icon = Icons.Rounded.Bolt,
                    title = "Backdrop Glow Boost",
                    subtitle = "Amplify aurora and prism wave intensity",
                    checked = state.isBackdropGlowBoosted,
                    onCheckedChange = { onToggleBackdropGlow() },
                    testTag = "settings_toggle_glow"
                )
            }
        }

        // 3. Player Preferences
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            shape = RoundedCornerShape(26.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Player Preferences",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                SettingSwitchRow(
                    icon = Icons.Rounded.Repeat,
                    title = "Loop Video",
                    subtitle = "Automatically replay when a clip finishes",
                    checked = state.isLoopEnabled,
                    onCheckedChange = { onToggleLoop() },
                    testTag = "settings_toggle_loop"
                )
                SettingSwitchRow(
                    icon = Icons.Rounded.ScreenLockPortrait,
                    title = "Keep Screen On",
                    subtitle = "Prevent sleep while watching videos",
                    checked = state.keepScreenOn,
                    onCheckedChange = { onToggleKeepScreenOn() },
                    testTag = "settings_toggle_screen_on"
                )
            }
        }

        // 4. Presets & Live JSON Inspector (reuses our clean JSON card + preset cards)
        PresetsJsonSection(
            allPresets = state.allPresets,
            activePresetId = state.activePresetId,
            config = state.config,
            onApplyPreset = onApplyPreset,
            onDeletePreset = onDeletePreset,
            onOpenSaveDialog = onOpenSaveDialog,
            onCopyJson = onCopyJson
        )
    }
}

@Composable
private fun ThemePreviewOptionCard(
    mode: AppThemeMode,
    isSelected: Boolean,
    previewRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLuminaPalette.current
    val previewPainter = if (LocalInspectionMode.current) painterResource(previewRes) else null

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(palette.chipFill)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) palette.accentPrimary else palette.textTertiary.copy(alpha = 0.25f),
                shape = RoundedCornerShape(18.dp)
            )
            .testTag("theme_option_${mode.wireValue}")
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .clip(RoundedCornerShape(12.dp))
        ) {
            AsyncImage(
                model = previewRes,
                contentDescription = mode.displayLabel,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Mini glass card swatch inside preview
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(8.dp)
                    .fillMaxWidth()
                    .height(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (mode == AppThemeMode.DEEP_OCEAN_AURORA) Color(0x66061626)
                        else Color(0xAAFFFFFF)
                    )
                    .border(
                        1.dp,
                        Color.White.copy(alpha = if (mode == AppThemeMode.DEEP_OCEAN_AURORA) 0.45f else 0.9f),
                        RoundedCornerShape(8.dp)
                    )
            )
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(palette.accentPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected theme",
                        tint = palette.onAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Text(
            text = mode.displayLabel,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (isSelected) palette.accentPrimary else palette.textPrimary,
            maxLines = 1
        )
        Text(
            text = if (mode == AppThemeMode.DEEP_OCEAN_AURORA) "Dark aurora glass" else "Pearl prism glass",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun SettingSliderRow(
    icon: ImageVector,
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    val palette = LocalLuminaPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(text = label, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            }
            Text(text = valueLabel, style = MaterialTheme.typography.labelMedium, color = accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = palette.controlTrackBg
            )
        )
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val palette = LocalLuminaPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) palette.accentPrimary else palette.textSecondary,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(text = title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accentPrimary,
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = palette.chipFill
            )
        )
    }
}

@Composable
private fun PresetsJsonSection(
    allPresets: List<GlassPreset>,
    activePresetId: String?,
    config: GlassConfig,
    onApplyPreset: (GlassPreset) -> Unit,
    onDeletePreset: (GlassPreset) -> Unit,
    onOpenSaveDialog: () -> Unit,
    onCopyJson: () -> Unit
) {
    val palette = LocalLuminaPalette.current
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 26.dp,
        shape = RoundedCornerShape(26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Code, null, tint = palette.accentPrimary, modifier = Modifier.size(18.dp))
                    Text("Presets & Live JSON", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                }
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.accentSecondary.copy(alpha = 0.16f))
                        .border(1.dp, palette.accentSecondary.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .testTag("save_preset_button")
                        .clickable(onClick = onOpenSaveDialog)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Add, null, tint = palette.accentSecondary, modifier = Modifier.size(16.dp))
                        Text("Save", style = MaterialTheme.typography.labelLarge, color = palette.accentSecondary)
                    }
                }
            }

            allPresets.forEach { preset ->
                val active = activePresetId == preset.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (active) palette.accentPrimary.copy(alpha = 0.14f) else palette.chipFill)
                        .border(
                            1.dp,
                            if (active) palette.accentPrimary.copy(alpha = 0.55f) else Color.Transparent,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { onApplyPreset(preset) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(preset.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        Text(
                            "${preset.config.clampedBlurRadius.toInt()} px · ${preset.config.quality.shortLabel} · ${String.format(Locale.US, "%.2f", preset.config.clampedMotionSpeed)}×",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                    if (!preset.isBuiltIn) {
                        IconButton(onClick = { onDeletePreset(preset) }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete_preset),
                                tint = palette.danger,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else if (active) {
                        Icon(Icons.Rounded.CheckCircle, "Active", tint = palette.accentPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.codeBg)
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = config.toFormattedJson(),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onCopyJson, modifier = Modifier.testTag("settings_copy_json_button")) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.action_copy_json),
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
