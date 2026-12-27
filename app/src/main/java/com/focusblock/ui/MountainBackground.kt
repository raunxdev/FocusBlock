package com.focusblock.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import com.focusblock.ui.theme.LocalIsDarkTheme
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Atmospheric green used for the ambient glow. */
private val GlowColorDark = Color(0xFF8BD83F)
private val GlowColorLight = Color(0xFF74C42B)
private val LightSkyBg = Color(0xFFF4F7F1)

private fun RidgeLayer.gradientColorsFor(darkTheme: Boolean): List<Color> {
    if (darkTheme) return listOf(topColor, bottomColor)
    return when (seedOffset) {
        0f -> listOf(Color(0xFFCDE2BF), Color(0xFFDCECD1), LightSkyBg)
        3.7f -> listOf(Color(0xFFB3D59E), Color(0xFFCBE2BC), LightSkyBg)
        else -> listOf(Color(0xFF9AC682), Color(0xFFBAD9A7), LightSkyBg)
    }
}

private data class RidgeLayer(
    val topOffset: Float,
    val peakBase: Float,
    val peakAmp: Float,
    val seedOffset: Float,
    val topColor: Color,
    val bottomColor: Color,
    val crestAlpha: Float,
    val envelope: (Float) -> Float,
    val crestOverride: ((Float, Float, Float) -> Float)? = null,
)

private fun gaussian(t: Float, center: Float, width: Float): Float {
    val d = (t - center) / width
    return exp(-d * d)
}

/** Soft-tipped triangle peak: 1 at [center], sloping linearly to 0 at [center] ± [halfWidth]. */
private fun softTriangle(t: Float, center: Float, halfWidth: Float): Float {
    val d = abs(t - center) / halfWidth
    if (d >= 1f) return 0f
    // Slight hyperbolic rounding at the apex so the peak is crisp without looking needle-sharp.
    val smoothAbs = sqrt(d * d + 0.004f) - sqrt(0.004f)
    return max(0f, 1f - smoothAbs / (1f - sqrt(0.004f)))
}

private val BackLayers = listOf(
    // Extreme back: small distant mountains in the centre.
    RidgeLayer(
        topOffset = 0.08f,
        peakBase = 0.22f,
        peakAmp = 0.18f,
        seedOffset = 0f,
        topColor = Color(0xFF152410),
        bottomColor = Color(0xFF060905),
        crestAlpha = 0.28f,
        envelope = { t -> gaussian(t, center = 0.50f, width = 0.24f) * 0.34f },
    ),
)

private val FrontLayers = listOf(
    // Middle layer: medium mountains away from the centre, stronger on the right.
    RidgeLayer(
        topOffset = 0.04f,
        peakBase = 0.16f,
        peakAmp = 0.22f,
        seedOffset = 3.7f,
        topColor = Color(0xFF0F1B0C),
        bottomColor = Color(0xFF040604),
        crestAlpha = 0.32f,
        envelope = { t ->
            gaussian(t, center = 0.78f, width = 0.20f) * 0.42f +
                gaussian(t, center = 0.22f, width = 0.16f) * 0.22f
        },
    ),
    // Front layer: two uneven triangles with crisp peaks near the left and right edges.
    RidgeLayer(
        topOffset = 0.00f,
        peakBase = 0.06f,
        peakAmp = 0.04f,
        seedOffset = 8.1f,
        topColor = Color(0xFF080D07),
        bottomColor = Color.Black,
        crestAlpha = 0.34f,
        envelope = { 0f },
        crestOverride = { t, aspect, seed ->
            val leftTri = softTriangle(t, center = 0.10f, halfWidth = 0.22f) * 0.56f
            val rightTri = softTriangle(t, center = 0.90f, halfWidth = 0.22f) * 0.50f
            val micro = (fbm(t * aspect * 4.5f + seed, seed * 0.5f) - 0.5f) * 0.05f
            val h = 0.06f + max(leftTri, rightTri) + micro
            (1f - h).coerceIn(-0.4f, 1.4f)
        },
    ),
)

/**
 * Back mountain layer and side-edge green glows, drawn behind the protection ring.
 */
private data class CachedRidge(
    val layer: RidgeLayer,
    val layerTop: Float,
    val ridge: Path,
    val crest: Path,
)

private fun buildCachedRidges(
    layers: List<RidgeLayer>,
    left: Float,
    width: Float,
    height: Float,
    bandTop: Float,
    bandHeight: Float,
    aspect: Float,
    peakBase: Float,
    peakAmp: Float,
    seed: Float,
): List<CachedRidge> = layers.map { layer ->
    val layerTop = bandTop + bandHeight * layer.topOffset
    val layerHeight = (height - layerTop).coerceAtLeast(1f)
    val layerSeed = seed + layer.seedOffset
    val scaledAmp = layer.peakAmp * (peakAmp / 0.30f)
    val scaledBase = layer.peakBase + (peakBase - 0.55f) * 0.4f
    val crestY: (Float) -> Float = { t ->
        layer.crestOverride?.invoke(t, aspect, layerSeed)
            ?: crestAt(t, aspect, scaledBase, scaledAmp, layerSeed, layer.envelope)
    }
    CachedRidge(
        layer = layer,
        layerTop = layerTop,
        ridge = ridgePath(left, width, layerTop, layerHeight, crestY),
        crest = crestPath(left, width, layerTop, layerHeight, crestY),
    )
}

