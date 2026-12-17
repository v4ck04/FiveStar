package com.fivestar.app.ui.trainer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fivestar.app.AppContainer
import com.fivestar.app.data.model.ClientRequest
import com.fivestar.app.data.model.User
import com.fivestar.app.ui.common.toUserMessage
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TrainerViewModel(private val c: AppContainer, private val trainer: User) : ViewModel() {
    var message by mutableStateOf<String?>(null)

    val openRequests: StateFlow<List<ClientRequest>> = c.requestRepository.observeOpen()
        .catch { message = it.toUserMessage() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val clients: StateFlow<List<User>> = c.userRepository.observeClientsOf(trainer.uid)
        .catch { message = it.toUserMessage() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Razgovori sa klijentima (ključ: clientId) – za oznaku nepročitanih poruka. */
    val chats: StateFlow<Map<String, com.fivestar.app.data.model.Chat>> = c.chatRepository.observeChatsOfTrainer(trainer.uid)
        .map { list -> list.associateBy { it.clientId } }
        .catch { }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Prvi trener koji prihvati – dobija klijenta. */
    fun accept(request: ClientRequest) = viewModelScope.launch {
        message = try {
            if (c.requestRepository.accept(request.clientId, trainer)) "Klijent ${request.clientName} je sada tvoj! 🎉"
            else "Nažalost, drugi trener je već preuzeo ovog klijenta."
        } catch (e: Exception) {
            e.toUserMessage()
        }
    }

    fun updateBio(bio: String) = viewModelScope.launch {
        runCatching { c.userRepository.update(trainer.uid, mapOf("trainerBio" to bio)) }
    }
}
