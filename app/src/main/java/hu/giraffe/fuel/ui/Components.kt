package hu.giraffe.fuel.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min

@Composable
fun InfoCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(Modifier.padding(16.dp)) { content() }
    }
}

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier, accent: Color? = null) {
    InfoCard(modifier) {
        Column {
            Text(label.uppercase(), style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge,
                color = accent ?: MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun NumberField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    warning: Boolean = false,
    helper: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        suffix = suffix?.let { { Text(it) } },
        singleLine = true,
        isError = warning,
        supportingText = helper?.let { { Text(it, color = if (warning) Attention else MaterialTheme.colorScheme.onSurfaceVariant) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun TextFieldSimple(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value, onValueChange = onChange,
        label = { Text(label) }, singleLine = true,
        modifier = modifier.fillMaxWidth()
    )
}

/** Egyszerű vonaldiagram valódi adatokból. */
@Composable
fun LineChart(
    points: List<Double>,
    modifier: Modifier = Modifier,
    color: Color = Energy,
    fillUnder: Boolean = true
) {
    if (points.isEmpty()) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text("Még nincs elég adat", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    Canvas(modifier) {
        val minV = points.min()
        val maxV = points.max()
        val range = max(maxV - minV, 0.001)
        val padY = size.height * 0.12f
        fun x(i: Int) = if (points.size == 1) size.width / 2
            else size.width * i / (points.size - 1).toFloat()
        fun y(v: Double) = size.height - padY -
            ((v - minV) / range).toFloat() * (size.height - padY * 2)
        // rácsvonalak
        for (i in 0..3) {
            val gy = padY + (size.height - padY * 2) * i / 3f
            drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
        }
        if (points.size > 1) {
            if (fillUnder) {
                val fill = Path().apply {
                    moveTo(x(0), size.height)
                    points.forEachIndexed { i, v -> lineTo(x(i), y(v)) }
                    lineTo(x(points.lastIndex), size.height)
                    close()
                }
                drawPath(fill, color.copy(alpha = 0.16f))
            }
            val line = Path().apply {
                points.forEachIndexed { i, v ->
                    if (i == 0) moveTo(x(i), y(v)) else lineTo(x(i), y(v))
                }
            }
            drawPath(line, color, style = Stroke(width = 3.5f))
        }
        points.forEachIndexed { i, v ->
            drawCircle(color, radius = 5f, center = Offset(x(i), y(v)))
            drawCircle(Color.White, radius = 2f, center = Offset(x(i), y(v)))
        }
    }
}

/** Oszlopdiagram feliratokkal. */
@Composable
fun BarChart(
    bars: List<Pair<String, Double>>,
    modifier: Modifier = Modifier,
    color: Color = Energy,
    formatValue: (Double) -> String = { fmtNum(it, 0) }
) {
    if (bars.isEmpty()) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text("Még nincs elég adat", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    Column(modifier) {
        val maxV = max(bars.maxOf { it.second }, 0.001)
        Canvas(Modifier.fillMaxWidth().weight(1f)) {
            val slot = size.width / bars.size
            val barW = min(slot * 0.58f, 64f)
            bars.forEachIndexed { i, (_, v) ->
                val h = (v / maxV).toFloat() * size.height * 0.92f
                drawRoundRect(
                    color = color,
                    topLeft = Offset(slot * i + (slot - barW) / 2, size.height - h),
                    size = androidx.compose.ui.geometry.Size(barW, h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            bars.forEach { (label, v) ->
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(formatValue(v), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
        }
    }
}

/** Kör alakú műszer a főképernyőre. */
@Composable
fun Gauge(value: Double?, minV: Double, maxV: Double, modifier: Modifier = Modifier) {
    val track = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    Canvas(modifier.size(150.dp)) {
        val stroke = 16f
        drawArc(
            color = track, startAngle = 135f, sweepAngle = 270f, useCenter = false,
            style = Stroke(width = stroke),
            topLeft = Offset(stroke, stroke),
            size = androidx.compose.ui.geometry.Size(size.width - stroke * 2, size.height - stroke * 2)
        )
        if (value != null) {
            val frac = ((value - minV) / (maxV - minV)).coerceIn(0.0, 1.0).toFloat()
            drawArc(
                color = Energy, startAngle = 135f, sweepAngle = 270f * frac, useCenter = false,
                style = Stroke(width = stroke),
                topLeft = Offset(stroke, stroke),
                size = androidx.compose.ui.geometry.Size(size.width - stroke * 2, size.height - stroke * 2)
            )
        }
    }
}
