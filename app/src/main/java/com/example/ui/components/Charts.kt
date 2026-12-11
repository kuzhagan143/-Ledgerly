package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.Formatters
import com.example.domain.MonthlyCashFlowPoint
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MonoTextStyles
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max

@Immutable
data class DonutSlice(
    val id: String,
    val label: String,
    val value: Double,
    val percentage: Double,
    val color: Color
)

@Immutable
data class LineChartPoint(
    val label: String,
    val value: Double
)

@Composable
fun IncomeExpenseBarChart(
    points: List<MonthlyCashFlowPoint>,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val outlineColor = MaterialTheme.colorScheme.outline
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    var selectedIdx by remember(points) { mutableIntStateOf(points.lastIndex.coerceAtLeast(0)) }

    if (points.isEmpty()) return

    val maxVal = remember(points) {
        max(1.0, points.maxOf { max(it.income, it.expense) })
    }

    Column(modifier = modifier.fillMaxWidth()) {
        val active = points.getOrNull(selectedIdx)
        if (active != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(financeColors.surfaceLow)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = Formatters.formatMonthLabel(active.monthKey),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Income", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            Formatters.formatCompactMoney(active.income, currencyCode),
                            style = MonoTextStyles.smallNumber,
                            color = financeColors.income
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Expense", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            Formatters.formatCompactMoney(active.expense, currencyCode),
                            style = MonoTextStyles.smallNumber,
                            color = financeColors.expense
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Net", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            Formatters.formatCompactMoney(active.netSavings, currencyCode),
                            style = MonoTextStyles.smallNumber,
                            color = if (active.netSavings >= 0) financeColors.income else financeColors.expense
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val groupWidth = size.width.toFloat() / points.size.coerceAtLeast(1)
                        val idx = (offset.x / groupWidth).toInt().coerceIn(0, points.lastIndex)
                        selectedIdx = idx
                    }
                }
        ) {
            val chartHeight = size.height - 10.dp.toPx()
            val groupWidth = size.width / points.size.coerceAtLeast(1)
            val barWidth = (groupWidth * 0.28f).coerceIn(8.dp.toPx(), 18.dp.toPx())
            val barGap = 4.dp.toPx()

            for (step in 0..3) {
                val y = chartHeight - (chartHeight * step / 3f)
                drawLine(
                    color = outlineColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 0.8.dp.toPx()
                )
            }

            points.forEachIndexed { idx, pt ->
                val centerX = groupWidth * idx + groupWidth / 2f
                if (idx == selectedIdx) {
                    drawRoundRect(
                        color = primaryContainer,
                        topLeft = Offset(groupWidth * idx + 4.dp.toPx(), 0f),
                        size = Size(groupWidth - 8.dp.toPx(), chartHeight),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                }

                val incH = ((pt.income / maxVal).toFloat() * (chartHeight - 10.dp.toPx())).coerceAtLeast(2.dp.toPx())
                val expH = ((pt.expense / maxVal).toFloat() * (chartHeight - 10.dp.toPx())).coerceAtLeast(2.dp.toPx())

                drawRoundRect(
                    color = financeColors.income.copy(alpha = if (idx == selectedIdx) 1f else 0.72f),
                    topLeft = Offset(centerX - barWidth - barGap / 2f, chartHeight - incH),
                    size = Size(barWidth, incH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                drawRoundRect(
                    color = financeColors.expense.copy(alpha = if (idx == selectedIdx) 1f else 0.72f),
                    topLeft = Offset(centerX + barGap / 2f, chartHeight - expH),
                    size = Size(barWidth, expH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEachIndexed { idx, pt ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedIdx = idx },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pt.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (idx == selectedIdx) FontWeight.Bold else FontWeight.Medium,
                        color = if (idx == selectedIdx) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = financeColors.income, label = "Income")
            Spacer(Modifier.width(18.dp))
            LegendDot(color = financeColors.expense, label = "Expenses")
            Spacer(Modifier.width(12.dp))
            Text(
                "Tap bars to inspect",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun InteractiveDonutChart(
    slices: List<DonutSlice>,
    totalLabel: String,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    var selectedId by remember(slices) { mutableStateOf<String?>(null) }
    val totalValue = remember(slices) { slices.sumOf { it.value } }
    val topSlices = remember(slices) { slices.take(6) }
    val selectedSlice = remember(slices, selectedId) { slices.firstOrNull { it.id == selectedId } }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    if (slices.isEmpty() || totalValue <= 0.0) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(150.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "No data for this period",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(144.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(slices) {
                            detectTapGestures { offset ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val dist = hypot(offset.x - cx, offset.y - cy)
                                if (dist < size.width * 0.22f) {
                                    selectedId = null
                                    return@detectTapGestures
                                }
                                var angle = Math.toDegrees(atan2((offset.y - cy).toDouble(), (offset.x - cx).toDouble())).toFloat() + 90f
                                if (angle < 0f) angle += 360f
                                var acc = 0f
                                for (slice in slices) {
                                    val sweep = (slice.value / totalValue * 360.0).toFloat()
                                    if (angle in acc..(acc + sweep)) {
                                        selectedId = if (selectedId == slice.id) null else slice.id
                                        break
                                    }
                                    acc += sweep
                                }
                            }
                        }
                ) {
                    val strokePx = 16.dp.toPx()
                    val inset = strokePx / 2f + 5.dp.toPx()
                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                    val topLeft = Offset(inset, inset)

                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx)
                    )

                    var startAngle = -90f
                    slices.forEach { slice ->
                        val sweep = ((slice.value / totalValue) * 360.0).toFloat().coerceAtLeast(2f)
                        val isSelected = selectedId == null || selectedId == slice.id
                        val width = if (selectedId == slice.id) 20.dp.toPx() else strokePx
                        drawArc(
                            color = slice.color.copy(alpha = if (isSelected) 1f else 0.25f),
                            startAngle = startAngle,
                            sweepAngle = (sweep - 1.5f).coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = width, cap = StrokeCap.Butt)
                        )
                        startAngle += sweep
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 22.dp)
                ) {
                    Text(
                        text = selectedSlice?.label ?: totalLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = Formatters.formatCompactMoney(selectedSlice?.value ?: totalValue, currencyCode),
                        style = MonoTextStyles.rowAmount,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    if (selectedSlice != null) {
                        Text(
                            text = "${"%.1f".format(selectedSlice.percentage)}%",
                            style = MonoTextStyles.smallNumber,
                            color = selectedSlice.color,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                topSlices.forEach { slice ->
                    val isSelected = selectedId == slice.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isSelected) slice.color.copy(alpha = 0.12f) else Color.Transparent
                            )
                            .clickable {
                                selectedId = if (selectedId == slice.id) null else slice.id
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(slice.color)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = slice.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = Formatters.formatCompactMoney(slice.value, currencyCode),
                            style = MonoTextStyles.smallNumber,
                            color = if (isSelected) slice.color else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TrendLineChart(
    points: List<LineChartPoint>,
    lineColor: Color,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return
    val outlineColor = MaterialTheme.colorScheme.outline
    val surfaceColor = MaterialTheme.colorScheme.surface
    var selectedIdx by remember(points) { mutableIntStateOf(points.lastIndex) }

    val minVal = remember(points) { points.minOf { it.value } }
    val maxVal = remember(points) { points.maxOf { it.value } }
    val span = (maxVal - minVal).takeIf { it > 1.0 } ?: 1.0

    Column(modifier = modifier.fillMaxWidth()) {
        val active = points.getOrNull(selectedIdx)
        AnimatedVisibility(visible = active != null) {
            if (active != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = active.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatMoney(active.value, currencyCode),
                        style = MonoTextStyles.kpiAmount,
                        color = lineColor
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val stepX = size.width.toFloat() / (points.size - 1).coerceAtLeast(1)
                        val idx = kotlin.math.round(offset.x / stepX).toInt().coerceIn(0, points.lastIndex)
                        selectedIdx = idx
                    }
                }
                .drawWithCache {
                    val padTop = 14.dp.toPx()
                    val padBottom = 14.dp.toPx()
                    val padH = 12.dp.toPx()
                    val w = size.width - padH * 2
                    val h = size.height - padTop - padBottom
                    val stepX = w / (points.size - 1).coerceAtLeast(1)
                    val gridStroke = 0.8.dp.toPx()
                    val lineStroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val dotStroke = Stroke(width = 2.dp.toPx())
                    val dotRadius = 3.5.dp.toPx()
                    val selDotRadius = 5.5.dp.toPx()
                    val selHaloRadius = 10.dp.toPx()

                    val coords = points.mapIndexed { idx, pt ->
                        val x = padH + idx * stepX
                        val norm = ((pt.value - minVal) / span).toFloat().coerceIn(0f, 1f)
                        val y = padTop + h * (1f - norm)
                        Offset(x, y)
                    }

                    val linePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 1 until coords.size) {
                            val prev = coords[i - 1]
                            val cur = coords[i]
                            val midX = (prev.x + cur.x) / 2f
                            cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(coords.last().x, size.height - padBottom)
                        lineTo(coords.first().x, size.height - padBottom)
                        close()
                    }

                    val fillBrush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.22f), lineColor.copy(alpha = 0.01f)),
                        startY = padTop,
                        endY = size.height - padBottom
                    )

                    onDrawBehind {
                        for (i in 0..2) {
                            val y = padTop + h * i / 2f
                            drawLine(outlineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = gridStroke)
                        }
                        drawPath(path = fillPath, brush = fillBrush)
                        drawPath(path = linePath, color = lineColor, style = lineStroke)

                        coords.forEachIndexed { idx, pt ->
                            val isSel = idx == selectedIdx
                            if (isSel) {
                                drawCircle(
                                    color = lineColor.copy(alpha = 0.20f),
                                    radius = selHaloRadius,
                                    center = pt
                                )
                            }
                            val r = if (isSel) selDotRadius else dotRadius
                            drawCircle(
                                color = if (isSel) lineColor else surfaceColor,
                                radius = r,
                                center = pt
                            )
                            drawCircle(
                                color = lineColor,
                                radius = r,
                                center = pt,
                                style = dotStroke
                            )
                        }
                    }
                }
        )

        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEachIndexed { idx, pt ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedIdx = idx },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (idx == selectedIdx) lineColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (idx == selectedIdx) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
fun AnimatedFinanceProgressBar(
    progress: Float,
    color: Color,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    modifier: Modifier = Modifier
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.85f),
        label = "finance_progress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(color)
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
