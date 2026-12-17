package com.fivestar.app.ui.trainer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.fivestar.app.AppContainer
import com.fivestar.app.data.model.DailyActivity
import com.fivestar.app.data.model.MealPlan
import com.fivestar.app.data.model.PlanType
import com.fivestar.app.data.model.SubscriptionPlan
import com.fivestar.app.data.model.User
import com.fivestar.app.data.model.WorkoutPlan
import com.fivestar.app.ui.client.WeightCard
import com.fivestar.app.ui.client.score
import com.fivestar.app.ui.common.appViewModel
import com.fivestar.app.ui.components.ActivityHeatmap
import com.fivestar.app.ui.components.GlassCard
import com.fivestar.app.ui.components.LoadingBox
import com.fivestar.app.ui.components.PlanBadge
import com.fivestar.app.ui.components.SectionTitle
import com.fivestar.app.ui.components.WeeklyBarChart
import com.fivestar.app.ui.theme.Muted
import com.fivestar.app.ui.theme.NeonLime
import com.fivestar.app.util.DateUtils
import com.fivestar.app.util.NutritionCalculator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import java.util.Locale

class ClientDetailViewModel(c: AppContainer, clientId: String) : ViewModel() {
    private fun <T> kotlinx.coroutines.flow.Flow<T>.state(initial: T): StateFlow<T> =
        catch { }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    val client: StateFlow<User?> = c.userRepository.observeUser(clientId).state(null)
    val workouts: StateFlow<List<WorkoutPlan>> = c.planRepository.observeWorkoutPlans(clientId).state(emptyList())
    val meals: StateFlow<List<MealPlan>> = c.planRepository.observeMealPlans(clientId).state(emptyList())
    val history: StateFlow<List<DailyActivity>> = c.activityRepository.observeHistory(clientId).state(emptyList())
}

