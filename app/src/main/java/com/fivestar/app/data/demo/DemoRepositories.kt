package com.fivestar.app.data.demo

import android.net.Uri
import com.fivestar.app.data.model.Chat
import com.fivestar.app.data.model.ChatMessage
import com.fivestar.app.data.model.ClientRequest
import com.fivestar.app.data.model.DailyActivity
import com.fivestar.app.data.model.MealPlan
import com.fivestar.app.data.model.PlanType
import com.fivestar.app.data.model.Rating
import com.fivestar.app.data.model.RequestStatus
import com.fivestar.app.data.model.User
import com.fivestar.app.data.model.UserRole
import com.fivestar.app.data.model.WorkoutPlan
import com.fivestar.app.data.repository.ActivityRepository
import com.fivestar.app.data.repository.AuthRepository
import com.fivestar.app.data.repository.ChatRepository
import com.fivestar.app.data.repository.PlanRepository
import com.fivestar.app.data.repository.RatingRepository
import com.fivestar.app.data.repository.RequestRepository
import com.fivestar.app.data.repository.StorageRepository
import com.fivestar.app.data.repository.UserRepository
import com.fivestar.app.util.DateUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/*
 * Implementacije repozitorijuma za DEMO režim. Rade nad DemoStore-om u memoriji,
 * a ponašaju se isto kao Firebase verzije (isti interfejsi, isti tokovi podataka).
 */

/** Malo kašnjenje da bi se video indikator učitavanja, kao kod prave mreže. */
private suspend fun latency() = delay(250)

class DemoAuthRepository(startUid: String, private val onLogout: () -> Unit) : AuthRepository {
    private val uid = MutableStateFlow<String?>(startUid)
    override val currentUserId: String? get() = uid.value
    override fun authState(): Flow<String?> = uid
    override suspend fun login(email: String, password: String) = error("Prijava nije dostupna u demo režimu.")
    override suspend fun register(name: String, email: String, password: String, asTrainer: Boolean, bio: String) =
        error("Registracija nije dostupna u demo režimu.")
    override suspend fun resetPassword(email: String) = Unit
    /** Odjava u demo režimu = izlazak iz demo režima. */
    override fun logout() = onLogout()
}

class DemoUserRepository(private val s: DemoStore) : UserRepository {
    override fun observeUser(uid: String): Flow<User?> = s.users.map { it[uid] }.distinctUntilChanged()
    override suspend fun getUser(uid: String): User? = s.users.value[uid]
    override suspend fun update(uid: String, fields: Map<String, Any?>) {
        latency()
        s.users.update { all -> all[uid]?.let { all + (uid to it.applyFields(fields)) } ?: all }
    }
    override fun observeClientsOf(trainerId: String) =
        s.users.map { all -> all.values.filter { it.trainerId == trainerId }.sortedBy { it.name } }
    override fun observeAll() = s.users.map { all -> all.values.sortedByDescending { it.createdAt } }
    override suspend fun setRole(uid: String, role: UserRole, approved: Boolean) =
        update(uid, mapOf("role" to role.name, "trainerApproved" to approved))
    override suspend fun setBlocked(uid: String, blocked: Boolean) = update(uid, mapOf("blocked" to blocked))
}

/** Primenjuje "merge" izmenu (kao Firestore SetOptions.merge) na User objekat. */
internal fun User.applyFields(f: Map<String, Any?>): User {
    var u = this
    f.forEach { (k, v) ->
        u = when (k) {
            "name" -> u.copy(name = v as String)
            "plan" -> u.copy(plan = v as String)
            "role" -> u.copy(role = v as String)
            "trainerApproved" -> u.copy(trainerApproved = v as Boolean)
            "trainerBio" -> u.copy(trainerBio = v as String)
            "onboardingDone" -> u.copy(onboardingDone = v as Boolean)
            "weightKg" -> u.copy(weightKg = (v as Number).toDouble())
            "heightCm" -> u.copy(heightCm = (v as Number).toDouble())
            "age" -> u.copy(age = (v as Number).toInt())
            "gender" -> u.copy(gender = v as String)
            "goal" -> u.copy(goal = v as String)
            "goalCustom" -> u.copy(goalCustom = v as String)
            "trainerId" -> u.copy(trainerId = v as String?)
            "trainerName" -> u.copy(trainerName = v as String?)
            "stepGoal" -> u.copy(stepGoal = (v as Number).toInt())
            "waterGoalMl" -> u.copy(waterGoalMl = (v as Number).toInt())
            "blocked" -> u.copy(blocked = v as Boolean)
            else -> u
        }
    }
    return u
}

class DemoRequestRepository(private val s: DemoStore) : RequestRepository {
    override suspend fun createOrUpdate(user: User) {
        latency()
        s.requests.update {
            it + (user.uid to ClientRequest(
                clientId = user.uid, clientName = user.name, weightKg = user.weightKg, heightCm = user.heightCm,
                age = user.age, gender = user.gender, goal = user.goal, goalCustom = user.goalCustom, plan = user.plan,
                status = if (user.trainerId == null) RequestStatus.OPEN.name else RequestStatus.ACCEPTED.name,
                trainerId = user.trainerId, createdAt = System.currentTimeMillis(),
            ))
        }
    }

    override fun observeOpen(): Flow<List<ClientRequest>> =
        s.requests.map { all -> all.values.filter { it.status == RequestStatus.OPEN.name }.sortedBy { it.createdAt } }

