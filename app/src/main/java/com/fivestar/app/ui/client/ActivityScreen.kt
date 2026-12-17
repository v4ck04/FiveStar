package com.fivestar.app.ui.client

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fivestar.app.data.model.DailyActivity
import com.fivestar.app.data.model.SubscriptionPlan
import com.fivestar.app.data.model.User
import com.fivestar.app.ui.components.ActivityHeatmap
import com.fivestar.app.ui.components.GlassCard
import com.fivestar.app.ui.components.LockedFeatureCard
import com.fivestar.app.ui.components.SectionTitle
import com.fivestar.app.ui.components.StatTile
import com.fivestar.app.ui.components.WeeklyBarChart
import com.fivestar.app.ui.theme.GlassBorder
import com.fivestar.app.ui.theme.Muted
import com.fivestar.app.ui.theme.NeonLime
import com.fivestar.app.util.DateUtils

/** Ocena dana 0–4: koraci, voda, trening, obroci – koristi se za heatmapu. */
fun DailyActivity.score(user: User): Int =
    listOf(
        steps >= user.stepGoal,
        waterMl >= user.waterGoalMl,
        workoutDone,
        mealsDone.size >= 3,
    ).count { it }

fun DailyActivity.isActive(user: User) = score(user) >= 2 || steps >= user.stepGoal / 2

@Composable
fun ActivityScreen(user: User, vm: ClientViewModel, onUpgrade: () -> Unit) {
    val history by vm.history.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    val sensorSteps by vm.steps.collectAsStateWithLifecycle()
    val byDate = history.associateBy { it.date } + (today.date to today.copy(steps = maxOf(today.steps, sensorSteps)))

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(12.dp))
        Text("Aktivnost", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(16.dp))

        val t = byDate[DateUtils.todayKey()] ?: today
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Koraci", "${t.steps}", "cilj ${user.stepGoal}", Modifier.weight(1f), progress = t.steps.toFloat() / user.stepGoal)
            StatTile("Voda", "${t.waterMl}", "ml", Modifier.weight(1f), progress = t.waterMl.toFloat() / user.waterGoalMl)
        }
        Spacer(Modifier.height(12.dp))

        // Težina – dostupno svima
        SectionTitle("Težina")
        WeightCard(user, history, onLogWeight = vm::logWeight)
        Spacer(Modifier.height(12.dp))

        // PRO: nedeljno praćenje
        if (!user.planEnum.includes(SubscriptionPlan.PRO)) {
            LockedFeatureCard("Nedeljno praćenje aktivnosti", SubscriptionPlan.PRO, onUpgrade)
            Spacer(Modifier.height(10.dp))
            LockedFeatureCard("Svakodnevno praćenje i statistika", SubscriptionPlan.PREMIUM, onUpgrade)
            return@Column
        }
        val week = DateUtils.lastDays(7).map { byDate[DateUtils.key(it)] ?: DailyActivity(date = DateUtils.key(it)) }
        SectionTitle("Poslednjih 7 dana")
        GlassCard(Modifier.fillMaxWidth()) {
            Row {
                Column(Modifier.weight(1f)) {
                    Text("Ukupno koraka", color = Muted, style = MaterialTheme.typography.bodyMedium)
                    Text("${week.sumOf { it.steps }}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f)) {
                    Text("Treninzi", color = Muted, style = MaterialTheme.typography.bodyMedium)
                    Text("${week.count { it.workoutDone }} / 7", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(16.dp))
            WeeklyBarChart(
                values = week.map { it.steps.toFloat() },
                labels = DateUtils.lastDays(7).map { DateUtils.dayShort[it.dayOfWeek.value - 1] },
                goal = user.stepGoal.toFloat(),
            )
            Spacer(Modifier.height(10.dp))
            Text("Prosečno vode: ${week.map { it.waterMl }.average().toInt()} ml dnevno", color = Muted, style = MaterialTheme.typography.bodyMedium)
        }

        // PREMIUM: svakodnevno praćenje
        if (user.planEnum != SubscriptionPlan.PREMIUM) {
            Spacer(Modifier.height(12.dp))
            LockedFeatureCard("Svakodnevno praćenje i statistika", SubscriptionPlan.PREMIUM, onUpgrade)
            Spacer(Modifier.height(24.dp))
            return@Column
        }
        val weeks = 18
        val start = DateUtils.weekStart().minusWeeks((weeks - 1).toLong())
        val days = (0 until weeks * 7).map { start.plusDays(it.toLong()) }
        val levels = days.map { d -> if (d.isAfter(DateUtils.today())) 0 else byDate[DateUtils.key(d)]?.score(user) ?: 0 }

        // Niz uzastopnih aktivnih dana
        var streak = 0
        for (d in DateUtils.lastDays(365).reversed()) {
            val a = byDate[DateUtils.key(d)]
            if (a != null && a.isActive(user)) streak++ else if (d != DateUtils.today()) break
        }
        val activeDays = history.count { it.isActive(user) }
        val monthDays = DateUtils.lastDays(DateUtils.today().dayOfMonth)
        val goalDays = monthDays.count { (byDate[DateUtils.key(it)]?.steps ?: 0) >= user.stepGoal }

        SectionTitle("Svakodnevno praćenje (PREMIUM)")
        GlassCard(Modifier.fillMaxWidth()) {
            ActivityHeatmap(levels, weeks = weeks)
            Spacer(Modifier.height(8.dp))
            Text("${DateUtils.pretty(DateUtils.key(start))} — ${DateUtils.pretty(DateUtils.todayKey())}", color = Muted, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("🔥 Niz", "$streak", "uzastopnih dana", Modifier.weight(1f))
            StatTile("✔ Aktivnih dana", "$activeDays", "ukupno", Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        StatTile(
            "🏆 Cilj koraka ovog meseca", "${if (monthDays.isEmpty()) 0 else goalDays * 100 / monthDays.size}%", "",
            Modifier.fillMaxWidth(), progress = goalDays.toFloat() / monthDays.size.coerceAtLeast(1),
        )

        SectionTitle("Dnevni zapisi", Modifier.padding(top = 8.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            val recent = history.take(14)
            if (recent.isEmpty()) Text("Još nema zapisa.", color = Muted)
            recent.forEachIndexed { i, a ->
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(DateUtils.pretty(a.date), style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${a.steps} koraka • ${a.waterMl} ml • " + (if (a.workoutDone) "trening ✔" else "bez treninga") +
                                (if (a.weightKg > 0) " • ${a.weightKg} kg" else ""),
                            color = Muted, style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Text("${a.score(user)}/4", color = NeonLime)
                }
                if (i < recent.lastIndex) HorizontalDivider(color = GlassBorder)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
