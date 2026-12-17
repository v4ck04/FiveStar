package com.fivestar.app.data.model

/** Jedna poruka – `chats/{clientId}/messages/{id}`. */
data class ChatMessage(
    val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val createdAt: Long = 0L,
)

/**
 * Razgovor klijenta i njegovog trenera – `chats/{clientId}`.
 * Svaki klijent ima tačno jedan razgovor (sa trenerom koji ga vodi),
 * pa je ID dokumenta isti kao ID klijenta.
 */
data class Chat(
    val clientId: String = "",
    val clientName: String = "",
    val trainerId: String = "",
    val lastMessage: String = "",
    val lastSenderId: String = "",
    val lastAt: Long = 0L,
    val readByClientAt: Long = 0L,
    val readByTrainerAt: Long = 0L,
) {
    /** Da li korisnik [uid] ima nepročitanu poruku. */
    fun isUnreadFor(uid: String): Boolean {
        if (lastAt == 0L || lastSenderId == uid) return false
        val readAt = if (uid == clientId) readByClientAt else readByTrainerAt
        return lastAt > readAt
    }
}