@Composable
fun MountainBackground(
    modifier: Modifier = Modifier,
    glowIntensity: Float = 1f,
    topFraction: Float = 0.58f,
    peakBase: Float = 0.55f,
    peakAmp: Float = 0.30f,
    seed: Float = 7f,
    bleed: Dp = 24.dp,
) {
    val darkTheme = LocalIsDarkTheme.current
    val glowColor = if (darkTheme) GlowColorDark else GlowColorLight
    key(darkTheme) {
        Box(
            modifier
                .fillMaxSize()
                .drawWithCache {
                    val bleedPx = bleed.toPx()
                    val left = -bleedPx
                    val width = size.width + bleedPx * 2f
                    val height = size.height
                    val bandTop = height * topFraction
                    val bandHeight = (height - bandTop).coerceAtLeast(1f)
                    val aspect = width / height
                    val horizonCrest = combinedCrestPath(
                        layers = BackLayers + FrontLayers,
                        left = left,
                        width = width,
                        height = height,
                        bandTop = bandTop,
                        bandHeight = bandHeight,
                        aspect = aspect,
                        peakBase = peakBase,
                        peakAmp = peakAmp,
                        seed = seed,
                    )
                    val cachedRidges = buildCachedRidges(
                        layers = BackLayers,
                        left = left,
                        width = width,
                        height = height,
                        bandTop = bandTop,
                        bandHeight = bandHeight,
                        aspect = aspect,
                        peakBase = peakBase,
                        peakAmp = peakAmp,
                        seed = seed,
                    )

                    onDrawBehind {
                        clipRect(left = left, top = 0f, right = left + width, bottom = height) {
                            val glowSteps = 10
                            for (step in glowSteps downTo 1) {
                                val fraction = step / glowSteps.toFloat()
                                val strokeDp = 8f + fraction * 58f
                                val alpha = (1f - fraction * 0.62f) *
                                    (if (darkTheme) 0.095f else 0.055f) *
                                    glowIntensity
                                drawPath(
                                    path = horizonCrest,
                                    color = glowColor.copy(alpha = alpha),
                                    style = Stroke(
                                        width = strokeDp.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round,
                                    ),
                                )
                            }
                            drawCachedRidges(cachedRidges, height, glowIntensity, darkTheme, glowColor)
                        }
                    }
                },
        )
    }
}

/**
 * Mid and foreground mountain ridges drawn on top of the protection ring so
 * the bottom of the ring tucks cleanly behind the peaks.
 */
@Composable
fun MountainForeground(
    modifier: Modifier = Modifier,
    glowIntensity: Float = 1f,
    topFraction: Float = 0.58f,
    peakBase: Float = 0.55f,
    peakAmp: Float = 0.30f,
    seed: Float = 7f,
    bleed: Dp = 24.dp,
) {
    val darkTheme = LocalIsDarkTheme.current
    val glowColor = if (darkTheme) GlowColorDark else GlowColorLight
    key(darkTheme) {
        Box(
            modifier
                .fillMaxSize()
                .drawWithCache {
                    val bleedPx = bleed.toPx()
                    val left = -bleedPx
                    val width = size.width + bleedPx * 2f
                    val height = size.height
                    val bandTop = height * topFraction
                    val bandHeight = (height - bandTop).coerceAtLeast(1f)
                    val aspect = width / height
                    val cachedRidges = buildCachedRidges(
                        layers = FrontLayers,
                        left = left,
                        width = width,
                        height = height,
                        bandTop = bandTop,
                        bandHeight = bandHeight,
                        aspect = aspect,
                        peakBase = peakBase,
                        peakAmp = peakAmp,
                        seed = seed,
                    )

                    onDrawBehind {
                        clipRect(left = left, top = 0f, right = left + width, bottom = height) {
                            drawCachedRidges(cachedRidges, height, glowIntensity, darkTheme, glowColor)
                        }
                    }
                },
        )
    }
}

private fun DrawScope.drawCachedRidges(
    ridges: List<CachedRidge>,
    height: Float,
    glowIntensity: Float,
    darkTheme: Boolean,
    glowColor: Color,
) {
    ridges.forEach { item ->
        val colors = item.layer.gradientColorsFor(darkTheme)
        val brush = if (darkTheme) {
            Brush.verticalGradient(
                colors = colors,
                startY = item.layerTop,
                endY = height,
            )
        } else {
            Brush.verticalGradient(
                0.0f to colors[0],
                0.76f to colors[1],
                0.96f to colors[2],
                1.0f to colors[2],
                startY = item.layerTop,
                endY = height,
            )
        }
        drawPath(path = item.ridge, brush = brush)
        drawPath(
            path = item.crest,
            color = glowColor.copy(alpha = item.layer.crestAlpha * glowIntensity * 0.55f),
            style = Stroke(width = 1.2.dp.toPx()),
        )
    }
}

