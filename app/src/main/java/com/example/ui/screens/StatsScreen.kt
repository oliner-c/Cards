package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.srs.FsrsV5Scheduler
import com.example.ui.MainViewModel
import com.example.ui.StatsSnapshot
import com.example.ui.components.WashiPaperCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalWabiExtras

@Composable
fun StatsScreen(
    stats: StatsSnapshot,
    desiredRetention: Float,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val extras = LocalWabiExtras.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = s.statsTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            // 2x2 Summary KPI Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiTile(
                            value = "${stats.totalReviews}",
                            label = s.statsTotalReviews,
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        KpiTile(
                            value = if (stats.totalReviews > 0) "${stats.retentionPercent}%" else "—",
                            label = s.statsRetentionRate,
                            accent = extras.ratingGood,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiTile(
                            value = "${stats.currentStreakDays}",
                            label = s.statsActiveStreak,
                            accent = extras.ratingAgain,
                            modifier = Modifier.weight(1f)
                        )
                        KpiTile(
                            value = "${stats.matureCards}",
                            label = s.statsCardsMastered,
                            accent = extras.ratingHard,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 12-week sumi-ink activity heatmap
            item {
                WashiPaperCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = s.statsHeatmapTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        HeatmapGrid(counts = stats.heatmapCounts)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.statsLess, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.size(6.dp))
                            val palette = listOf(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.80f),
                                MaterialTheme.colorScheme.primary
                            )
                            palette.forEach { c ->
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 2.dp)
                                        .size(11.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(c)
                                )
                            }
                            Spacer(Modifier.size(6.dp))
                            Text(s.statsMore, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // 7-day forecast bar chart
            item {
                WashiPaperCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = s.statsForecastTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        ForecastBars(forecast = stats.forecast7Days)
                    }
                }
            }

            // Card maturity stacked breakdown
            item {
                WashiPaperCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = s.statsMaturityTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val total = (stats.newCards + stats.learningCards + stats.reviewCards + stats.matureCards).coerceAtLeast(1)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            if (stats.newCards > 0) {
                                Box(
                                    Modifier
                                        .weight(stats.newCards.toFloat() / total)
                                        .fillMaxSize()
                                        .background(extras.ratingEasy)
                                )
                            }
                            if (stats.learningCards > 0) {
                                Box(
                                    Modifier
                                        .weight(stats.learningCards.toFloat() / total)
                                        .fillMaxSize()
                                        .background(extras.ratingHard)
                                )
                            }
                            if (stats.reviewCards > 0) {
                                Box(
                                    Modifier
                                        .weight(stats.reviewCards.toFloat() / total)
                                        .fillMaxSize()
                                        .background(extras.ratingGood.copy(alpha = 0.72f))
                                )
                            }
                            if (stats.matureCards > 0) {
                                Box(
                                    Modifier
                                        .weight(stats.matureCards.toFloat() / total)
                                        .fillMaxSize()
                                        .background(extras.ratingGood)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MaturityLegendItem(s.badgeNew, stats.newCards, extras.ratingEasy)
                            MaturityLegendItem(s.badgeLearn, stats.learningCards, extras.ratingHard)
                            MaturityLegendItem(s.badgeDue, stats.reviewCards, extras.ratingGood.copy(alpha = 0.72f))
                            MaturityLegendItem(s.statsMature, stats.matureCards, extras.ratingGood)
                        }
                    }
                }
            }

            // FSRS v5 forgetting curve
            item {
                WashiPaperCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = s.statsCurveTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = s.statsCurveCaption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ForgettingCurveChart(
                            targetRetention = desiredRetention,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiTile(
    value: String,
    label: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    WashiPaperCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HeatmapGrid(counts: List<Int>) {
    val emptyColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
    val base = MaterialTheme.colorScheme.primary
    val maxVal = counts.maxOrNull()?.coerceAtLeast(1) ?: 1

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(108.dp)
    ) {
        val cols = 12
        val rows = 7
        val gap = 4.dp.toPx()
        val cellW = (size.width - gap * (cols - 1)) / cols
        val cellH = (size.height - gap * (rows - 1)) / rows
        val radius = CornerRadius(3.dp.toPx(), 3.dp.toPx())

        for (c in 0 until cols) {
            for (r in 0 until rows) {
                val idx = c * rows + r
                val count = counts.getOrElse(idx) { 0 }
                val color = when {
                    count == 0 -> emptyColor
                    count.toFloat() / maxVal <= 0.25f -> base.copy(alpha = 0.30f)
                    count.toFloat() / maxVal <= 0.55f -> base.copy(alpha = 0.55f)
                    count.toFloat() / maxVal <= 0.80f -> base.copy(alpha = 0.80f)
                    else -> base
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(c * (cellW + gap), r * (cellH + gap)),
                    size = Size(cellW, cellH),
                    cornerRadius = radius
                )
            }
        }
    }
}

@Composable
private fun ForecastBars(forecast: List<Int>) {
    val maxDue = forecast.maxOrNull()?.coerceAtLeast(1) ?: 1
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            forecast.forEachIndexed { idx, value ->
                val frac = (value.toFloat() / maxDue.toFloat()).coerceIn(0f, 1f)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = "$value",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(trackColor),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        if (value > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((74f * frac).dp.coerceAtLeast(6.dp))
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (idx == 0) barColor else barColor.copy(alpha = 0.65f))
                            )
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            forecast.indices.forEach { day ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = MainViewModel.dayLabelShort(day),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MaturityLegendItem(
    label: String,
    count: Int,
    color: androidx.compose.ui.graphics.Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ForgettingCurveChart(
    targetRetention: Float,
    modifier: Modifier = Modifier
) {
    val shortColor = MaterialTheme.colorScheme.tertiary
    val longColor = MaterialTheme.colorScheme.primary
    val thresholdColor = MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padBottom = 8.dp.toPx()
        val padTop = 8.dp.toPx()
        val chartH = h - padBottom - padTop
        val maxDays = 60.0

        // Target retention dashed-style line
        val targetY = padTop + chartH * (1f - targetRetention.coerceIn(0.7f, 0.98f))
        drawLine(
            color = thresholdColor,
            start = Offset(0f, targetY),
            end = Offset(w, targetY),
            strokeWidth = 1.5.dp.toPx()
        )
        drawLine(
            color = gridColor,
            start = Offset(0f, padTop + chartH),
            end = Offset(w, padTop + chartH),
            strokeWidth = 1.dp.toPx()
        )

        val steps = 40
        val path7 = Path()
        val path30 = Path()
        for (i in 0..steps) {
            val frac = i.toFloat() / steps
            val day = frac * maxDays
            val x = frac * w
            val y7 = padTop + chartH * (1.0 - FsrsV5Scheduler.retrievability(day, 7.0)).toFloat()
            val y30 = padTop + chartH * (1.0 - FsrsV5Scheduler.retrievability(day, 30.0)).toFloat()
            if (i == 0) {
                path7.moveTo(x, y7)
                path30.moveTo(x, y30)
            } else {
                path7.lineTo(x, y7)
                path30.lineTo(x, y30)
            }
        }
        drawPath(path7, color = shortColor, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
        drawPath(path30, color = longColor, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
    }
}
