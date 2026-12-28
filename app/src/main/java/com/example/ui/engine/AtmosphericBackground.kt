package com.example.ui.engine

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import com.example.data.model.AtmosphericState
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Hardware-accelerated 60FPS/120FPS procedural atmospheric background engine.
 * Morphs smoothly over 1.5s whenever [state] changes and automatically honors
 * Android system reduced-motion settings (ANIMATOR_DURATION_SCALE == 0f).
 */
@Composable
fun AtmosphericBackground(
    state: AtmosphericState,
    intensity: Float = 1.0f,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val reducedMotion = remember(context) {
        runCatching {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }

    val particleField = remember { AtmosphericParticleField() }
    var elapsedSeconds by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val delta = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsedSeconds += delta
                }
                lastNanos = frameNanos
            }
        }
    }

    var previousState by remember { mutableStateOf(state) }
    var currentState by remember { mutableStateOf(state) }
    val blendProgress = remember { Animatable(1f) }

    LaunchedEffect(state, reducedMotion) {
        if (state != currentState) {
            previousState = currentState
            currentState = state
            if (reducedMotion) {
                blendProgress.snapTo(1f)
            } else {
                blendProgress.snapTo(0f)
                blendProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = AtmosphericEngineConfig.crossFadeDurationMs,
                        easing = FastOutSlowInEasing,
                    ),
                )
            }
        }
    }

    val clampedIntensity = intensity.coerceIn(0.3f, 1.6f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = if (reducedMotion) 12.5f else elapsedSeconds
        val mix = blendProgress.value

        if (mix < 0.999f) {
            renderAtmosphericLayer(
                state = previousState,
                timeSec = t,
                alpha = 1f,
                intensity = clampedIntensity,
                field = particleField,
            )
        }
        renderAtmosphericLayer(
            state = currentState,
            timeSec = t,
            alpha = mix,
            intensity = clampedIntensity,
            field = particleField,
        )

        // Subtle dark top vignette for crisp typography and glassmorphic legibility
        val vignetteAlpha = lerpFloat(
            paletteForState(previousState).vignetteAlpha,
            paletteForState(currentState).vignetteAlpha,
            mix,
        )
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Black.copy(alpha = vignetteAlpha),
                0.30f to Color.Black.copy(alpha = vignetteAlpha * 0.45f),
                0.65f to Color.Transparent,
                1f to Color.Black.copy(alpha = 0.28f),
            ),
            size = size,
        )
    }
}

