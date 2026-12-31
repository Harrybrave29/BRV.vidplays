package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AppThemeMode
import com.example.ui.theme.AuroraCobalt
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraTeal
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.OceanAbyss
import com.example.ui.theme.OceanDeep
import com.example.ui.theme.OceanVoid
import com.example.ui.theme.PearlCanvas
import com.example.ui.theme.PearlDeep
import com.example.ui.theme.PearlMist
import com.example.ui.theme.PrismAqua
import com.example.ui.theme.PrismBlue
import com.example.ui.theme.PrismIndigo
import com.example.ui.theme.PrismSky
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Produces a monotonic animation phase stored in a [State] holder so callers read [State.value]
 * strictly inside draw scopes (`Canvas`), eliminating per-frame recomposition and waiting one
 * frame on launch so SurfaceSyncGroup finishes immediately.
 */
@Composable
fun rememberAuroraPhaseState(motionSpeed: Float): State<Float> {
    val phaseState = remember { mutableFloatStateOf(0f) }
    val speedHolder = remember { mutableFloatStateOf(motionSpeed) }
    speedHolder.floatValue = motionSpeed

    val isPreview = LocalInspectionMode.current
    if (!isPreview) {
        LaunchedEffect(Unit) {
            withFrameNanos { }
            var lastNanos = 0L
            while (true) {
                withFrameNanos { nanos ->
                    if (lastNanos != 0L) {
                        val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        phaseState.floatValue += dt * speedHolder.floatValue
                    }
                    lastNanos = nanos
                }
            }
        }
    }
    return phaseState
}

data class AuroraBackdropBuffers(
    val sharp: ImageBitmap? = null,
    val blurred: ImageBitmap? = null
)

@Composable
fun rememberThemeBackdropBuffers(
    themeMode: AppThemeMode,
    blurRadiusPx: Float
): AuroraBackdropBuffers {
    val context = LocalContext.current
    val baseBitmapState = remember { mutableStateOf<Bitmap?>(null) }
    val buffersState = remember { mutableStateOf(AuroraBackdropBuffers()) }

    val blurBucket = (blurRadiusPx / 2f).roundToInt().coerceIn(0, 20)
    val resId = when (themeMode) {
        AppThemeMode.DEEP_OCEAN_AURORA -> R.drawable.img_aurora_backdrop
        AppThemeMode.LIQUID_GLASS_STYLE -> R.drawable.img_liquid_glass_bg
    }

    LaunchedEffect(context, resId) {
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeResource(context.resources, resId, boundsOpts)
                val targetW = 160
                var sample = 1
                while (boundsOpts.outWidth / (sample * 2) >= targetW) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val raw = BitmapFactory.decodeResource(context.resources, resId, opts)
                    ?: return@runCatching null
                val aspect = raw.height.toFloat() / raw.width.coerceAtLeast(1)
                val scaledH = (targetW * aspect).roundToInt().coerceIn(120, 320)
                val scaled = Bitmap.createScaledBitmap(raw, targetW, scaledH, true)
                if (scaled !== raw) raw.recycle()
                scaled
            }.getOrNull()
        }
        baseBitmapState.value = decoded
        if (decoded != null) {
            val sharpImg = decoded.asImageBitmap()
            buffersState.value = AuroraBackdropBuffers(sharp = sharpImg, blurred = sharpImg)
        }
    }

    LaunchedEffect(baseBitmapState.value, blurBucket) {
        val source = baseBitmapState.value ?: return@LaunchedEffect
        val sharpImg = buffersState.value.sharp ?: source.asImageBitmap()
        if (blurBucket == 0) {
            buffersState.value = AuroraBackdropBuffers(sharp = sharpImg, blurred = sharpImg)
            return@LaunchedEffect
        }
        val blurredBitmap = withContext(Dispatchers.Default) {
            val passRadius = (blurBucket * 0.85f).roundToInt().coerceIn(1, 14)
            fastBoxBlur(source, passRadius)
        }
        buffersState.value = AuroraBackdropBuffers(
            sharp = sharpImg,
            blurred = blurredBitmap.asImageBitmap()
        )
    }

    return buffersState.value
}

