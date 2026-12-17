package com.fivestar.app.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fivestar.app.data.model.Gender
import com.fivestar.app.data.model.Goal
import com.fivestar.app.data.model.SubscriptionPlan
import com.fivestar.app.data.model.User
import com.fivestar.app.ui.client.ClientViewModel
import com.fivestar.app.ui.components.FsTextField
import com.fivestar.app.ui.components.PlanBadge
import com.fivestar.app.ui.components.PrimaryButton
import com.fivestar.app.ui.components.SelectPill
import com.fivestar.app.ui.theme.Danger
import com.fivestar.app.ui.theme.GlassBorder
import com.fivestar.app.ui.theme.Lime
import com.fivestar.app.ui.theme.Muted
import com.fivestar.app.ui.theme.NeonLime

/**
 * Pop-up koji iskače posle prve prijave klijenta (3 koraka):
 * 1) težina, visina, godine, pol  2) cilj korišćenja  3) izbor pretplate.
 * Ne može se zatvoriti dok se ne popuni – podaci su potrebni treneru.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingDialog(user: User, vm: ClientViewModel) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var weight by rememberSaveable { mutableStateOf("") }
    var height by rememberSaveable { mutableStateOf("") }
    var age by rememberSaveable { mutableStateOf("") }
    var gender by rememberSaveable { mutableStateOf(Gender.MALE) }
    var goal by rememberSaveable { mutableStateOf<Goal?>(null) }
    var goalCustom by rememberSaveable { mutableStateOf("") }
    var plan by rememberSaveable { mutableStateOf(SubscriptionPlan.PRO) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false),
    ) {
        Column(
            Modifier.padding(16.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp))
                .background(Color(0xF0121808))
                .border(1.dp, GlassBorder, RoundedCornerShape(28.dp))
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
        ) {
            LinearProgressIndicator(
                progress = { (step + 1) / 3f },
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)),
                color = NeonLime, trackColor = Color.White.copy(alpha = 0.1f),
            )
            Spacer(Modifier.height(18.dp))
            when (step) {
                0 -> {
                    Text("Zdravo, ${user.name.substringBefore(' ')}! 👋", style = MaterialTheme.typography.headlineMedium)
                    Text("Unesi svoje mere kako bi trener napravio plan baš za tebe.", color = Muted)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FsTextField(weight, { weight = it.filter { c -> c.isDigit() || c == '.' } }, "Težina (kg)", Modifier.weight(1f), KeyboardType.Decimal)
                        FsTextField(height, { height = it.filter { c -> c.isDigit() || c == '.' } }, "Visina (cm)", Modifier.weight(1f), KeyboardType.Decimal)
                    }
                    Spacer(Modifier.height(10.dp))
                    FsTextField(age, { age = it.filter(Char::isDigit).take(3) }, "Godine", keyboardType = KeyboardType.Number)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Gender.entries.forEach { g -> SelectPill(g.label, gender == g, { gender = g }) }
                    }
                }
                1 -> {
                    Text("Šta ti je cilj?", style = MaterialTheme.typography.headlineMedium)
                    Text("Izaberi zašto koristiš FiveStar.", color = Muted)
                    Spacer(Modifier.height(16.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Goal.entries.forEach { g -> SelectPill(g.label, goal == g, { goal = g }) }
                    }
                    if (goal == Goal.OTHER) {
                        Spacer(Modifier.height(12.dp))
                        FsTextField(goalCustom, { goalCustom = it }, "Upiši svoj cilj", singleLine = false, minLines = 2)
                    }
                }
                else -> {
                    Text("Izaberi paket", style = MaterialTheme.typography.headlineMedium)
                    Text("Uz PRO ili PREMIUM tvoji podaci se šalju personalnim trenerima.", color = Muted)
                    Spacer(Modifier.height(14.dp))
                    SubscriptionPlan.entries.forEach { p ->
                        PlanOption(p, plan == p) { plan = p }
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
            error?.let { Spacer(Modifier.height(10.dp)); Text(it, color = Danger) }
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (step > 0) TextButton({ step--; error = null }) { Text("Nazad", color = Muted) }
                Spacer(Modifier.weight(1f))
                PrimaryButton(
                    if (step < 2) "Dalje" else "Završi",
                    onClick = {
                        error = null
                        when (step) {
                            0 -> {
                                val w = weight.toDoubleOrNull(); val h = height.toDoubleOrNull(); val a = age.toIntOrNull()
                                error = when {
                                    w == null || w !in 30.0..300.0 -> "Unesi ispravnu težinu (30–300 kg)."
                                    h == null || h !in 100.0..250.0 -> "Unesi ispravnu visinu (100–250 cm)."
                                    a == null || a !in 12..100 -> "Unesi ispravne godine."
                                    else -> null
                                }
                                if (error == null) step = 1
                            }
                            1 -> when {
                                goal == null -> error = "Izaberi cilj."
                                goal == Goal.OTHER && goalCustom.isBlank() -> error = "Upiši svoj cilj."
                                else -> step = 2
                            }
                            else -> vm.completeOnboarding(
                                user, weight.toDouble(), height.toDouble(), age.toInt(), gender,
                                goal!!, goalCustom, plan,
                            )
                        }
                    },
                    loading = vm.saving,
                )
            }
        }
    }
}

@Composable
fun PlanOption(plan: SubscriptionPlan, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .border(if (selected) 2.dp else 1.dp, if (selected) NeonLime else GlassBorder, RoundedCornerShape(20.dp))
            .background(if (selected) Lime.copy(alpha = 0.08f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlanBadge(plan)
            Spacer(Modifier.weight(1f))
            Text(
                if (plan.priceRsd == 0) "Besplatno" else "${plan.priceRsd} RSD / mes.",
                fontWeight = FontWeight.Bold, color = if (selected) NeonLime else MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(Modifier.height(8.dp))
        plan.features.forEach { Text("•  $it", color = Muted, style = MaterialTheme.typography.bodyMedium) }
    }
}
