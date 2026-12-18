package com.fivestar.app.data.repository.firebase

import com.fivestar.app.data.repository.PlanRepository

import com.fivestar.app.data.model.MealPlan
import com.fivestar.app.data.model.PlanType
import com.fivestar.app.data.model.WorkoutPlan
import com.fivestar.app.util.DateUtils
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Planovi treninga i ishrane koje trener šalje klijentu. */
class FirebasePlanRepository(private val db: FirebaseFirestore) : PlanRepository {

    companion object {
        const val WORKOUTS = "workoutPlans"
        const val MEALS = "mealPlans"
    }

    override fun observeWorkoutPlans(clientId: String): Flow<List<WorkoutPlan>> = callbackFlow {
        val reg = db.collection(WORKOUTS).whereEqualTo("clientId", clientId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err); return@addSnapshotListener
                }
                trySend(snap?.toObjects(WorkoutPlan::class.java).orEmpty().sortedByDescending { it.createdAt })
            }
        awaitClose { reg.remove() }
    }

    override fun observeMealPlans(clientId: String): Flow<List<MealPlan>> = callbackFlow {
        val reg = db.collection(MEALS).whereEqualTo("clientId", clientId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err); return@addSnapshotListener
                }
                trySend(snap?.toObjects(MealPlan::class.java).orEmpty().sortedByDescending { it.createdAt })
            }
        awaitClose { reg.remove() }
    }

    /**
     * ID dokumenta je deterministički (klijent + tip + period), pa ponovno slanje
     * istog plana prepisuje stari umesto da pravi duplikat.
     */
    override suspend fun saveWorkoutPlan(plan: WorkoutPlan) {
        val period = if (plan.type == PlanType.DAILY.name) plan.date else plan.weekStart
        val id = "${plan.clientId}_${plan.type}_$period"
        db.collection(WORKOUTS).document(id)
            .set(plan.copy(id = id, createdAt = System.currentTimeMillis())).await()
    }

    override suspend fun saveMealPlan(plan: MealPlan) {
        val period = if (plan.type == PlanType.DAILY.name) plan.date else plan.weekStart
        val id = "${plan.clientId}_${plan.type}_$period"
        db.collection(MEALS).document(id)
            .set(plan.copy(id = id, createdAt = System.currentTimeMillis())).await()
    }

    /** Tekst za jutarnje obaveštenje. */
    override suspend fun todaySummary(clientId: String): String? {
        val today = DateUtils.todayKey()
        val week = DateUtils.currentWeekKey()
        val dow = DateUtils.todayDayOfWeek()
        val plans = db.collection(WORKOUTS).whereEqualTo("clientId", clientId).get().await()
            .toObjects(WorkoutPlan::class.java)
        val day = plans.firstOrNull { it.type == PlanType.DAILY.name && it.date == today }?.days?.firstOrNull()
            ?: plans.firstOrNull { it.type == PlanType.WEEKLY.name && it.weekStart == week }
                ?.days?.firstOrNull { it.dayOfWeek == dow }
        return when {
            day == null -> null
            day.restDay -> "Danas je dan za odmor. Prošetaj i pij dovoljno vode!"
            else -> "Danas te čeka: ${day.title} u ${day.time} (${day.exercises.size} vežbi)."
        }
    }
}