private fun fastBoxBlur(src: Bitmap, radius: Int): Bitmap {
    val w = src.width
    val h = src.height
    val pixels = IntArray(w * h)
    src.getPixels(pixels, 0, w, 0, 0, w, h)
    val temp = IntArray(w * h)

    repeat(2) {
        for (y in 0 until h) {
            val rowOffset = y * w
            var sumR = 0
            var sumG = 0
            var sumB = 0
            val div = radius * 2 + 1
            for (k in -radius..radius) {
                val px = pixels[rowOffset + k.coerceIn(0, w - 1)]
                sumR += (px shr 16) and 0xFF
                sumG += (px shr 8) and 0xFF
                sumB += px and 0xFF
            }
            for (x in 0 until w) {
                temp[rowOffset + x] = (0xFF shl 24) or
                    ((sumR / div) shl 16) or
                    ((sumG / div) shl 8) or
                    (sumB / div)
                val addIdx = (x + radius + 1).coerceIn(0, w - 1)
                val remIdx = (x - radius).coerceIn(0, w - 1)
                val pAdd = pixels[rowOffset + addIdx]
                val pRem = pixels[rowOffset + remIdx]
                sumR += ((pAdd shr 16) and 0xFF) - ((pRem shr 16) and 0xFF)
                sumG += ((pAdd shr 8) and 0xFF) - ((pRem shr 8) and 0xFF)
                sumB += (pAdd and 0xFF) - (pRem and 0xFF)
            }
        }
        for (x in 0 until w) {
            var sumR = 0
            var sumG = 0
            var sumB = 0
            val div = radius * 2 + 1
            for (k in -radius..radius) {
                val px = temp[k.coerceIn(0, h - 1) * w + x]
                sumR += (px shr 16) and 0xFF
                sumG += (px shr 8) and 0xFF
                sumB += px and 0xFF
            }
            for (y in 0 until h) {
                pixels[y * w + x] = (0xFF shl 24) or
                    ((sumR / div) shl 16) or
                    ((sumG / div) shl 8) or
                    (sumB / div)
                val addY = (y + radius + 1).coerceIn(0, h - 1)
                val remY = (y - radius).coerceIn(0, h - 1)
                val pAdd = temp[addY * w + x]
                val pRem = temp[remY * w + x]
                sumR += ((pAdd shr 16) and 0xFF) - ((pRem shr 16) and 0xFF)
                sumG += ((pAdd shr 8) and 0xFF) - ((pRem shr 8) and 0xFF)
                sumB += (pAdd and 0xFF) - (pRem and 0xFF)
            }
        }
    }

    return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
}

fun DrawScope.drawThemeBackdropScene(
    themeMode: AppThemeMode,
    phase: Float,
    glowBoost: Boolean,
    rootWidth: Float = size.width,
    rootHeight: Float = size.height,
    originOffset: Offset = Offset.Zero,
    backdropBitmap: ImageBitmap? = null,
    drawArtwork: Boolean = false,
    drawFullDetails: Boolean = true,
    refractionOffset: Offset = Offset.Zero
) {
    val w = rootWidth.coerceAtLeast(1f)
    val h = rootHeight.coerceAtLeast(1f)
    val ox = -originOffset.x + refractionOffset.x
    val oy = -originOffset.y + refractionOffset.y
    val boost = if (glowBoost) 1.32f else 1.0f
    val isDark = themeMode == AppThemeMode.DEEP_OCEAN_AURORA

    drawRect(
        brush = Brush.verticalGradient(
            colors = if (isDark) {
                listOf(OceanVoid, OceanDeep, OceanAbyss, OceanVoid)
            } else {
                listOf(PearlCanvas, PearlMist, PearlDeep, PearlCanvas)
            },
            startY = oy,
            endY = oy + h
        )
    )

    if (drawArtwork && backdropBitmap != null) {
        val imgW = backdropBitmap.width.toFloat()
        val imgH = backdropBitmap.height.toFloat()
        val scale = maxOf(w / imgW, h / imgH)
        val drawW = imgW * scale
        val drawH = imgH * scale
        val driftX = sin(phase * 0.14f) * (w * 0.015f)
        val driftY = cos(phase * 0.11f) * (h * 0.012f)
        drawImage(
            image = backdropBitmap,
            dstOffset = IntOffset(
                x = (ox + (w - drawW) / 2f + driftX).roundToInt(),
                y = (oy + (h - drawH) / 2f + driftY).roundToInt()
            ),
            dstSize = IntSize(drawW.roundToInt(), drawH.roundToInt()),
            alpha = if (isDark) 0.72f else 0.80f
        )
    }

    val c1 = if (isDark) AuroraCyan else PrismSky
    val c2 = if (isDark) AuroraTeal else PrismAqua
    val c3 = if (isDark) AuroraViolet else PrismIndigo
    val c4 = if (isDark) AuroraCobalt else PrismBlue
    val blend = if (isDark) BlendMode.Screen else BlendMode.SrcOver
    val baseAlpha = if (isDark) 0.30f else 0.17f

    val orb1Center = Offset(
        x = ox + w * (0.24f + 0.16f * sin(phase * 0.31f)),
        y = oy + h * (0.20f + 0.08f * cos(phase * 0.23f))
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                c1.copy(alpha = (baseAlpha * boost).coerceAtMost(0.56f)),
                c2.copy(alpha = (baseAlpha * 0.45f * boost).coerceAtMost(0.28f)),
                Color.Transparent
            ),
            center = orb1Center,
            radius = w * 0.72f
        ),
        radius = w * 0.72f,
        center = orb1Center,
        blendMode = blend
    )

    val orb2Center = Offset(
        x = ox + w * (0.80f + 0.14f * cos(phase * 0.27f)),
        y = oy + h * (0.44f + 0.11f * sin(phase * 0.19f))
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                c3.copy(alpha = (baseAlpha * boost).coerceAtMost(0.56f)),
                c4.copy(alpha = (baseAlpha * 0.50f * boost).coerceAtMost(0.32f)),
                Color.Transparent
            ),
            center = orb2Center,
            radius = w * 0.68f
        ),
        radius = w * 0.68f,
        center = orb2Center,
        blendMode = blend
    )

    val orb3Center = Offset(
        x = ox + w * (0.38f + 0.22f * sin(phase * 0.21f + 1.4f)),
        y = oy + h * (0.76f + 0.09f * cos(phase * 0.29f + 0.7f))
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                c2.copy(alpha = (baseAlpha * 0.92f * boost).coerceAtMost(0.52f)),
                c4.copy(alpha = (baseAlpha * 0.40f * boost).coerceAtMost(0.24f)),
                Color.Transparent
            ),
            center = orb3Center,
            radius = w * 0.74f
        ),
        radius = w * 0.74f,
        center = orb3Center,
        blendMode = blend
    )

    if (!drawFullDetails) return

    val ribbonAlpha = if (isDark) 0.18f else 0.14f
    drawAuroraRibbon(
        originX = ox,
        originY = oy,
        w = w,
        h = h,
        baseY = h * 0.28f,
        amplitude = h * 0.07f,
        thickness = h * 0.11f,
        phase = phase * 0.42f,
        colorA = c1.copy(alpha = (ribbonAlpha * boost).coerceAtMost(0.34f)),
        colorB = c2.copy(alpha = (ribbonAlpha * 0.72f * boost).coerceAtMost(0.24f)),
        blendMode = blend
    )

    drawAuroraRibbon(
        originX = ox,
        originY = oy,
        w = w,
        h = h,
        baseY = h * 0.60f,
        amplitude = h * 0.085f,
        thickness = h * 0.13f,
        phase = -phase * 0.34f + 2.1f,
        colorA = c4.copy(alpha = (ribbonAlpha * boost).coerceAtMost(0.34f)),
        colorB = c3.copy(alpha = (ribbonAlpha * 0.76f * boost).coerceAtMost(0.26f)),
        blendMode = blend
    )

    val bokehCount = 10
    for (i in 0 until bokehCount) {
        val seed = i * 1.73f
        val bx = ox + w * (0.08f + 0.84f * (0.5f + 0.5f * sin(seed + phase * (0.12f + i * 0.015f))))
        val by = oy + h * ((i / bokehCount.toFloat() + phase * (0.018f + (i % 3) * 0.008f)) % 1f)
        val br = w * (0.009f + (i % 4) * 0.0045f)
        val orbColor = when (i % 3) {
            0 -> if (isDark) AuroraCyan else Color.White
            1 -> if (isDark) AuroraTeal else PrismSky
            else -> if (isDark) AuroraViolet else PrismIndigo
        }
        drawCircle(
            color = orbColor.copy(alpha = ((if (isDark) 0.26f else 0.35f) * boost).coerceAtMost(0.55f)),
            radius = br,
            center = Offset(bx, by),
            blendMode = blend
        )
    }
}