private fun DrawScope.renderAtmosphericLayer(
    state: AtmosphericState,
    timeSec: Float,
    alpha: Float,
    intensity: Float,
    field: AtmosphericParticleField,
) {
    if (alpha <= 0.001f) return
    val palette = paletteForState(state)
    val maxA = (AtmosphericEngineConfig.maxAlpha * intensity).coerceIn(0.05f, 0.28f)

    // Base sky vertical gradient
    drawRect(
        brush = Brush.verticalGradient(
            0f to palette.top.copy(alpha = alpha),
            0.52f to palette.mid.copy(alpha = alpha),
            1f to palette.bottom.copy(alpha = alpha),
        ),
        size = size,
    )

    when (state) {
        AtmosphericState.CLEAR_DAY -> {
            drawSolarGlow(timeSec, alpha)
            drawLightMotes(field.motes, timeSec, alpha * (maxA * 0.85f), Color(0xFFFFF4D6))
        }
        AtmosphericState.PARTLY_CLOUDY_DAY -> {
            drawSolarGlow(timeSec, alpha * 0.72f)
            drawVolumetricClouds(
                clouds = field.clouds,
                timeSec = timeSec,
                tint = Color(0xFFEAF3FF),
                alpha = alpha * maxA * 0.92f,
                count = 16,
            )
        }
        AtmosphericState.OVERCAST_DAY -> {
            drawVolumetricClouds(
                clouds = field.clouds,
                timeSec = timeSec,
                tint = Color(0xFFBAC8D8),
                alpha = alpha * maxA * 0.98f,
                count = 20,
            )
        }
        AtmosphericState.LIGHT_RAIN_DAY -> {
            drawVolumetricClouds(
                clouds = field.clouds,
                timeSec = timeSec,
                tint = Color(0xFF8FA6C0),
                alpha = alpha * maxA * 0.88f,
                count = 16,
            )
            drawRainStreaks(
                drops = field.rainDrops,
                timeSec = timeSec,
                tint = Color(0xFFCFE6FF),
                alpha = alpha * maxA * 0.90f,
                maxCount = 58,
                windSlope = 0.14f,
                speedMultiplier = 0.78f,
            )
        }
        AtmosphericState.HEAVY_RAIN_DAY -> {
            drawVolumetricClouds(
                clouds = field.clouds,
                timeSec = timeSec,
                tint = Color(0xFF60768F),
                alpha = alpha * maxA,
                count = 20,
            )
            drawRainStreaks(
                drops = field.rainDrops,
                timeSec = timeSec,
                tint = Color(0xFFB7D6F5),
                alpha = alpha * maxA,
                maxCount = field.rainDrops.size,
                windSlope = 0.22f,
                speedMultiplier = 1.25f,
            )
        }
        AtmosphericState.THUNDERSTORM -> {
            drawVolumetricClouds(
                clouds = field.clouds,
                timeSec = timeSec,
                tint = Color(0xFF494263),
                alpha = alpha * maxA * 0.95f,
                count = 20,
            )
            drawSheetLightning(timeSec, alpha)
            drawRainStreaks(
                drops = field.rainDrops,
                timeSec = timeSec,
                tint = Color(0xFFCBD5F5),
                alpha = alpha * maxA * 0.95f,
                maxCount = field.rainDrops.size,
                windSlope = 0.26f,
                speedMultiplier = 1.35f,
            )
        }
        AtmosphericState.FOG_MIST -> {
            drawMistBands(timeSec, alpha * maxA * 0.95f, Color(0xFFD5E1ED))
        }
        AtmosphericState.BLIZZARD_SNOW -> {
            drawVolumetricClouds(
                clouds = field.clouds,
                timeSec = timeSec,
                tint = Color(0xFFD7E7F7),
                alpha = alpha * maxA * 0.65f,
                count = 14,
            )
            drawSnowFlakes(
                flakes = field.snowFlakes,
                timeSec = timeSec,
                tint = Color(0xFFF1F7FF),
                alpha = alpha * maxA * 0.98f,
            )
        }
        AtmosphericState.CLEAR_NIGHT -> {
            drawStars(field.stars, timeSec, alpha)
            drawLunarHalo(timeSec, alpha)
        }
        AtmosphericState.CLOUDY_NIGHT -> {
            drawStars(field.stars, timeSec, alpha * 0.45f)
            drawLunarHalo(timeSec, alpha * 0.7f)
            drawVolumetricClouds(
                clouds = field.clouds,
                timeSec = timeSec,
                tint = Color(0xFF94A3B8),
                alpha = alpha * maxA * 0.78f,
                count = 16,
            )
            // Subtle silver lunar edge lining
            drawVolumetricClouds(
                clouds = field.clouds,
                timeSec = timeSec,
                tint = Color(0xFFE2E8F0),
                alpha = alpha * 0.06f,
                count = 8,
                yOffsetFraction = -0.02f,
            )
        }
        AtmosphericState.RAIN_NIGHT -> {
            drawLunarHalo(timeSec, alpha * 0.35f)
            drawVolumetricClouds(
                clouds = field.clouds,
                timeSec = timeSec,
                tint = Color(0xFF64748B),
                alpha = alpha * maxA * 0.72f,
                count = 18,
            )
            drawRainStreaks(
                drops = field.rainDrops,
                timeSec = timeSec,
                tint = Color(0xFFCBD5E1),
                alpha = alpha * maxA * 0.85f,
                maxCount = 85,
                windSlope = 0.16f,
                speedMultiplier = 1.0f,
            )
        }
        AtmosphericState.SNOW_NIGHT -> {
            drawStars(field.stars, timeSec, alpha * 0.55f)
            drawLunarHalo(timeSec, alpha * 0.6f)
            drawSnowFlakes(
                flakes = field.snowFlakes,
                timeSec = timeSec,
                tint = Color(0xFFE2EEFF),
                alpha = alpha * maxA * 0.92f,
            )
        }
    }
}