    /** Ista logika kao Firestore transakcija: preuzima se samo ako je zahtev još OPEN. */
    override suspend fun accept(clientId: String, trainer: User): Boolean {
        latency()
        val req = s.requests.value[clientId] ?: return false
        if (req.status != RequestStatus.OPEN.name) return false
        s.requests.update { it + (clientId to req.copy(status = RequestStatus.ACCEPTED.name, trainerId = trainer.uid)) }
        s.users.update { all ->
            all[clientId]?.let { all + (clientId to it.copy(trainerId = trainer.uid, trainerName = trainer.name)) } ?: all
        }
        return true
    }
}

class DemoPlanRepository(private val s: DemoStore) : PlanRepository {
    override fun observeWorkoutPlans(clientId: String): Flow<List<WorkoutPlan>> =
        s.workoutPlans.map { all -> all.values.filter { it.clientId == clientId }.sortedByDescending { it.createdAt } }

    override fun observeMealPlans(clientId: String): Flow<List<MealPlan>> =
        s.mealPlans.map { all -> all.values.filter { it.clientId == clientId }.sortedByDescending { it.createdAt } }

    override suspend fun saveWorkoutPlan(plan: WorkoutPlan) {
        latency()
        val period = if (plan.type == PlanType.DAILY.name) plan.date else plan.weekStart
        val id = "${plan.clientId}_${plan.type}_$period"
        s.workoutPlans.update { it + (id to plan.copy(id = id, createdAt = System.currentTimeMillis())) }
    }

    override suspend fun saveMealPlan(plan: MealPlan) {
        latency()
        val period = if (plan.type == PlanType.DAILY.name) plan.date else plan.weekStart
        val id = "${plan.clientId}_${plan.type}_$period"
        s.mealPlans.update { it + (id to plan.copy(id = id, createdAt = System.currentTimeMillis())) }
    }

    override suspend fun todaySummary(clientId: String): String? = null
}

class DemoActivityRepository(private val s: DemoStore) : ActivityRepository {
    override fun observeDay(uid: String, date: String): Flow<DailyActivity> =
        s.activity.map { it[uid]?.get(date) ?: DailyActivity(date = date) }.distinctUntilChanged()

    override fun observeHistory(uid: String, limit: Long): Flow<List<DailyActivity>> =
        s.activity.map { all -> all[uid].orEmpty().values.sortedByDescending { it.date }.take(limit.toInt()) }

    override suspend fun setSteps(uid: String, date: String, steps: Int) = s.updateActivity(uid, date) { it.copy(steps = steps) }
    override suspend fun addWater(uid: String, date: String, ml: Int) = s.updateActivity(uid, date) { it.copy(waterMl = it.waterMl + ml) }
    override suspend fun setWorkoutDone(uid: String, date: String, done: Boolean) =
        s.updateActivity(uid, date) { it.copy(workoutDone = done) }
    override suspend fun setMealDone(uid: String, date: String, mealType: String, done: Boolean) =
        s.updateActivity(uid, date) {
            it.copy(mealsDone = if (done) (it.mealsDone + mealType).distinct() else it.mealsDone - mealType)
        }
    override suspend fun logWeight(uid: String, date: String, kg: Double) = s.updateActivity(uid, date) { it.copy(weightKg = kg) }
}

/** U demo režimu video se ne šalje na server – koristi se lokalni fajl sa telefona. */
class DemoStorageRepository : StorageRepository {
    override suspend fun uploadVideo(clientId: String, uri: Uri, onProgress: (Float) -> Unit): String {
        for (i in 1..10) {
            delay(150); onProgress(i / 10f)
        }
        return uri.toString()
    }
}

class DemoChatRepository(private val s: DemoStore) : ChatRepository {
    override fun observeMessages(clientId: String): Flow<List<ChatMessage>> = s.messages.map { it[clientId].orEmpty() }
    override fun observeChat(clientId: String): Flow<Chat?> = s.chats.map { it[clientId] }
    override fun observeChatsOfTrainer(trainerId: String): Flow<List<Chat>> =
        s.chats.map { all -> all.values.filter { it.trainerId == trainerId } }

    override suspend fun send(clientId: String, clientName: String, trainerId: String, sender: User, text: String) {
        val now = System.currentTimeMillis()
        val msg = ChatMessage("m$now", sender.uid, sender.name, text.trim(), now)
        s.messages.update { it + (clientId to listOf(msg) + it[clientId].orEmpty()) }
        val isTrainer = sender.roleEnum == UserRole.TRAINER
        s.chats.update { all ->
            val old = all[clientId] ?: Chat(clientId = clientId, clientName = clientName, trainerId = trainerId)
            val upd = old.copy(lastMessage = text.trim().take(120), lastSenderId = sender.uid, lastAt = now)
            all + (clientId to if (isTrainer) upd.copy(readByTrainerAt = now) else upd.copy(readByClientAt = now))
        }
    }

    override suspend fun markRead(clientId: String, trainerId: String, reader: User) {
        val now = System.currentTimeMillis()
        s.chats.update { all ->
            val old = all[clientId] ?: return@update all
            all + (clientId to if (reader.roleEnum == UserRole.TRAINER) old.copy(readByTrainerAt = now) else old.copy(readByClientAt = now))
        }
    }
}

class DemoRatingRepository(private val s: DemoStore) : RatingRepository {
    override fun observeRatingsOf(trainerId: String): Flow<List<Rating>> =
        s.ratings.map { all -> all.values.filter { it.trainerId == trainerId }.sortedByDescending { it.createdAt } }
    override fun observeMyRating(clientId: String): Flow<Rating?> = s.ratings.map { it[clientId] }
    override suspend fun rate(rating: Rating) {
        latency()
        s.ratings.update { it + (rating.clientId to rating.copy(comment = rating.comment.trim().take(300), createdAt = System.currentTimeMillis())) }
    }
}
