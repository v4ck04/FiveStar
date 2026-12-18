package com.fivestar.app.data.demo

import com.fivestar.app.data.model.Chat
import com.fivestar.app.data.model.ChatMessage
import com.fivestar.app.data.model.ClientRequest
import com.fivestar.app.data.model.DailyActivity
import com.fivestar.app.data.model.Exercise
import com.fivestar.app.data.model.Gender
import com.fivestar.app.data.model.Goal
import com.fivestar.app.data.model.MealDay
import com.fivestar.app.data.model.MealLibrary
import com.fivestar.app.data.model.MealPlan
import com.fivestar.app.data.model.MealType
import com.fivestar.app.data.model.MuscleGroup
import com.fivestar.app.data.model.PlanType
import com.fivestar.app.data.model.Rating
import com.fivestar.app.data.model.RequestStatus
import com.fivestar.app.data.model.SubscriptionPlan
import com.fivestar.app.data.model.User
import com.fivestar.app.data.model.UserRole
import com.fivestar.app.data.model.WorkoutDay
import com.fivestar.app.data.model.WorkoutPlan
import com.fivestar.app.util.DateUtils
import com.fivestar.app.util.NutritionCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * "Baza u memoriji" za DEMO režim: iste kolekcije kao u Firestore-u, ali kao MutableStateFlow.
 * Svaka izmena odmah osvežava ekrane (isto kao snapshot listener kod Firestore-a).
 * Podaci su izmišljeni i nestaju kada se izađe iz demo režima.
 */
class DemoStore(now: Long = System.currentTimeMillis()) {

    companion object {
        const val CLIENT = "demo_client"
        const val TRAINER = "demo_trainer"
        const val ADMIN = "demo_admin"
        const val DEMO_VIDEO = "https://www.instagram.com/reels/DLYxUo5NGZ_/"
    }

    val users = MutableStateFlow<Map<String, User>>(emptyMap())
    val requests = MutableStateFlow<Map<String, ClientRequest>>(emptyMap())
    val workoutPlans = MutableStateFlow<Map<String, WorkoutPlan>>(emptyMap())
    val mealPlans = MutableStateFlow<Map<String, MealPlan>>(emptyMap())
    /** uid → (datum → aktivnost) */
    val activity = MutableStateFlow<Map<String, Map<String, DailyActivity>>>(emptyMap())
    val chats = MutableStateFlow<Map<String, Chat>>(emptyMap())
    val messages = MutableStateFlow<Map<String, List<ChatMessage>>>(emptyMap())
    val ratings = MutableStateFlow<Map<String, Rating>>(emptyMap())

    init {
        seed(now)
    }

    fun updateActivity(uid: String, date: String, change: (DailyActivity) -> DailyActivity) {
        activity.update { all ->
            val days = all[uid].orEmpty()
            all + (uid to (days + (date to change(days[date] ?: DailyActivity(date = date)))))
        }
    }

    // ------------------------------------------------------------------ početni podaci