private fun DrawScope.drawAuroraRibbon(
    originX: Float,
    originY: Float,
    w: Float,
    h: Float,
    baseY: Float,
    amplitude: Float,
    thickness: Float,
    phase: Float,
    colorA: Color,
    colorB: Color,
    blendMode: BlendMode
) {
    val steps = 8
    val path = Path()
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val x = originX + t * w
        val wave = sin(t * PI.toFloat() * 1.8f + phase) * amplitude
        val y = originY + baseY + wave
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    for (i in steps downTo 0) {
        val t = i / steps.toFloat()
        val x = originX + t * w
        val wave = sin(t * PI.toFloat() * 1.8f + phase + 0.9f) * amplitude * 0.85f
        val y = originY + baseY + wave + thickness
        path.lineTo(x, y)
    }
    path.close()
    drawPath(
        path = path,
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, colorA, colorB, Color.Transparent),
            startX = originX,
            endX = originX + w
        ),
        blendMode = blendMode
    )
}

@Composable
fun ThemeBackdropCanvas(
    themeMode: AppThemeMode,
    phaseState: State<Float>,
    glowBoost: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = themeMode == AppThemeMode.DEEP_OCEAN_AURORA
    val resId = if (isDark) R.drawable.img_aurora_backdrop else R.drawable.img_liquid_glass_bg
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(OceanVoid, OceanDeep, OceanAbyss, OceanVoid)
                    } else {
                        listOf(PearlCanvas, PearlMist, PearlDeep, PearlCanvas)
                    }
                )
            )
        }

        AsyncImage(
            model = resId,
            contentDescription = stringResource(R.string.cd_backdrop),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            alpha = if (isDark) 0.58f else 0.78f,
            modifier = Modifier.fillMaxSize()
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawThemeBackdropScene(
                themeMode = themeMode,
                phase = phaseState.value,
                glowBoost = glowBoost,
                drawArtwork = false,
                drawFullDetails = true
            )
        }
    }
}
