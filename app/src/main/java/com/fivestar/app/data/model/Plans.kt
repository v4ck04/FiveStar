package com.fivestar.app.data.model

/** Jedna vežba u treningu. */
data class Exercise(
    val name: String = "",
    val sets: Int = 3,
    val reps: String = "12",
    val restSec: Int = 60,
    /** Link ka video demonstraciji vežbe (npr. Instagram/YouTube). */
    val videoLink: String = "",
    val note: String = "",
)

/** Trening za jedan dan (dayOfWeek: 1 = ponedeljak ... 7 = nedelja). */
data class WorkoutDay(
    val dayOfWeek: Int = 1,
    val title: String = "",
    val muscleGroups: List<String> = emptyList(),
    val durationMin: Int = 45,
    val time: String = "18:00",
    val exercises: List<Exercise> = emptyList(),
    val restDay: Boolean = false,
)

/**
 * Plan treninga – kolekcija `workoutPlans`.
 * WEEKLY (PRO): 7 dana za nedelju koja počinje `weekStart`.
 * DAILY (PREMIUM): jedan dan (`date`) + video koji je trener snimio.
 */
data class WorkoutPlan(
    val id: String = "",
    val clientId: String = "",
    val trainerId: String = "",
    val trainerName: String = "",
    val type: String = PlanType.WEEKLY.name,
    val weekStart: String = "",
    val date: String = "",
    val videoUrl: String = "",
    val message: String = "",
    val days: List<WorkoutDay> = emptyList(),
    val createdAt: Long = 0L,
)

data class Meal(
    val type: String = MealType.BREAKFAST.name,
    val name: String = "",
    val description: String = "",
    val time: String = "08:00",
    val calories: Int = 0,
    val protein: Int = 0,
    val carbs: Int = 0,
    val fat: Int = 0,
) {
    val typeEnum: MealType get() = runCatching { MealType.valueOf(type) }.getOrDefault(MealType.SNACK)
}

data class MealDay(
    val dayOfWeek: Int = 1,
    val meals: List<Meal> = emptyList(),
)

/**
 * Plan ishrane – kolekcija `mealPlans`.
 * WEEKLY (PRO): jelovnik za sledeću nedelju.
 * DAILY (PREMIUM): obroci koje je trener izračunao za konkretan dan.
 */
data class MealPlan(
    val id: String = "",
    val clientId: String = "",
    val trainerId: String = "",
    val trainerName: String = "",
    val type: String = PlanType.WEEKLY.name,
    val weekStart: String = "",
    val date: String = "",
    val targetCalories: Int = 0,
    val proteinG: Int = 0,
    val carbsG: Int = 0,
    val fatG: Int = 0,
    val days: List<MealDay> = emptyList(),
    val createdAt: Long = 0L,
)

/** Dnevna aktivnost – `users/{uid}/activity/{yyyy-MM-dd}`. */
data class DailyActivity(
    val date: String = "",
    val steps: Int = 0,
    val waterMl: Int = 0,
    val workoutDone: Boolean = false,
    val mealsDone: List<String> = emptyList(),
    val weightKg: Double = 0.0,
)
