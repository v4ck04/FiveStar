package com.fivestar.app.data.model

/** Uloga korisnika u sistemu. Određuje koje ekrane korisnik vidi. */
enum class UserRole { CLIENT, TRAINER, ADMIN }

/** Cilj korišćenja aplikacije – bira se u pop-up prozoru posle prve prijave. */
enum class Goal(val label: String) {
    LOSE_WEIGHT("Mršavljenje"),
    BUILD_MUSCLE("Dodavanje mišića"),
    GAIN_WEIGHT("Dodavanje kilograma"),
    HEALTHY_LIFE("Zdrav život"),
    OTHER("Drugo"),
}

enum class Gender(val label: String) { MALE("Muško"), FEMALE("Žensko") }

/**
 * Nivoi pretplate. Svaki viši nivo uključuje sve iz nižeg (PREMIUM ⊇ PRO ⊇ FREE).
 */
enum class SubscriptionPlan(val label: String, val priceRsd: Int, val features: List<String>) {
    FREE(
        "FREE", 0,
        listOf("Praćenje koraka i vode", "Dnevni podsetnici", "Pregled profila"),
    ),
    PRO(
        "PRO", 1990,
        listOf(
            "Personalni trener",
            "Plan treninga za sledeću nedelju",
            "Plan ishrane za sledeću nedelju",
            "Nedeljno praćenje aktivnosti",
        ),
    ),
    PREMIUM(
        "PREMIUM", 3990,
        listOf(
            "Sve iz PRO paketa",
            "Video trening od trenera za svaki dan",
            "Obroci izračunati baš za tebe, svaki dan",
            "Svakodnevno praćenje aktivnosti",
        ),
    );

    fun includes(other: SubscriptionPlan) = this.ordinal >= other.ordinal
}

enum class PlanType { WEEKLY, DAILY }

enum class RequestStatus { OPEN, ACCEPTED }

enum class MealType(val label: String, val defaultTime: String, val share: Double) {
    BREAKFAST("Doručak", "08:00", 0.25),
    LUNCH("Ručak", "13:00", 0.35),
    SNACK("Užina", "16:30", 0.10),
    DINNER("Večera", "19:30", 0.30),
}

/** Mišićne grupe (izbor kao na referentnoj slici "Target Muscle"). */
enum class MuscleGroup(val label: String, val front: Boolean) {
    SHOULDERS("Ramena", true),
    CHEST("Grudi", true),
    BICEPS("Biceps", true),
    ABS("Stomak", true),
    NECK("Vrat", true),
    LEGS("Noge", true),
    BACK("Leđa", false),
    TRICEPS("Triceps", false),
    GLUTES("Gluteus", false),
    CALVES("Listovi", false),
    CARDIO("Kardio", true),
}
