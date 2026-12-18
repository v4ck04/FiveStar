package com.fivestar.app.data.repository.firebase

import com.fivestar.app.data.repository.ChatRepository

import com.fivestar.app.data.model.Chat
import com.fivestar.app.data.model.ChatMessage
import com.fivestar.app.data.model.User
import com.fivestar.app.data.model.UserRole
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Čet između klijenta i njegovog personalnog trenera (poruke stižu u realnom vremenu). */
class FirebaseChatRepository(private val db: FirebaseFirestore) : ChatRepository {

    companion object {
        const val CHATS = "chats"
        private const val MAX_MESSAGES = 300L
    }

    private fun chatRef(clientId: String) = db.collection(CHATS).document(clientId)

    override fun observeMessages(clientId: String): Flow<List<ChatMessage>> = callbackFlow {
        val reg = chatRef(clientId).collection("messages")
            .orderBy("createdAt", Query.Direction.DESCENDING).limit(MAX_MESSAGES)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err); return@addSnapshotListener
                }
                // Najnovije prvo – odgovara LazyColumn-u sa reverseLayout = true
                trySend(snap?.documents.orEmpty().mapNotNull { d -> d.toObject(ChatMessage::class.java)?.copy(id = d.id) })
            }
        awaitClose { reg.remove() }
    }

    override fun observeChat(clientId: String): Flow<Chat?> = callbackFlow {
        val reg = chatRef(clientId).addSnapshotListener { snap, _ ->
            trySend(snap?.toObject(Chat::class.java))
        }
        awaitClose { reg.remove() }
    }

    /** Svi razgovori jednog trenera – za oznaku nepročitanih poruka u listi klijenata. */
    override fun observeChatsOfTrainer(trainerId: String): Flow<List<Chat>> = callbackFlow {
        val reg = db.collection(CHATS).whereEqualTo("trainerId", trainerId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err); return@addSnapshotListener
                }
                trySend(snap?.toObjects(Chat::class.java).orEmpty())
            }
        awaitClose { reg.remove() }
    }

    /**
     * Poruka i "poslednja poruka" u zaglavlju razgovora upisuju se zajedno (batch),
     * pa lista razgovora nikad ne zaostaje za samim porukama.
     */
    override suspend fun send(clientId: String, clientName: String, trainerId: String, sender: User, text: String) {
        val now = System.currentTimeMillis()
        val msgRef = chatRef(clientId).collection("messages").document()
        val readField = if (sender.roleEnum == UserRole.TRAINER) "readByTrainerAt" else "readByClientAt"
        db.batch()
            .set(msgRef, ChatMessage(senderId = sender.uid, senderName = sender.name, text = text.trim(), createdAt = now))
            .set(
                chatRef(clientId),
                mapOf(
                    "clientId" to clientId, "clientName" to clientName, "trainerId" to trainerId,
                    "lastMessage" to text.trim().take(120), "lastSenderId" to sender.uid, "lastAt" to now,
                    readField to now,
                ),
                SetOptions.merge(),
            )
            .commit().await()
    }

    override suspend fun markRead(clientId: String, trainerId: String, reader: User) {
        val field = if (reader.roleEnum == UserRole.TRAINER) "readByTrainerAt" else "readByClientAt"
        chatRef(clientId).set(
            mapOf("clientId" to clientId, "trainerId" to trainerId, field to System.currentTimeMillis()),
            SetOptions.merge(),
        ).await()
    }
}
