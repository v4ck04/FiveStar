package com.fivestar.app.ui.trainer

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fivestar.app.R
import com.fivestar.app.data.model.ClientRequest
import com.fivestar.app.data.model.Gender
import com.fivestar.app.data.model.SubscriptionPlan
import com.fivestar.app.data.model.User
import com.fivestar.app.ui.components.EmptyState
import com.fivestar.app.ui.components.FsTextField
import com.fivestar.app.ui.components.GhostButton
import com.fivestar.app.ui.components.GlassCard
import com.fivestar.app.ui.components.PlanBadge
import com.fivestar.app.ui.components.PrimaryButton
import com.fivestar.app.ui.components.SectionTitle
import com.fivestar.app.ui.theme.Cream
import com.fivestar.app.ui.theme.Muted
import com.fivestar.app.ui.theme.NeonLime
import com.fivestar.app.ui.theme.Olive
import java.util.Locale

@Composable
fun RequestsScreen(trainer: User, vm: TrainerViewModel) {
    val requests by vm.openRequests.collectAsStateWithLifecycle()
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
        item {
            Spacer(Modifier.height(12.dp))
            Text("Zdravo, ${trainer.name.substringBefore(' ')}", color = Muted)
            Text("Novi klijenti", style = MaterialTheme.typography.headlineLarge)
            Text("Prvi trener koji prihvati zahtev dobija klijenta.", color = Muted)
            Spacer(Modifier.height(16.dp))
            if (requests.isEmpty()) EmptyState(Icons.Outlined.Inbox, "Nema novih zahteva", "Ovde će se pojaviti klijenti koji traže trenera.")
        }
        items(requests, key = { it.clientId }) { r -> RequestCard(r) { vm.accept(r) } }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun RequestCard(r: ClientRequest, onAccept: () -> Unit) {
    val plan = runCatching { SubscriptionPlan.valueOf(r.plan) }.getOrDefault(SubscriptionPlan.PRO)
    GlassCard(Modifier.fillMaxWidth().padding(bottom = 12.dp), highlighted = plan == SubscriptionPlan.PREMIUM) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(r.clientName)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(r.clientName, style = MaterialTheme.typography.titleMedium)
                Text("Cilj: ${r.goalText}", color = NeonLime, style = MaterialTheme.typography.bodyMedium)
            }
            PlanBadge(plan)
        }
        Spacer(Modifier.height(12.dp))
        val gender = runCatching { Gender.valueOf(r.gender).label }.getOrDefault("")
        val bmi = if (r.heightCm > 0) r.weightKg / ((r.heightCm / 100) * (r.heightCm / 100)) else 0.0
        Text(
            "${r.weightKg} kg • ${r.heightCm.toInt()} cm • ${r.age} god. • $gender • BMI ${String.format(Locale.US, "%.1f", bmi)}",
            color = Muted, style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(12.dp))
        PrimaryButton("Prihvati klijenta", onAccept, Modifier.fillMaxWidth())
    }
}

@Composable
fun ClientsScreen(vm: TrainerViewModel, onOpen: (String) -> Unit) {
    val clients by vm.clients.collectAsStateWithLifecycle()
    val chats by vm.chats.collectAsStateWithLifecycle()
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
        item {
            Spacer(Modifier.height(12.dp))
            Text("Moji klijenti", style = MaterialTheme.typography.headlineLarge)
            val unreadCount = clients.count { chats[it.uid]?.isUnreadFor(it.trainerId.orEmpty()) == true }
            Text("${clients.size} aktivnih" + if (unreadCount > 0) " • $unreadCount nepročitanih poruka" else "", color = Muted)
            Spacer(Modifier.height(16.dp))
            if (clients.isEmpty()) EmptyState(Icons.Outlined.Groups, "Još nemaš klijenata", "Prihvati zahtev u kartici Zahtevi.")
        }
        items(clients, key = { it.uid }) { c ->
            val chat = chats[c.uid]
            val unread = chat?.isUnreadFor(c.trainerId.orEmpty()) == true
            GlassCard(Modifier.fillMaxWidth().padding(bottom = 10.dp), highlighted = unread, onClick = { onOpen(c.uid) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(c.name)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.name, style = MaterialTheme.typography.titleMedium)
                        Text("${c.goalText} • ${c.weightKg} kg", color = Muted, style = MaterialTheme.typography.bodyMedium)
                        if (unread) Text("💬 ${chat?.lastMessage}", color = NeonLime, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                    }
                    PlanBadge(c.planEnum)
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
fun TrainerProfileScreen(trainer: User, vm: TrainerViewModel, onLogout: () -> Unit) {
    var bio by remember { mutableStateOf(trainer.trainerBio) }
    val clients by vm.clients.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().height(260.dp)) {
            androidx.compose.foundation.Image(
                androidx.compose.ui.res.painterResource(R.drawable.bg_boxing_trainer), null,
                Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            )
            Box(
                Modifier.fillMaxSize().background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(androidx.compose.ui.graphics.Color.Transparent, com.fivestar.app.ui.theme.Night),
                    ),
                ),
            )
            Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
                Text("Personalni trener", color = NeonLime)
                Text(trainer.name, style = MaterialTheme.typography.headlineLarge)
                Text(trainer.email, color = Muted)
            }
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("Klijenata", color = Muted)
                Text("${clients.size}", style = MaterialTheme.typography.displayMedium, color = NeonLime, fontWeight = FontWeight.Bold)
                Text(
                    "PREMIUM: ${clients.count { it.planEnum == SubscriptionPlan.PREMIUM }} • PRO: ${clients.count { it.planEnum == SubscriptionPlan.PRO }}",
                    color = Muted,
                )
            }
            SectionTitle("Ocene klijenata", Modifier.padding(top = 12.dp))
            com.fivestar.app.ui.rating.TrainerReviewsSection(trainer.uid)
            Spacer(Modifier.height(12.dp))
            FsTextField(bio, { bio = it }, "O meni / sertifikati", singleLine = false, minLines = 3)
            Spacer(Modifier.height(10.dp))
            PrimaryButton("Sačuvaj", { vm.updateBio(bio) }, Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            GhostButton("Odjavi se", onLogout, Modifier.fillMaxWidth(), icon = Icons.AutoMirrored.Outlined.Logout)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun Avatar(name: String, size: Int = 46) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(Olive), contentAlignment = Alignment.Center) {
        Text(name.take(1).uppercase(), style = MaterialTheme.typography.titleLarge, color = Cream)
    }
}

