package com.fivestar.app.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.fivestar.app.AppContainer
import com.fivestar.app.data.model.ChatMessage
import com.fivestar.app.data.model.User
import com.fivestar.app.ui.common.appViewModel
import com.fivestar.app.ui.common.toUserMessage
import com.fivestar.app.ui.components.EmptyState
import com.fivestar.app.ui.components.FsTextField
import com.fivestar.app.ui.components.glass
import com.fivestar.app.ui.theme.Danger
import com.fivestar.app.ui.theme.DeepOlive
import com.fivestar.app.ui.theme.Muted
import com.fivestar.app.ui.theme.NeonLime
import com.fivestar.app.ui.theme.Night
import com.fivestar.app.ui.theme.Olive
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class ChatViewModel(
    private val c: AppContainer,
    private val me: User,
    private val clientId: String,
    private val clientName: String,
    private val trainerId: String,
) : ViewModel() {
    var error by mutableStateOf<String?>(null)
    var sending by mutableStateOf(false); private set

    val messages: StateFlow<List<ChatMessage>> = c.chatRepository.observeMessages(clientId)
        .catch { error = it.toUserMessage() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun send(text: String, onSent: () -> Unit) {
        if (text.isBlank() || sending) return
        viewModelScope.launch {
            sending = true
            try {
                c.chatRepository.send(clientId, clientName, trainerId, me, text)
                onSent()
            } catch (e: Exception) {
                error = e.toUserMessage()
            } finally {
                sending = false
            }
        }
    }

    /** Pozva se kad se ekran otvori i kad stigne nova poruka – gasi oznaku "nepročitano". */
    fun markRead() = viewModelScope.launch {
        runCatching { c.chatRepository.markRead(clientId, trainerId, me) }
    }
}

/**
 * Ekran četa. Isti ekran koriste i klijent i trener:
 * [me] je prijavljeni korisnik, [otherName] ime sagovornika.
 */
@Composable
fun ChatScreen(
    me: User,
    clientId: String,
    clientName: String,
    trainerId: String,
    otherName: String,
    onBack: () -> Unit,
) {
    val vm = appViewModel(key = "chat_$clientId") { ChatViewModel(it, me, clientId, clientName, trainerId) }
    val messages by vm.messages.collectAsStateWithLifecycle()
    var text by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(messages.firstOrNull()?.id) { vm.markRead() }

    ChatContent(
        meId = me.uid, isClient = me.uid == clientId, otherName = otherName, messages = messages,
        text = text, onTextChange = { text = it.take(1000) }, onSend = { vm.send(text) { text = "" } },
        sending = vm.sending, error = vm.error, onBack = onBack,
    )
}

/** Sam izgled četa (bez Firebase-a) – lako se testira i prikazuje u pregledu. */
@Composable
fun ChatContent(
    meId: String,
    isClient: Boolean,
    otherName: String,
    messages: List<ChatMessage>,
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    sending: Boolean,
    error: String?,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Night).imePadding()) {
        // Zaglavlje
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Nazad") }
            Box(Modifier.size(40.dp).clip(CircleShape).background(Olive), contentAlignment = Alignment.Center) {
                Text(otherName.take(1).uppercase(), style = MaterialTheme.typography.titleMedium)
            }
            Column(Modifier.padding(start = 12.dp)) {
                Text(otherName, style = MaterialTheme.typography.titleMedium)
                Text(if (isClient) "Tvoj personalni trener" else "Klijent", color = Muted, style = MaterialTheme.typography.labelMedium)
            }
        }

        // Poruke (najnovija je na dnu – reverseLayout)
        if (messages.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                EmptyState(
                    Icons.Outlined.ChatBubbleOutline, "Započni razgovor",
                    if (isClient) "Pitaj trenera bilo šta o treningu ili ishrani." else "Pošalji klijentu poruku podrške.",
                )
            }
        } else {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                reverseLayout = true,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(messages.size, key = { messages[it].id }) { i ->
                    val m = messages[i]
                    val older = messages.getOrNull(i + 1)
                    Bubble(m, mine = m.senderId == meId)
                    if (older == null || day(older.createdAt) != day(m.createdAt)) DayHeader(m.createdAt)
                }
            }
        }

        error?.let { Text(it, color = Danger, modifier = Modifier.padding(horizontal = 16.dp)) }

        // Unos poruke
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FsTextField(text, onTextChange, "Poruka…", Modifier.weight(1f), singleLine = false)
            IconButton(
                onClick = onSend,
                enabled = text.isNotBlank() && !sending,
                modifier = Modifier.padding(start = 8.dp).size(52.dp),
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = NeonLime, contentColor = DeepOlive,
                    disabledContainerColor = Olive.copy(alpha = 0.5f), disabledContentColor = Muted,
                ),
            ) { Icon(Icons.AutoMirrored.Filled.Send, "Pošalji") }
        }
    }
}

@Composable
private fun Bubble(m: ChatMessage, mine: Boolean) {
    val shape = RoundedCornerShape(20.dp, 20.dp, if (mine) 4.dp else 20.dp, if (mine) 20.dp else 4.dp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
        Column(
            Modifier.widthIn(max = 290.dp)
                .then(if (mine) Modifier.clip(shape).background(NeonLime) else Modifier.glass(shape))
                .padding(horizontal = 14.dp, vertical = 9.dp),
        ) {
            Text(m.text, color = if (mine) DeepOlive else MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.size(2.dp))
            Text(
                time(m.createdAt), style = MaterialTheme.typography.labelMedium,
                color = if (mine) DeepOlive.copy(alpha = 0.6f) else Muted,
                modifier = Modifier.align(Alignment.End),
            )
        }
    }
}

@Composable
private fun DayHeader(millis: Long) {
    val d = day(millis)
    val label = when (d) {
        LocalDate.now() -> "Danas"
        LocalDate.now().minusDays(1) -> "Juče"
        else -> d.format(DateTimeFormatter.ofPattern("d.M.yyyy."))
    }
    Text(
        label, Modifier.fillMaxWidth().padding(vertical = 8.dp), color = Muted,
        style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
    )
}

private fun day(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
private fun time(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))

