package com.fivestar.app.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fivestar.app.AppContainer
import com.fivestar.app.FiveStarApp

/** Pomoćna funkcija: pravi ViewModel i prosleđuje mu AppContainer (repozitorijume). */
@Composable
inline fun <reified VM : ViewModel> appViewModel(
    key: String? = null,
    crossinline create: (AppContainer) -> VM,
): VM {
    val app = LocalContext.current.applicationContext as FiveStarApp
    return viewModel(key = key) { create(app.container) }
}

/** Prevodi Firebase greške na razumljive poruke na srpskom. */
fun Throwable.toUserMessage(): String {
    val msg = message.orEmpty()
    return when {
        "password is invalid" in msg || "INVALID_LOGIN_CREDENTIALS" in msg || "credential is incorrect" in msg ->
            "Pogrešan email ili lozinka."
        "no user record" in msg -> "Ne postoji nalog sa tim emailom."
        "email address is already in use" in msg -> "Nalog sa ovim emailom već postoji."
        "badly formatted" in msg -> "Email adresa nije ispravna."
        "at least 6 characters" in msg || "WEAK_PASSWORD" in msg -> "Lozinka mora imati najmanje 6 karaktera."
        "network error" in msg || "UNAVAILABLE" in msg -> "Nema internet konekcije."
        "PERMISSION_DENIED" in msg -> "Nemate dozvolu za ovu akciju."
        else -> msg.ifBlank { "Došlo je do greške." }
    }
}
