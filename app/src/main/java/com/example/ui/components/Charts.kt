package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.CalendarHeatCell
import com.example.domain.FinanceUtils
import com.example.domain.MonteCarloResult
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.SignalBlue
import com.example.ui.theme.VioletPrimary
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class ChartBarPoint(
    val label: String,
    val value: Double,
    val formattedValue: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TerminalBarChart(
    points: List<ChartBarPoint>,
    modifier: Modifier = Modifier,
    height: Dp = 170.dp,
    usePnlColors: Boolean = false,
    barColor: Color = VioletPrimary,
    fixedMin: Double? = null,
    fixedMax: Double? = null,
    chartDescription: String = "Bar chart"
) {
    val outlineColor = MaterialTheme.colorScheme.outline
    val mutedText = MaterialTheme.colorScheme.onSurfaceVariant

    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(height),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "N/A — insufficient records in selected scope",
                style = MaterialTheme.typography.bodySmall,
                color = mutedText
            )
        }
        return
    }

    var selectedIdx by remember(points) { mutableStateOf<Int?>(null) }
    val activeIdx = selectedIdx?.coerceIn(0, points.lastIndex) ?: points.lastIndex
    val activePt = points[activeIdx]

    val rawMin = fixedMin ?: min(0.0, points.minOf { it.value })
    val rawMax = fixedMax ?: max(0.0, points.maxOf { it.value })
    val span = (rawMax - rawMin).let { if (abs(it) < 1e-6) 1.0 else it }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "$chartDescription: ${points.size} entries. Selected ${activePt.label}: ${activePt.formattedValue}" }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val prefix = if (selectedIdx != null) "Selected" else "Latest"
            Text(
                text = "$prefix (${activePt.label}): ${activePt.formattedValue}",
                style = MonoSmallStyle,
                color = if (usePnlColors) {
                    when {
                        activePt.value > 0 -> ProfitGreen
                        activePt.value < 0 -> LossRed
                        else -> mutedText
                    }
                } else barColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${points.size} pts (tap)",
                style = MonoSmallStyle,
                color = mutedText,
                maxLines = 1,
                softWrap = false
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val slot = size.width.toFloat() / points.size.toFloat()
                        val idx = (offset.x / slot).toInt().coerceIn(0, points.lastIndex)
                        selectedIdx = if (selectedIdx == idx) null else idx
                    }
                }
        ) {
            val topPad = 12f
            val bottomPad = 12f
            val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(10f)
            val zeroY = topPad + ((rawMax - 0.0) / span).toFloat().coerceIn(0f, 1f) * chartHeight

            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            drawLine(outlineColor, Offset(0f, topPad), Offset(size.width, topPad), strokeWidth = 1f, pathEffect = dash)
            drawLine(outlineColor, Offset(0f, zeroY), Offset(size.width, zeroY), strokeWidth = 1.5f)
            drawLine(outlineColor, Offset(0f, size.height - bottomPad), Offset(size.width, size.height - bottomPad), strokeWidth = 1f, pathEffect = dash)

            val slotWidth = size.width / points.size.toFloat()
            val barWidth = (slotWidth * 0.56f).coerceIn(8f, 44f)

            points.forEachIndexed { idx, pt ->
                val centerX = slotWidth * idx + slotWidth / 2f
                val valueY = topPad + ((rawMax - pt.value) / span).toFloat().coerceIn(0f, 1f) * chartHeight
                val topY = min(zeroY, valueY)
                val barHeight = max(4f, abs(valueY - zeroY))
                val baseColor = if (usePnlColors) {
                    when {
                        pt.value > 0 -> ProfitGreen
                        pt.value < 0 -> LossRed
                        else -> mutedText
                    }
                } else {
                    barColor
                }
                val isSelected = selectedIdx == idx
                drawRoundRect(
                    color = if (selectedIdx == null || isSelected) baseColor else baseColor.copy(alpha = 0.45f),
                    topLeft = Offset(centerX - barWidth / 2f, topY),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val displayedLabels = if (points.size <= 7) {
                points.map { it.label }
            } else {
                listOf(points.first().label, points[points.size / 2].label, points.last().label)
            }
            displayedLabels.forEach { label ->
                Text(
                    text = label,
                    style = MonoSmallStyle,
                    color = mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TerminalLineChart(
    points: List<ChartBarPoint>,
    modifier: Modifier = Modifier,
    height: Dp = 170.dp,
    lineColor: Color = VioletPrimary,
    pnlDynamicColor: Boolean = false,
    fixedMin: Double? = null,
    fixedMax: Double? = null,
    chartDescription: String = "Line chart"
) {
    val outlineColor = MaterialTheme.colorScheme.outline
    val mutedText = MaterialTheme.colorScheme.onSurfaceVariant

    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(height),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "N/A — insufficient records in selected scope",
                style = MaterialTheme.typography.bodySmall,
                color = mutedText
            )
        }
        return
    }

    var selectedIdx by remember(points) { mutableStateOf<Int?>(null) }
    val activeIdx = selectedIdx?.coerceIn(0, points.lastIndex) ?: points.lastIndex
    val activePt = points[activeIdx]

    val rawMin = fixedMin ?: min(0.0, points.minOf { it.value })
    val rawMax = fixedMax ?: max(0.0, points.maxOf { it.value })
    val span = (rawMax - rawMin).let { if (abs(it) < 1e-6) 1.0 else it }
    val latest = points.last()
    val strokeColor = if (pnlDynamicColor) {
        when {
            latest.value > 0 -> ProfitGreen
            latest.value < 0 -> LossRed
            else -> mutedText
        }
    } else lineColor

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "$chartDescription: ${points.size} points. Selected ${activePt.label}: ${activePt.formattedValue}" }
    ) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val prefix = if (selectedIdx != null) "${activePt.label}:" else "Current:"
            Text(
                text = "$prefix ${activePt.formattedValue}",
                style = MonoSmallStyle,
                color = strokeColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val minPt = points.minBy { it.value }
            val maxPt = points.maxBy { it.value }
            Text(
                text = "H: ${maxPt.formattedValue} · L: ${minPt.formattedValue}",
                style = MonoSmallStyle,
                color = mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val idx = if (points.size <= 1) 0 else {
                            ((offset.x / size.width.toFloat()) * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                        }
                        selectedIdx = if (selectedIdx == idx) null else idx
                    }
                }
        ) {
            val topPad = 14f
            val bottomPad = 14f
            val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(10f)
            val zeroY = topPad + ((rawMax - 0.0) / span).toFloat().coerceIn(0f, 1f) * chartHeight

            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            drawLine(outlineColor, Offset(0f, zeroY), Offset(size.width, zeroY), strokeWidth = 1.5f, pathEffect = dash)

            val coords = points.mapIndexed { idx, pt ->
                val x = if (points.size == 1) size.width / 2f else (idx.toFloat() / (points.size - 1).toFloat()) * size.width
                val y = topPad + ((rawMax - pt.value) / span).toFloat().coerceIn(0f, 1f) * chartHeight
                Offset(x, y)
            }

            if (coords.size >= 2) {
                val fillPath = Path().apply {
                    moveTo(coords.first().x, zeroY)
                    coords.forEach { lineTo(it.x, it.y) }
                    lineTo(coords.last().x, zeroY)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(strokeColor.copy(alpha = 0.24f), Color.Transparent),
                        startY = topPad,
                        endY = size.height - bottomPad
                    )
                )

                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    coords.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(
                    path = linePath,
                    color = strokeColor,
                    style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                )
            }

            coords.forEachIndexed { idx, offset ->
                if (coords.size <= 16 || idx == coords.lastIndex || idx == activeIdx) {
                    drawCircle(
                        color = strokeColor,
                        radius = if (idx == activeIdx || idx == coords.lastIndex) 7f else 3.5f,
                        center = offset
                    )
                }
            }
            val selectedOffset = coords[activeIdx]
            if (selectedIdx != null) {
                drawLine(
                    color = strokeColor.copy(alpha = 0.5f),
                    start = Offset(selectedOffset.x, topPad),
                    end = Offset(selectedOffset.x, size.height - bottomPad),
                    strokeWidth = 1.5f,
                    pathEffect = dash
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(points.first().label, style = MonoSmallStyle, color = mutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (points.size > 2) {
                Text(points[points.size / 2].label, style = MonoSmallStyle, color = mutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(points.last().label, style = MonoSmallStyle, color = mutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun MonteCarloFanChart(
    result: MonteCarloResult,
    modifier: Modifier = Modifier,
    height: Dp = 180.dp
) {
    val outlineColor = MaterialTheme.colorScheme.outline
    if (!result.eligible || result.medianCurveR.isEmpty()) return

    val allVals = result.p10CurveR + result.p90CurveR + listOf(0.0)
    val minY = allVals.minOrNull() ?: -5.0
    val maxY = allVals.maxOrNull() ?: 5.0
    val span = (maxY - minY).let { if (abs(it) < 1e-6) 1.0 else it }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("P10: ${FinanceUtils.formatRMultiple(result.p10TerminalR)}", style = MonoSmallStyle, color = LossRed)
            Text("P50: ${FinanceUtils.formatRMultiple(result.medianTerminalR)}", style = MonoSmallStyle, color = LavenderAccent)
            Text("P90: ${FinanceUtils.formatRMultiple(result.p90TerminalR)}", style = MonoSmallStyle, color = ProfitGreen)
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .semantics { contentDescription = "Monte Carlo fan chart showing P10, median, and P90 hypothetical curves" }
        ) {
            val pad = 12f
            val h = (size.height - pad * 2).coerceAtLeast(10f)
            val zeroY = pad + ((maxY - 0.0) / span).toFloat().coerceIn(0f, 1f) * h
            drawLine(outlineColor, Offset(0f, zeroY), Offset(size.width, zeroY), strokeWidth = 1.5f)

            fun toCoords(vals: List<Double>): List<Offset> {
                if (vals.size <= 1) return emptyList()
                return vals.mapIndexed { idx, v ->
                    val x = (idx.toFloat() / (vals.size - 1).toFloat()) * size.width
                    val y = pad + ((maxY - v) / span).toFloat().coerceIn(0f, 1f) * h
                    Offset(x, y)
                }
            }

            fun drawCurve(vals: List<Double>, color: Color, width: Float) {
                val pts = toCoords(vals)
                if (pts.size < 2) return
                val path = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    pts.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(path, color = color, style = Stroke(width = width, cap = StrokeCap.Round))
            }

            drawCurve(result.p10CurveR, LossRed.copy(alpha = 0.85f), 2.5f)
            drawCurve(result.medianCurveR, LavenderAccent, 4f)
            drawCurve(result.p90CurveR, ProfitGreen.copy(alpha = 0.85f), 2.5f)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarHeatmapGrid(
    cells: List<CalendarHeatCell>,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    if (cells.isEmpty()) {
        Text(
            text = "N/A — no dated trades in this scope",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    var selectedCell by remember(cells) { mutableStateOf<CalendarHeatCell?>(cells.lastOrNull()) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            cells.takeLast(45).forEach { cell ->
                val metric = cell.totalR ?: cell.netPnlPaise?.toDouble()
                val bgColor = when {
                    metric == null -> SignalBlue.copy(alpha = 0.25f)
                    metric > 0 -> ProfitGreen.copy(alpha = (0.28f + (min(abs(metric), 5.0) / 8.0).toFloat()).coerceIn(0.25f, 0.85f))
                    metric < 0 -> LossRed.copy(alpha = (0.28f + (min(abs(metric), 5.0) / 8.0).toFloat()).coerceIn(0.25f, 0.85f))
                    else -> MaterialTheme.colorScheme.outline
                }
                val isSelected = selectedCell?.dateIso == cell.dateIso
                Surface(
                    modifier = Modifier
                        .size(width = 46.dp, height = 40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { selectedCell = cell },
                    shape = RoundedCornerShape(8.dp),
                    color = bgColor,
                    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = cell.dateIso.takeLast(5),
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = "${cell.tradeCount}t",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                            maxLines = 1
                        )
                    }
                }
            }
        }
        selectedCell?.let { sel ->
            val rText = sel.totalR?.let { FinanceUtils.formatRMultiple(it) } ?: "N/A"
            val mText = sel.netPnlPaise?.let { FinanceUtils.formatInr(it, showSign = true, currencyCode = currencyCode) } ?: "—"
            Text(
                text = "${sel.dateIso}: ${sel.tradeCount} trade(s) · R: $rText · P&L: $mText",
                style = MonoSmallStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
