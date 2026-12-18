package com.fivestar.app.ui.client

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fivestar.app.data.model.User
import com.fivestar.app.ui.components.FsTextField
import com.fivestar.app.ui.components.GhostButton
import com.fivestar.app.ui.components.GlassCard
import com.fivestar.app.ui.components.PlanBadge
import com.fivestar.app.ui.components.PrimaryButton
import com.fivestar.app.ui.components.SectionTitle
import com.fivestar.app.ui.theme.Cream
import com.fivestar.app.ui.theme.DeepOlive
import com.fivestar.app.ui.theme.Muted
import com.fivestar.app.ui.theme.NeonLime
import java.util.Locale

@Composable
fun ProfileScreen(user: User, vm: ClientViewModel, onSubscription: () -> Unit, onLogout: () -> Unit) {
    var editing by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(72.dp).clip(CircleShape).background(NeonLime), contentAlignment = Alignment.Center) {
                Text(user.name.take(1).uppercase(), style = MaterialTheme.typography.headlineLarge, color = DeepOlive)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(user.name, style = MaterialTheme.typography.titleLarge)
                Text(user.email, color = Muted, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                PlanBadge(user.planEnum)
            }
            IconButton({ editing = true }) { Icon(Icons.Outlined.Edit, "Izmeni", tint = Cream) }
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric("Težina", "${user.weightKg} kg", Modifier.weight(1f))
            Metric("Visina", "${user.heightCm.toInt()} cm", Modifier.weight(1f))
            Metric("BMI", String.format(Locale.US, "%.1f", user.bmi), Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Info("Cilj", user.goalText)
            Info("Godine", "${user.age}")
            Info("Pol", user.genderEnum.label)
            Info("Trener", user.trainerName ?: "Još nije dodeljen")
            Info("Cilj koraka", "${user.stepGoal} dnevno")
            Info("Cilj vode", "${user.waterGoalMl} ml dnevno")
        }
        if (user.trainerId != null) {
            SectionTitle("Ocena trenera", Modifier.padding(top = 12.dp))
            com.fivestar.app.ui.rating.ClientTrainerRatingSection(user)
        }
        SectionTitle("Pretplata", Modifier.padding(top = 12.dp))
        GlassCard(Modifier.fillMaxWidth(), highlighted = true, onClick = onSubscription) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Trenutni paket: ${user.planEnum.label}", style = MaterialTheme.typography.titleMedium)
                    Text("Promeni ili nadogradi paket", color = Muted)
                }
                Text("→", color = NeonLime, style = MaterialTheme.typography.titleLarge)
            }
        }
        Spacer(Modifier.height(20.dp))
        GhostButton("Odjavi se", onLogout, Modifier.fillMaxWidth(), icon = Icons.AutoMirrored.Outlined.Logout)
        Spacer(Modifier.height(28.dp))
    }

    if (editing) EditProfileDialog(user, onDismiss = { editing = false }) { name, w, h, s, wa ->
        vm.updateProfile(name, w, h, s, wa); editing = false
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier) {
    GlassCard(modifier) {
        Text(label, color = Muted, style = MaterialTheme.typography.labelMedium)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Info(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, color = Muted, modifier = Modifier.weight(1f))
        Text(value)
    }
}

@Composable
private fun EditProfileDialog(user: User, onDismiss: () -> Unit, onSave: (String, Double, Double, Int, Int) -> Unit) {
    var name by remember { mutableStateOf(user.name) }
    var weight by remember { mutableStateOf(user.weightKg.toString()) }
    var height by remember { mutableStateOf(user.heightCm.toString()) }
    var steps by remember { mutableStateOf(user.stepGoal.toString()) }
    var water by remember { mutableStateOf(user.waterGoalMl.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepOlive,
        title = { Text("Izmeni profil") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FsTextField(name, { name = it }, "Ime i prezime")
                FsTextField(weight, { weight = it }, "Težina (kg)", keyboardType = KeyboardType.Decimal)
                FsTextField(height, { height = it }, "Visina (cm)", keyboardType = KeyboardType.Decimal)
                FsTextField(steps, { steps = it.filter(Char::isDigit) }, "Dnevni cilj koraka", keyboardType = KeyboardType.Number)
                FsTextField(water, { water = it.filter(Char::isDigit) }, "Dnevni cilj vode (ml)", keyboardType = KeyboardType.Number)
            }
        },
        confirmButton = {
            PrimaryButton("Sačuvaj", {
                onSave(
                    name.ifBlank { user.name },
                    weight.toDoubleOrNull() ?: user.weightKg,
                    height.toDoubleOrNull() ?: user.heightCm,
                    steps.toIntOrNull()?.coerceIn(1000, 50000) ?: user.stepGoal,
                    water.toIntOrNull()?.coerceIn(500, 6000) ?: user.waterGoalMl,
                )
            })
        },
        dismissButton = { TextButton(onDismiss) { Text("Otkaži", color = Muted) } },
    )
}