    private fun seed(now: Long) {
        val day = 86_400_000L
        val jelena = User(
            uid = TRAINER, name = "Jelena Jovanović", email = "jelena@fivestar.demo", role = UserRole.TRAINER.name,
            trainerApproved = true, onboardingDone = true, createdAt = now - 200 * day,
            trainerBio = "Licencirani personalni trener, 8 godina iskustva. Specijalnost: mršavljenje i snaga.",
        )
        val nikola = User(
            uid = "demo_trainer2", name = "Nikola Stanković", email = "nikola@fivestar.demo", role = UserRole.TRAINER.name,
            trainerApproved = true, onboardingDone = true, createdAt = now - 150 * day,
            trainerBio = "Bivši bokser, kondicioni trener. Funkcionalni i HIIT treninzi.",
        )
        val ana = User(
            uid = "demo_trainer3", name = "Ana Ilić", email = "ana@fivestar.demo", role = UserRole.TRAINER.name,
            trainerApproved = false, onboardingDone = true, createdAt = now - 1 * day,
            trainerBio = "Instruktorka joge i pilatesa.",
        )
        val marko = User(
            uid = CLIENT, name = "Marko Petrović", email = "marko@fivestar.demo", plan = SubscriptionPlan.PREMIUM.name,
            onboardingDone = true, weightKg = 81.6, heightCm = 182.0, age = 27, gender = Gender.MALE.name,
            goal = Goal.LOSE_WEIGHT.name, trainerId = TRAINER, trainerName = jelena.name, createdAt = now - 120 * day,
        )
        val milica = User(
            uid = "demo_c2", name = "Milica Đorđević", email = "milica@fivestar.demo", plan = SubscriptionPlan.PRO.name,
            onboardingDone = true, weightKg = 61.0, heightCm = 168.0, age = 24, gender = Gender.FEMALE.name,
            goal = Goal.BUILD_MUSCLE.name, trainerId = TRAINER, trainerName = jelena.name, createdAt = now - 60 * day,
        )
        val stefan = User(
            uid = "demo_c3", name = "Stefan Nikolić", email = "stefan@fivestar.demo", plan = SubscriptionPlan.PREMIUM.name,
            onboardingDone = true, weightKg = 68.0, heightCm = 185.0, age = 21, gender = Gender.MALE.name,
            goal = Goal.GAIN_WEIGHT.name, trainerId = TRAINER, trainerName = jelena.name, createdAt = now - 40 * day,
        )
        val luka = User(
            uid = "demo_c4", name = "Luka Marković", email = "luka@fivestar.demo", plan = SubscriptionPlan.PRO.name,
            onboardingDone = true, weightKg = 94.0, heightCm = 178.0, age = 34, gender = Gender.MALE.name,
            goal = Goal.LOSE_WEIGHT.name, createdAt = now - 2 * day,
        )
        val ivana = User(
            uid = "demo_c5", name = "Ivana Popović", email = "ivana@fivestar.demo", plan = SubscriptionPlan.PREMIUM.name,
            onboardingDone = true, weightKg = 58.0, heightCm = 165.0, age = 29, gender = Gender.FEMALE.name,
            goal = Goal.OTHER.name, goalCustom = "Priprema za polumaraton", createdAt = now - day / 3,
        )
        val petar = User(
            uid = "demo_c6", name = "Petar Savić", email = "petar@fivestar.demo", plan = SubscriptionPlan.FREE.name,
            onboardingDone = true, weightKg = 75.0, heightCm = 176.0, age = 31, gender = Gender.MALE.name,
            goal = Goal.HEALTHY_LIFE.name, createdAt = now - 10 * day,
        )
        val admin = User(
            uid = ADMIN, name = "Administrator", email = "admin@fivestar.demo", role = UserRole.ADMIN.name,
            trainerApproved = true, onboardingDone = true, createdAt = now - 300 * day,
        )
        users.value = listOf(jelena, nikola, ana, marko, milica, stefan, luka, ivana, petar, admin).associateBy { it.uid }

        // Otvoreni zahtevi (trener ih vidi na ekranu "Zahtevi")
        requests.value = listOf(luka, ivana).associate { u ->
            u.uid to ClientRequest(
                clientId = u.uid, clientName = u.name, weightKg = u.weightKg, heightCm = u.heightCm, age = u.age,
                gender = u.gender, goal = u.goal, goalCustom = u.goalCustom, plan = u.plan,
                status = RequestStatus.OPEN.name, createdAt = u.createdAt,
            )
        }

        // Istorija aktivnosti: 120 dana za Marka, kraće za ostale klijente
        activity.value = mapOf(
            CLIENT to history(days = 120, startKg = 88.4, endKg = 81.6, seed = 7),
            milica.uid to history(days = 60, startKg = 58.5, endKg = 61.0, seed = 11),
            stefan.uid to history(days = 40, startKg = 65.2, endKg = 68.0, seed = 3),
        )

        seedPlans(marko, jelena, now)
        seedPlans(milica, jelena, now, premium = false)
        seedPlans(stefan, jelena, now)
        seedChat(marko, jelena, now)

        ratings.value = listOf(
            Rating("demo_c2", milica.name, TRAINER, 5, "Najbolji trener! Za dva meseca +2,5 kg mišića.", now - 5 * day),
            Rating("demo_c3", stefan.name, TRAINER, 5, "Planovi ishrane su odlični i lako se prate.", now - 9 * day),
            Rating("demo_old1", "Jovana R.", TRAINER, 4, "Treninzi su teški, ali vredi. 😅", now - 40 * day),
            Rating("demo_old2", "Miloš K.", TRAINER, 5, "Skinuo sam 9 kg za 4 meseca.", now - 70 * day),
            Rating("demo_old3", "Teodora M.", "demo_trainer2", 5, "HIIT treninzi su vrh!", now - 20 * day),
            Rating("demo_old4", "Vuk P.", "demo_trainer2", 4, "", now - 30 * day),
        ).associateBy { it.clientId }
    }

