package com.fivestar.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.fivestar.app.data.model.MuscleGroup
import com.fivestar.app.data.model.SubscriptionPlan
import com.fivestar.app.data.model.WorkoutDay
import com.fivestar.app.data.model.Exercise
import com.fivestar.app.data.model.ChatMessage
import com.fivestar.app.ui.auth.WelcomeScreen
import com.fivestar.app.ui.chat.ChatContent
import com.fivestar.app.ui.client.DayCard
import com.fivestar.app.ui.components.ActivityHeatmap
import com.fivestar.app.ui.components.GlassCard
import com.fivestar.app.ui.components.LockedFeatureCard
import com.fivestar.app.ui.components.MuscleGroupPicker
import com.fivestar.app.ui.components.ProgressRing
import com.fivestar.app.ui.components.StatTile
import com.fivestar.app.ui.components.WaterBottle
import com.fivestar.app.ui.components.WeeklyBarChart
import com.fivestar.app.ui.onboarding.PlanOption
import com.fivestar.app.ui.theme.FiveStarTheme
import com.fivestar.app.ui.theme.Muted
import com.fivestar.app.ui.theme.Night
import org.junit.Rule
import org.junit.Test

/** Snimci ključnih ekrana/komponenti – koriste se i u dokumentaciji projekta. */
class DesignScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_6, theme = "android:Theme.Material.NoActionBar")

    @Test
    fun splash() = paparazzi.snapshot {
        FiveStarTheme {
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalInspectionMode provides true) {
                com.fivestar.app.ui.components.IntroSplash(onFinished = {})
            }
        }
    }

    @Test
    fun trainerRatings() = paparazzi.snapshot {
        val ratings = listOf(
            com.fivestar.app.data.model.Rating("a", "Milica Đorđević", "t", 5, "Najbolji trener! Za dva meseca +2,5 kg mišića.", 1_765_000_000_000),
            com.fivestar.app.data.model.Rating("b", "Stefan Nikolić", "t", 5, "Planovi ishrane su odlični i lako se prate.", 1_764_600_000_000),
            com.fivestar.app.data.model.Rating("c", "Jovana R.", "t", 4, "Treninzi su teški, ali vredi.", 1_762_000_000_000),
            com.fivestar.app.data.model.Rating("d", "Miloš K.", "t", 5, "", 1_760_000_000_000),
        )
        FiveStarTheme {
            Column(Modifier.fillMaxSize().background(Night).padding(20.dp)) {
                Text("Ocene klijenata", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                com.fivestar.app.ui.rating.RatingSummaryCard(com.fivestar.app.data.model.RatingSummary.from(ratings))
                Spacer(Modifier.height(8.dp))
                ratings.forEach { com.fivestar.app.ui.rating.ReviewItem(it) }
            }
        }
    }

    @Test
    fun welcome() = paparazzi.snapshot { FiveStarTheme { WelcomeScreen({}, {}) } }

    @Test
    fun dashboardWidgets() = paparazzi.snapshot {
        FiveStarTheme {
            Column(Modifier.fillMaxSize().background(Night).padding(20.dp)) {
                Text("Dobro jutro,", color = Muted)
                Text("Vladica", style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassCard(Modifier.weight(1f).height(240.dp)) {
                        ProgressRing(0.85f, Modifier.align(Alignment.CenterHorizontally), size = 130.dp) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("8.542", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text("KORAKA", color = Muted, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Text("CILJ 10000 • 6.4 km", color = Muted)
                    }
                    GlassCard(Modifier.weight(1f).height(240.dp)) {
                        Text("1800 ML", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.weight(1f)) {
                            WaterBottle(0.72f, Modifier.width(62.dp).fillMaxSize())
                            Spacer(Modifier.width(10.dp))
                            Column { Text("CILJ", color = Muted); Text("2500") }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                GlassCard(Modifier.fillMaxWidth()) {
                    Text("Poslednjih 7 dana", color = Muted)
                    Spacer(Modifier.height(10.dp))
                    WeeklyBarChart(listOf(6000f, 9000f, 12000f, 4000f, 10500f, 7000f, 8542f), listOf("Č", "P", "S", "N", "P", "U", "S"))
                }
                Spacer(Modifier.height(12.dp))
                LockedFeatureCard("Svakodnevno praćenje", SubscriptionPlan.PREMIUM, {})
            }
        }
    }

    @Test
    fun premiumActivity() = paparazzi.snapshot {
        FiveStarTheme {
            Column(Modifier.fillMaxSize().background(Night).padding(20.dp)) {
                Text("Aktivnost", style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(12.dp))
                GlassCard(Modifier.fillMaxWidth()) {
                    ActivityHeatmap(List(18 * 7) { i -> ((i * 7919) % 11).let { if (it > 4) it % 5 else 0 } }, weeks = 18)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("🔥 Niz", "8", "uzastopnih dana", Modifier.weight(1f))
                    StatTile("✔ Aktivnih dana", "58", "ukupno", Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                StatTile("🏆 Cilj koraka", "67%", "", Modifier.fillMaxWidth(), progress = 0.67f)
            }
        }
    }

    @Test
    fun trainerMusclePicker() = paparazzi.snapshot {
        FiveStarTheme {
            Column(Modifier.fillMaxSize().background(Night).padding(20.dp)) {
                MuscleGroupPicker(setOf(MuscleGroup.SHOULDERS, MuscleGroup.CHEST, MuscleGroup.LEGS, MuscleGroup.NECK), {})
                Spacer(Modifier.height(16.dp))
                DayCard(
                    WorkoutDay(
                        1, "Push dan", listOf("CHEST", "SHOULDERS"), 50, "18:00",
                        listOf(Exercise("Bench press", 4, "8", 90), Exercise("Vojnički potisak", 3, "10", 60, "https://instagram.com")),
                    ),
                    initiallyExpanded = true,
                )
            }
        }
    }

    @Test
    fun subscriptionPlans() = paparazzi.snapshot {
        FiveStarTheme {
            Column(Modifier.fillMaxSize().background(Night).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Izaberi paket", style = MaterialTheme.typography.headlineLarge)
                SubscriptionPlan.entries.forEach { PlanOption(it, it == SubscriptionPlan.PREMIUM) {} }
            }
        }
    }

    @Test
    fun chat() = paparazzi.snapshot {
        val now = System.currentTimeMillis()
        val msgs = listOf(
            ChatMessage("4", "t", "Marko", "Odlično! Sutra dodajemo još jednu seriju čučnjeva 💪", now - 60_000),
            ChatMessage("3", "c", "Vladica", "Jesam, ali poslednja serija mi je bila teška.", now - 300_000),
            ChatMessage("2", "t", "Marko", "Zdravo! Da li si odradio današnji trening?", now - 600_000),
            ChatMessage("1", "c", "Vladica", "Hvala na planu za ovu nedelju!", now - 90_000_000),
        )
        FiveStarTheme {
            ChatContent("c", true, "Marko Petrović", msgs, "Važi, vidimo se!", {}, {}, false, null, {})
        }
    }

    @Test
    fun weight() = paparazzi.snapshot {
        val today = java.time.LocalDate.now()
        val kgs = listOf(86.4, 86.0, 85.9, 85.2, 85.5, 84.8, 84.3, 84.5, 83.9, 83.4, 83.1, 82.6)
        val history = kgs.mapIndexed { i, kg ->
            com.fivestar.app.data.model.DailyActivity(date = today.minusDays(((kgs.size - 1 - i) * 7).toLong()).toString(), weightKg = kg)
        }
        val user = com.fivestar.app.data.model.User(name = "Vladica", weightKg = 82.6, goal = "LOSE_WEIGHT")
        // Bez animacije iscrtavanja – snimak prikazuje gotov grafikon
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalInspectionMode provides true) {
            FiveStarTheme {
                Column(Modifier.fillMaxSize().background(Night).padding(20.dp)) {
                    Text("Težina", style = MaterialTheme.typography.headlineLarge)
                    Spacer(Modifier.height(12.dp))
                    com.fivestar.app.ui.client.WeightCard(user, history, onLogWeight = {})
                }
            }
        }
    }
}
