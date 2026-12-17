package com.fivestar.app.ui.client

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fivestar.app.R
import com.fivestar.app.data.model.SubscriptionPlan
import com.fivestar.app.data.model.User
import com.fivestar.app.ui.components.PhotoBackground
import com.fivestar.app.ui.components.PrimaryButton
import com.fivestar.app.ui.onboarding.PlanOption
import com.fivestar.app.ui.theme.DeepOlive
import com.fivestar.app.ui.theme.Muted

/**
 * Izbor pretplate. Plaćanje je u ovoj verziji SIMULIRANO (potvrda u dijalogu);
 * za objavu na Play prodavnici potrebno je integrisati Google Play Billing.
 */
@Composable
fun SubscriptionScreen(user: User, vm: ClientViewModel, onBack: () -> Unit) {
    var selected by remember { mutableStateOf(user.planEnum) }
    var confirm by remember { mutableStateOf(false) }

    PhotoBackground(R.drawable.bg_ems_training) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(20.dp),
        ) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Nazad") }
            Spacer(Modifier.height(80.dp))
            Text("Izaberi svoj paket", style = MaterialTheme.typography.headlineLarge)
            Text("Otkaži bilo kada.", color = Muted)
            Spacer(Modifier.height(18.dp))
            SubscriptionPlan.entries.forEach { p ->
                PlanOption(p, selected == p) { selected = p }
                Spacer(Modifier.height(10.dp))
            }
            Spacer(Modifier.height(10.dp))
            PrimaryButton(
                if (selected == user.planEnum) "Trenutni paket" else "Nastavi sa ${selected.label}",
                { confirm = true }, Modifier.fillMaxWidth(),
                enabled = selected != user.planEnum, loading = vm.saving,
            )
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            containerColor = DeepOlive,
            title = { Text("Potvrda pretplate") },
            text = {
                Text(
                    if (selected.priceRsd == 0) "Prelazak na besplatan paket. Gubiš pristup planovima trenera."
                    else "Paket ${selected.label} – ${selected.priceRsd} RSD mesečno.\n\n(Demo verzija: plaćanje je simulirano.)",
                )
            },
            confirmButton = {
                TextButton({
                    confirm = false
                    vm.changePlan(user, selected, onBack)
                }) { Text("Potvrdi") }
            },
            dismissButton = { TextButton({ confirm = false }) { Text("Otkaži", color = Muted) } },
        )
    }
}
