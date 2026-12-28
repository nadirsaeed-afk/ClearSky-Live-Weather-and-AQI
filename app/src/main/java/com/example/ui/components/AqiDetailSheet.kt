package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AqiReport
import com.example.data.model.AqiTrendPoint
import com.example.ui.theme.AqiGood
import com.example.ui.theme.AqiHazardous
import com.example.ui.theme.AqiModerate
import com.example.ui.theme.AqiSensitive
import com.example.ui.theme.AqiUnhealthy
import com.example.ui.theme.AqiVeryUnhealthy
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.GlassCardBorder
import com.example.ui.theme.SkyAzure
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun AqiDetailSheet(
    cityName: String,
    report: AqiReport,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

    // Opaque dimmed dark scrim prevents underlying weather text from bleeding through
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xF5050A17))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = {},
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("aqi_detail_sheet"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.padding(start = 8.dp)) {
                    Text(
                        text = "Air Quality Breakdown",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = cityName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("aqi_detail_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.done_label),
                        tint = TextPrimary,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Main opaque score summary card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF0F1930),
                    border = BorderStroke(1.dp, report.tier.color.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                Text(
                                    text = "${report.score}",
                                    style = MaterialTheme.typography.displayLarge,
                                    color = TextPrimary,
                                )
                                Text(
                                    text = "US EPA AQI (0–500)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextTertiary,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = report.tier.color.copy(alpha = 0.18f),
                                border = BorderStroke(0.9.dp, report.tier.color.copy(alpha = 0.65f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    val trendIcon = when (report.trendLabel) {
                                        "Improving" -> Icons.AutoMirrored.Rounded.TrendingDown
                                        "Worsening" -> Icons.AutoMirrored.Rounded.TrendingUp
                                        else -> Icons.AutoMirrored.Rounded.TrendingFlat
                                    }
                                    Icon(
                                        imageVector = trendIcon,
                                        contentDescription = null,
                                        tint = report.tier.color,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = report.trendLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "${report.tier.label} ${report.tier.emoji}",
                            style = MaterialTheme.typography.titleMedium,
                            color = report.tier.color,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = report.tier.guidance,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                }

                // Trend chart if live hourly data is available
                if (report.trendPoints.isNotEmpty()) {
                    AqiTrendCard(points = report.trendPoints, trendLabel = report.trendLabel)
                }

                // Pollutant Breakdown Grid (2 columns)
                Text(
                    text = "POLLUTANTS",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextTertiary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PollutantTile("PM2.5", String.format("%.1f µg/m³", report.pm25), "Fine particles", Modifier.weight(1f))
                    PollutantTile("PM10", String.format("%.1f µg/m³", report.pm10), "Coarse dust", Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PollutantTile(
                        "O₃ (Ozone)",
                        report.ozone?.let { String.format("%.1f µg/m³", it) } ?: "—",
                        "Ground-level ozone",
                        Modifier.weight(1f),
                    )
                    PollutantTile(
                        "NO₂",
                        report.nitrogenDioxide?.let { String.format("%.1f µg/m³", it) } ?: "—",
                        "Traffic emissions",
                        Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PollutantTile(
                        "SO₂",
                        report.sulphurDioxide?.let { String.format("%.1f µg/m³", it) } ?: "—",
                        "Sulfur dioxide",
                        Modifier.weight(1f),
                    )
                    PollutantTile(
                        "CO",
                        report.carbonMonoxide?.let { String.format("%.0f µg/m³", it) } ?: "—",
                        "Carbon monoxide",
                        Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onClose,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SkyAzure,
                        contentColor = DeepNavy,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("aqi_detail_done_button"),
                ) {
                    Text(
                        text = stringResource(R.string.done_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = DeepNavy,
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun AqiTrendCard(
    points: List<AqiTrendPoint>,
    trendLabel: String,
) {
    val maxVal = (points.maxOfOrNull { it.score } ?: 100).coerceAtLeast(50).toFloat()
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0F1930),
        border = BorderStroke(0.9.dp, GlassCardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "HOURLY AQI TREND",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary,
                )
                Text(
                    text = "Trend: $trendLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                points.forEach { pt ->
                    val frac = (pt.score / maxVal).coerceIn(0.12f, 1f)
                    val barColor = colorForAqiScore(pt.score)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .fillMaxHeight(frac)
                                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                    .background(barColor),
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = pt.hourLabel.take(2),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PollutantTile(
    name: String,
    value: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF0F1930),
        border = BorderStroke(0.8.dp, GlassCardBorder),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium,
                color = SkyAzure,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
            )
        }
    }
}

private fun colorForAqiScore(score: Int): Color = when (score) {
    in 0..50 -> AqiGood
    in 51..100 -> AqiModerate
    in 101..150 -> AqiSensitive
    in 151..200 -> AqiUnhealthy
    in 201..300 -> AqiVeryUnhealthy
    else -> AqiHazardous
}