private fun DrawScope.drawSolarGlow(timeSec: Float, alpha: Float) {
    val pulse = 1f + 0.04f * sin(timeSec * 0.35f)
    val center = Offset(size.width * 0.86f, size.height * 0.11f)
    val blur = AtmosphericEngineConfig.blurIntensity

    // Wide diffused atmospheric bloom
    drawCircle(
        brush = Brush.radialGradient(
            0f to Color(0xFFFFE59D).copy(alpha = 0.18f * alpha),
            0.35f to Color(0xFFFBBF24).copy(alpha = 0.10f * alpha),
            0.70f to Color(0xFF7DD3FC).copy(alpha = 0.04f * alpha),
            1f to Color.Transparent,
            center = center,
            radius = size.width * 0.95f * blur * pulse,
        ),
        radius = size.width * 0.95f * blur * pulse,
        center = center,
    )

    // Soft core lens flare bloom
    drawCircle(
        brush = Brush.radialGradient(
            0f to Color(0xFFFFFBEB).copy(alpha = 0.18f * alpha),
            0.45f to Color(0xFFFDE68A).copy(alpha = 0.08f * alpha),
            1f to Color.Transparent,
            center = center,
            radius = size.width * 0.32f * blur,
        ),
        radius = size.width * 0.32f * blur,
        center = center,
    )

    // Subtle secondary diagonal bloom
    val flareCenter = Offset(size.width * 0.52f, size.height * 0.28f)
    drawCircle(
        brush = Brush.radialGradient(
            0f to Color(0xFFFFF7D6).copy(alpha = 0.06f * alpha),
            1f to Color.Transparent,
            center = flareCenter,
            radius = size.width * 0.24f,
        ),
        radius = size.width * 0.24f,
        center = flareCenter,
    )
}

private fun DrawScope.drawLunarHalo(timeSec: Float, alpha: Float) {
    val breathe = 1f + 0.03f * sin(timeSec * 0.25f)
    val center = Offset(size.width * 0.80f, size.height * 0.13f)
    val blur = AtmosphericEngineConfig.blurIntensity

    // Wide celestial night halo
    drawCircle(
        brush = Brush.radialGradient(
            0f to Color(0xFFE2E8F0).copy(alpha = 0.15f * alpha),
            0.35f to Color(0xFF93C5FD).copy(alpha = 0.07f * alpha),
            0.70f to Color(0xFF3B82F6).copy(alpha = 0.03f * alpha),
            1f to Color.Transparent,
            center = center,
            radius = size.width * 0.62f * blur * breathe,
        ),
        radius = size.width * 0.62f * blur * breathe,
        center = center,
    )

    // Feathered soft crescent suggestion (pure radial gradient overlap, zero hard edges)
    val moonRadius = size.minDimension * 0.055f
    drawCircle(
        brush = Brush.radialGradient(
            0f to Color(0xFFF8FAFC).copy(alpha = 0.18f * alpha),
            0.65f to Color(0xFFCBD5E1).copy(alpha = 0.11f * alpha),
            1f to Color.Transparent,
            center = center,
            radius = moonRadius * 1.4f,
        ),
        radius = moonRadius * 1.4f,
        center = center,
    )
    // Soft shadow feathering to shape a serene crescent without sharp clipping
    val shadowOffset = Offset(center.x - moonRadius * 0.42f, center.y - moonRadius * 0.22f)
    drawCircle(
        brush = Brush.radialGradient(
            0f to Color(0xFF060E1F).copy(alpha = 0.88f * alpha),
            0.68f to Color(0xFF060E1F).copy(alpha = 0.45f * alpha),
            1f to Color.Transparent,
            center = shadowOffset,
            radius = moonRadius * 1.08f,
        ),
        radius = moonRadius * 1.08f,
        center = shadowOffset,
    )
}

