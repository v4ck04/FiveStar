package com.fivestar.app.data.demo

import android.content.Context
import com.fivestar.app.AppContainer
import com.fivestar.app.data.model.UserRole
import com.fivestar.app.util.StepCounter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.random.Random

/**
 * DEMO režim: cela aplikacija radi nad izmišljenim podacima u memoriji, bez interneta i Firebase-a.
 * Korisno za odbranu/prezentaciju ako zakaže mreža. Ulaz: dugme "Pogledaj demo" na početnom ekranu.
 */
class DemoContainer(context: Context, role: UserRole, onExit: () -> Unit) : AppContainer {
    private val store = DemoStore()

    override val isDemo = true
    override val authRepository = DemoAuthRepository(
        startUid = when (role) {
            UserRole.CLIENT -> DemoStore.CLIENT
            UserRole.TRAINER -> DemoStore.TRAINER
            UserRole.ADMIN -> DemoStore.ADMIN
        },
        onLogout = onExit,
    )
    override val userRepository = DemoUserRepository(store)
    override val requestRepository = DemoRequestRepository(store)
    override val planRepository = DemoPlanRepository(store)
    override val activityRepository = DemoActivityRepository(store)
    override val storageRepository = DemoStorageRepository()
    override val chatRepository = DemoChatRepository(store)
    override val ratingRepository = DemoRatingRepository(store)
    override val stepCounter: StepCounter = DemoStepCounter(context)
}

/** Simulirani koraci (i na telefonima/emulatorima bez senzora koraka). */
class DemoStepCounter(context: Context) : StepCounter(context) {
    override val isAvailable = true
    override fun todaySteps(): Flow<Int> = flow {
        var steps = 6_480
        while (true) {
            emit(steps)
            kotlinx.coroutines.delay(3_000)
            steps += Random.nextInt(4, 18)
        }
    }
}
