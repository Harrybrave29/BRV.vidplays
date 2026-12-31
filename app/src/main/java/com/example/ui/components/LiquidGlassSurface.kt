package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeMode
import com.example.model.GlassConfig
import com.example.model.GlassQuality
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraTeal
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.LocalLuminaPalette
import com.example.ui.theme.PrismAqua
import com.example.ui.theme.PrismBlue
import com.example.ui.theme.PrismIndigo
import kotlin.math.cos
import kotlin.math.sin

class RootBoundsHolder(
    var size: Size = Size(1080f, 2400f)
)

private class PanelPositionHolder(
    var offset: Offset = Offset.Zero
)

data class GlassRenderContext(
    val themeMode: AppThemeMode = AppThemeMode.DEEP_OCEAN_AURORA,
    val config: GlassConfig = GlassConfig.Default,
    val effectiveQuality: GlassQuality = GlassConfig.Default.resolveEffectiveQuality(),
    val phaseState: State<Float> = mutableFloatStateOf(0f),
    val causticsEnabled: Boolean = true,
    val specularSweepEnabled: Boolean = true,
    val backdropGlowBoosted: Boolean = false,
    val rootBounds: RootBoundsHolder = RootBoundsHolder(),
    val blurredBackdrop: ImageBitmap? = null,
    val sharpBackdrop: ImageBitmap? = null
)

val LocalGlassRenderContext = compositionLocalOf { GlassRenderContext() }

