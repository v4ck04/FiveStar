package com.fivestar.app

import com.fivestar.app.data.model.Chat
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatTest {
    private val base = Chat(clientId = "klijent", trainerId = "trener", lastMessage = "Zdravo", lastAt = 1000)

    @Test
    fun message_from_trainer_is_unread_for_client() {
        val chat = base.copy(lastSenderId = "trener", readByClientAt = 500)
        assertTrue(chat.isUnreadFor("klijent"))
        assertFalse(chat.isUnreadFor("trener"))
    }

    @Test
    fun message_is_read_after_opening_chat() {
        val chat = base.copy(lastSenderId = "trener", readByClientAt = 2000)
        assertFalse(chat.isUnreadFor("klijent"))
    }

    @Test
    fun message_from_client_is_unread_for_trainer() {
        val chat = base.copy(lastSenderId = "klijent", readByTrainerAt = 0)
        assertTrue(chat.isUnreadFor("trener"))
        assertFalse(chat.isUnreadFor("klijent"))
    }

    @Test
    fun empty_chat_is_never_unread() {
        assertFalse(Chat(clientId = "klijent").isUnreadFor("klijent"))
    }
}
