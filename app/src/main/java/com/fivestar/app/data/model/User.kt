package com.fivestar.app.data.model

/**
 * Dokument u kolekciji `users/{uid}`.
 * Sva polja imaju podrazumevane vrednosti jer Firestore zahteva prazan konstruktor.
 */
data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = UserRole.CLIENT.name,
    /** Trener mora da bude odobren od strane admina pre nego što vidi klijente. */
    val trainerApproved: Boolean = false,
    val trainerBio: String = "",
    val plan: String = SubscriptionPlan.FREE.name,
    val onboardingDone: Boolean = false,
    val weightKg: Double = 0.0,
    val heightCm: Double = 0.0,
    val age: Int = 0,
    val gender: String = Gender.MALE.name,
    val goal: String = Goal.HEALTHY_LIFE.name,
    val goalCustom: String = "",
    val trainerId: String? = null,
    val trainerName: String? = null,
    val stepGoal: Int = 10_000,
    val waterGoalMl: Int = 2_500,
    val blocked: Boolean = false,
    val createdAt: Long = 0L,
) {
    val roleEnum: UserRole get() = runCatching { UserRole.valueOf(role) }.getOrDefault(UserRole.CLIENT)
    val planEnum: SubscriptionPlan get() = runCatching { SubscriptionPlan.valueOf(plan) }.getOrDefault(SubscriptionPlan.FREE)
    val goalEnum: Goal get() = runCatching { Goal.valueOf(goal) }.getOrDefault(Goal.HEALTHY_LIFE)
    val genderEnum: Gender get() = runCatching { Gender.valueOf(gender) }.getOrDefault(Gender.MALE)

    val goalText: String get() = if (goalEnum == Goal.OTHER && goalCustom.isNotBlank()) goalCustom else goalEnum.label

    /** Indeks telesne mase (BMI = kg / m²). */
    val bmi: Double
        get() = if (heightCm > 0) weightKg / ((heightCm / 100) * (heightCm / 100)) else 0.0
}
