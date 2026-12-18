package com.fivestar.app.data.model

/**
 * Ocena trenera – `ratings/{clientId}`.
 * Svaki klijent ima najviše jednu ocenu (ID dokumenta = ID klijenta), koju može da izmeni.
 */
data class Rating(
    val clientId: String = "",
    val clientName: String = "",
    val trainerId: String = "",
    /** 1..5 zvezdica */
    val stars: Int = 5,
    val comment: String = "",
    val createdAt: Long = 0L,
)

/** Zbirna statistika ocena jednog trenera. */
data class RatingSummary(
    val average: Double,
    val count: Int,
    /** Broj ocena po zvezdicama: indeks 0 = 1★ ... indeks 4 = 5★ */
    val distribution: List<Int>,
) {
    companion object {
        val EMPTY = RatingSummary(0.0, 0, List(5) { 0 })

        fun from(ratings: List<Rating>): RatingSummary {
            val valid = ratings.filter { it.stars in 1..5 }
            if (valid.isEmpty()) return EMPTY
            val dist = MutableList(5) { 0 }
            valid.forEach { dist[it.stars - 1]++ }
            return RatingSummary(valid.sumOf { it.stars }.toDouble() / valid.size, valid.size, dist)
        }
    }

    /** Prosek zaokružen na jednu decimalu, npr. "4,7". */
    val averageText: String get() = String.format(java.util.Locale.forLanguageTag("sr-Latn"), "%.1f", average)
}
