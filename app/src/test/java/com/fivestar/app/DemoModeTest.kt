package com.fivestar.app

import com.fivestar.app.data.demo.DemoActivityRepository
import com.fivestar.app.data.demo.DemoChatRepository
import com.fivestar.app.data.demo.DemoRatingRepository
import com.fivestar.app.data.demo.DemoRequestRepository
import com.fivestar.app.data.demo.DemoStore
import com.fivestar.app.data.demo.DemoUserRepository
import com.fivestar.app.data.model.Rating
import com.fivestar.app.data.model.RatingSummary
import com.fivestar.app.util.DateUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Demo režim mora da se ponaša isto kao Firebase verzija (isti interfejsi, ista pravila). */
class DemoModeTest {
    private val store = DemoStore()
    private val users = DemoUserRepository(store)

    @Test
    fun seedHasAllRolesAndData() = runBlocking {
        assertNotNull(users.getUser(DemoStore.CLIENT))
        assertNotNull(users.getUser(DemoStore.TRAINER))
        assertNotNull(users.getUser(DemoStore.ADMIN))
        val history = DemoActivityRepository(store).observeHistory(DemoStore.CLIENT).first()
        assertTrue("istorija za grafikone", history.size > 100)
        assertTrue("težina za grafikon", history.count { it.weightKg > 0 } > 30)
    }

    @Test
    fun onlyFirstTrainerGetsTheClient() = runBlocking {
        val requests = DemoRequestRepository(store)
        val open = requests.observeOpen().first()
        val clientId = open.first().clientId
        val t1 = users.getUser(DemoStore.TRAINER)!!
        val t2 = users.getUser("demo_trainer2")!!
        assertTrue(requests.accept(clientId, t1))
        assertFalse("drugi trener ne sme da preuzme istog klijenta", requests.accept(clientId, t2))
        assertEquals(t1.uid, users.getUser(clientId)!!.trainerId)
        assertFalse(requests.observeOpen().first().any { it.clientId == clientId })
    }

    @Test
    fun mergeUpdateChangesOnlyGivenFields() = runBlocking {
        val before = users.getUser(DemoStore.CLIENT)!!
        users.update(DemoStore.CLIENT, mapOf("weightKg" to 80, "plan" to "PRO"))
        val after = users.getUser(DemoStore.CLIENT)!!
        assertEquals(80.0, after.weightKg, 0.0)
        assertEquals("PRO", after.plan)
        assertEquals(before.name, after.name)
        assertEquals(before.trainerId, after.trainerId)
    }

    @Test
    fun ratingIsOnePerClientAndCanBeChanged() = runBlocking {
        val ratings = DemoRatingRepository(store)
        val before = RatingSummary.from(ratings.observeRatingsOf(DemoStore.TRAINER).first()).count
        ratings.rate(Rating(DemoStore.CLIENT, "Marko", DemoStore.TRAINER, 3, "ok"))
        ratings.rate(Rating(DemoStore.CLIENT, "Marko", DemoStore.TRAINER, 5, "  super  "))
        val list = ratings.observeRatingsOf(DemoStore.TRAINER).first()
        assertEquals(before + 1, list.size)
        val mine = ratings.observeMyRating(DemoStore.CLIENT).first()!!
        assertEquals(5, mine.stars)
        assertEquals("super", mine.comment)
    }

    @Test
    fun chatMessageMarksUnreadForOtherSide() = runBlocking {
        val chat = DemoChatRepository(store)
        val client = users.getUser(DemoStore.CLIENT)!!
        chat.send(client.uid, client.name, DemoStore.TRAINER, client, "Pozdrav!")
        val c = chat.observeChat(client.uid).first()!!
        assertTrue(c.isUnreadFor(DemoStore.TRAINER))
        assertFalse(c.isUnreadFor(client.uid))
        assertEquals("Pozdrav!", chat.observeMessages(client.uid).first().first().text)
    }

    @Test
    fun mealToggleAndWater() = runBlocking {
        val act = DemoActivityRepository(store)
        val today = DateUtils.todayKey()
        val water = act.observeDay(DemoStore.CLIENT, today).first().waterMl
        act.addWater(DemoStore.CLIENT, today, 250)
        act.setMealDone(DemoStore.CLIENT, today, "LUNCH", true)
        act.setMealDone(DemoStore.CLIENT, today, "LUNCH", true)
        var day = act.observeDay(DemoStore.CLIENT, today).first()
        assertEquals(water + 250, day.waterMl)
        assertEquals(1, day.mealsDone.count { it == "LUNCH" })
        act.setMealDone(DemoStore.CLIENT, today, "LUNCH", false)
        day = act.observeDay(DemoStore.CLIENT, today).first()
        assertFalse("LUNCH" in day.mealsDone)
    }
}
