package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeMode

@Immutable
data class LuminaPalette(
    val mode: AppThemeMode,
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgDeep: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val accentTertiary: Color,
    val onAccent: Color,
    val chipFill: Color,
    val controlTrackBg: Color,
    val glassOffSurface: Color,
    val glassTintTop: Color,
    val glassTintBottom: Color,
    val rimHighlight: Color,
    val rimPrismA: Color,
    val rimPrismB: Color,
    val dialogSurface: Color,
    val codeBg: Color,
    val danger: Color
)

val DeepOceanPalette = LuminaPalette(
    mode = AppThemeMode.DEEP_OCEAN_AURORA,
    isDark = true,
    bgTop = OceanVoid,
    bgMid = OceanDeep,
    bgDeep = OceanAbyss,
    textPrimary = IceWhite,
    textSecondary = MistText,
    textTertiary = DimMistText,
    accentPrimary = AuroraCyan,
    accentSecondary = AuroraTeal,
    accentTertiary = AuroraViolet,
    onAccent = OceanVoid,
    chipFill = Color.White.copy(alpha = 0.08f),
    controlTrackBg = Color.White.copy(alpha = 0.16f),
    glassOffSurface = GlassOffSurface,
    glassTintTop = GlassMidTint,
    glassTintBottom = GlassDarkTint,
    rimHighlight = GlassRimIce,
    rimPrismA = GlassRimCyan,
    rimPrismB = GlassRimViolet,
    dialogSurface = OceanAbyss,
    codeBg = OceanVoid.copy(alpha = 0.64f),
    danger = StatusDanger
)

val LiquidGlassPalette = LuminaPalette(
    mode = AppThemeMode.LIQUID_GLASS_STYLE,
    isDark = false,
    bgTop = PearlCanvas,
    bgMid = PearlMist,
    bgDeep = PearlDeep,
    textPrimary = InkNavy,
    textSecondary = InkSlate,
    textTertiary = InkMuted,
    accentPrimary = PrismBlue,
    accentSecondary = PrismAqua,
    accentTertiary = PrismIndigo,
    onAccent = Color.White,
    chipFill = Color(0xFF0B1F36).copy(alpha = 0.06f),
    controlTrackBg = Color(0xFF0B1F36).copy(alpha = 0.14f),
    glassOffSurface = GlassLightOffSurface,
    glassTintTop = Color.White,
    glassTintBottom = Color(0xFFE7F2FB),
    rimHighlight = Color.White,
    rimPrismA = PrismSky,
    rimPrismB = PrismIndigo,
    dialogSurface = PearlSurface,
    codeBg = Color(0xFF0B1F36).copy(alpha = 0.07f),
    danger = Color(0xFFD9304F)
)

val LocalLuminaPalette = compositionLocalOf { DeepOceanPalette }

private val DeepOceanColorScheme = darkColorScheme(
    primary = AuroraCyan,
    onPrimary = OceanVoid,
    primaryContainer = OceanAbyss,
    onPrimaryContainer = AuroraIce,
    secondary = AuroraTeal,
    onSecondary = OceanVoid,
    secondaryContainer = OceanSurfaceVariant,
    onSecondaryContainer = IceWhite,
    tertiary = AuroraViolet,
    onTertiary = IceWhite,
    background = OceanVoid,
    onBackground = IceWhite,
    surface = OceanDeep,
    onSurface = IceWhite,
    surfaceVariant = OceanSurfaceVariant,
    onSurfaceVariant = MistText,
    outline = DimMistText,
    outlineVariant = OceanSurfaceVariant,
    error = StatusDanger,
    onError = OceanVoid
)

private val LiquidGlassColorScheme = lightColorScheme(
    primary = PrismBlue,
    onPrimary = Color.White,
    primaryContainer = PearlDeep,
    onPrimaryContainer = InkNavy,
    secondary = PrismAqua,
    onSecondary = Color.White,
    secondaryContainer = PearlSurfaceVariant,
    onSecondaryContainer = InkNavy,
    tertiary = PrismIndigo,
    onTertiary = Color.White,
    background = PearlCanvas,
    onBackground = InkNavy,
    surface = PearlSurface,
    onSurface = InkNavy,
    surfaceVariant = PearlSurfaceVariant,
    onSurfaceVariant = InkSlate,
    outline = InkMuted,
    outlineVariant = PearlDeep,
    error = Color(0xFFD9304F),
    onError = Color.White
)

val LuminaShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun LuminaGlassTheme(
    themeMode: AppThemeMode = AppThemeMode.DEEP_OCEAN_AURORA,
    content: @Composable () -> Unit
) {
    val palette = when (themeMode) {
        AppThemeMode.DEEP_OCEAN_AURORA -> DeepOceanPalette
        AppThemeMode.LIQUID_GLASS_STYLE -> LiquidGlassPalette
    }
    val colorScheme = when (themeMode) {
        AppThemeMode.DEEP_OCEAN_AURORA -> DeepOceanColorScheme
        AppThemeMode.LIQUID_GLASS_STYLE -> LiquidGlassColorScheme
    }

    CompositionLocalProvider(LocalLuminaPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LuminaTypography,
            shapes = LuminaShapes,
            content = content
        )
    }
}
