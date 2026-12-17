package com.fivestar.app.ui.client

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fivestar.app.AppContainer
import com.fivestar.app.data.model.DailyActivity
import com.fivestar.app.data.model.Gender
import com.fivestar.app.data.model.Goal
import com.fivestar.app.data.model.Meal
import com.fivestar.app.data.model.MealPlan
import com.fivestar.app.data.model.PlanType
import com.fivestar.app.data.model.SubscriptionPlan
import com.fivestar.app.data.model.User
import com.fivestar.app.data.model.WorkoutDay
import com.fivestar.app.data.model.WorkoutPlan
import com.fivestar.app.ui.common.toUserMessage
import com.fivestar.app.util.DateUtils
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Šta klijent treba danas da uradi (podsetnici na početnoj strani). */
data class TodayPlan(
    val workout: WorkoutDay?,
    val videoUrl: String,
    val trainerMessage: String,
    val meals: List<Meal>,
    val targetCalories: Int,
)

/**
 * Deljeni ViewModel za sve ekrane klijenta (početna, trening, ishrana, aktivnost, profil).
 * Podaci stižu iz Firestore-a u realnom vremenu preko Flow-ova.
 */
@OptIn(FlowPreview::class)
class ClientViewModel(private val c: AppContainer, private val uid: String) : ViewModel() {

    private fun <T> kotlinx.coroutines.flow.Flow<T>.state(initial: T): StateFlow<T> =
        catch { error = it.toUserMessage() }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    val today: StateFlow<DailyActivity> =
        c.activityRepository.observeDay(uid, DateUtils.todayKey()).state(DailyActivity(date = DateUtils.todayKey()))
    val history: StateFlow<List<DailyActivity>> = c.activityRepository.observeHistory(uid).state(emptyList())
    val workoutPlans: StateFlow<List<WorkoutPlan>> = c.planRepository.observeWorkoutPlans(uid).state(emptyList())
    val mealPlans: StateFlow<List<MealPlan>> = c.planRepository.observeMealPlans(uid).state(emptyList())
    val chat: StateFlow<com.fivestar.app.data.model.Chat?> = c.chatRepository.observeChat(uid).state(null)

    private val _steps = MutableStateFlow(0)
    val steps = _steps.asStateFlow()
    val stepSensorAvailable get() = c.stepCounter.isAvailable

    var error by mutableStateOf<String?>(null)
    var saving by mutableStateOf(false); private set

    private var stepsJob: Job? = null

    /** Poziva se kada korisnik odobri dozvolu za praćenje fizičke aktivnosti. */
    fun startStepTracking() {
        if (stepsJob != null) return
        stepsJob = viewModelScope.launch {
            launch { c.stepCounter.todaySteps().collect { _steps.value = it } }
            // U bazu upisujemo najviše jednom u 20 sekundi, da ne trošimo upise
            _steps.debounce(20_000).collect { s ->
                if (s > 0) runCatching { c.activityRepository.setSteps(uid, DateUtils.todayKey(), s) }
            }
        }
    }

    // ---------------- Današnji plan ----------------

    fun todayPlan(user: User): TodayPlan {
        val todayKey = DateUtils.todayKey()
        val dow = DateUtils.todayDayOfWeek()
        val week = DateUtils.currentWeekKey()
        val plan = user.planEnum

        val daily = workoutPlans.value.firstOrNull { it.type == PlanType.DAILY.name && it.date == todayKey }
        val weekly = workoutPlans.value.firstOrNull { it.type == PlanType.WEEKLY.name && it.weekStart == week }
        val workout = when {
            plan == SubscriptionPlan.FREE -> null
            plan == SubscriptionPlan.PREMIUM && daily != null -> daily.days.firstOrNull()
            else -> weekly?.days?.firstOrNull { it.dayOfWeek == dow }
        }

        val dailyMeals = mealPlans.value.firstOrNull { it.type == PlanType.DAILY.name && it.date == todayKey }
        val weeklyMeals = mealPlans.value.firstOrNull { it.type == PlanType.WEEKLY.name && it.weekStart == week }
        val mealSource = when {
            plan == SubscriptionPlan.FREE -> null
            plan == SubscriptionPlan.PREMIUM && dailyMeals != null -> dailyMeals
            else -> weeklyMeals
        }
        val meals = when (mealSource?.type) {
            PlanType.DAILY.name -> mealSource.days.firstOrNull()?.meals.orEmpty()
            PlanType.WEEKLY.name -> mealSource.days.firstOrNull { it.dayOfWeek == dow }?.meals.orEmpty()
            else -> emptyList()
        }.sortedBy { it.time }

        return TodayPlan(
            workout = workout,
            videoUrl = if (plan == SubscriptionPlan.PREMIUM) daily?.videoUrl.orEmpty() else "",
            trainerMessage = daily?.message.orEmpty(),
            meals = meals,
            targetCalories = mealSource?.targetCalories ?: meals.sumOf { it.calories },
        )
    }

