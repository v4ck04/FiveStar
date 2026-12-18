package com.fivestar.app.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.fivestar.app.AppContainer
import com.fivestar.app.R
import com.fivestar.app.data.model.UserRole
import com.fivestar.app.ui.common.appViewModel
import com.fivestar.app.ui.common.toUserMessage
import com.fivestar.app.ui.components.FsTextField
import com.fivestar.app.ui.components.GhostButton
import com.fivestar.app.ui.components.GlassCard
import com.fivestar.app.ui.components.PhotoBackground
import com.fivestar.app.ui.components.PrimaryButton
import com.fivestar.app.ui.theme.Danger
import com.fivestar.app.ui.theme.Lime
import com.fivestar.app.ui.theme.Muted
import com.fivestar.app.ui.theme.NeonLime
import kotlinx.coroutines.launch

class AuthViewModel(private val c: AppContainer) : ViewModel() {
    var loading by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    var info by mutableStateOf<String?>(null); private set

    private fun run(block: suspend () -> Unit) {
        error = null; info = null; loading = true
        viewModelScope.launch {
            try { block() } catch (e: Exception) { error = e.toUserMessage() } finally { loading = false }
        }
    }

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) { error = "Unesite email i lozinku."; return }
        run { c.authRepository.login(email, password) }
    }

    fun register(name: String, email: String, password: String, confirm: String, asTrainer: Boolean, bio: String) {
        when {
            name.isBlank() -> { error = "Unesite ime i prezime."; return }
            !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> { error = "Email adresa nije ispravna."; return }
            password.length < 6 -> { error = "Lozinka mora imati najmanje 6 karaktera."; return }
            password != confirm -> { error = "Lozinke se ne poklapaju."; return }
        }
        run { c.authRepository.register(name, email, password, asTrainer, bio) }
    }

    fun reset(email: String) {
        if (email.isBlank()) { error = "Unesite email da bismo poslali link."; return }
        run { c.authRepository.resetPassword(email); info = "Poslali smo link za promenu lozinke na $email." }
    }

    fun clear() { error = null; info = null }
}

/** Korisnik može da koristi aplikaciju samo ako se registruje ili prijavi. */
@Composable
fun AuthNavigation() {
    val nav = rememberNavController()
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as com.fivestar.app.FiveStarApp
    NavHost(nav, startDestination = "welcome") {
        composable("welcome") {
            WelcomeScreen(
                onLogin = { nav.navigate("login") },
                onRegister = { nav.navigate("register") },
                onDemo = app::enterDemo,
            )
        }
        composable("login") {
            LoginScreen(onBack = { nav.popBackStack() }, onRegister = {
                nav.navigate("register") { popUpTo("welcome") }
            })
        }
        composable("register") {
            RegisterScreen(onBack = { nav.popBackStack() }, onLogin = {
                nav.navigate("login") { popUpTo("welcome") }
            })
        }
    }
}

