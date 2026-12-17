package com.fivestar.app.data.model

/**
 * Zahtev klijenta za personalnog trenera – `clientRequests/{clientId}`.
 * Kreira se kada klijent sa PRO/PREMIUM pretplatom popuni podatke.
 * Prvi trener koji prihvati zahtev postaje trener tog klijenta (Firestore transakcija).
 */
data class ClientRequest(
    val clientId: String = "",
    val clientName: String = "",
    val weightKg: Double = 0.0,
    val heightCm: Double = 0.0,
    val age: Int = 0,
    val gender: String = Gender.MALE.name,
    val goal: String = Goal.HEALTHY_LIFE.name,
    val goalCustom: String = "",
    val plan: String = SubscriptionPlan.PRO.name,
    val status: String = RequestStatus.OPEN.name,
    val trainerId: String? = null,
    val createdAt: Long = 0L,
) {
    val goalText: String
        get() {
            val g = runCatching { Goal.valueOf(goal) }.getOrDefault(Goal.OTHER)
            return if (g == Goal.OTHER && goalCustom.isNotBlank()) goalCustom else g.label
        }
}
