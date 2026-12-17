package com.fivestar.app.ui.client

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fivestar.app.data.model.DailyActivity
import com.fivestar.app.data.model.User
import com.fivestar.app.ui.components.FsTextField
import com.fivestar.app.ui.components.GhostButton
import com.fivestar.app.ui.components.GlassCard
import com.fivestar.app.ui.components.WeightLineChart
import com.fivestar.app.ui.theme.Danger
import com.fivestar.app.ui.theme.DeepOlive
import com.fivestar.app.ui.theme.Muted
import com.fivestar.app.ui.theme.NeonLime
import com.fivestar.app.ui.theme.Olive
import com.fivestar.app.util.WeightStats
import java.util.Locale

private val periods = listOf(30 to "30 dana", 90 to "3 meseca", null to "Sve")

/**
 * Kartica sa grafikonom težine. Koristi je i klijent (sa dugmetom za unos)
 * i trener u detaljima klijenta ([onLogWeight] = null → samo pregled).
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun WeightCard(user: User, history: List<DailyActivity>, onLogWeight: ((Double) -> Unit)?, modifier: Modifier = Modifier) {
    var period by rememberSaveable { mutableIntStateOf(0) }
    var dialog by remember { mutableStateOf(false) }
    val stats = WeightStats.from(history, periods[period].first)

    GlassCard(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("Trenutna težina", color = Muted)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(fmt(stats?.current ?: user.weightKg), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text(" kg", color = Muted)
                }
            }
            stats?.takeIf { it.points.size > 1 }?.let { s ->
                val good = s.isOnTrack(user.goalEnum)
                Text(
                    (if (s.change > 0) "+" else "") + fmt(s.change) + " kg",
                    color = when (good) { true -> NeonLime; false -> Danger; null -> MaterialTheme.colorScheme.onSurface },
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            periods.forEachIndexed { i, (_, label) ->
                SegmentedButton(
                    selected = period == i, onClick = { period = i },
                    shape = SegmentedButtonDefaults.itemShape(i, periods.size),
                    colors = SegmentedButtonDefaults.colors(activeContainerColor = Olive),
                ) { Text(label, maxLines = 1) }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (stats == null || stats.points.size < 2) {
            Text(
                "Unesi težinu bar dva puta da bi se prikazao grafikon napretka.",
                color = Muted, style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            WeightLineChart(stats.points)
            Spacer(Modifier.height(10.dp))
            Row {
                Stat("Početna", fmt(stats.start), Modifier.weight(1f))
                Stat("Najmanja", fmt(stats.min), Modifier.weight(1f))
                Stat("Najveća", fmt(stats.max), Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            val trend = stats.trendPerWeek
            Text(
                "Trend: " + (if (trend > 0) "+" else "") + String.format(Locale.US, "%.2f", trend) + " kg nedeljno" +
                    when (stats.isOnTrack(user.goalEnum)) {
                        true -> " – u skladu sa ciljem ✔"
                        false -> " – suprotno od cilja (${user.goalText.lowercase()})"
                        null -> ""
                    },
                color = Muted, style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (onLogWeight != null) {
            Spacer(Modifier.height(12.dp))
            GhostButton("Unesi današnju težinu", { dialog = true }, Modifier.fillMaxWidth(), Icons.Outlined.MonitorWeight)
        }
    }

    if (dialog && onLogWeight != null) {
        var value by remember { mutableStateOf(fmt(stats?.current ?: user.weightKg)) }
        val kg = value.replace(',', '.').toDoubleOrNull()
        val valid = kg != null && kg in 30.0..300.0
        AlertDialog(
            onDismissRequest = { dialog = false },
            containerColor = DeepOlive,
            title = { Text("Današnja težina") },
            text = {
                Column {
                    Text("Najbolje je meriti se ujutru, pre doručka.", color = Muted)
                    Spacer(Modifier.height(10.dp))
                    FsTextField(value, { value = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(5) }, "Težina (kg)", keyboardType = KeyboardType.Decimal)
                    if (!valid) Text("Unesi vrednost između 30 i 300 kg.", color = Danger, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton({ onLogWeight(kg!!); dialog = false }, enabled = valid) { Text("Sačuvaj", color = if (valid) NeonLime else Muted) }
            },
            dismissButton = { TextButton({ dialog = false }) { Text("Otkaži", color = Muted) } },
        )
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Column(modifier) {
        Text(label, color = Muted, style = MaterialTheme.typography.labelMedium)
        Text("$value kg", fontWeight = FontWeight.SemiBold)
    }
}

private fun fmt(v: Double) = String.format(Locale.US, "%.1f", v)
