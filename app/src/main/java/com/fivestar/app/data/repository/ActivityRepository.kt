package com.fivestar.app.data.repository

import com.fivestar.app.data.model.DailyActivity
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Dnevna aktivnost: koraci, voda, odrađen trening, pojedeni obroci. */
class ActivityRepository(private val db: FirebaseFirestore) {

    private fun col(uid: String) = db.collection(UserRepository.USERS).document(uid).collection("activity")

    fun observeDay(uid: String, date: String): Flow<DailyActivity> = callbackFlow {
        val reg = col(uid).document(date).addSnapshotListener { snap, err ->
            if (err != null) {
                close(err); return@addSnapshotListener
            }
            trySend(snap?.toObject(DailyActivity::class.java) ?: DailyActivity(date = date))
        }
        awaitClose { reg.remove() }
    }

    /** Poslednjih [limit] dana – za nedeljni grafikon, heatmapu i grafikon težine. */
    fun observeHistory(uid: String, limit: Long = 365): Flow<List<DailyActivity>> = callbackFlow {
        val reg = col(uid).orderBy("date", Query.Direction.DESCENDING).limit(limit)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err); return@addSnapshotListener
                }
                trySend(snap?.toObjects(DailyActivity::class.java).orEmpty())
            }
        awaitClose { reg.remove() }
    }

    private suspend fun merge(uid: String, date: String, fields: Map<String, Any>) {
        col(uid).document(date).set(fields + ("date" to date), SetOptions.merge()).await()
    }

    suspend fun setSteps(uid: String, date: String, steps: Int) = merge(uid, date, mapOf("steps" to steps))

    suspend fun addWater(uid: String, date: String, ml: Int) =
        merge(uid, date, mapOf("waterMl" to FieldValue.increment(ml.toLong())))

    suspend fun setWorkoutDone(uid: String, date: String, done: Boolean) =
        merge(uid, date, mapOf("workoutDone" to done))

    suspend fun setMealDone(uid: String, date: String, mealType: String, done: Boolean) =
        merge(
            uid, date,
            mapOf("mealsDone" to if (done) FieldValue.arrayUnion(mealType) else FieldValue.arrayRemove(mealType)),
        )

    suspend fun logWeight(uid: String, date: String, kg: Double) = merge(uid, date, mapOf("weightKg" to kg))
}
