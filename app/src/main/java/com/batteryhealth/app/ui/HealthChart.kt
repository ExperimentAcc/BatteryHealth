package com.batteryhealth.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.batteryhealth.app.data.BatterySnapshot
import java.text.DateFormat
import java.util.Date
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** Line chart of Maximum capacity % across saved sync snapshots (oldest → newest). */
@Composable
fun HealthChart(history: List<BatterySnapshot>, modifier: Modifier = Modifier) {
    val points = history.filter { it.healthPercent != null }.takeLast(30)
    if (points.isEmpty()) return

    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = labelColor, fontSize = 11.sp)
    val dateFormat = DateFormat.getDateInstance(DateFormat.SHORT)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(190.dp)
    ) {
        val values = points.map { it.healthPercent!! }
        val top = min(100f, ceil(values.max()) + 2f)
        var bottom = floor(values.min()) - 2f
        if (top - bottom < 6f) bottom = top - 6f
        val range = top - bottom

        val left = 44.dp.toPx()
        val right = size.width - 8.dp.toPx()
        val chartTop = 8.dp.toPx()
        val chartBottom = size.height - 24.dp.toPx()
        val chartHeight = chartBottom - chartTop

        fun yFor(v: Float) = chartBottom - (v - bottom) / range * chartHeight
        fun xFor(i: Int) =
            if (points.size == 1) (left + right) / 2f
            else left + (right - left) * i / (points.size - 1)

        // grid + y labels
        for (step in 0..2) {
            val v = bottom + range * step / 2f
            val y = yFor(v)
            drawLine(gridColor, Offset(left, y), Offset(right, y), strokeWidth = 1.dp.toPx())
            val layout = measurer.measure("${v.toInt()}%", labelStyle)
            drawText(layout, topLeft = Offset(0f, y - layout.size.height / 2f))
        }

        // x labels (first / last)
        val first = measurer.measure(dateFormat.format(Date(points.first().timestamp)), labelStyle)
        drawText(first, topLeft = Offset(max(0f, left - first.size.width / 2f), chartBottom + 6.dp.toPx()))
        if (points.size > 1) {
            val last = measurer.measure(dateFormat.format(Date(points.last().timestamp)), labelStyle)
            drawText(last, topLeft = Offset(size.width - last.size.width - 2.dp.toPx(), chartBottom + 6.dp.toPx()))
        }

        // line + gradient fill
        if (points.size > 1) {
            val line = Path()
            values.forEachIndexed { i, v ->
                if (i == 0) line.moveTo(xFor(i), yFor(v)) else line.lineTo(xFor(i), yFor(v))
            }
            val fill = Path().apply {
                addPath(line)
                lineTo(xFor(points.lastIndex), chartBottom)
                lineTo(xFor(0), chartBottom)
                close()
            }
            drawPath(
                fill,
                Brush.verticalGradient(
                    listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0f)),
                    startY = chartTop,
                    endY = chartBottom
                )
            )
            drawPath(
                line,
                lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // points
        values.forEachIndexed { i, v ->
            drawCircle(lineColor, radius = 5.dp.toPx(), center = Offset(xFor(i), yFor(v)))
        }
    }
}
