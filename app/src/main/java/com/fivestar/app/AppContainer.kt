package com.fivestar.app

import android.content.Context
import com.fivestar.app.data.repository.ActivityRepository
import com.fivestar.app.data.repository.AuthRepository
import com.fivestar.app.data.repository.ChatRepository
import com.fivestar.app.data.repository.PlanRepository
import com.fivestar.app.data.repository.RequestRepository
import com.fivestar.app.data.repository.StorageRepository
import com.fivestar.app.data.repository.UserRepository
import com.fivestar.app.util.StepCounter
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage

/**
 * Jednostavan "ručni" Dependency Injection: jedno mesto gde se prave svi repozitorijumi.
 * ViewModel-i ih dobijaju kroz konstruktor, što olakšava testiranje.
 */
class AppContainer(context: Context) {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()

    val authRepository = AuthRepository(auth, db)
    val userRepository = UserRepository(db)
    val requestRepository = RequestRepository(db)
    val planRepository = PlanRepository(db)
    val activityRepository = ActivityRepository(db)
    val storageRepository = StorageRepository(storage)
    val chatRepository = ChatRepository(db)
    val stepCounter = StepCounter(context)
}
