package com.fivestar.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fivestar.app.ui.theme.Cream
import com.fivestar.app.ui.theme.Lime
import com.fivestar.app.ui.theme.Muted
import com.fivestar.app.ui.theme.NeonLime
import com.fivestar.app.ui.theme.Olive
import com.fivestar.app.ui.theme.SoftLime
import com.fivestar.app.ui.theme.Water

/** Prsten napretka (koraci) – inspirisan widgetom "8,542 STEPS". */
@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 180.dp,
    stroke: Dp = 14.dp,
    content: @Composable () -> Unit = {},
) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), tween(900), label = "ring")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val s = stroke.toPx()
            val arcSize = Size(this.size.width - s, this.size.height - s)
            val tl = Offset(s / 2, s / 2)
            drawArc(Olive.copy(alpha = 0.35f), 0f, 360f, false, tl, arcSize, style = Stroke(s))
            drawArc(
                Brush.sweepGradient(listOf(Lime, NeonLime, SoftLime, Lime)),
                -90f, 360f * animated, false, tl, arcSize, style = Stroke(s, cap = StrokeCap.Round),
            )
        }
        content()
    }
}

/** Flaša vode koja se puni – inspirisana widgetom "1800 ML". */
@Composable
fun WaterBottle(fraction: Float, modifier: Modifier = Modifier) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(700), label = "water")
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val neckW = w * 0.4f
        val capH = h * 0.08f
        val neckH = h * 0.08f
        val body = Path().apply {
            moveTo((w - neckW) / 2, capH)
            lineTo((w - neckW) / 2, capH + neckH)
            quadraticTo(0f, capH + neckH + h * 0.05f, 0f, capH + neckH + h * 0.15f)
            lineTo(0f, h - 16f)
            quadraticTo(0f, h, 16f, h)
            lineTo(w - 16f, h)
            quadraticTo(w, h, w, h - 16f)
            lineTo(w, capH + neckH + h * 0.15f)
            quadraticTo(w, capH + neckH + h * 0.05f, (w + neckW) / 2, capH + neckH)
            lineTo((w + neckW) / 2, capH)
            close()
        }
        drawRoundRect(Lime, Offset((w - neckW * 1.1f) / 2, 0f), Size(neckW * 1.1f, capH), CornerRadius(6f))
        clipPath(body) {
            drawRect(Color.White.copy(alpha = 0.06f))
            val top = h - (h - capH) * f
            drawRect(
                Brush.verticalGradient(listOf(Water.copy(alpha = 0.9f), Olive), startY = top, endY = h),
                topLeft = Offset(0f, top), size = Size(w, h - top),
            )
        }
        drawPath(body, Lime.copy(alpha = 0.8f), style = Stroke(3f))
    }
}

/** Nedeljni stubičasti grafikon (PRO – nedeljno praćenje). */
@Composable
fun WeeklyBarChart(
    values: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    highlightIndex: Int = values.lastIndex,
    goal: Float? = null,
) {
    val max = maxOf(values.maxOrNull() ?: 0f, goal ?: 0f, 1f)
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().height(140.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            values.forEachIndexed { i, v ->
                val frac by animateFloatAsState(v / max, tween(600), label = "bar$i")
                Box(
                    Modifier.width(22.dp).fillMaxHeight(),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        Modifier.fillMaxWidth().fillMaxHeight().clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.05f)),
                    )
                    Box(
                        Modifier.fillMaxWidth().fillMaxHeight(frac.coerceAtLeast(0.02f)).clip(RoundedCornerShape(50))
                            .background(
                                if (i == highlightIndex) Brush.verticalGradient(listOf(NeonLime, Lime))
                                else Brush.verticalGradient(listOf(Olive, Olive.copy(alpha = 0.6f))),
                            ),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            labels.forEach {
                Text(it, Modifier.width(22.dp), color = Muted, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            }
        }
    }
}

/**
 * Heatmapa aktivnosti (PREMIUM – svakodnevno praćenje), inspirisana ekranom "Journaling ritual".
 * [levels]: lista nivoa 0..4 za svaki dan, od najstarijeg ka danas; kolone su nedelje, redovi dani.
 */
@Composable
fun ActivityHeatmap(levels: List<Int>, modifier: Modifier = Modifier, weeks: Int = 18) {
    val palette = listOf(
        Color.White.copy(alpha = 0.06f), Olive, Lime.copy(alpha = 0.75f), Lime, NeonLime,
    )
    Row(modifier.fillMaxWidth()) {
        Column(Modifier.padding(end = 6.dp)) {
            listOf("P", "U", "S", "Č", "P", "S", "N").forEach {
                Box(Modifier.size(width = 12.dp, height = 16.dp), contentAlignment = Alignment.Center) {
                    Text(it, color = Muted, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        Canvas(Modifier.weight(1f).aspectRatio(weeks / 7f * 0.92f)) {
            val cell = minOf(size.width / weeks, size.height / 7)
            val gap = cell * 0.16f
            levels.takeLast(weeks * 7).forEachIndexed { idx, level ->
                val col = idx / 7
                val row = idx % 7
                drawRoundRect(
                    palette[level.coerceIn(0, 4)],
                    topLeft = Offset(col * cell + gap / 2, row * cell + gap / 2),
                    size = Size(cell - gap, cell - gap),
                    cornerRadius = CornerRadius(cell * 0.22f),
                )
            }
        }
    }
}

/** Velika statistička pločica (Streak, Ukupno...). */
@Composable
fun StatTile(title: String, value: String, footer: String, modifier: Modifier = Modifier, progress: Float? = null) {
    GlassCard(modifier) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = Cream)
        Spacer(Modifier.height(14.dp))
        Text(value, style = MaterialTheme.typography.displayMedium, color = NeonLime)
        Spacer(Modifier.height(10.dp))
        if (progress != null) {
            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.08f))) {
                Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().clip(RoundedCornerShape(50)).background(NeonLime))
            }
        } else {
            Text(footer, color = Muted, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