@Composable
fun WelcomeScreen(onLogin: () -> Unit, onRegister: () -> Unit, onDemo: (UserRole) -> Unit = {}) {
    var demoPicker by rememberSaveable { mutableStateOf(false) }
    PhotoBackground(R.drawable.bg_highfive_bw) {
        Column(
            Modifier.fillMaxSize().navigationBarsPadding().padding(24.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            com.fivestar.app.ui.components.FiveStarLogo(Modifier.size(72.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                buildAnnotatedString {
                    append("Tvoj fitnes\nput počinje\n")
                    withStyle(SpanStyle(color = NeonLime)) { append("ovde.") }
                },
                style = MaterialTheme.typography.displayMedium,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "Personalni trener, planovi treninga i ishrane – sve na jednom mestu.",
                color = Muted, style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(32.dp))
            PrimaryButton("Započni", onRegister, Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            GhostButton("Već imam nalog", onLogin, Modifier.fillMaxWidth())
            TextButton({ demoPicker = true }, Modifier.align(Alignment.CenterHorizontally)) {
                Text("▶  Pogledaj demo (bez interneta)", color = NeonLime)
            }
            Spacer(Modifier.height(4.dp))
        }
    }
    if (demoPicker) DemoRoleDialog(onDismiss = { demoPicker = false }, onPick = { demoPicker = false; onDemo(it) })
}

/** Izbor uloge za DEMO režim (izmišljeni podaci u memoriji, bez Firebase-a). */
@Composable
private fun DemoRoleDialog(onDismiss: () -> Unit, onPick: (UserRole) -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = com.fivestar.app.ui.theme.DeepOlive,
        title = { Text("Demo režim") },
        text = {
            Column {
                Text(
                    "Aplikacija radi sa izmišljenim podacima, bez interneta. Izmene se ne čuvaju. " +
                        "Za izlaz iz demo režima klikni \"Odjavi se\".",
                    color = Muted,
                )
                Spacer(Modifier.height(14.dp))
                listOf(
                    Triple(UserRole.CLIENT, "Klijent (PREMIUM)", "Marko – planovi, aktivnost, težina, čet"),
                    Triple(UserRole.TRAINER, "Trener", "Jelena – zahtevi, klijenti, planovi, ocene"),
                    Triple(UserRole.ADMIN, "Administrator", "Korisnici, odobravanje trenera, uloge"),
                ).forEach { (role, title, sub) ->
                    GlassCard(Modifier.fillMaxWidth().padding(vertical = 4.dp), onClick = { onPick(role) }) {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        Text(sub, color = Muted, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Otkaži", color = Muted) } },
    )
}

@Composable
private fun AuthScaffold(title: String, subtitle: String, image: Int, onBack: () -> Unit, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    PhotoBackground(image) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                .verticalScroll(rememberScrollState()).padding(20.dp),
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Nazad") }
            Spacer(Modifier.height(120.dp))
            Text(title, style = MaterialTheme.typography.headlineLarge)
            Text(subtitle, color = Muted)
            Spacer(Modifier.height(20.dp))
            GlassCard(Modifier.fillMaxWidth(), content = content)
        }
    }
}

@Composable
fun LoginScreen(onBack: () -> Unit, onRegister: () -> Unit) {
    val vm = appViewModel { AuthViewModel(it) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    AuthScaffold("Dobrodošao nazad", "Prijavi se da nastaviš sa treninzima.", R.drawable.bg_treadmill_highfive, onBack) {
        FsTextField(email, { email = it }, "Email", keyboardType = KeyboardType.Email, leadingIcon = Icons.Outlined.Email)
        Spacer(Modifier.height(12.dp))
        FsTextField(password, { password = it }, "Lozinka", keyboardType = KeyboardType.Password, password = true, leadingIcon = Icons.Outlined.Lock)
        TextButton(onClick = { vm.reset(email) }, modifier = Modifier.align(Alignment.End)) {
            Text("Zaboravljena lozinka?", color = Lime)
        }
        Messages(vm)
        PrimaryButton("Prijavi se", { vm.login(email, password) }, Modifier.fillMaxWidth(), loading = vm.loading)
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onRegister, modifier = Modifier.fillMaxWidth()) {
            Text("Nemaš nalog? ", color = Muted); Text("Registruj se", color = NeonLime)
        }
    }
}

@Composable
fun RegisterScreen(onBack: () -> Unit, onLogin: () -> Unit) {
    val vm = appViewModel { AuthViewModel(it) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var asTrainer by rememberSaveable { mutableStateOf(false) }
    var bio by rememberSaveable { mutableStateOf("") }

    AuthScaffold("Napravi nalog", "Registracija traje manje od minut.", R.drawable.bg_gym, onBack) {
        FsTextField(name, { name = it }, "Ime i prezime", leadingIcon = Icons.Outlined.Person)
        Spacer(Modifier.height(12.dp))
        FsTextField(email, { email = it }, "Email", keyboardType = KeyboardType.Email, leadingIcon = Icons.Outlined.Email)
        Spacer(Modifier.height(12.dp))
        FsTextField(password, { password = it }, "Lozinka (min. 6 karaktera)", keyboardType = KeyboardType.Password, password = true, leadingIcon = Icons.Outlined.Lock)
        Spacer(Modifier.height(12.dp))
        FsTextField(confirm, { confirm = it }, "Ponovi lozinku", keyboardType = KeyboardType.Password, password = true, leadingIcon = Icons.Outlined.Lock)
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Registrujem se kao trener", style = MaterialTheme.typography.titleMedium)
                Text("Nalog odobrava administrator", color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
            Switch(asTrainer, { asTrainer = it }, colors = SwitchDefaults.colors(checkedTrackColor = Lime))
        }
        if (asTrainer) {
            Spacer(Modifier.height(12.dp))
            FsTextField(bio, { bio = it }, "Kratka biografija / sertifikati", singleLine = false, minLines = 3)
        }
        Spacer(Modifier.height(14.dp))
        Messages(vm)
        PrimaryButton(
            "Registruj se", { vm.register(name, email, password, confirm, asTrainer, bio) },
            Modifier.fillMaxWidth(), loading = vm.loading,
        )
        TextButton(onClick = onLogin, modifier = Modifier.fillMaxWidth()) {
            Text("Već imaš nalog? ", color = Muted); Text("Prijavi se", color = NeonLime)
        }
    }
}

@Composable
private fun Messages(vm: AuthViewModel) {
    vm.error?.let {
        Text(it, color = Danger, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(10.dp))
    }
    vm.info?.let {
        Text(it, color = Lime, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(10.dp))
    }
}
