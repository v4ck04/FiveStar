package com.fivestar.app

import android.content.Context
import com.fivestar.app.data.repository.ActivityRepository
import com.fivestar.app.data.repository.AuthRepository
import com.fivestar.app.data.repository.ChatRepository
import com.fivestar.app.data.repository.PlanRepository
import com.fivestar.app.data.repository.RatingRepository
import com.fivestar.app.data.repository.RequestRepository
import com.fivestar.app.data.repository.StorageRepository
import com.fivestar.app.data.repository.UserRepository
import com.fivestar.app.data.repository.firebase.FirebaseActivityRepository
import com.fivestar.app.data.repository.firebase.FirebaseAuthRepository
import com.fivestar.app.data.repository.firebase.FirebaseChatRepository
import com.fivestar.app.data.repository.firebase.FirebasePlanRepository
import com.fivestar.app.data.repository.firebase.FirebaseRatingRepository
import com.fivestar.app.data.repository.firebase.FirebaseRequestRepository
import com.fivestar.app.data.repository.firebase.FirebaseStorageRepository
import com.fivestar.app.data.repository.firebase.FirebaseUserRepository
import com.fivestar.app.util.StepCounter
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage

/**
 * Jednostavan "ručni" Dependency Injection: jedno mesto odakle ViewModel-i dobijaju repozitorijume.
 * Dve implementacije: [FirebaseContainer] (prava baza) i DemoContainer (podaci u memoriji).
 */
interface AppContainer {
    val authRepository: AuthRepository
    val userRepository: UserRepository
    val requestRepository: RequestRepository
    val planRepository: PlanRepository
    val activityRepository: ActivityRepository
    val storageRepository: StorageRepository
    val chatRepository: ChatRepository
    val ratingRepository: RatingRepository
    val stepCounter: StepCounter
    /** true u demo režimu – UI tada prikazuje traku "DEMO". */
    val isDemo: Boolean get() = false
}

class FirebaseContainer(context: Context) : AppContainer {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override val authRepository = FirebaseAuthRepository(auth, db)
    override val userRepository = FirebaseUserRepository(db)
    override val requestRepository = FirebaseRequestRepository(db)
    override val planRepository = FirebasePlanRepository(db)
    override val activityRepository = FirebaseActivityRepository(db)
    override val storageRepository: StorageRepository by lazy { FirebaseStorageRepository(FirebaseStorage.getInstance()) }
    override val chatRepository = FirebaseChatRepository(db)
    override val ratingRepository = FirebaseRatingRepository(db)
    override val stepCounter = StepCounter(context)
}