@Composable
fun ProvideGlassRenderContext(
    context: GlassRenderContext,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalGlassRenderContext provides context, content = content)
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    cornerRadius: Dp = 24.dp,
    qualityOverride: GlassQuality? = null,
    tintAlphaScale: Float = 1f,
    isEmphasized: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val ctx = LocalGlassRenderContext.current
    val palette = LocalLuminaPalette.current
    val isDark = palette.isDark
    val density = LocalDensity.current
    val effectiveQuality = qualityOverride ?: ctx.effectiveQuality
    val posHolder = remember { PanelPositionHolder() }
    val cornerPx = with(density) { cornerRadius.toPx() }

    val borderStroke = remember(effectiveQuality, isEmphasized, isDark) {
        val rimBoost = if (isEmphasized) 1.32f else 1.0f
        when (effectiveQuality) {
            GlassQuality.OFF -> BorderStroke(
                width = 1.dp,
                color = if (isDark) Color.White.copy(alpha = 0.08f) else palette.textPrimary.copy(alpha = 0.12f)
            )
            GlassQuality.LOW -> BorderStroke(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = if (isDark) {
                        listOf(
                            Color.White.copy(alpha = (0.28f * rimBoost).coerceAtMost(0.55f)),
                            Color.White.copy(alpha = 0.08f),
                            AuroraCyan.copy(alpha = 0.14f)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.90f),
                            PrismBlue.copy(alpha = 0.16f),
                            Color.White.copy(alpha = 0.65f)
                        )
                    }
                )
            )
            GlassQuality.MEDIUM -> BorderStroke(
                width = if (isEmphasized) 1.4.dp else 1.15.dp,
                brush = Brush.linearGradient(
                    colors = if (isDark) {
                        listOf(
                            Color.White.copy(alpha = (0.46f * rimBoost).coerceAtMost(0.76f)),
                            palette.rimPrismA.copy(alpha = 0.24f),
                            Color.White.copy(alpha = 0.06f),
                            AuroraTeal.copy(alpha = 0.26f)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.96f),
                            palette.rimPrismA.copy(alpha = 0.34f),
                            Color.White.copy(alpha = 0.45f),
                            palette.rimPrismB.copy(alpha = 0.28f)
                        )
                    }
                )
            )
            GlassQuality.HIGH, GlassQuality.AUTO -> BorderStroke(
                width = if (isEmphasized) 1.7.dp else 1.3.dp,
                brush = Brush.linearGradient(
                    colors = if (isDark) {
                        listOf(
                            Color.White.copy(alpha = (0.68f * rimBoost).coerceAtMost(0.92f)),
                            palette.rimPrismA.copy(alpha = (0.42f * rimBoost).coerceAtMost(0.72f)),
                            Color.White.copy(alpha = 0.08f),
                            palette.rimPrismB.copy(alpha = 0.38f),
                            AuroraTeal.copy(alpha = 0.40f)
                        )
                    } else {
                        listOf(
                            Color.White,
                            PrismBlue.copy(alpha = (0.36f * rimBoost).coerceAtMost(0.60f)),
                            Color.White.copy(alpha = 0.72f),
                            PrismIndigo.copy(alpha = 0.32f),
                            PrismAqua.copy(alpha = 0.36f)
                        )
                    }
                )
            )
        }
    }

    val shadowElevationDp = when (effectiveQuality) {
        GlassQuality.OFF -> 0.dp
        GlassQuality.LOW -> if (isDark) 2.dp else 3.dp
        GlassQuality.MEDIUM -> if (isDark) 8.dp else 7.dp
        GlassQuality.HIGH, GlassQuality.AUTO -> if (isDark) 13.dp else 11.dp
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                posHolder.offset = coords.positionInRoot()
            }
            .graphicsLayer {
                this.shape = shape
                this.clip = true
                this.shadowElevation = shadowElevationDp.toPx()
                ambientShadowColor = if (isDark) AuroraCyan.copy(alpha = 0.22f) else PrismBlue.copy(alpha = 0.16f)
                spotShadowColor = if (isDark) AuroraViolet.copy(alpha = 0.26f) else PrismIndigo.copy(alpha = 0.18f)
            }
            .border(borderStroke, shape)
            .clip(shape)
    ) {
        // Layer 1: Screen-aligned blurred theme backdrop
        if (effectiveQuality != GlassQuality.OFF) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val phase = ctx.phaseState.value
                val rootW = ctx.rootBounds.size.width
                val rootH = ctx.rootBounds.size.height

                if (effectiveQuality == GlassQuality.LOW) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                palette.glassTintTop.copy(alpha = (if (isDark) 0.56f else 0.72f) * tintAlphaScale),
                                palette.glassTintBottom.copy(alpha = (if (isDark) 0.72f else 0.62f) * tintAlphaScale)
                            )
                        )
                    )
                } else {
                    val isHigh = effectiveQuality == GlassQuality.HIGH || effectiveQuality == GlassQuality.AUTO
                    val backdrop = if (ctx.config.clampedBlurRadius < 1f) {
                        ctx.sharpBackdrop
                    } else {
                        ctx.blurredBackdrop ?: ctx.sharpBackdrop
                    }
                    val lensShift = if (isHigh) {
                        Offset(
                            x = sin(phase * 0.45f) * 18f,
                            y = cos(phase * 0.35f) * 14f
                        )
                    } else {
                        Offset.Zero
                    }
                    drawThemeBackdropScene(
                        themeMode = ctx.themeMode,
                        phase = phase,
                        glowBoost = ctx.backdropGlowBoosted,
                        rootWidth = rootW,
                        rootHeight = rootH,
                        originOffset = posHolder.offset,
                        backdropBitmap = backdrop,
                        drawArtwork = backdrop != null,
                        drawFullDetails = false,
                        refractionOffset = lensShift
                    )
                }
            }
        }

        // Layer 2: Theme-adaptive tinted glass body
        val blurRatio = ctx.config.clampedBlurRadius / 40f
        val tintBrush = when (effectiveQuality) {
            GlassQuality.OFF -> Brush.verticalGradient(
                colors = listOf(palette.glassOffSurface.copy(alpha = 0.96f), palette.glassOffSurface)
            )
            GlassQuality.LOW -> Brush.verticalGradient(
                colors = if (isDark) {
                    listOf(
                        Color.White.copy(alpha = 0.08f * tintAlphaScale),
                        palette.glassTintBottom.copy(alpha = 0.42f * tintAlphaScale)
                    )
                } else {
                    listOf(
                        Color.White.copy(alpha = (0.64f * tintAlphaScale).coerceAtMost(0.88f)),
                        palette.glassTintBottom.copy(alpha = (0.50f * tintAlphaScale).coerceAtMost(0.76f))
                    )
                }
            )
            GlassQuality.MEDIUM -> {
                val fog = (if (isDark) 0.06f + blurRatio * 0.14f else 0.50f + blurRatio * 0.22f) * tintAlphaScale
                Brush.linearGradient(
                    colors = if (isDark) {
                        listOf(
                            Color.White.copy(alpha = fog.coerceAtMost(0.32f)),
                            palette.glassTintBottom.copy(alpha = 0.30f * tintAlphaScale),
                            palette.glassTintTop.copy(alpha = 0.24f * tintAlphaScale)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = fog.coerceAtMost(0.82f)),
                            palette.glassTintBottom.copy(alpha = 0.44f * tintAlphaScale),
                            Color.White.copy(alpha = 0.48f * tintAlphaScale)
                        )
                    }
                )
            }
            GlassQuality.HIGH, GlassQuality.AUTO -> {
                val fog = (if (isDark) 0.08f + blurRatio * 0.14f else 0.44f + blurRatio * 0.24f) * tintAlphaScale
                Brush.linearGradient(
                    colors = if (isDark) {
                        listOf(
                            Color.White.copy(alpha = fog.coerceAtMost(0.34f)),
                            AuroraCyan.copy(alpha = 0.06f * tintAlphaScale),
                            palette.glassTintBottom.copy(alpha = 0.26f * tintAlphaScale),
                            AuroraViolet.copy(alpha = 0.07f * tintAlphaScale)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = fog.coerceAtMost(0.80f)),
                            PrismAqua.copy(alpha = 0.09f * tintAlphaScale),
                            palette.glassTintBottom.copy(alpha = 0.38f * tintAlphaScale),
                            PrismIndigo.copy(alpha = 0.07f * tintAlphaScale)
                        )
                    }
                )
            }
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(tintBrush)
        )

        // Layer 3: Optical meniscus dome, chromatic inner rim, caustics & specular sweep
        if (effectiveQuality == GlassQuality.MEDIUM ||
            effectiveQuality == GlassQuality.HIGH ||
            effectiveQuality == GlassQuality.AUTO
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val phase = ctx.phaseState.value
                val w = size.width
                val h = size.height
                val isHigh = effectiveQuality == GlassQuality.HIGH || effectiveQuality == GlassQuality.AUTO
                val radius = CornerRadius(cornerPx, cornerPx)

                // Top-edge luminous meniscus specular highlight
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(
                                alpha = when {
                                    isDark && isHigh -> 0.24f
                                    isDark -> 0.12f
                                    isHigh -> 0.56f
                                    else -> 0.34f
                                }
                            ),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = h * 0.35f
                    ),
                    cornerRadius = radius
                )

                // Subtle chromatic inner refraction ring for HIGH liquid glass
                if (isHigh) {
                    val inset = 1.5.dp.toPx()
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                palette.rimPrismA.copy(alpha = if (isDark) 0.26f else 0.32f),
                                Color.Transparent,
                                palette.rimPrismB.copy(alpha = if (isDark) 0.24f else 0.28f)
                            ),
                            start = Offset.Zero,
                            end = Offset(w, h)
                        ),
                        topLeft = Offset(inset, inset),
                        size = Size((w - inset * 2f).coerceAtLeast(1f), (h - inset * 2f).coerceAtLeast(1f)),
                        cornerRadius = CornerRadius((cornerPx - inset).coerceAtLeast(0f)),
                        style = Stroke(width = 2.dp.toPx()),
                        blendMode = if (isDark) BlendMode.Screen else BlendMode.SrcOver
                    )
                }

                // Caustic light pool drifting inside lower-right corner
                if (ctx.causticsEnabled && isHigh) {
                    val cx = w * (0.78f + 0.12f * sin(phase * 0.55f))
                    val cy = h * (0.85f + 0.08f * cos(phase * 0.45f))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.accentSecondary.copy(alpha = if (isDark) 0.18f else 0.16f),
                                palette.accentPrimary.copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = maxOf(w, h) * 0.56f
                        ),
                        radius = maxOf(w, h) * 0.56f,
                        center = Offset(cx, cy),
                        blendMode = if (isDark) BlendMode.Screen else BlendMode.SrcOver
                    )
                }

                // Animated diagonal specular light sweep ribbon
                if (ctx.specularSweepEnabled && isHigh) {
                    val sweepProgress = ((phase * 0.18f) % 1.8f) - 0.4f
                    val sweepX = w * sweepProgress
                    val band = w * 0.34f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (isDark) 0.09f else 0.28f),
                                palette.accentPrimary.copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            start = Offset(sweepX - band, 0f),
                            end = Offset(sweepX + band, h * 0.85f)
                        ),
                        blendMode = if (isDark) BlendMode.Screen else BlendMode.SrcOver
                    )
                }
            }
        }

        content()
    }
}