    // ---------------- Akcije ----------------

    private fun launchSafe(block: suspend () -> Unit) = viewModelScope.launch {
        try { block() } catch (e: Exception) { error = e.toUserMessage() }
    }

    fun addWater(ml: Int = 250) = launchSafe { c.activityRepository.addWater(uid, DateUtils.todayKey(), ml) }

    fun toggleWorkout(done: Boolean) = launchSafe { c.activityRepository.setWorkoutDone(uid, DateUtils.todayKey(), done) }

    fun toggleMeal(type: String, done: Boolean) =
        launchSafe { c.activityRepository.setMealDone(uid, DateUtils.todayKey(), type, done) }

    /**
     * Pop-up posle prve prijave: težina, visina, cilj i paket.
     * Ako je izabran PRO/PREMIUM, podaci se šalju trenerima kao zahtev.
     */
    fun completeOnboarding(
        user: User, weight: Double, height: Double, age: Int, gender: Gender,
        goal: Goal, goalCustom: String, plan: SubscriptionPlan, onDone: () -> Unit = {},
    ) = viewModelScope.launch {
        saving = true
        try {
            val fields = mapOf(
                "weightKg" to weight, "heightCm" to height, "age" to age, "gender" to gender.name,
                "goal" to goal.name, "goalCustom" to goalCustom.trim(), "plan" to plan.name, "onboardingDone" to true,
            )
            c.userRepository.update(uid, fields)
            c.activityRepository.logWeight(uid, DateUtils.todayKey(), weight)
            if (plan != SubscriptionPlan.FREE) {
                c.requestRepository.createOrUpdate(
                    user.copy(
                        weightKg = weight, heightCm = height, age = age, gender = gender.name,
                        goal = goal.name, goalCustom = goalCustom, plan = plan.name,
                    ),
                )
            }
            onDone()
        } catch (e: Exception) {
            error = e.toUserMessage()
        } finally {
            saving = false
        }
    }

    /** Promena pretplate (simulacija plaćanja – vidi dokumentaciju za Google Play Billing). */
    fun changePlan(user: User, plan: SubscriptionPlan, onDone: () -> Unit) = viewModelScope.launch {
        saving = true
        try {
            c.userRepository.update(uid, mapOf("plan" to plan.name))
            if (plan != SubscriptionPlan.FREE) c.requestRepository.createOrUpdate(user.copy(plan = plan.name))
            onDone()
        } catch (e: Exception) {
            error = e.toUserMessage()
        } finally {
            saving = false
        }
    }

    /** Dnevni unos težine: upisuje se u dnevnik (za grafikon) i u profil (trenutna težina). */
    fun logWeight(kg: Double) = launchSafe {
        c.activityRepository.logWeight(uid, DateUtils.todayKey(), kg)
        c.userRepository.update(uid, mapOf("weightKg" to kg))
    }

    fun updateProfile(name: String, weight: Double, height: Double, stepGoal: Int, waterGoal: Int) = launchSafe {
        c.userRepository.update(
            uid,
            mapOf("name" to name, "weightKg" to weight, "heightCm" to height, "stepGoal" to stepGoal, "waterGoalMl" to waterGoal),
        )
        c.activityRepository.logWeight(uid, DateUtils.todayKey(), weight)
    }
}
