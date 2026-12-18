package com.fivestar.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.runtime.Composable
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Boja loga – ista kao na logotipu aplikacije. */
val LogoLime = Color(0xFFA8D936)

/**
 * Logo FiveStar: teg u sredini i 5 zvezdica u luku iznad njega.
 *
 * Geometrija je zadata u "jedinicama" oko centra (0,0) – sadržaj zauzima ~80×70 jedinica.
 * Iste brojke koristi i vektorska ikonica `res/drawable/ic_launcher_foreground.xml`,
 * tako da se ikonica, sistemski splash i animacija potpuno poklapaju.
 *
 * @param dumbbell 0..1 – razmera/providnost tega (za animaciju)
 * @param stars progres svake od 5 zvezdica (0 = nevidljiva, 1 = puna veličina; >1 = "iskok")
 */
@Composable
fun FiveStarLogo(
    modifier: Modifier = Modifier,
    color: Color = LogoLime,
    dumbbell: Float = 1f,
    stars: List<Float> = List(5) { 1f },
) {
    Canvas(modifier) {
        val unit = size.minDimension / 82f
        translate(size.width / 2f, size.height / 2f + 1.5f * unit) {
            scale(unit, unit, pivot = Offset.Zero) {
                drawDumbbell(color, dumbbell)
                LogoGeometry.starAngles.forEachIndexed { i, angle ->
                    drawStar(color, angle, stars.getOrElse(i) { 1f })
                }
            }
        }
    }
}

object LogoGeometry {
    /** Uglovi zvezdica na luku (stepeni, 0 = vrh). */
    val starAngles = listOf(-56f, -28f, 0f, 28f, 56f)
    const val ARC_CENTER_Y = 9.6f
    const val ARC_RADIUS = 37.2f
    const val STAR_RADIUS = 8.6f
    const val STAR_INNER = 0.42f
}

private fun DrawScope.drawDumbbell(color: Color, progress: Float) {
    if (progress <= 0f) return
    val p = progress.coerceIn(0f, 1f)
    scale(0.6f + 0.4f * progress, 0.6f + 0.4f * progress, pivot = Offset(0f, 15f)) {
        val c = color.copy(alpha = color.alpha * p)
        for (m in listOf(1f, -1f)) {
            // spoljni teg – zaobljen samo sa spoljne strane
            drawPath(plate(-37f, 0.8f, -27.3f, 29.3f, outer = 5f, inner = 0f, mirror = m), c)
            // unutrašnji (veći) teg – zaobljen svuda
            drawPath(plate(-24.8f, -2.9f, -15.5f, 33.2f, outer = 4.6f, inner = 4.6f, mirror = m), c)
        }
        drawRect(c, topLeft = Offset(-13.3f, 10f), size = androidx.compose.ui.geometry.Size(26.6f, 10.2f))
    }
}

private fun plate(l: Float, t: Float, r: Float, b: Float, outer: Float, inner: Float, mirror: Float): Path {
    val left = if (mirror > 0) l else -r
    val right = if (mirror > 0) r else -l
    val o = CornerRadius(outer); val i = CornerRadius(inner)
    val rr = if (mirror > 0) {
        RoundRect(left, t, right, b, topLeftCornerRadius = o, topRightCornerRadius = i, bottomRightCornerRadius = i, bottomLeftCornerRadius = o)
    } else {
        RoundRect(left, t, right, b, topLeftCornerRadius = i, topRightCornerRadius = o, bottomRightCornerRadius = o, bottomLeftCornerRadius = i)
    }
    return Path().apply { addRoundRect(rr) }
}

private fun DrawScope.drawStar(color: Color, angleDeg: Float, progress: Float) {
    if (progress <= 0f) return
    val a = angleDeg * PI.toFloat() / 180f
    val cx = sin(a) * LogoGeometry.ARC_RADIUS
    val cy = LogoGeometry.ARC_CENTER_Y - cos(a) * LogoGeometry.ARC_RADIUS
    val outer = LogoGeometry.STAR_RADIUS * progress
    val path = Path()
    for (k in 0 until 10) {
        val rad = if (k % 2 == 0) outer else outer * LogoGeometry.STAR_INNER
        val ang = a + k * PI.toFloat() / 5f
        val x = cx + sin(ang) * rad
        val y = cy - cos(ang) * rad
        if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color.copy(alpha = color.alpha * progress.coerceIn(0f, 1f)))
}
