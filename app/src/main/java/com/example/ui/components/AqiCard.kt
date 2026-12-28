package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Masks
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AqiReport
import com.example.ui.theme.AqiGood
import com.example.ui.theme.AqiHazardous
import com.example.ui.theme.AqiModerate
import com.example.ui.theme.AqiSensitive
import com.example.ui.theme.AqiUnhealthy
import com.example.ui.theme.AqiVeryUnhealthy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

import androidx.compose.foundation.clickable
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.ui.platform.testTag

@Composable
fun AqiCard(
    aqi: AqiReport,
    onExpand: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val progress by animateFloatAsState(
        targetValue = (aqi.score / 500f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700),
        label = "aqi_progress",
    )

    GlassCard(
        modifier = modifier
            .then(
                if (onExpand != null) {
                    Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onExpand)
                        .testTag("aqi_card_expandable")
                } else Modifier
            ),
    ) {
        GlassSectionHeader(
            icon = Icons.Outlined.Masks,
            title = stringResource(R.string.aqi_title),
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (onExpand != null) "${aqi.trendLabel} · Details" else "US EPA (0–500)",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (onExpand != null) Color.White.copy(alpha = 0.85f) else TextTertiary,
                    )
                    if (onExpand != null) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Expand air quality breakdown",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            },
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Circular proportional gauge
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(94.dp),
            ) {
                Canvas(modifier = Modifier.size(90.dp)) {
                    val strokeW = 8.dp.toPx()
                    val inset = strokeW / 2f
                    val arcSize = Size(size.width - strokeW, size.height - strokeW)
                    val topLeft = Offset(inset, inset)

                    drawArc(
                        color = Color.White.copy(alpha = 0.14f),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = aqi.tier.color,
                        startAngle = 135f,
                        sweepAngle = 270f * progress.coerceAtLeast(0.03f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${aqi.score}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                    )
                    Text(
                        text = "AQI",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${aqi.tier.label} ${aqi.tier.emoji}",
                    style = MaterialTheme.typography.titleMedium,
                    color = aqi.tier.color,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = aqi.tier.guidance,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Linear full-spectrum EPA scale bar with live indicator pin
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp),
        ) {
            val barHeight = 6.dp.toPx()
            val barY = (size.height - barHeight) / 2f
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    0.0f to AqiGood,
                    0.15f to AqiModerate,
                    0.30f to AqiSensitive,
                    0.45f to AqiUnhealthy,
                    0.65f to AqiVeryUnhealthy,
                    1.0f to AqiHazardous,
                ),
                topLeft = Offset(0f, barY),
                size = Size(size.width, barHeight),
                cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f),
            )
            val markerX = (size.width * progress).coerceIn(6.dp.toPx(), size.width - 6.dp.toPx())
            drawCircle(
                color = Color.White,
                radius = 6.dp.toPx(),
                center = Offset(markerX, size.height / 2f),
            )
            drawCircle(
                color = aqi.tier.color,
                radius = 3.5.dp.toPx(),
                center = Offset(markerX, size.height / 2f),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ParticulateChip(
                label = "PM2.5",
                value = String.format("%.1f µg/m³", aqi.pm25),
                modifier = Modifier.weight(1f),
            )
            ParticulateChip(
                label = "PM10",
                value = String.format("%.1f µg/m³", aqi.pm10),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ParticulateChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
        )
    }
}
