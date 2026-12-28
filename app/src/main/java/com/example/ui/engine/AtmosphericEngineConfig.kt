package com.example.ui.engine

import androidx.compose.ui.graphics.Color
import com.example.data.model.AtmosphericState
import kotlin.random.Random

/**
 * Top-level tunable constants for the 60FPS/120FPS procedural atmospheric visual engine.
 */
object AtmosphericEngineConfig {
    /** Multiplier for ambient horizontal cloud, mist, and mote drift (1.0f = 45s to 90s screen crossing). */
    const val driftSpeed: Float = 1.0f

    /** Density multiplier for precipitation streaks, snowflakes, stars, and atmospheric motes. */
    const val particleDensity: Float = 1.0f

    /** Softness / radius multiplier applied to feathered cloud puffs, halos, and bokeh particles. */
    const val blurIntensity: Float = 1.0f

    /** Upper cap for ambient cloud/particle alpha so glass cards and white text stay legible. */
    const val maxAlpha: Float = 0.18f

    /** Cross-fade duration when weather states or day/night cycles change. */
    const val crossFadeDurationMs: Int = 1500
}

internal data class SkyPalette(
    val top: Color,
    val mid: Color,
    val bottom: Color,
    val vignetteAlpha: Float,
)

internal fun paletteForState(state: AtmosphericState): SkyPalette = when (state) {
    AtmosphericState.CLEAR_DAY -> SkyPalette(
        top = Color(0xFF0B3B73),
        mid = Color(0xFF1565A8),
        bottom = Color(0xFF2B88C9),
        vignetteAlpha = 0.34f,
    )
    AtmosphericState.PARTLY_CLOUDY_DAY -> SkyPalette(
        top = Color(0xFF153B63),
        mid = Color(0xFF2B5B84),
        bottom = Color(0xFF4A7B9D),
        vignetteAlpha = 0.34f,
    )
    AtmosphericState.OVERCAST_DAY -> SkyPalette(
        top = Color(0xFF233040),
        mid = Color(0xFF394859),
        bottom = Color(0xFF4E5E70),
        vignetteAlpha = 0.36f,
    )
    AtmosphericState.LIGHT_RAIN_DAY -> SkyPalette(
        top = Color(0xFF17273B),
        mid = Color(0xFF243952),
        bottom = Color(0xFF334E6B),
        vignetteAlpha = 0.36f,
    )
    AtmosphericState.HEAVY_RAIN_DAY -> SkyPalette(
        top = Color(0xFF0F1926),
        mid = Color(0xFF1A293B),
        bottom = Color(0xFF25384F),
        vignetteAlpha = 0.40f,
    )
    AtmosphericState.THUNDERSTORM -> SkyPalette(
        top = Color(0xFF0B0D1A),
        mid = Color(0xFF18162E),
        bottom = Color(0xFF261F3D),
        vignetteAlpha = 0.44f,
    )
    AtmosphericState.FOG_MIST -> SkyPalette(
        top = Color(0xFF222E3B),
        mid = Color(0xFF384756),
        bottom = Color(0xFF536373),
        vignetteAlpha = 0.38f,
    )
    AtmosphericState.BLIZZARD_SNOW -> SkyPalette(
        top = Color(0xFF1B3049),
        mid = Color(0xFF2E4B6A),
        bottom = Color(0xFF4E6D8C),
        vignetteAlpha = 0.35f,
    )
    AtmosphericState.CLEAR_NIGHT -> SkyPalette(
        top = Color(0xFF050B18),
        mid = Color(0xFF0A1428),
        bottom = Color(0xFF0F1E36),
        vignetteAlpha = 0.30f,
    )
    AtmosphericState.CLOUDY_NIGHT -> SkyPalette(
        top = Color(0xFF060B17),
        mid = Color(0xFF10192D),
        bottom = Color(0xFF1B2740),
        vignetteAlpha = 0.34f,
    )
    AtmosphericState.RAIN_NIGHT -> SkyPalette(
        top = Color(0xFF050A14),
        mid = Color(0xFF0D1729),
        bottom = Color(0xFF16243D),
        vignetteAlpha = 0.36f,
    )
    AtmosphericState.SNOW_NIGHT -> SkyPalette(
        top = Color(0xFF060E1F),
        mid = Color(0xFF11203B),
        bottom = Color(0xFF1F3354),
        vignetteAlpha = 0.32f,
    )
}

