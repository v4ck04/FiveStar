package com.fivestar.app.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.fivestar.app.AppContainer
import com.fivestar.app.data.model.ClientRequest
import com.fivestar.app.data.model.SubscriptionPlan
import com.fivestar.app.data.model.User
import com.fivestar.app.data.model.UserRole
import com.fivestar.app.ui.common.appViewModel
import com.fivestar.app.ui.common.toUserMessage
import com.fivestar.app.ui.components.GhostButton
import com.fivestar.app.ui.components.GlassCard
import com.fivestar.app.ui.components.PlanBadge
import com.fivestar.app.ui.components.SelectPill
import com.fivestar.app.ui.components.StatTile
import com.fivestar.app.ui.theme.Danger
import com.fivestar.app.ui.theme.DeepOlive
import com.fivestar.app.ui.theme.Muted
import com.fivestar.app.ui.theme.NeonLime
import com.fivestar.app.ui.theme.Night
import com.fivestar.app.ui.trainer.Avatar
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(private val c: AppContainer) : ViewModel() {
    var message by mutableStateOf<String?>(null)
    val users: StateFlow<List<User>> = c.userRepository.observeAll()
        .catch { message = it.toUserMessage() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val openRequests: StateFlow<List<ClientRequest>> = c.requestRepository.observeOpen()
        .catch { }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private fun act(text: String, block: suspend () -> Unit) = viewModelScope.launch {
        message = try { block(); text } catch (e: Exception) { e.toUserMessage() }
    }

    fun approveTrainer(u: User) = act("${u.name} je odobren kao trener.") { c.userRepository.setRole(u.uid, UserRole.TRAINER, true) }
    fun makeClient(u: User) = act("${u.name} je sada klijent.") { c.userRepository.setRole(u.uid, UserRole.CLIENT, false) }
    fun makeAdmin(u: User) = act("${u.name} je sada administrator.") { c.userRepository.setRole(u.uid, UserRole.ADMIN, true) }
    fun toggleBlock(u: User) = act(if (u.blocked) "Nalog odblokiran." else "Nalog blokiran.") { c.userRepository.setBlocked(u.uid, !u.blocked) }
}

private enum class Filter(val label: String) { ALL("Svi"), CLIENTS("Klijenti"), TRAINERS("Treneri"), PENDING("Na čekanju"), ADMINS("Admini") }

/** Admin panel: pregled svih korisnika, odobravanje trenera, uloge i blokiranje. */
@Composable
fun AdminShell(admin: User, onLogout: () -> Unit) {
    val vm = appViewModel { AdminViewModel(it) }
    val users by vm.users.collectAsStateWithLifecycle()
    val requests by vm.openRequests.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf(Filter.ALL) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(vm.message) { vm.message?.let { snackbar.showSnackbar(it); vm.message = null } }

    val filtered = users.filter {
        when (filter) {
            Filter.ALL -> true
            Filter.CLIENTS -> it.roleEnum == UserRole.CLIENT
            Filter.TRAINERS -> it.roleEnum == UserRole.TRAINER && it.trainerApproved
            Filter.PENDING -> it.roleEnum == UserRole.TRAINER && !it.trainerApproved
            Filter.ADMINS -> it.roleEnum == UserRole.ADMIN
        }
    }

    Scaffold(containerColor = Night, snackbarHost = { SnackbarHost(snackbar) }) { p ->
        LazyColumn(Modifier.fillMaxSize().padding(p).statusBarsPadding().padding(horizontal = 20.dp)) {
            item {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Admin panel", style = MaterialTheme.typography.headlineLarge)
                        Text(admin.email, color = Muted)
                    }
                    IconButton(onLogout) { Icon(Icons.AutoMirrored.Outlined.Logout, "Odjava") }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Korisnika", "${users.size}", "ukupno", Modifier.weight(1f))
                    StatTile("Trenera", "${users.count { it.roleEnum == UserRole.TRAINER && it.trainerApproved }}", "aktivnih", Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("PREMIUM", "${users.count { it.planEnum == SubscriptionPlan.PREMIUM }}", "PRO: ${users.count { it.planEnum == SubscriptionPlan.PRO }}", Modifier.weight(1f))
                    StatTile("Zahtevi", "${requests.size}", "bez trenera", Modifier.weight(1f))
                }
                val monthly = users.sumOf { it.planEnum.priceRsd }
                Spacer(Modifier.height(10.dp))
                GlassCard(Modifier.fillMaxWidth()) {
                    Text("Mesečni prihod (procena)", color = Muted)
                    Text("$monthly RSD", style = MaterialTheme.typography.headlineMedium, color = NeonLime)
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Filter.entries.forEach { f -> SelectPill(f.label, filter == f, { filter = f }) }
                }
                Spacer(Modifier.height(12.dp))
            }
            items(filtered, key = { it.uid }) { u -> UserRow(u, isSelf = u.uid == admin.uid, vm) }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun UserRow(u: User, isSelf: Boolean, vm: AdminViewModel) {
    var menu by remember { mutableStateOf(false) }
    GlassCard(Modifier.fillMaxWidth().padding(bottom = 10.dp), highlighted = u.roleEnum == UserRole.TRAINER && !u.trainerApproved) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(u.name)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(u.name + if (u.blocked) " (blokiran)" else "", style = MaterialTheme.typography.titleMedium, color = if (u.blocked) Danger else MaterialTheme.colorScheme.onSurface)
                Text(u.email, color = Muted, style = MaterialTheme.typography.bodyMedium)
                Text(
                    when (u.roleEnum) {
                        UserRole.CLIENT -> "Klijent" + (u.trainerName?.let { " • trener: $it" } ?: "")
                        UserRole.TRAINER -> if (u.trainerApproved) "Trener" else "Trener – čeka odobrenje"
                        UserRole.ADMIN -> "Administrator"
                    },
                    color = NeonLime, style = MaterialTheme.typography.labelMedium,
                )
            }
            if (u.roleEnum == UserRole.CLIENT) PlanBadge(u.planEnum)
            if (!isSelf) Box {
                IconButton({ menu = true }) { Icon(Icons.Outlined.MoreVert, "Akcije") }
                DropdownMenu(menu, { menu = false }, containerColor = DeepOlive) {
                    if (u.roleEnum != UserRole.TRAINER || !u.trainerApproved)
                        DropdownMenuItem({ Text("Odobri / postavi za trenera") }, { menu = false; vm.approveTrainer(u) })
                    if (u.roleEnum != UserRole.CLIENT) DropdownMenuItem({ Text("Postavi za klijenta") }, { menu = false; vm.makeClient(u) })
                    if (u.roleEnum != UserRole.ADMIN) DropdownMenuItem({ Text("Postavi za admina") }, { menu = false; vm.makeAdmin(u) })
                    DropdownMenuItem({ Text(if (u.blocked) "Odblokiraj" else "Blokiraj", color = Danger) }, { menu = false; vm.toggleBlock(u) })
                }
            }
        }
        if (u.roleEnum == UserRole.TRAINER && !u.trainerApproved) {
            if (u.trainerBio.isNotBlank()) Text(u.trainerBio, color = Muted, modifier = Modifier.padding(top = 8.dp))
            Spacer(Modifier.height(8.dp))
            GhostButton("Odobri trenera", { vm.approveTrainer(u) }, Modifier.fillMaxWidth())
        }
    }
}
