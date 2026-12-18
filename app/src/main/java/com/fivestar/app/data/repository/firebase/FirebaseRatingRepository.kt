package com.fivestar.app.data.repository.firebase

import com.fivestar.app.data.model.Rating
import com.fivestar.app.data.repository.RatingRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Ocene trenera – `ratings/{clientId}` (jedna ocena po klijentu, može da se izmeni). */
class FirebaseRatingRepository(private val db: FirebaseFirestore) : RatingRepository {

    companion object {
        const val RATINGS = "ratings"
    }

    override fun observeRatingsOf(trainerId: String): Flow<List<Rating>> = callbackFlow {
        val reg = db.collection(RATINGS).whereEqualTo("trainerId", trainerId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err); return@addSnapshotListener
                }
                trySend(snap?.toObjects(Rating::class.java).orEmpty().sortedByDescending { it.createdAt })
            }
        awaitClose { reg.remove() }
    }

    override fun observeMyRating(clientId: String): Flow<Rating?> = callbackFlow {
        val reg = db.collection(RATINGS).document(clientId).addSnapshotListener { snap, _ ->
            trySend(snap?.toObject(Rating::class.java))
        }
        awaitClose { reg.remove() }
    }

    override suspend fun rate(rating: Rating) {
        db.collection(RATINGS).document(rating.clientId)
            .set(rating.copy(comment = rating.comment.trim().take(300), createdAt = System.currentTimeMillis()))
            .await()
    }
}
