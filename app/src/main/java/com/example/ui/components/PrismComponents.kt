package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.MetricStatus
import com.example.ui.theme.PrismTextStyles
import com.example.ui.theme.PrismTheme

data class BarSegment(
    val label: String,
    val fraction: Float,
    val color: Color,
    val valueText: String = ""
)

data class LegendEntry(
    val label: String,
    val valueText: String,
    val color: Color,
    val outlinedOnly: Boolean = false
)

@Composable
fun MetricCard(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = PrismTheme.colors.primaryText,
    trailingText: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    cornerRadius: Dp = 20.dp,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = PrismTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = PrismTextStyles.sectionHeading,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (trailingContent != null) {
                    trailingContent()
                } else if (!trailingText.isNullOrBlank()) {
                    Text(
                        text = trailingText,
                        style = PrismTextStyles.legendValue,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun MetricValue(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = PrismTheme.colors.primaryText,
    supportingText: String? = null,
    compact: Boolean = false
) {
    val colors = PrismTheme.colors
    Column(modifier = modifier) {
        Text(
            text = label,
            style = PrismTextStyles.metricLabel,
            color = colors.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = if (compact) PrismTextStyles.compactMetric else PrismTextStyles.primaryMetric,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!supportingText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = supportingText,
                style = PrismTextStyles.supporting,
                color = colors.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SegmentedProgressBar(
    segments: List<BarSegment>,
    modifier: Modifier = Modifier,
    barHeight: Dp = 6.dp,
    gapWidth: Dp = 3.dp,
    trackColor: Color = PrismTheme.colors.inactiveBlock
) {
    val animatedFractions = segments.map { segment ->
        val animated by animateFloatAsState(
            targetValue = segment.fraction.coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = 180),
            label = "segment_${segment.label}"
        )
        segment to animated
    }

    val desc = segments.joinToString(", ") { "${it.label}: ${(it.fraction * 100).toInt()}%" }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .semantics { contentDescription = desc }
    ) {
        val gapPx = gapWidth.toPx()
        val radius = CornerRadius(size.height / 2f, size.height / 2f)

        // Base inactive track
        drawRoundRect(
            color = trackColor,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = radius
        )

        val activeSegments = animatedFractions.filter { it.second > 0.002f }
        if (activeSegments.isEmpty()) return@Canvas

        val totalFraction = activeSegments.sumOf { it.second.toDouble() }.toFloat().coerceAtLeast(1f)
        val totalGaps = (activeSegments.size - 1).coerceAtLeast(0) * gapPx
        val usableWidth = (size.width - totalGaps).coerceAtLeast(0f)

        var x = 0f
        activeSegments.forEachIndexed { idx, (seg, frac) ->
            val segW = (usableWidth * (frac / totalFraction)).coerceAtLeast(size.height)
            val clampedW = segW.coerceAtMost(size.width - x)
            if (clampedW > 0f) {
                drawRoundRect(
                    color = seg.color,
                    topLeft = Offset(x, 0f),
                    size = Size(clampedW, size.height),
                    cornerRadius = radius
                )
            }
            x += clampedW + if (idx < activeSegments.lastIndex) gapPx else 0f
        }
    }
}

@Composable
fun ResourceAllocationGrid(
    filledCells: Int,
    modifier: Modifier = Modifier,
    columns: Int = 20,
    rows: Int = 10,
    filledColor: Color = PrismTheme.colors.memoryAccent,
    inactiveColor: Color = PrismTheme.colors.inactiveBlock,
    warningThresholdFraction: Float? = null,
    warningColor: Color = PrismTheme.colors.temperatureAccent
) {
    val motion = PrismTheme.motion
    val totalCells = (columns * rows).coerceAtLeast(1)
    val animatedFilled by animateFloatAsState(
        targetValue = filledCells.coerceIn(0, totalCells).toFloat(),
        animationSpec = tween(durationMillis = motion.cellDurationMs.coerceAtLeast(1)),
        label = "memory_grid_cells"
    )
    val effectiveFilled = animatedFilled.toInt().coerceIn(0, totalCells)
    val partialFraction = (animatedFilled - effectiveFilled).coerceIn(0f, 1f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "Memory allocation grid: $effectiveFilled of $totalCells cells used"
            }
    ) {
        val gapX = (size.width * 0.013f).coerceIn(2.2.dp.toPx(), 4.dp.toPx())
        val gapY = gapX
        val cellW = ((size.width - gapX * (columns - 1)) / columns).coerceAtLeast(2f)
        val cellH = ((size.height - gapY * (rows - 1)) / rows).coerceAtLeast(2f)
        val cellSize = minOf(cellW, cellH)
        val totalGridW = cellSize * columns + gapX * (columns - 1)
        val totalGridH = cellSize * rows + gapY * (rows - 1)
        val startX = (size.width - totalGridW) / 2f
        val startY = (size.height - totalGridH) / 2f
        val corner = CornerRadius((cellSize * 0.28f).coerceAtLeast(1.8f), (cellSize * 0.28f).coerceAtLeast(1.8f))

        for (r in 0 until rows) {
            for (c in 0 until columns) {
                val index = r * columns + c
                val x = startX + c * (cellSize + gapX)
                val y = startY + r * (cellSize + gapY)
                val cellColor = when {
                    index < effectiveFilled -> filledColor
                    index == effectiveFilled && partialFraction > 0.05f ->
                        androidx.compose.ui.graphics.lerp(inactiveColor, filledColor, partialFraction)
                    else -> inactiveColor.copy(alpha = 0.72f)
                }
                drawRoundRect(
                    color = cellColor,
                    topLeft = Offset(x, y),
                    size = Size(cellSize, cellSize),
                    cornerRadius = corner
                )
            }
        }

        if (warningThresholdFraction != null) {
            val thresholdRow = (warningThresholdFraction.coerceIn(0.05f, 0.98f) * rows)
            val lineY = startY + thresholdRow * (cellSize + gapY) - gapY * 0.5f
            drawLine(
                color = warningColor.copy(alpha = 0.80f),
                start = Offset(startX, lineY),
                end = Offset(startX + totalGridW, lineY),
                strokeWidth = 1.4.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f), 0f)
            )
        }
    }
}

@Composable
fun MetricLegend(
    entries: List<LegendEntry>,
    modifier: Modifier = Modifier,
    horizontal: Boolean = false
) {
    val colors = PrismTheme.colors
    if (horizontal) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            entries.forEach { entry ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LegendDot(color = entry.color, outlinedOnly = entry.outlinedOnly)
                    Text(
                        text = if (entry.valueText.isNotBlank()) "${entry.label} ${entry.valueText}" else entry.label,
                        style = PrismTextStyles.legendValue,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    } else {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            entries.forEach { entry ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        LegendDot(color = entry.color, outlinedOnly = entry.outlinedOnly)
                        Text(
                            text = entry.label,
                            style = PrismTextStyles.metricLabel,
                            color = colors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = entry.valueText,
                        style = PrismTextStyles.legendValue,
                        color = colors.primaryText,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, outlinedOnly: Boolean) {
    val shape = RoundedCornerShape(2.5.dp)
    if (outlinedOnly) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .border(1.2.dp, color, shape)
        )
    } else {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(shape)
                .background(color)
        )
    }
}

@Composable
fun MiniSparkline(
    values: List<Float>,
    lineColor: Color,
    modifier: Modifier = Modifier,
    emptyLabel: String = "Collecting samples…"
) {
    val colors = PrismTheme.colors
    if (values.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.secondarySurface),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emptyLabel,
                style = PrismTextStyles.microMono,
                color = colors.mutedText
            )
        }
        return
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.secondarySurface)
            .padding(horizontal = 6.dp, vertical = 6.dp)
    ) {
        val maxVal = values.maxOrNull()?.coerceAtLeast(1f) ?: 1f
        val stepX = size.width / (values.size - 1).coerceAtLeast(1)

        val linePath = Path()
        val fillPath = Path()

        values.forEachIndexed { idx, value ->
            val x = idx * stepX
            val normalized = (value.coerceAtLeast(0f) / maxVal).coerceIn(0f, 1f)
            val y = size.height - (normalized * (size.height - 4f)) - 2f
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            color = lineColor.copy(alpha = 0.14f)
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(
                width = 1.6.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
fun StatusIndicator(
    label: String,
    status: MetricStatus = MetricStatus.AVAILABLE,
    modifier: Modifier = Modifier,
    overrideColor: Color? = null
) {
    val colors = PrismTheme.colors
    val accent = overrideColor ?: when (status) {
        MetricStatus.AVAILABLE -> colors.batteryAccent
        MetricStatus.STALE -> colors.temperatureAccent
        MetricStatus.RESTRICTED_BY_ANDROID, MetricStatus.PERMISSION_DENIED -> colors.temperatureAccent
        MetricStatus.ERROR -> colors.criticalWarning
        else -> colors.mutedText
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(colors.secondarySurface)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(accent)
        )
        Text(
            text = label,
            style = PrismTextStyles.microMono,
            color = colors.secondaryText,
            maxLines = 1
        )
    }
}

@Composable
fun CompactOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val colors = PrismTheme.colors
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(colors.secondarySurface)
            .border(1.dp, colors.cardBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.primaryText,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = text,
            style = PrismTextStyles.metricLabel,
            color = colors.primaryText
        )
    }
}

@Composable
fun KeyValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = PrismTheme.colors.primaryText
) {
    val colors = PrismTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = PrismTextStyles.metricLabel,
            color = colors.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = PrismTextStyles.legendValue,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
