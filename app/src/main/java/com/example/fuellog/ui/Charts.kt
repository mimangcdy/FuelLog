package com.example.fuellog.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * 折线图（油耗趋势 / 油价趋势）
 */
@Composable
fun LineChart(
    points: List<Pair<String, Double>>,
    color: Color,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) {
        EmptyChartHint(modifier)
        return
    }
    Canvas(modifier = modifier.fillMaxWidth().height(220.dp)) {
        val values = points.map { it.second }
        val min = values.minOrNull() ?: 0.0
        val max = values.maxOrNull() ?: 1.0
        val range = if (max - min < 1e-9) 1.0 else max - min

        val gridColor = MaterialTheme.colorScheme.outlineVariant
        val leftPad = 16.dp.toPx()
        val bottomPad = 24.dp.toPx()
        val topPad = 12.dp.toPx()
        val chartW = size.width - leftPad
        val chartH = size.height - topPad - bottomPad

        fun y(v: Double): Float = topPad + ((max - v) / range).toFloat() * chartH
        fun x(i: Int): Float =
            if (points.size == 1) leftPad + chartW / 2
            else leftPad + chartW * i / (points.size - 1)

        // 网格线
        for (g in 0..3) {
            val gy = topPad + chartH * g / 3
            drawLine(
                color = gridColor,
                start = Offset(leftPad, gy),
                end = Offset(size.width, gy),
                strokeWidth = 1.dp.toPx()
            )
        }

        // 折线
        val path = Path()
        points.forEachIndexed { i, p ->
            val px = x(i)
            val py = y(p.second)
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        drawPath(path, color = color, style = Stroke(width = 2.5.dp.toPx()))

        // 数据点
        points.forEachIndexed { i, p ->
            drawCircle(color = color, radius = 3.5.dp.toPx(), center = Offset(x(i), y(p.second)))
        }
    }
}

/**
 * 柱状图（月度花费）
 */
@Composable
fun BarChart(
    data: List<Pair<String, Double>>,
    color: Color,
    modifier: Modifier = Modifier
) {
    if (data.isEmpty()) {
        EmptyChartHint(modifier)
        return
    }
    Canvas(modifier = modifier.fillMaxWidth().height(220.dp)) {
        val max = data.maxOf { it.second }
        val range = if (max <= 0.0) 1.0 else max

        val bottomPad = 24.dp.toPx()
        val topPad = 12.dp.toPx()
        val chartH = size.height - topPad - bottomPad
        val chartW = size.width
        val slotW = chartW / data.size
        val barW = slotW * 0.6f

        data.forEachIndexed { i, item ->
            val h = (item.second / range).toFloat() * chartH
            val left = i * slotW + (slotW - barW) / 2
            drawRoundRect(
                color = color,
                topLeft = Offset(left, topPad + chartH - h),
                size = androidx.compose.ui.geometry.Size(barW, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx())
            )
        }
    }
}

@Composable
private fun EmptyChartHint(modifier: Modifier) {
    androidx.compose.foundation.layout.Box(
        modifier = modifier.fillMaxWidth().height(220.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        androidx.compose.material3.Text(
            text = "暂无数据",
            color = MaterialTheme.colorScheme.outline
        )
    }
}
