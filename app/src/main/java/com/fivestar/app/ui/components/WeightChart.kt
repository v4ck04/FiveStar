package com.fivestar.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import com.fivestar.app.ui.theme.Lime
import com.fivestar.app.ui.theme.Muted
import com.fivestar.app.ui.theme.NeonLime
import com.fivestar.app.ui.theme.Night
import com.fivestar.app.util.WeightPoint
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Linijski grafikon težine. X osa je vremenska (razmak između tačaka odgovara broju dana),
 * Y osa se prilagođava opsegu merenja uz malu marginu. Linija se "iscrtava" animacijom.
 */
@Composable
fun WeightLineChart(points: List<WeightPoint>, modifier: Modifier = Modifier, target: Double? = null) {
    // U pregledu (Android Studio Preview / snimci ekrana) prikazuje se odmah ceo grafikon
    val inspection = LocalInspectionMode.current
    val progress = remember { Animatable(if (inspection) 1f else 0f) }
    LaunchedEffect(points) {
        if (!inspection) { progress.snapTo(0f); progress.animateTo(1f, tween(900)) }
    }

    val values = points.map { it.kg } + listOfNotNull(target)
    val lo = (values.minOrNull() ?: 0.0) - 1.0
    val hi = (values.maxOrNull() ?: 1.0) + 1.0
    val fmt = DateTimeFormatter.ofPattern("d.M.")

    Column(modifier) {
        Row {
            Text(String.format(Locale.US, "%.1f", hi), color = Muted, style = MaterialTheme.typography.labelMedium)
        }
        Canvas(Modifier.fillMaxWidth().height(160.dp).padding(vertical = 6.dp)) {
            val w = size.width
            val h = size.height
            // Pomoćne linije
            for (i in 0..3) {
                val y = h * i / 3f
                drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, y), Offset(w, y), 1f)
            }
            if (points.isEmpty()) return@Canvas
            val first = points.first().date
            val spanDays = ChronoUnit.DAYS.between(first, points.last().date).coerceAtLeast(1).toFloat()
            val pad = 12f // da prva i poslednja tačka ne budu odsečene na ivici
            fun x(p: WeightPoint) =
                if (points.size == 1) w / 2 else pad + (w - 2 * pad) * ChronoUnit.DAYS.between(first, p.date) / spanDays
            fun y(kg: Double) = (h * (1 - (kg - lo) / (hi - lo))).toFloat()

            // Ciljna težina (isprekidana linija)
            target?.let {
                drawLine(
                    Lime.copy(alpha = 0.6f), Offset(0f, y(it)), Offset(w, y(it)), 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                )
            }

            val line = Path()
            points.forEachIndexed { i, p ->
                if (i == 0) line.moveTo(x(p), y(p.kg)) else line.lineTo(x(p), y(p.kg))
            }
            val area = Path().apply {
                addPath(line)
                lineTo(x(points.last()), h); lineTo(x(points.first()), h); close()
            }
            clipRect(right = pad + (w - pad) * progress.value) {
                drawPath(area, Brush.verticalGradient(listOf(NeonLime.copy(alpha = 0.35f), Color.Transparent)))
                drawPath(line, NeonLime, style = Stroke(5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                points.forEach { p ->
                    drawCircle(Night, 7f, Offset(x(p), y(p.kg)))
                    drawCircle(NeonLime, 7f, Offset(x(p), y(p.kg)), style = Stroke(3f))
                }
            }
            // Poslednje merenje je istaknuto
            val last = points.last()
            drawCircle(NeonLime.copy(alpha = 0.25f), 18f * progress.value, Offset(x(last), y(last.kg)))
            drawCircle(NeonLime, 8f * progress.value, Offset(x(last), y(last.kg)))
        }
        Row {
            Text(String.format(Locale.US, "%.1f", lo), color = Muted, style = MaterialTheme.typography.labelMedium)
        }
        Spacer(Modifier.height(4.dp))
        if (points.isNotEmpty()) Row(Modifier.fillMaxWidth()) {
            Text(points.first().date.format(fmt), color = Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
            Text(points.last().date.format(fmt), color = Muted, style = MaterialTheme.typography.labelMedium)
        }
    }
}
