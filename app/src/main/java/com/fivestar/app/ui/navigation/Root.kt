package com.fivestar.app.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.fivestar.app.AppContainer
import com.fivestar.app.R
import com.fivestar.app.data.model.User
import com.fivestar.app.data.model.UserRole
import com.fivestar.app.ui.admin.AdminShell
import com.fivestar.app.ui.auth.AuthNavigation
import com.fivestar.app.ui.client.ClientShell
import com.fivestar.app.ui.common.appViewModel
import com.fivestar.app.ui.components.GhostButton
import com.fivestar.app.ui.components.LoadingBox
import com.fivestar.app.ui.components.PhotoBackground
import com.fivestar.app.ui.theme.Muted
import com.fivestar.app.ui.trainer.TrainerShell
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class LoggedIn(val user: User) : SessionState
    data class Error(val message: String) : SessionState
}

/**
 * Prati da li je korisnik prijavljen i učitava njegov dokument iz baze.
 * Na osnovu uloge (CLIENT / TRAINER / ADMIN) prikazuje se odgovarajući deo aplikacije.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SessionViewModel(private val c: AppContainer) : ViewModel() {
    val state: StateFlow<SessionState> = c.authRepository.authState()
        .flatMapLatest { uid ->
            if (uid == null) flowOf(SessionState.LoggedOut)
            else c.userRepository.observeUser(uid)
                .map { user -> if (user == null) SessionState.Loading else SessionState.LoggedIn(user) }
                .catch { emit(SessionState.Error(it.message ?: "Greška pri učitavanju profila")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SessionState.Loading)

    fun logout() = c.authRepository.logout()
}

@Composable
fun FiveStarRoot() {
    val session = appViewModel { SessionViewModel(it) }
    val state by session.state.collectAsStateWithLifecycle()

    when (val s = state) {
        SessionState.Loading -> LoadingBox()
        SessionState.LoggedOut -> AuthNavigation()
        is SessionState.Error -> InfoScreen("Ups!", s.message, onLogout = session::logout)
        is SessionState.LoggedIn -> {
            val user = s.user
            when {
                user.blocked -> InfoScreen(
                    "Nalog je blokiran",
                    "Vaš nalog je privremeno blokiran. Kontaktirajte administratora.",
                    onLogout = session::logout,
                )
                user.roleEnum == UserRole.ADMIN -> AdminShell(user, onLogout = session::logout)
                user.roleEnum == UserRole.TRAINER && !user.trainerApproved -> InfoScreen(
                    "Zahtev je poslat ⏳",
                    "Hvala na registraciji, ${user.name}! Administrator treba da odobri vaš trenerski nalog. " +
                        "Nakon odobrenja videćete zahteve klijenata.",
                    onLogout = session::logout,
                )
                user.roleEnum == UserRole.TRAINER -> TrainerShell(user, onLogout = session::logout)
                else -> ClientShell(user, onLogout = session::logout)
            }
        }
    }
}

@Composable
private fun InfoScreen(title: String, text: String, onLogout: () -> Unit) {
    PhotoBackground(R.drawable.bg_boxing_trainer) {
        Column(
            Modifier.fillMaxSize().padding(28.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Text(text, color = Muted, textAlign = TextAlign.Center)
            Spacer(Modifier.height(28.dp))
            GhostButton("Odjavi se", onLogout, Modifier.fillMaxWidth())
            Spacer(Modifier.height(24.dp))
        }
    }
}
