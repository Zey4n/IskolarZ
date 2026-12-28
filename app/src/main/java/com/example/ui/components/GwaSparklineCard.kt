package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AcademicCalculator
import com.example.domain.SemesterTrendPoint
import java.util.Locale
import kotlin.math.abs

private data class HonorThresholdLine(
    val gwa: Double,
    val label: String,
    val color: Color
)

@Composable
fun GwaSparklineCard(
    trend: List<SemesterTrendPoint>,
    modifier: Modifier = Modifier
) {
    if (trend.size < 2) return

    val accent = MaterialTheme.colorScheme.secondary
    val surface = MaterialTheme.colorScheme.surface
    val mutedText = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
    val textMeasurer = rememberTextMeasurer()

    val latest = trend.last()
    val previous = trend[trend.size - 2]
    val delta = latest.gwa - previous.gwa

    val (minY, maxY) = remember(trend) {
        val minGwa = trend.minOf { it.gwa }
        val maxGwa = trend.maxOf { it.gwa }
        val lower = minOf(1.0, minGwa)
        val upper = maxOf(2.0, maxGwa + 0.15)
        lower to if (upper - lower < 0.5) lower + 0.5 else upper
    }

    val thresholds = remember(minY, maxY, accent) {
        listOf(
            HonorThresholdLine(AcademicCalculator.SUMMA_MAX_GWA, "1.20", accent.copy(alpha = 0.45f)),
            HonorThresholdLine(AcademicCalculator.MAGNA_MAX_GWA, "1.45", Color(0xFF00E676).copy(alpha = 0.35f)),
            HonorThresholdLine(AcademicCalculator.CUM_LAUDE_MAX_GWA, "1.75", Color(0xFFA1A1AA).copy(alpha = 0.35f))
        ).filter { it.gwa in minY..maxY }
    }

    val labelStyle = remember(mutedText) {
        TextStyle(
            color = mutedText,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SEMESTRAL GWA TREND",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${trend.size} semesters • inverted scale (1.00 top)",
                        fontSize = 10.sp,
                        color = mutedText
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (abs(delta) >= 0.005) {
                        // In UP grading, lower GWA is better
                        val improved = delta < 0.0
                        val deltaColor = if (improved) accent else Color(0xFFF59E0B)
                        val arrow = if (improved) "▲" else "▼"
                        Text(
                            text = "$arrow ${String.format(Locale.US, "%.2f", abs(delta))}",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = deltaColor,
                            modifier = Modifier
                                .background(deltaColor.copy(alpha = 0.12f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }

                    Text(
                        text = String.format(Locale.US, "%.4f", latest.gwa),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        color = accent,
                        modifier = Modifier
                            .background(accent.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val measuredThresholds = remember(thresholds, labelStyle, textMeasurer) {
                thresholds.map { threshold ->
                    threshold to textMeasurer.measure(
                        text = threshold.label,
                        style = labelStyle.copy(color = threshold.color.copy(alpha = 0.9f))
                    )
                }
            }
            val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f) }

            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .drawWithCache {
                        val leftPad = 34.dp.toPx()
                        val rightPad = 8.dp.toPx()
                        val topPad = 10.dp.toPx()
                        val bottomPad = 10.dp.toPx()

                        val chartWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                        val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                        val span = (maxY - minY).coerceAtLeast(0.001)

                        fun yForGwa(gwa: Double): Float {
                            val fraction = ((gwa - minY) / span).toFloat().coerceIn(0f, 1f)
                            return topPad + fraction * chartHeight
                        }

                        fun xForIndex(index: Int): Float {
                            val step = if (trend.size > 1) chartWidth / (trend.size - 1) else 0f
                            return leftPad + index * step
                        }

                        val thresholdYs = measuredThresholds.map { (threshold, measured) ->
                            Triple(threshold, measured, yForGwa(threshold.gwa))
                        }

                        val points = trend.mapIndexed { index, point ->
                            Offset(xForIndex(index), yForGwa(point.gwa))
                        }

                        val linePath = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            for (i in 0 until points.lastIndex) {
                                val p0 = points[i]
                                val p1 = points[i + 1]
                                val midX = (p0.x + p1.x) / 2f
                                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                            }
                        }

                        val fillBottomY = topPad + chartHeight
                        val areaPath = Path().apply {
                            addPath(linePath)
                            lineTo(points.last().x, fillBottomY)
                            lineTo(points.first().x, fillBottomY)
                            close()
                        }

                        val fillBrush = Brush.verticalGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.22f),
                                accent.copy(alpha = 0.04f),
                                Color.Transparent
                            ),
                            startY = topPad,
                            endY = fillBottomY
                        )
                        val glowStroke = Stroke(
                            width = 5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                        val lineStroke = Stroke(
                            width = 2.25.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                        val thresholdStrokeWidth = 1.dp.toPx()
                        val latestHaloRadius = 7.5.dp.toPx()
                        val haloRadius = 5.5.dp.toPx()
                        val latestDotRadius = 3.8.dp.toPx()
                        val dotRadius = 2.8.dp.toPx()
                        val latestInnerRadius = 1.5.dp.toPx()

                        onDrawBehind {
                            thresholdYs.forEach { (threshold, measured, y) ->
                                drawLine(
                                    color = threshold.color,
                                    start = Offset(leftPad, y),
                                    end = Offset(size.width - rightPad, y),
                                    strokeWidth = thresholdStrokeWidth,
                                    pathEffect = dashEffect
                                )
                                drawText(
                                    textLayoutResult = measured,
                                    topLeft = Offset(
                                        x = 0f,
                                        y = (y - measured.size.height / 2f).coerceIn(0f, size.height - measured.size.height)
                                    )
                                )
                            }

                            drawPath(path = areaPath, brush = fillBrush)
                            drawPath(path = linePath, color = accent.copy(alpha = 0.25f), style = glowStroke)
                            drawPath(path = linePath, color = accent, style = lineStroke)

                            points.forEachIndexed { index, pt ->
                                val isLatest = index == points.lastIndex
                                drawCircle(
                                    color = accent.copy(alpha = if (isLatest) 0.32f else 0.2f),
                                    radius = if (isLatest) latestHaloRadius else haloRadius,
                                    center = pt
                                )
                                drawCircle(
                                    color = accent,
                                    radius = if (isLatest) latestDotRadius else dotRadius,
                                    center = pt
                                )
                                if (isLatest) {
                                    drawCircle(
                                        color = Color.Black,
                                        radius = latestInnerRadius,
                                        center = pt
                                    )
                                }
                            }
                        }
                    }
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 34.dp, end = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = trend.first().shortLabel,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = mutedText
                )
                if (trend.size > 2) {
                    Text(
                        text = trend[trend.size / 2].shortLabel,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = mutedText.copy(alpha = 0.7f)
                    )
                }
                Text(
                    text = latest.shortLabel,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }

            if (thresholds.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    thresholds.forEach { threshold ->
                        val title = when (threshold.label) {
                            "1.20" -> "1.20 Summa"
                            "1.45" -> "1.45 Magna"
                            else -> "1.75 Cum Laude"
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(threshold.color.copy(alpha = 0.9f), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = title,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                color = mutedText
                            )
                        }
                    }
                }
            }
        }
    }
}