    /** Pravi realističnu istoriju: koraci, voda, treninzi i težina koja polako ide ka cilju (uz šum). */
    private fun history(days: Int, startKg: Double, endKg: Double, seed: Int): Map<String, DailyActivity> {
        val rnd = Random(seed)
        val today = DateUtils.today()
        return (days downTo 0).associate { back ->
            val date = today.minusDays(back.toLong())
            val key = DateUtils.key(date)
            val progress = 1.0 - back.toDouble() / days
            val weekend = date.dayOfWeek.value >= 6
            val weight = if (back == 0 || back % 3 == 0) {
                ((startKg + (endKg - startKg) * progress + rnd.nextDouble(-0.4, 0.4)) * 10).roundToInt() / 10.0
            } else 0.0
            key to if (back == 0) {
                DailyActivity(date = key, steps = 0, waterMl = 750, mealsDone = listOf(MealType.BREAKFAST.name), weightKg = endKg)
            } else DailyActivity(
                date = key,
                steps = rnd.nextInt(if (weekend) 3_000 else 6_000, if (weekend) 11_000 else 14_000),
                waterMl = rnd.nextInt(6, 13) * 250,
                workoutDone = !weekend && rnd.nextDouble() < 0.8,
                mealsDone = MealType.entries.filter { rnd.nextDouble() < 0.85 }.map { it.name },
                weightKg = weight,
            )
        }
    }

    private fun seedPlans(client: User, trainer: User, now: Long, premium: Boolean = true) {
        val week = DateUtils.currentWeekKey()
        val next = DateUtils.nextWeekKey()
        val calc = NutritionCalculator.calculate(client.weightKg, client.heightCm, client.age, client.genderEnum, client.goalEnum)

        fun wp(type: PlanType, period: String, days: List<WorkoutDay>, video: String = "", msg: String = "") = WorkoutPlan(
            id = "${client.uid}_${type}_$period", clientId = client.uid, trainerId = trainer.uid, trainerName = trainer.name,
            type = type.name, weekStart = if (type == PlanType.WEEKLY) period else "", date = if (type == PlanType.DAILY) period else "",
            videoUrl = video, message = msg, days = days, createdAt = now,
        )

        val plans = mutableListOf(
            wp(PlanType.WEEKLY, week, weekDays()),
            wp(PlanType.WEEKLY, next, weekDays(shift = 1)),
        )
        if (premium) {
            val today = DateUtils.todayKey()
            plans += wp(
                PlanType.DAILY, today,
                listOf(workout(DateUtils.todayDayOfWeek(), "Gornji deo + core", listOf(MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.ABS))),
                video = DEMO_VIDEO,
                msg = "Pogledaj video pre treninga – obrati pažnju na položaj leđa kod veslanja! 💪",
            )
        }
        workoutPlans.update { it + plans.associateBy { p -> p.id } }

        fun mealDay(dow: Int) = MealDay(
            dayOfWeek = dow,
            meals = MealType.entries.map { t ->
                val options = MealLibrary.byType.getValue(t)
                MealLibrary.build(t, options[(dow + t.ordinal) % options.size], calc.caloriesFor(t))
            },
        )
        fun mp(type: PlanType, period: String, days: List<MealDay>) = MealPlan(
            id = "${client.uid}_${type}_$period", clientId = client.uid, trainerId = trainer.uid, trainerName = trainer.name,
            type = type.name, weekStart = if (type == PlanType.WEEKLY) period else "", date = if (type == PlanType.DAILY) period else "",
            targetCalories = calc.targetCalories, proteinG = calc.proteinG, carbsG = calc.carbsG, fatG = calc.fatG,
            days = days, createdAt = now,
        )
        val meals = mutableListOf(
            mp(PlanType.WEEKLY, week, (1..7).map(::mealDay)),
            mp(PlanType.WEEKLY, next, (1..7).map { mealDay(it + 1) }),
        )
        if (premium) meals += mp(PlanType.DAILY, DateUtils.todayKey(), listOf(mealDay(DateUtils.todayDayOfWeek())))
        mealPlans.update { it + meals.associateBy { p -> p.id } }
    }