@Composable
fun ClientDetailScreen(
    clientId: String,
    onBack: () -> Unit,
    onEditWorkout: (PlanType) -> Unit,
    onEditMeals: (PlanType) -> Unit,
    onPlayVideo: (String) -> Unit,
    onOpenChat: () -> Unit,
) {
    val vm = appViewModel(key = "detail_$clientId") { ClientDetailViewModel(it, clientId) }
    val client by vm.client.collectAsStateWithLifecycle()
    val workouts by vm.workouts.collectAsStateWithLifecycle()
    val meals by vm.meals.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val c = client ?: return LoadingBox()

    val calc = NutritionCalculator.calculate(c.weightKg, c.heightCm, c.age, c.genderEnum, c.goalEnum)
    val byDate = history.associateBy { it.date }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp)) {
        IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Nazad") }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(c.name, 60)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(c.name, style = MaterialTheme.typography.headlineMedium)
                Text("Cilj: ${c.goalText}", color = NeonLime)
            }
            PlanBadge(c.planEnum)
        }
        Spacer(Modifier.height(14.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Text(
                "${c.weightKg} kg • ${c.heightCm.toInt()} cm • ${c.age} god. • ${c.genderEnum.label} • BMI ${String.format(Locale.US, "%.1f", c.bmi)}",
                color = Muted,
            )
            Spacer(Modifier.height(8.dp))
            Text("Procena (Mifflin-St Jeor):", style = MaterialTheme.typography.titleMedium)
            Text(
                "BMR ${calc.bmr} kcal • TDEE ${calc.tdee} kcal\nPreporuka: ${calc.targetCalories} kcal • P ${calc.proteinG}g • UH ${calc.carbsG}g • M ${calc.fatG}g",
                color = Muted, style = MaterialTheme.typography.bodyMedium,
            )
        }

        Spacer(Modifier.height(10.dp))
        GlassCard(Modifier.fillMaxWidth(), onClick = onOpenChat) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.ChatBubbleOutline, null, tint = NeonLime)
                Spacer(Modifier.width(12.dp))
                Text("Poruke sa klijentom", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text("→", color = NeonLime)
            }
        }

        SectionTitle("Pošalji plan", Modifier.padding(top = 12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionCard(Icons.Outlined.CalendarMonth, "Nedeljni\ntrening", Modifier.weight(1f)) { onEditWorkout(PlanType.WEEKLY) }
            ActionCard(Icons.Outlined.RestaurantMenu, "Nedeljna\nishrana", Modifier.weight(1f)) { onEditMeals(PlanType.WEEKLY) }
        }
        if (c.planEnum == SubscriptionPlan.PREMIUM) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionCard(Icons.Outlined.Videocam, "Video trening\nza danas", Modifier.weight(1f), true) { onEditWorkout(PlanType.DAILY) }
                ActionCard(Icons.Outlined.Calculate, "Obroci\nza danas", Modifier.weight(1f), true) { onEditMeals(PlanType.DAILY) }
            }
        }

        // Praćenje aktivnosti klijenta
        SectionTitle("Napredak težine", Modifier.padding(top = 12.dp))
        WeightCard(c, history, onLogWeight = null)

        SectionTitle("Aktivnost klijenta", Modifier.padding(top = 12.dp))
        val week = DateUtils.lastDays(7).map { byDate[DateUtils.key(it)] ?: DailyActivity() }
        GlassCard(Modifier.fillMaxWidth()) {
            Text("Koraci – poslednjih 7 dana", color = Muted)
            Spacer(Modifier.height(10.dp))
            WeeklyBarChart(week.map { it.steps.toFloat() }, DateUtils.lastDays(7).map { DateUtils.dayShort[it.dayOfWeek.value - 1] }, goal = c.stepGoal.toFloat())
            Spacer(Modifier.height(8.dp))
            Text("Odrađeno treninga: ${week.count { it.workoutDone }} / 7", color = Muted)
        }
        if (c.planEnum == SubscriptionPlan.PREMIUM) {
            Spacer(Modifier.height(10.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                Text("Svakodnevno praćenje", color = Muted)
                Spacer(Modifier.height(8.dp))
                val weeks = 12
                val start = DateUtils.weekStart().minusWeeks((weeks - 1).toLong())
                val levels = (0 until weeks * 7).map { i ->
                    val d = start.plusDays(i.toLong())
                    byDate[DateUtils.key(d)]?.score(c) ?: 0
                }
                ActivityHeatmap(levels, weeks = weeks)
            }
        }

        SectionTitle("Poslati planovi", Modifier.padding(top = 12.dp))
        val sent = (workouts.map { Triple(it.createdAt, "Trening", it.type to (if (it.type == PlanType.DAILY.name) it.date else it.weekStart)) } +
            meals.map { Triple(it.createdAt, "Ishrana", it.type to (if (it.type == PlanType.DAILY.name) it.date else it.weekStart)) })
            .sortedByDescending { it.first }.take(10)
        if (sent.isEmpty()) Text("Još nisi poslao nijedan plan.", color = Muted)
        sent.forEach { (_, kind, info) ->
            val (type, period) = info
            Text(
                "• $kind – ${if (type == PlanType.DAILY.name) "dnevni (${DateUtils.pretty(period)})" else "nedelja od ${DateUtils.pretty(period)}"}",
                color = Muted, modifier = Modifier.padding(vertical = 3.dp),
            )
        }
        workouts.firstOrNull { it.videoUrl.isNotBlank() }?.let { w ->
            Spacer(Modifier.height(8.dp))
            GlassCard(Modifier.fillMaxWidth(), onClick = { onPlayVideo(w.videoUrl) }) {
                Text("▶ Pogledaj poslednji poslati video (${DateUtils.pretty(w.date)})", color = NeonLime)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ActionCard(icon: ImageVector, label: String, modifier: Modifier, premium: Boolean = false, onClick: () -> Unit) {
    GlassCard(modifier.height(118.dp), highlighted = premium, onClick = onClick) {
        Icon(icon, null, tint = NeonLime)
        Spacer(Modifier.weight(1f))
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}
