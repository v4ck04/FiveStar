package com.fivestar.app.data.repository.firebase

import com.fivestar.app.data.repository.UserRepository

import com.fivestar.app.data.model.User
import com.fivestar.app.data.model.UserRole
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirebaseUserRepository(private val db: FirebaseFirestore) : UserRepository {

    companion object {
        const val USERS = "users"
    }

    private fun doc(uid: String) = db.collection(USERS).document(uid)

    /** Prati promene korisničkog dokumenta u realnom vremenu. */
    override fun observeUser(uid: String): Flow<User?> = callbackFlow {
        val reg = doc(uid).addSnapshotListener { snap, err ->
            if (err != null) {
                close(err); return@addSnapshotListener
            }
            trySend(snap?.toObject(User::class.java))
        }
        awaitClose { reg.remove() }
    }

    override suspend fun getUser(uid: String): User? = doc(uid).get().await().toObject(User::class.java)

    override suspend fun update(uid: String, fields: Map<String, Any?>) {
        doc(uid).set(fields, SetOptions.merge()).await()
    }

    /** Klijenti koje vodi određeni trener. */
    override fun observeClientsOf(trainerId: String): Flow<List<User>> = callbackFlow {
        val reg = db.collection(USERS).whereEqualTo("trainerId", trainerId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err); return@addSnapshotListener
                }
                trySend(snap?.toObjects(User::class.java).orEmpty().sortedBy { it.name })
            }
        awaitClose { reg.remove() }
    }

    /** Svi korisnici – samo za admin panel. */
    override fun observeAll(): Flow<List<User>> = callbackFlow {
        val reg = db.collection(USERS).addSnapshotListener { snap, err ->
            if (err != null) {
                close(err); return@addSnapshotListener
            }
            trySend(snap?.toObjects(User::class.java).orEmpty().sortedByDescending { it.createdAt })
        }
        awaitClose { reg.remove() }
    }

    override suspend fun setRole(uid: String, role: UserRole, approved: Boolean) =
        update(uid, mapOf("role" to role.name, "trainerApproved" to approved))

    override suspend fun setBlocked(uid: String, blocked: Boolean) = update(uid, mapOf("blocked" to blocked))
}