    private fun weekDays(shift: Int = 0): List<WorkoutDay> {
        val split = listOf(
            "Grudi i triceps" to listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS),
            "Leđa i biceps" to listOf(MuscleGroup.BACK, MuscleGroup.BICEPS),
            "Noge i gluteus" to listOf(MuscleGroup.LEGS, MuscleGroup.GLUTES),
            "Ramena i stomak" to listOf(MuscleGroup.SHOULDERS, MuscleGroup.ABS),
            "Kardio intervali" to listOf(MuscleGroup.CARDIO),
        )
        return (1..7).map { dow ->
            if (dow >= 6) WorkoutDay(dayOfWeek = dow, title = "Odmor", restDay = true)
            else {
                val (title, groups) = split[(dow - 1 + shift) % split.size]
                workout(dow, title, groups)
            }
        }
    }

    private fun workout(dow: Int, title: String, groups: List<MuscleGroup>) = WorkoutDay(
        dayOfWeek = dow, title = title, muscleGroups = groups.map { it.name }, durationMin = 50, time = "18:00",
        exercises = groups.flatMap { g ->
            com.fivestar.app.data.model.ExerciseLibrary.byGroup.getValue(g).take(if (groups.size == 1) 4 else 2).map { name ->
                Exercise(
                    name = name, sets = if (g == MuscleGroup.CARDIO) 1 else 4,
                    reps = when (g) {
                        MuscleGroup.CARDIO -> "10 min"
                        MuscleGroup.ABS -> "45 s"
                        else -> "10-12"
                    },
                    restSec = if (g == MuscleGroup.CARDIO) 120 else 75,
                    videoLink = if (name == "Veslanje šipkom") DEMO_VIDEO else "",
                )
            }
        },
    )

    private fun seedChat(client: User, trainer: User, now: Long) {
        val min = 60_000L
        val msgs = listOf(
            trainer to ("Ćao Marko! Poslala sam ti plan za ovu nedelju. Javi kako ide 🙂" to now - 2 * 24 * 60 * min),
            client to ("Hvala! Juče sam odradio noge, bilo je teško ali super 💪" to now - 26 * 60 * min),
            trainer to ("Odlično! Danas ti je trening gornjeg dela, snimila sam ti video za veslanje." to now - 3 * 60 * min),
            client to ("Da li mogu da zamenim losos piletinom za večeru?" to now - 50 * min),
            trainer to ("Naravno, ista količina, 180 g. Samo dodaj malo maslinovog ulja 👍" to now - 20 * min),
        ).mapIndexed { i, (who, pair) ->
            ChatMessage("m$i", who.uid, who.name, pair.first, pair.second)
        }
        messages.value = mapOf(client.uid to msgs.sortedByDescending { it.createdAt })
        val last = msgs.maxBy { it.createdAt }
        chats.value = mapOf(
            client.uid to Chat(
                clientId = client.uid, clientName = client.name, trainerId = trainer.uid,
                lastMessage = last.text, lastSenderId = last.senderId, lastAt = last.createdAt,
                readByClientAt = now - 60 * min, readByTrainerAt = last.createdAt,
            ),
        )
    }
}

