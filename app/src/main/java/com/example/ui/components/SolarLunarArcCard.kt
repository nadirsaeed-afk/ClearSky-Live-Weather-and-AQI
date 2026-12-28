package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.SolarLunarCycle
import com.example.ui.theme.LunarSilver
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGlow
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SolarLunarArcCard(
    cycle: SolarLunarCycle,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier = modifier) {
        GlassSectionHeader(
            icon = Icons.Outlined.WbTwilight,
            title = stringResource(R.string.solar_lunar_title),
            trailing = {
                Text(
                    text = if (cycle.isDaytime) "Daylight · ${cycle.localTimeLabel}" else "Night · ${cycle.localTimeLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (cycle.isDaytime) SolarGlow else LunarSilver,
                )
            },
        )
        Spacer(modifier = Modifier.height(14.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(124.dp),
        ) {
            val horizontalPadding = 26.dp.toPx()
            val horizonY = size.height - 16.dp.toPx()
            val arcWidth = (size.width - horizontalPadding * 2f).coerceAtLeast(100f)
            val arcRadius = (arcWidth / 2f).coerceAtMost(horizonY - 22.dp.toPx())
            val centerX = size.width / 2f
            val arcTopLeft = Offset(centerX - arcRadius, horizonY - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

            val activeColor = if (cycle.isDaytime) SolarAmber else LunarSilver
            val activeGlow = if (cycle.isDaytime) SolarGlow else Color(0xFF93C5FD)

            // Horizon line
            drawLine(
                color = Color.White.copy(alpha = 0.24f),
                start = Offset(horizontalPadding * 0.4f, horizonY),
                end = Offset(size.width - horizontalPadding * 0.4f, horizonY),
                strokeWidth = 1.2.dp.toPx(),
                cap = StrokeCap.Round,
            )

            // Full dotted semi-circular trajectory
            drawArc(
                color = Color.White.copy(alpha = 0.25f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f),
                ),
            )

            // Elapsed illuminated arc
            val p = cycle.progress.coerceIn(0f, 1f)
            drawArc(
                brush = Brush.horizontalGradient(
                    0f to activeColor.copy(alpha = 0.45f),
                    1f to activeColor,
                ),
                startAngle = 180f,
                sweepAngle = 180f * p,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
            )

            // Celestial body coordinates along semi-circle (left=PI, noon=PI/2, right=0)
            val angleRad = PI * (1.0 - p.toDouble())
            val bodyX = centerX + arcRadius * cos(angleRad).toFloat()
            val bodyY = horizonY - arcRadius * sin(angleRad).toFloat()

            // Outer diffused halo glow
            drawCircle(
                brush = Brush.radialGradient(
                    0f to activeGlow.copy(alpha = 0.60f),
                    0.45f to activeColor.copy(alpha = 0.25f),
                    1f to Color.Transparent,
                    center = Offset(bodyX, bodyY),
                    radius = 28.dp.toPx(),
                ),
                radius = 28.dp.toPx(),
                center = Offset(bodyX, bodyY),
            )

            if (cycle.isDaytime) {
                // Glowing Sun orb
                drawCircle(
                    color = Color(0xFFFFFBEB),
                    radius = 8.dp.toPx(),
                    center = Offset(bodyX, bodyY),
                )
                drawCircle(
                    color = SolarAmber,
                    radius = 6.dp.toPx(),
                    center = Offset(bodyX, bodyY),
                )
            } else {
                // Glowing Crescent Moon
                val moonR = 9.dp.toPx()
                drawCircle(
                    color = LunarSilver,
                    radius = moonR,
                    center = Offset(bodyX, bodyY),
                )
                drawCircle(
                    color = Color(0xFF0E1A30),
                    radius = moonR * 0.85f,
                    center = Offset(bodyX + moonR * 0.45f, bodyY - moonR * 0.22f),
                )
            }

            // Sunrise & Sunset anchor markers
            drawCircle(
                color = SolarAmber.copy(alpha = 0.85f),
                radius = 3.5.dp.toPx(),
                center = Offset(centerX - arcRadius, horizonY),
            )
            drawCircle(
                color = Color(0xFFFB923C).copy(alpha = 0.85f),
                radius = 3.5.dp.toPx(),
                center = Offset(centerX + arcRadius, horizonY),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = stringResource(R.string.sunrise_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                )
                Text(
                    text = cycle.sunriseLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
            }
            Text(
                text = "${(cycle.progress * 100).toInt()}% elapsed",
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
            )
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = stringResource(R.string.sunset_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                )
                Text(
                    text = cycle.sunsetLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
            }
        }
    }
}
