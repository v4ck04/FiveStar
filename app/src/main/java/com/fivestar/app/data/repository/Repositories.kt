package com.fivestar.app.data.repository

import android.net.Uri
import com.fivestar.app.data.model.Chat
import com.fivestar.app.data.model.ChatMessage
import com.fivestar.app.data.model.ClientRequest
import com.fivestar.app.data.model.DailyActivity
import com.fivestar.app.data.model.MealPlan
import com.fivestar.app.data.model.Rating
import com.fivestar.app.data.model.User
import com.fivestar.app.data.model.UserRole
import com.fivestar.app.data.model.WorkoutPlan
import kotlinx.coroutines.flow.Flow

/*
 * Repository obrazac: ViewModel-i znaju samo za ove interfejse, ne i za Firebase.
 * Postoje dve implementacije:
 *  - data/repository/firebase  – prava baza (Firebase Auth + Cloud Firestore + Storage)
 *  - data/demo               – podaci u memoriji za DEMO režim (radi bez interneta)
 * Koja se koristi bira AppContainer (FirebaseContainer ili DemoContainer).
 */

/** Registracija, prijava i odjava. */
interface AuthRepository {
    val currentUserId: String?
    /** Emituje uid prijavljenog korisnika ili null kada niko nije prijavljen. */
    fun authState(): Flow<String?>
    suspend fun login(email: String, password: String)
    suspend fun register(name: String, email: String, password: String, asTrainer: Boolean, bio: String)
    suspend fun resetPassword(email: String)
    fun logout()
}

/** Korisnički profili – kolekcija `users`. */
interface UserRepository {
    fun observeUser(uid: String): Flow<User?>
    suspend fun getUser(uid: String): User?
    /** Menja samo navedena polja (merge). */
    suspend fun update(uid: String, fields: Map<String, Any?>)
    fun observeClientsOf(trainerId: String): Flow<List<User>>
    fun observeAll(): Flow<List<User>>
    suspend fun setRole(uid: String, role: UserRole, approved: Boolean)
    suspend fun setBlocked(uid: String, blocked: Boolean)
}

/** Zahtevi klijenata ka trenerima ("prvi trener koji prihvati dobija klijenta"). */
interface RequestRepository {
    suspend fun createOrUpdate(user: User)
    fun observeOpen(): Flow<List<ClientRequest>>
    /** @return true ako je trener preuzeo klijenta, false ako ga je neko već uzeo. */
    suspend fun accept(clientId: String, trainer: User): Boolean
}

/** Planovi treninga i ishrane. */
interface PlanRepository {
    fun observeWorkoutPlans(clientId: String): Flow<List<WorkoutPlan>>
    fun observeMealPlans(clientId: String): Flow<List<MealPlan>>
    suspend fun saveWorkoutPlan(plan: WorkoutPlan)
    suspend fun saveMealPlan(plan: MealPlan)
    /** Tekst za jutarnje obaveštenje. */
    suspend fun todaySummary(clientId: String): String?
}

/** Dnevna aktivnost: koraci, voda, trening, obroci, težina. */
interface ActivityRepository {
    fun observeDay(uid: String, date: String): Flow<DailyActivity>
    fun observeHistory(uid: String, limit: Long = 365): Flow<List<DailyActivity>>
    suspend fun setSteps(uid: String, date: String, steps: Int)
    suspend fun addWater(uid: String, date: String, ml: Int)
    suspend fun setWorkoutDone(uid: String, date: String, done: Boolean)
    suspend fun setMealDone(uid: String, date: String, mealType: String, done: Boolean)
    suspend fun logWeight(uid: String, date: String, kg: Double)
}

/** Otpremanje videa trenera. */
interface StorageRepository {
    suspend fun uploadVideo(clientId: String, uri: Uri, onProgress: (Float) -> Unit): String
}

/** Čet klijent ↔ trener. */
interface ChatRepository {
    fun observeMessages(clientId: String): Flow<List<ChatMessage>>
    fun observeChat(clientId: String): Flow<Chat?>
    fun observeChatsOfTrainer(trainerId: String): Flow<List<Chat>>
    suspend fun send(clientId: String, clientName: String, trainerId: String, sender: User, text: String)
    suspend fun markRead(clientId: String, trainerId: String, reader: User)
}

/** Ocene trenera (1–5 zvezdica). */
interface RatingRepository {
    fun observeRatingsOf(trainerId: String): Flow<List<Rating>>
    fun observeMyRating(clientId: String): Flow<Rating?>
    suspend fun rate(rating: Rating)
}