internal data class CloudPuffSeed(
    val baseX: Float, // 0..1 normalized loop position
    val baseY: Float, // 0..1 vertical fraction
    val radiusX: Float, // relative to canvas width
    val radiusY: Float, // relative to canvas height
    val depthLayer: Int, // 0 = far (90s), 1 = mid (65s), 2 = near (48s)
    val alphaFactor: Float,
    val phase: Float,
)

internal data class RainDropSeed(
    val x: Float,
    val y: Float,
    val depth: Float, // 0.3 (far) .. 1.0 (near)
    val speed: Float,
    val length: Float,
)

internal data class SnowFlakeSeed(
    val x: Float,
    val y: Float,
    val depth: Float,
    val radius: Float,
    val fallSpeed: Float,
    val swayAmp: Float,
    val swayFreq: Float,
    val phase: Float,
)

internal data class StarSeed(
    val x: Float,
    val y: Float,
    val radius: Float,
    val twinkleFreq: Float,
    val phase: Float,
    val baseAlpha: Float,
)

internal data class MoteSeed(
    val x: Float,
    val y: Float,
    val radius: Float,
    val speedX: Float,
    val speedY: Float,
    val phase: Float,
)

internal class AtmosphericParticleField(seed: Int = 4207) {
    private val rng = Random(seed)

    val clouds: List<CloudPuffSeed> = List(20) { i ->
        val layer = i % 3
        CloudPuffSeed(
            baseX = rng.nextFloat(),
            baseY = when (layer) {
                0 -> 0.08f + rng.nextFloat() * 0.28f
                1 -> 0.14f + rng.nextFloat() * 0.42f
                else -> 0.22f + rng.nextFloat() * 0.56f
            },
            radiusX = (0.28f + rng.nextFloat() * 0.34f) * (1f + layer * 0.14f),
            radiusY = (0.09f + rng.nextFloat() * 0.12f) * (1f + layer * 0.10f),
            depthLayer = layer,
            alphaFactor = 0.45f + rng.nextFloat() * 0.55f,
            phase = rng.nextFloat() * 6.283f,
        )
    }

    val rainDrops: List<RainDropSeed> = List((130 * AtmosphericEngineConfig.particleDensity).toInt()) {
        val depth = 0.25f + rng.nextFloat() * 0.75f
        RainDropSeed(
            x = rng.nextFloat(),
            y = rng.nextFloat(),
            depth = depth,
            speed = 0.55f + depth * 1.1f,
            length = 0.032f + depth * 0.06f,
        )
    }

    val snowFlakes: List<SnowFlakeSeed> = List((85 * AtmosphericEngineConfig.particleDensity).toInt()) {
        val depth = 0.2f + rng.nextFloat() * 0.8f
        SnowFlakeSeed(
            x = rng.nextFloat(),
            y = rng.nextFloat(),
            depth = depth,
            radius = 2.2f + depth * 7.5f,
            fallSpeed = 0.045f + depth * 0.095f,
            swayAmp = 0.012f + depth * 0.025f,
            swayFreq = 0.45f + rng.nextFloat() * 0.65f,
            phase = rng.nextFloat() * 6.283f,
        )
    }

    val stars: List<StarSeed> = List((72 * AtmosphericEngineConfig.particleDensity).toInt()) {
        val depth = rng.nextFloat()
        StarSeed(
            x = rng.nextFloat(),
            y = rng.nextFloat() * 0.62f,
            radius = 1.0f + depth * 2.2f,
            twinkleFreq = 0.5f + rng.nextFloat() * 1.4f,
            phase = rng.nextFloat() * 6.283f,
            baseAlpha = 0.04f + depth * 0.14f,
        )
    }

    val motes: List<MoteSeed> = List((24 * AtmosphericEngineConfig.particleDensity).toInt()) {
        MoteSeed(
            x = rng.nextFloat(),
            y = rng.nextFloat() * 0.75f,
            radius = 8f + rng.nextFloat() * 24f,
            speedX = 0.008f + rng.nextFloat() * 0.010f,
            speedY = -0.003f + rng.nextFloat() * 0.006f,
            phase = rng.nextFloat() * 6.283f,
        )
    }
}
