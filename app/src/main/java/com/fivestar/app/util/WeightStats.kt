package com.fivestar.app.util

import com.fivestar.app.data.model.DailyActivity
import com.fivestar.app.data.model.Goal
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class WeightPoint(val date: LocalDate, val kg: Double)

/**
 * Statistika težine za grafikon.
 * Trend (kg nedeljno) se računa LINEARNOM REGRESIJOM (metoda najmanjih kvadrata),
 * pa jedan "loš" dan ne kvari sliku kao što bi pokvario prost odnos prve i poslednje vrednosti.
 */
data class WeightStats(
    val points: List<WeightPoint>,
    val start: Double,
    val current: Double,
    val min: Double,
    val max: Double,
    val change: Double,
    val trendPerWeek: Double,
) {
    companion object {
        /** Tačke iz dnevnih zapisa; [days] = null znači ceo period. */
        fun from(history: List<DailyActivity>, days: Int? = null, today: LocalDate = LocalDate.now()): WeightStats? {
            val from = days?.let { today.minusDays(it.toLong() - 1) }
            val points = history
                .filter { it.weightKg > 0 }
                .mapNotNull { a -> DateUtils.parse(a.date)?.let { WeightPoint(it, a.weightKg) } }
                .filter { from == null || !it.date.isBefore(from) }
                .sortedBy { it.date }
            if (points.isEmpty()) return null
            val kgs = points.map { it.kg }
            return WeightStats(
                points = points,
                start = kgs.first(),
                current = kgs.last(),
                min = kgs.min(),
                max = kgs.max(),
                change = kgs.last() - kgs.first(),
                trendPerWeek = slopePerDay(points) * 7,
            )
        }

        /** Nagib prave y = a + b·x (x = dani od prvog merenja) – metoda najmanjih kvadrata. */
        fun slopePerDay(points: List<WeightPoint>): Double {
            if (points.size < 2) return 0.0
            val x0 = points.first().date
            val xs = points.map { ChronoUnit.DAYS.between(x0, it.date).toDouble() }
            val ys = points.map { it.kg }
            val mx = xs.average()
            val my = ys.average()
            val num = xs.indices.sumOf { (xs[it] - mx) * (ys[it] - my) }
            val den = xs.sumOf { (it - mx) * (it - mx) }
            return if (den == 0.0) 0.0 else num / den
        }
    }

    /** Da li promena ide u smeru cilja klijenta. null = cilj nije vezan za težinu. */
    fun isOnTrack(goal: Goal): Boolean? = when (goal) {
        Goal.LOSE_WEIGHT -> trendPerWeek < -0.05
        Goal.GAIN_WEIGHT, Goal.BUILD_MUSCLE -> trendPerWeek > 0.05
        Goal.HEALTHY_LIFE, Goal.OTHER -> null
    }
}