private fun DrawScope.drawVolumetricClouds(
    clouds: List<CloudPuffSeed>,
    timeSec: Float,
    tint: Color,
    alpha: Float,
    count: Int,
    yOffsetFraction: Float = 0f,
) {
    val speedScale = AtmosphericEngineConfig.driftSpeed
    val blur = AtmosphericEngineConfig.blurIntensity
    val safeCount = count.coerceAtMost(clouds.size)

    for (i in 0 until safeCount) {
        val c = clouds[i]
        // 3 parallax depth layers taking ~90s, ~65s, and ~48s to cross screen
        val crossingPeriodSec = when (c.depthLayer) {
            0 -> 90f
            1 -> 65f
            else -> 48f
        }
        val travel = (timeSec * speedScale / crossingPeriodSec)
        val wrappedX = ((c.baseX + travel) % 1.6f) - 0.3f
        val gentleY = c.baseY + yOffsetFraction + 0.012f * sin(timeSec * 0.09f + c.phase)

        val cx = wrappedX * size.width
        val cy = gentleY * size.height
        val rx = c.radiusX * size.width * blur
        val ry = c.radiusY * size.height * blur
        val puffAlpha = (alpha * c.alphaFactor).coerceIn(0f, AtmosphericEngineConfig.maxAlpha)

        scale(scaleX = 1f, scaleY = (ry / rx).coerceAtLeast(0.25f), pivot = Offset(cx, cy)) {
            drawCircle(
                brush = Brush.radialGradient(
                    0f to tint.copy(alpha = puffAlpha),
                    0.50f to tint.copy(alpha = puffAlpha * 0.45f),
                    1f to Color.Transparent,
                    center = Offset(cx, cy),
                    radius = rx,
                ),
                radius = rx,
                center = Offset(cx, cy),
            )
        }
    }
}

private fun DrawScope.drawMistBands(
    timeSec: Float,
    alpha: Float,
    tint: Color,
) {
    val speedScale = AtmosphericEngineConfig.driftSpeed
    for (i in 0 until 6) {
        val period = 60f + i * 11f
        val offsetX = (((timeSec * speedScale / period) + i * 0.23f) % 1.8f) - 0.4f
        val y = (0.14f + i * 0.145f) * size.height
        val bandHeight = size.height * (0.14f + (i % 3) * 0.04f)
        val bandAlpha = (alpha * (0.55f + (i % 2) * 0.25f)).coerceIn(0f, AtmosphericEngineConfig.maxAlpha)

        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                0.5f to tint.copy(alpha = bandAlpha),
                1f to Color.Transparent,
                startY = y - bandHeight,
                endY = y + bandHeight,
            ),
            topLeft = Offset(0f, y - bandHeight),
            size = Size(size.width, bandHeight * 2f),
        )

        val cx = offsetX * size.width
        val rx = size.width * 0.72f
        scale(scaleX = 1f, scaleY = 0.28f, pivot = Offset(cx, y)) {
            drawCircle(
                brush = Brush.radialGradient(
                    0f to tint.copy(alpha = bandAlpha * 0.75f),
                    1f to Color.Transparent,
                    center = Offset(cx, y),
                    radius = rx,
                ),
                radius = rx,
                center = Offset(cx, y),
            )
        }
    }
}

