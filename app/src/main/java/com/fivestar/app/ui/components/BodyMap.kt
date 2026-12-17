package com.fivestar.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.fivestar.app.data.model.MuscleGroup
import com.fivestar.app.ui.theme.Lime
import com.fivestar.app.ui.theme.NeonLime
import com.fivestar.app.ui.theme.Olive

/**
 * Stilizovana silueta tela na kojoj se osvetljavaju izabrane mišićne grupe.
 * Crta se pomoću Canvas-a (nije potrebna slika), u koordinatnom sistemu 100 x 200.
 */
@Composable
fun BodyFigure(selected: Set<MuscleGroup>, front: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier.aspectRatio(0.5f)) {
        val sx = size.width / 100f
        val sy = size.height / 200f
        val base = Color(0xFF3A3F35)
        val on = NeonLime.copy(alpha = 0.85f)

        fun part(group: MuscleGroup?, x: Float, y: Float, w: Float, h: Float, r: Float = 6f) {
            val active = group != null && group in selected
            val c = if (active) on else base
            drawRoundRect(c, Offset(x * sx, y * sy), Size(w * sx, h * sy), CornerRadius(r * sx))
            if (active) drawRoundRect(Lime, Offset(x * sx, y * sy), Size(w * sx, h * sy), CornerRadius(r * sx), style = Stroke(1.5f))
        }

        fun oval(group: MuscleGroup?, cx: Float, cy: Float, rx: Float, ry: Float) {
            val active = group != null && group in selected
            drawOval(if (active) on else base, Offset((cx - rx) * sx, (cy - ry) * sy), Size(2 * rx * sx, 2 * ry * sy))
        }

        // Glava i vrat
        oval(null, 50f, 14f, 9f, 11f)
        part(MuscleGroup.NECK, 45f, 23f, 10f, 8f, 3f)
        // Ramena
        oval(MuscleGroup.SHOULDERS, 31f, 37f, 9f, 7f)
        oval(MuscleGroup.SHOULDERS, 69f, 37f, 9f, 7f)
        if (front) {
            part(MuscleGroup.CHEST, 34f, 32f, 15.5f, 18f)
            part(MuscleGroup.CHEST, 50.5f, 32f, 15.5f, 18f)
            part(MuscleGroup.ABS, 38f, 52f, 24f, 34f, 5f)
            part(MuscleGroup.BICEPS, 22f, 44f, 9f, 22f)
            part(MuscleGroup.BICEPS, 69f, 44f, 9f, 22f)
        } else {
            part(MuscleGroup.BACK, 34f, 32f, 32f, 40f, 8f)
            part(MuscleGroup.BACK, 38f, 73f, 24f, 13f, 4f)
            part(MuscleGroup.TRICEPS, 22f, 44f, 9f, 22f)
            part(MuscleGroup.TRICEPS, 69f, 44f, 9f, 22f)
        }
        // Podlaktice i šake
        part(null, 20f, 68f, 8f, 24f)
        part(null, 72f, 68f, 8f, 24f)
        // Karlica / gluteus
        part(if (front) null else MuscleGroup.GLUTES, 37f, 88f, 26f, 16f, 7f)
        // Butine
        val legsSel = MuscleGroup.LEGS
        part(legsSel, 37f, 106f, 12f, 40f)
        part(legsSel, 51f, 106f, 12f, 40f)
        // Potkolenice / listovi
        val calves = if (front) MuscleGroup.LEGS else MuscleGroup.CALVES
        part(calves, 38.5f, 150f, 9.5f, 36f)
        part(calves, 52f, 150f, 9.5f, 36f)
        // Stopala
        part(null, 37f, 188f, 11f, 6f, 3f)
        part(null, 52f, 188f, 11f, 6f, 3f)
        cardioGlow(MuscleGroup.CARDIO in selected, sx, sy)
    }
}

private fun DrawScope.cardioGlow(active: Boolean, sx: Float, sy: Float) {
    if (!active) return
    drawCircle(Color(0xFFFF6B5E).copy(alpha = 0.85f), radius = 4f * sx, center = Offset(44f * sx, 40f * sy))
}

/** Kompletan izbor mišićnih grupa: prednja/zadnja strana + pilule + figura. */
@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun MuscleGroupPicker(selected: Set<MuscleGroup>, onToggle: (MuscleGroup) -> Unit, modifier: Modifier = Modifier) {
    var front by remember { mutableStateOf(true) }
    Column(modifier) {
        Text("Ciljane mišićne grupe", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        SingleChoiceSegmentedButtonRow {
            listOf(true to "Prednja strana", false to "Zadnja strana").forEachIndexed { i, (value, label) ->
                SegmentedButton(
                    selected = front == value,
                    onClick = { front = value },
                    shape = SegmentedButtonDefaults.itemShape(i, 2),
                    colors = SegmentedButtonDefaults.colors(activeContainerColor = Olive),
                ) { Text(label) }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowRow(
                Modifier.weight(1.3f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MuscleGroup.entries.filter { it.front == front }.forEach { g ->
                    SelectPill(g.label, g in selected, { onToggle(g) })
                }
            }
            BodyFigure(selected, front, Modifier.weight(1f).padding(top = 4.dp).width(120.dp))
        }
    }
}
