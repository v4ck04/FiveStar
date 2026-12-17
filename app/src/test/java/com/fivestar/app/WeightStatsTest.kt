package com.fivestar.app

import com.fivestar.app.data.model.DailyActivity
import com.fivestar.app.data.model.Goal
import com.fivestar.app.util.WeightStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WeightStatsTest {
    private val today = LocalDate.of(2026, 12, 17)
    private fun day(daysAgo: Long, kg: Double) = DailyActivity(date = today.minusDays(daysAgo).toString(), weightKg = kg)

    @Test
    fun steady_loss_of_half_kg_per_week() {
        // 84 -> 82 kg za 28 dana = -0.5 kg nedeljno
        val history = (0..4).map { w -> day(28L - w * 7, 84.0 - w * 0.5) }
        val s = WeightStats.from(history, today = today)!!
        assertEquals(-0.5, s.trendPerWeek, 0.001)
        assertEquals(-2.0, s.change, 0.001)
        assertEquals(true, s.isOnTrack(Goal.LOSE_WEIGHT))
        assertEquals(false, s.isOnTrack(Goal.BUILD_MUSCLE))
        assertNull(s.isOnTrack(Goal.HEALTHY_LIFE))
    }

    @Test
    fun days_without_weight_are_ignored_and_points_are_sorted() {
        val history = listOf(day(0, 80.0), DailyActivity(date = today.minusDays(1).toString(), steps = 9000), day(10, 81.0))
        val s = WeightStats.from(history, today = today)!!
        assertEquals(2, s.points.size)
        assertEquals(81.0, s.start, 0.0)
        assertEquals(80.0, s.current, 0.0)
    }

    @Test
    fun period_filter_keeps_only_recent_days() {
        val history = listOf(day(0, 80.0), day(20, 81.0), day(60, 85.0))
        assertEquals(2, WeightStats.from(history, days = 30, today = today)!!.points.size)
        assertEquals(3, WeightStats.from(history, days = null, today = today)!!.points.size)
    }

    @Test
    fun regression_is_robust_to_one_outlier() {
        // Prava linija gubitka + jedan "loš" dan (posle slavlja) u sredini
        val history = (0..8).map { i -> day(56L - i * 7, 90.0 - i * 0.5 + if (i == 4) 2.0 else 0.0) }
        val s = WeightStats.from(history, today = today)!!
        assertTrue(s.trendPerWeek < -0.4)
    }

    @Test
    fun no_measurements_gives_null() {
        assertNull(WeightStats.from(listOf(DailyActivity(date = today.toString())), today = today))
    }
}
