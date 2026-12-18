package com.fivestar.app.data.repository.firebase

import com.fivestar.app.data.repository.AuthRepository

import com.fivestar.app.data.model.User
import com.fivestar.app.data.model.UserRole
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Registracija, prijava i odjava preko Firebase Authentication. */
class FirebaseAuthRepository(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
) : AuthRepository {
    override val currentUserId: String? get() = auth.currentUser?.uid

    /** Emituje uid prijavljenog korisnika ili null kada niko nije prijavljen. */
    override fun authState(): Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override suspend fun login(email: String, password: String) {
        auth.signInWithEmailAndPassword(email.trim(), password).await()
    }

    override suspend fun register(name: String, email: String, password: String, asTrainer: Boolean, bio: String) {
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val fbUser = result.user ?: error("Registracija nije uspela")
        fbUser.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name).build()).await()
        val user = User(
            uid = fbUser.uid,
            name = name.trim(),
            email = email.trim(),
            role = if (asTrainer) UserRole.TRAINER.name else UserRole.CLIENT.name,
            trainerApproved = false,
            trainerBio = bio,
            // Trener ne prolazi kroz upitnik o težini/visini
            onboardingDone = asTrainer,
            createdAt = System.currentTimeMillis(),
        )
        db.collection(FirebaseUserRepository.USERS).document(fbUser.uid).set(user).await()
    }

    override suspend fun resetPassword(email: String) {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    override fun logout() = auth.signOut()
}