/**
 * Closed silhouette of the range: filled from the crest down past the bottom of
 * the band so the foot can fade out.
 */
private fun combinedCrestPath(
    layers: List<RidgeLayer>,
    left: Float,
    width: Float,
    height: Float,
    bandTop: Float,
    bandHeight: Float,
    aspect: Float,
    peakBase: Float,
    peakAmp: Float,
    seed: Float,
): Path {
    val path = Path()
    val steps = 240
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val x = left + width * t
        var highestY = height
        for (layer in layers) {
            val layerTop = bandTop + bandHeight * layer.topOffset
            val layerHeight = (height - layerTop).coerceAtLeast(1f)
            val layerSeed = seed + layer.seedOffset
            val scaledAmp = layer.peakAmp * (peakAmp / 0.30f)
            val scaledBase = layer.peakBase + (peakBase - 0.55f) * 0.4f
            val relY = layer.crestOverride?.invoke(t, aspect, layerSeed)
                ?: crestAt(t, aspect, scaledBase, scaledAmp, layerSeed, layer.envelope)
            highestY = min(highestY, layerTop + layerHeight * relY)
        }
        if (i == 0) path.moveTo(x, highestY) else path.lineTo(x, highestY)
    }
    return path
}

private fun ridgePath(
    left: Float,
    width: Float,
    bandTop: Float,
    bandHeight: Float,
    crestY: (Float) -> Float,
): Path {
    val path = Path()
    val steps = 320
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val x = left + width * t
        val y = bandTop + bandHeight * crestY(t)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.lineTo(left + width, bandTop + bandHeight * 1.12f)
    path.lineTo(left, bandTop + bandHeight * 1.12f)
    path.close()
    return path
}

/** The crest line on its own, without closing it into a silhouette. */
private fun crestPath(
    left: Float,
    width: Float,
    bandTop: Float,
    bandHeight: Float,
    crestY: (Float) -> Float,
): Path {
    val path = Path()
    val steps = 320
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val x = left + width * t
        val y = bandTop + bandHeight * crestY(t)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    return path
}

/**
 * Crest height at [t] (0..1 across the width), as a fraction of the band where
 * 0 is the top of the band and 1 is its bottom.
 *
 * Fractal noise alone gives rounded blobs; the extra "ridged" term (1 - |2n-1|)
 * folds it into sharp summits, which is what reads as a mountain range.
 */
private fun crestAt(
    t: Float,
    aspect: Float,
    peakBase: Float,
    peakAmp: Float,
    seed: Float,
    envelope: (Float) -> Float,
): Float {
    val x = t * aspect
    val n = fbm(x * 3.4f + seed * 1.37f, seed * 0.71f)
    val ridged = 1f - abs(2f * vnoise(x * 7.8f + seed, seed * 0.3f) - 1f)
    val noiseTerm = (n - 0.5f) * 1.35f + (ridged - 0.5f) * 0.70f
    val height = peakBase + envelope(t) + peakAmp * noiseTerm * (0.35f + envelope(t))
    // height is expressed bottom-up (larger = higher), convert to top-down band units.
    return (1f - height).coerceIn(-0.4f, 1.4f)
}

/* ------------------------------ noise ----------------------------------- */

private fun hashU(x: Int, y: Int): Int {
    var n = (x * 1664525) xor (y * 22695477 + 12345)
    n = n xor (n ushr 15)
    n *= -2048144789
    n = n xor (n ushr 13)
    n *= -1028477387
    n = n xor (n ushr 16)
    return n
}

private fun hash2(x: Float, y: Float): Float {
    val cell = hashU(floor(x).toInt() + 32768, floor(y).toInt() + 32768).toLong() and 0xFFFFFFFFL
    return cell / 4294967295f
}

private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

private fun vnoise(x: Float, y: Float): Float {
    val ix = floor(x)
    val iy = floor(y)
    val fx = x - ix
    val fy = y - iy
    val ux = fx * fx * (3f - 2f * fx)
    val uy = fy * fy * (3f - 2f * fy)
    val a = hash2(x, y)
    val b = hash2(x + 1f, y)
    val c = hash2(x, y + 1f)
    val d = hash2(x + 1f, y + 1f)
    return mix(mix(a, b, ux), mix(c, d, ux), uy)
}

/** Five octaves with the same rotation as the reference shader, so the ridge keeps its character. */
private fun fbm(x0: Float, y0: Float): Float {
    var x = x0
    var y = y0
    var v = 0f
    var a = 0.5f
    repeat(5) {
        v += a * vnoise(x, y)
        val nx = (0.8f * x - 0.6f * y) * 2.03f + 11.7f
        val ny = (0.6f * x + 0.8f * y) * 2.03f + 11.7f
        x = nx
        y = ny
        a *= 0.5f
    }
    return v
}
