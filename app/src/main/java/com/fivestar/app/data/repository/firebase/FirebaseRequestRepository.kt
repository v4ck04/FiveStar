package com.fivestar.app.data.repository.firebase

import com.fivestar.app.data.repository.RequestRepository

import com.fivestar.app.data.model.ClientRequest
import com.fivestar.app.data.model.RequestStatus
import com.fivestar.app.data.model.User
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Zahtevi klijenata ka trenerima.
 * Ključni deo: [accept] koristi Firestore TRANSAKCIJU, pa i ako dva trenera
 * kliknu "Prihvati" u isto vreme, klijenta dobija samo onaj koji je bio prvi.
 */
class FirebaseRequestRepository(private val db: FirebaseFirestore) : RequestRepository {

    companion object {
        const val REQUESTS = "clientRequests"
    }

    override suspend fun createOrUpdate(user: User) {
        val request = ClientRequest(
            clientId = user.uid,
            clientName = user.name,
            weightKg = user.weightKg,
            heightCm = user.heightCm,
            age = user.age,
            gender = user.gender,
            goal = user.goal,
            goalCustom = user.goalCustom,
            plan = user.plan,
            status = if (user.trainerId == null) RequestStatus.OPEN.name else RequestStatus.ACCEPTED.name,
            trainerId = user.trainerId,
            createdAt = System.currentTimeMillis(),
        )
        db.collection(REQUESTS).document(user.uid).set(request).await()
    }

    override fun observeOpen(): Flow<List<ClientRequest>> = callbackFlow {
        val reg = db.collection(REQUESTS)
            .whereEqualTo("status", RequestStatus.OPEN.name)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err); return@addSnapshotListener
                }
                trySend(snap?.toObjects(ClientRequest::class.java).orEmpty().sortedBy { it.createdAt })
            }
        awaitClose { reg.remove() }
    }

    /** @return true ako je trener uspešno preuzeo klijenta, false ako ga je neko već uzeo. */
    override suspend fun accept(clientId: String, trainer: User): Boolean {
        val requestRef = db.collection(REQUESTS).document(clientId)
        val userRef = db.collection(FirebaseUserRepository.USERS).document(clientId)
        return db.runTransaction { tx ->
            val snap = tx.get(requestRef)
            if (snap.getString("status") != RequestStatus.OPEN.name) {
                false
            } else {
                tx.update(requestRef, mapOf("status" to RequestStatus.ACCEPTED.name, "trainerId" to trainer.uid))
                tx.update(userRef, mapOf("trainerId" to trainer.uid, "trainerName" to trainer.name))
                true
            }
        }.await()
    }
}