private fun DrawScope.drawRainStreaks(
    drops: List<RainDropSeed>,
    timeSec: Float,
    tint: Color,
    alpha: Float,
    maxCount: Int,
    windSlope: Float,
    speedMultiplier: Float,
) {
    val count = maxCount.coerceAtMost(drops.size)
    for (i in 0 until count) {
        val d = drops[i]
        val yNorm = (d.y + timeSec * d.speed * speedMultiplier) % 1.18f - 0.09f
        val xNorm = (d.x + yNorm * windSlope + 2f) % 1.12f - 0.06f

        val start = Offset(xNorm * size.width, yNorm * size.height)
        val lenPx = d.length * size.height
        val end = Offset(start.x + lenPx * windSlope, start.y + lenPx)
        val dropAlpha = (alpha * (0.35f + d.depth * 0.65f)).coerceIn(0f, AtmosphericEngineConfig.maxAlpha)
        val strokeW = (0.9f + d.depth * 2.1f) * density

        drawLine(
            brush = Brush.linearGradient(
                0f to Color.Transparent,
                0.65f to tint.copy(alpha = dropAlpha * 0.75f),
                1f to tint.copy(alpha = dropAlpha),
                start = start,
                end = end,
            ),
            start = start,
            end = end,
            strokeWidth = strokeW,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawSnowFlakes(
    flakes: List<SnowFlakeSeed>,
    timeSec: Float,
    tint: Color,
    alpha: Float,
) {
    for (i in flakes.indices) {
        val f = flakes[i]
        val yNorm = (f.y + timeSec * f.fallSpeed) % 1.12f - 0.06f
        val sway = sin(timeSec * f.swayFreq + f.phase) * f.swayAmp
        val xNorm = (f.x + sway + 1f) % 1f

        val cx = xNorm * size.width
        val cy = yNorm * size.height
        val r = f.radius * density * AtmosphericEngineConfig.blurIntensity
        val flakeAlpha = (alpha * (0.35f + f.depth * 0.65f)).coerceIn(0f, AtmosphericEngineConfig.maxAlpha)

        // Soft bokeh radial gradient (zero hard edges)
        drawCircle(
            brush = Brush.radialGradient(
                0f to tint.copy(alpha = flakeAlpha),
                0.5f to tint.copy(alpha = flakeAlpha * 0.45f),
                1f to Color.Transparent,
                center = Offset(cx, cy),
                radius = r,
            ),
            radius = r,
            center = Offset(cx, cy),
        )
    }
}

private fun DrawScope.drawStars(
    stars: List<StarSeed>,
    timeSec: Float,
    alpha: Float,
) {
    for (i in stars.indices) {
        val s = stars[i]
        val twinkle = 0.45f + 0.55f * (0.5f + 0.5f * sin(timeSec * s.twinkleFreq + s.phase))
        val cx = s.x * size.width
        val cy = s.y * size.height
        val r = s.radius * density * 1.9f
        val starAlpha = (s.baseAlpha * twinkle * alpha).coerceIn(0f, AtmosphericEngineConfig.maxAlpha)

        drawCircle(
            brush = Brush.radialGradient(
                0f to Color(0xFFF8FAFC).copy(alpha = starAlpha),
                0.45f to Color(0xFFBFDBFE).copy(alpha = starAlpha * 0.4f),
                1f to Color.Transparent,
                center = Offset(cx, cy),
                radius = r,
            ),
            radius = r,
            center = Offset(cx, cy),
        )
    }
}

private fun DrawScope.drawLightMotes(
    motes: List<MoteSeed>,
    timeSec: Float,
    alpha: Float,
    tint: Color,
) {
    val speed = AtmosphericEngineConfig.driftSpeed
    for (i in motes.indices) {
        val m = motes[i]
        val xNorm = (m.x + timeSec * m.speedX * speed) % 1.1f - 0.05f
        val yNorm = (m.y + timeSec * m.speedY * speed + 0.02f * sin(timeSec * 0.3f + m.phase) + 1f) % 0.8f
        val cx = xNorm * size.width
        val cy = yNorm * size.height
        val r = m.radius * density
        val a = (alpha * (0.4f + 0.4f * sin(timeSec * 0.5f + m.phase))).coerceIn(0f, AtmosphericEngineConfig.maxAlpha)

        drawCircle(
            brush = Brush.radialGradient(
                0f to tint.copy(alpha = a),
                1f to Color.Transparent,
                center = Offset(cx, cy),
                radius = r,
            ),
            radius = r,
            center = Offset(cx, cy),
        )
    }
}

/**
 * Multi-pulse internal sheet lightning illuminating clouds softly from within (no zig-zag bolts).
 */
private fun DrawScope.drawSheetLightning(timeSec: Float, alpha: Float) {
    val cycle = timeSec % 8.5f
    val pulse1 = exp(-((cycle - 2.1f) * (cycle - 2.1f)) / 0.012f)
    val pulse2 = exp(-((cycle - 2.34f) * (cycle - 2.34f)) / 0.020f) * 0.85f
    val pulse3 = exp(-((cycle - 6.4f) * (cycle - 6.4f)) / 0.016f) * 0.65f
    val flash = (pulse1 + pulse2 + pulse3).coerceIn(0f, 1f)
    if (flash < 0.02f) return

    val origin = if (cycle < 4.5f) {
        Offset(size.width * 0.30f, size.height * 0.22f)
    } else {
        Offset(size.width * 0.72f, size.height * 0.19f)
    }

    drawCircle(
        brush = Brush.radialGradient(
            0f to Color(0xFFE0E7FF).copy(alpha = 0.22f * flash * alpha),
            0.45f to Color(0xFFA5B4FC).copy(alpha = 0.12f * flash * alpha),
            1f to Color.Transparent,
            center = origin,
            radius = size.width * 0.95f,
        ),
        radius = size.width * 0.95f,
        center = origin,
    )
    // Subtle full-sky atmospheric bounce
    drawRect(
        color = Color(0xFFC7D2FE).copy(alpha = 0.06f * flash * alpha),
        size = size,
    )
}

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction
