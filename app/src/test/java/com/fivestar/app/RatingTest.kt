package com.fivestar.app

import com.fivestar.app.data.model.Rating
import com.fivestar.app.data.model.RatingSummary
import org.junit.Assert.assertEquals
import org.junit.Test

class RatingTest {
    private fun r(stars: Int) = Rating(clientId = "c$stars${Math.random()}", trainerId = "t", stars = stars)

    @Test
    fun emptyListGivesZero() {
        val s = RatingSummary.from(emptyList())
        assertEquals(0, s.count)
        assertEquals(0.0, s.average, 0.0)
        assertEquals(listOf(0, 0, 0, 0, 0), s.distribution)
    }

    @Test
    fun averageAndDistribution() {
        val s = RatingSummary.from(listOf(r(5), r(5), r(4), r(3)))
        assertEquals(4, s.count)
        assertEquals(4.25, s.average, 1e-9)
        assertEquals(listOf(0, 0, 1, 1, 2), s.distribution)
        assertEquals("4,3", s.averageText) // zaokruženo na jednu decimalu, srpski zarez
    }

    @Test
    fun invalidStarsAreIgnored() {
        val s = RatingSummary.from(listOf(r(0), r(6), r(5)))
        assertEquals(1, s.count)
        assertEquals(5.0, s.average, 0.0)
    }
}
