package com.example.model

import android.os.Build
import java.util.Locale
import kotlin.math.roundToInt

enum class AppThemeMode(
    val wireValue: String,
    val displayLabel: String,
    val subtitle: String
) {
    DEEP_OCEAN_AURORA(
        wireValue = "deep_ocean_aurora",
        displayLabel = "Deep Ocean Aurora",
        subtitle = "Abyssal dark canvas with bioluminescent cyan & violet waves"
    ),
    LIQUID_GLASS_STYLE(
        wireValue = "liquid_glass_style",
        displayLabel = "Liquid Glass Style",
        subtitle = "Luminous frosted-pearl prism glass with crystalline highlights"
    );

    companion object {
        fun fromWireValue(value: String?): AppThemeMode =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) }
                ?: DEEP_OCEAN_AURORA
    }
}

enum class GlassQuality(
    val wireValue: String,
    val displayLabel: String,
    val shortLabel: String,
    val description: String
) {
    OFF("off", "Off", "OFF", "Flat opaque matte surface, zero blur pass"),
    LOW("low", "Low", "LOW", "Crisp frosted tint with rim highlight"),
    MEDIUM("medium", "Medium", "MED", "Blurred backdrop with dual specular rim"),
    HIGH("high", "High", "HIGH", "Full liquid prism blur, refraction & caustics"),
    AUTO("auto", "Auto", "AUTO", "Selects optimal tier for this device");

    companion object {
        fun fromWireValue(value: String?): GlassQuality =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: AUTO
    }
}

data class GlassConfig(
    val blurRadiusPx: Float = DEFAULT_BLUR_RADIUS_PX,
    val quality: GlassQuality = DEFAULT_QUALITY,
    val motionSpeed: Float = DEFAULT_MOTION_SPEED
) {
    val clampedBlurRadius: Float
        get() = blurRadiusPx.coerceIn(MIN_BLUR_RADIUS_PX, MAX_BLUR_RADIUS_PX)

    val clampedMotionSpeed: Float
        get() = motionSpeed.coerceIn(MIN_MOTION_SPEED, MAX_MOTION_SPEED)

    fun resolveEffectiveQuality(sdkInt: Int = Build.VERSION.SDK_INT): GlassQuality = when (quality) {
        GlassQuality.AUTO -> when {
            sdkInt >= Build.VERSION_CODES.TIRAMISU -> GlassQuality.HIGH
            sdkInt >= Build.VERSION_CODES.S -> GlassQuality.MEDIUM
            else -> GlassQuality.LOW
        }
        else -> quality
    }

    fun toFormattedJson(): String {
        val blur = if (clampedBlurRadius % 1f == 0f) {
            clampedBlurRadius.roundToInt().toString()
        } else {
            String.format(Locale.US, "%.1f", clampedBlurRadius)
        }
        val speed = String.format(Locale.US, "%.2f", clampedMotionSpeed)
        return """
            {
              "glass.blurRadius": $blur,
              "glass.quality": "${quality.wireValue}",
              "motion.speed": $speed
            }
        """.trimIndent()
    }

    companion object {
        const val MIN_BLUR_RADIUS_PX = 0f
        const val MAX_BLUR_RADIUS_PX = 40f
        const val DEFAULT_BLUR_RADIUS_PX = 18f

        val DEFAULT_QUALITY = GlassQuality.AUTO

        const val MIN_MOTION_SPEED = 0.5f
        const val MAX_MOTION_SPEED = 1.5f
        const val DEFAULT_MOTION_SPEED = 1.0f

        val Default = GlassConfig()
    }
}

data class GlassPreset(
    val id: String,
    val name: String,
    val description: String,
    val config: GlassConfig,
    val isBuiltIn: Boolean = false
)

val BuiltInGlassPresets: List<GlassPreset> = listOf(
    GlassPreset(
        id = "studio_default",
        name = "Studio Default",
        description = "Balanced optical frost with adaptive tier",
        config = GlassConfig(blurRadiusPx = 18f, quality = GlassQuality.AUTO, motionSpeed = 1.0f),
        isBuiltIn = true
    ),
    GlassPreset(
        id = "crystal_clear",
        name = "Crystal Clear",
        description = "Minimal haze with high liquid refraction",
        config = GlassConfig(blurRadiusPx = 6f, quality = GlassQuality.HIGH, motionSpeed = 1.15f),
        isBuiltIn = true
    ),
    GlassPreset(
        id = "abyssal_frost",
        name = "Velvet Frost",
        description = "Deep creamy blur drifting in slow motion",
        config = GlassConfig(blurRadiusPx = 34f, quality = GlassQuality.HIGH, motionSpeed = 0.6f),
        isBuiltIn = true
    ),
    GlassPreset(
        id = "liquid_mercury",
        name = "Liquid Mercury",
        description = "Energetic specular shimmer & medium frost",
        config = GlassConfig(blurRadiusPx = 22f, quality = GlassQuality.MEDIUM, motionSpeed = 1.45f),
        isBuiltIn = true
    ),
    GlassPreset(
        id = "battery_matte",
        name = "Battery Matte",
        description = "Zero-blur crisp matte surface for efficiency",
        config = GlassConfig(blurRadiusPx = 0f, quality = GlassQuality.OFF, motionSpeed = 0.5f),
        isBuiltIn = true
    )
)

data class VideoItem(
    val id: String,
    val uriString: String,
    val title: String,
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val sizeBytes: Long = 0L,
    val lastPositionMs: Long = 0L,
    val thumbnailPath: String? = null
) {
    val resolutionLabel: String
        get() = when {
            height >= 2160 || width >= 3840 -> "4K"
            height >= 1440 || width >= 2560 -> "1440p"
            height >= 1080 || width >= 1920 -> "1080p"
            height >= 720 || width >= 1280 -> "720p"
            height >= 480 -> "480p"
            height > 0 -> "${height}p"
            else -> "HD"
        }

    val durationLabel: String
        get() = formatDuration(durationMs)

    val sizeLabel: String
        get() {
            if (sizeBytes <= 0L) return ""
            val mb = sizeBytes / (1024f * 1024f)
            return if (mb >= 1024f) {
                String.format(Locale.US, "%.1f GB", mb / 1024f)
            } else {
                String.format(Locale.US, "%.1f MB", mb)
            }
        }

    val progressFraction: Float
        get() = if (durationMs > 0L) {
            (lastPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}

enum class PlayerTab(val label: String) {
    VIDEOS("Videos"),
    PLAYER("Player"),
    SETTINGS("Settings")
}

data class VideoPlayerUiState(
    val themeMode: AppThemeMode = AppThemeMode.DEEP_OCEAN_AURORA,
    val config: GlassConfig = GlassConfig.Default,
    val effectiveQuality: GlassQuality = GlassConfig.Default.resolveEffectiveQuality(),
    val activeTab: PlayerTab = PlayerTab.VIDEOS,
    val isDockExpanded: Boolean = false,
    val videos: List<VideoItem> = emptyList(),
    val selectedVideoId: String? = null,
    val searchQuery: String = "",
    val isImportingVideos: Boolean = false,
    val customPresets: List<GlassPreset> = emptyList(),
    val activePresetId: String? = "studio_default",
    val isCausticsEnabled: Boolean = true,
    val isSpecularSweepEnabled: Boolean = true,
    val isBackdropGlowBoosted: Boolean = false,
    val isLoopEnabled: Boolean = false,
    val isMuted: Boolean = false,
    val keepScreenOn: Boolean = true,
    val playbackSpeed: Float = 1.0f,
    val isFullscreenPlayer: Boolean = false,
    val isSavePresetDialogOpen: Boolean = false,
    val toastMessage: String? = null
) {
    val allPresets: List<GlassPreset>
        get() = BuiltInGlassPresets + customPresets

    val currentVideo: VideoItem?
        get() = videos.firstOrNull { it.id == selectedVideoId } ?: videos.firstOrNull()

    val filteredVideos: List<VideoItem>
        get() {
            val q = searchQuery.trim()
            if (q.isEmpty()) return videos
            return videos.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.resolutionLabel.contains(q, ignoreCase = true)
            }
        }
}
