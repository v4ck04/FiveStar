package com.fivestar.app.ui.client

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.OndemandVideo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fivestar.app.R
import com.fivestar.app.data.model.Exercise
import com.fivestar.app.data.model.MuscleGroup
import com.fivestar.app.data.model.PlanType
import com.fivestar.app.data.model.SubscriptionPlan
import com.fivestar.app.data.model.User
import com.fivestar.app.data.model.WorkoutDay
import com.fivestar.app.ui.components.EmptyState
import com.fivestar.app.ui.components.GlassCard
import com.fivestar.app.ui.components.LockedFeatureCard
import com.fivestar.app.ui.components.SectionTitle
import com.fivestar.app.ui.theme.DeepOlive
import com.fivestar.app.ui.theme.Lime
import com.fivestar.app.ui.theme.Muted
import com.fivestar.app.ui.theme.NeonLime
import com.fivestar.app.ui.theme.Night
import com.fivestar.app.ui.theme.Olive
import com.fivestar.app.util.DateUtils

@Composable
fun WorkoutsScreen(user: User, vm: ClientViewModel, onUpgrade: () -> Unit, onPlayVideo: (String) -> Unit) {
    val plans by vm.workoutPlans.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // Zaglavlje sa fotografijom teretane
        Box(Modifier.fillMaxWidth().height(200.dp)) {
            androidx.compose.foundation.Image(
                painterResource(R.drawable.bg_gym), null,
                Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
            )
            Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, Night))))
            Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
                Text("Treninzi", style = MaterialTheme.typography.headlineLarge)
                Text(user.trainerName?.let { "Plan od trenera: $it" } ?: "Tvoj plan treninga", color = Muted)
            }
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            if (!user.planEnum.includes(SubscriptionPlan.PRO)) {
                LockedFeatureCard("Nedeljni plan treninga od trenera", SubscriptionPlan.PRO, onUpgrade)
                Spacer(Modifier.height(10.dp))
                LockedFeatureCard("Dnevni video trening", SubscriptionPlan.PREMIUM, onUpgrade)
                SectionTitle("Brzi trening kod kuće", Modifier.padding(top = 12.dp))
                DayCard(freeWorkout, initiallyExpanded = true)
                return@Column
            }

            // PREMIUM: današnji video trening
            val dailyPlans = plans.filter { it.type == PlanType.DAILY.name }.sortedByDescending { it.date }
            if (user.planEnum == SubscriptionPlan.PREMIUM) {
                SectionTitle("Video treninzi (PREMIUM)")
                if (dailyPlans.isEmpty()) {
                    EmptyState(Icons.Outlined.OndemandVideo, "Još nema video treninga", "Trener će ti poslati video za današnji trening.")
                } else {
                    dailyPlans.take(5).forEach { p ->
                        val isToday = p.date == DateUtils.todayKey()
                        GlassCard(
                            Modifier.fillMaxWidth().padding(bottom = 10.dp), highlighted = isToday,
                            onClick = if (p.videoUrl.isNotBlank()) ({ onPlayVideo(p.videoUrl) }) else null,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(48.dp).clip(CircleShape).background(if (p.videoUrl.isNotBlank()) NeonLime else Olive),
                                    contentAlignment = Alignment.Center,
                                ) { Icon(Icons.Filled.PlayArrow, null, tint = DeepOlive) }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(if (isToday) "Danas" else DateUtils.pretty(p.date), color = if (isToday) NeonLime else Muted)
                                    Text(p.days.firstOrNull()?.title?.ifBlank { null } ?: "Trening", style = MaterialTheme.typography.titleMedium)
                                    if (p.message.isNotBlank()) Text("„${p.message}“", color = Muted, maxLines = 2)
                                }
                            }
                            p.days.firstOrNull()?.let { day ->
                                Spacer(Modifier.height(8.dp))
                                day.exercises.forEach { ExerciseRow(it) }
                            }
                        }
                    }
                }
            }

            // PRO: plan za ovu i sledeću nedelju
            SectionTitle("Nedeljni plan")
            TabRow(
                selectedTabIndex = tab, containerColor = Color.Transparent, contentColor = NeonLime,
                indicator = { pos -> TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(pos[tab]), color = NeonLime) },
                divider = {},
            ) {
                Tab(tab == 0, { tab = 0 }, text = { Text("Ova nedelja") })
                Tab(tab == 1, { tab = 1 }, text = { Text("Sledeća nedelja") })
            }
            Spacer(Modifier.height(12.dp))
            val weekKey = if (tab == 0) DateUtils.currentWeekKey() else DateUtils.nextWeekKey()
            val weekly = plans.firstOrNull { it.type == PlanType.WEEKLY.name && it.weekStart == weekKey }
            if (weekly == null) {
                EmptyState(
                    Icons.Outlined.EventBusy, "Plan još nije spreman",
                    if (user.trainerId == null) "Čekamo da te neki trener prihvati." else "Trener priprema plan za ovu nedelju.",
                )
            } else {
                weekly.days.sortedBy { it.dayOfWeek }.forEach { d ->
                    DayCard(d, initiallyExpanded = tab == 0 && d.dayOfWeek == DateUtils.todayDayOfWeek())
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayCard(day: WorkoutDay, initiallyExpanded: Boolean = false) {
    var expanded by rememberSaveable(day.dayOfWeek, day.title) { mutableStateOf(initiallyExpanded) }
    GlassCard(Modifier.fillMaxWidth(), highlighted = initiallyExpanded, onClick = { expanded = !expanded }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(DateUtils.dayNames[(day.dayOfWeek - 1).coerceIn(0, 6)], color = Lime, style = MaterialTheme.typography.labelMedium)
                Text(if (day.restDay) "Odmor" else day.title.ifBlank { "Trening" }, style = MaterialTheme.typography.titleMedium)
            }
            if (!day.restDay) Text("${day.time} • ${day.durationMin} min", color = Muted, style = MaterialTheme.typography.bodyMedium)
        }
        if (day.muscleGroups.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                day.muscleGroups.forEach { g ->
                    val label = runCatching { MuscleGroup.valueOf(g).label }.getOrDefault(g)
                    Text(
                        label,
                        Modifier.clip(RoundedCornerShape(50)).background(Olive.copy(alpha = 0.5f)).padding(horizontal = 10.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
        AnimatedVisibility(expanded && !day.restDay) {
            Column(Modifier.padding(top = 10.dp)) { day.exercises.forEach { ExerciseRow(it) } }
        }
    }
}

@Composable
fun ExerciseRow(e: Exercise) {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(NeonLime))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(e.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "${e.sets} serije × ${e.reps}" + (if (e.restSec > 0) " • odmor ${e.restSec}s" else "") +
                    (if (e.note.isNotBlank()) " • ${e.note}" else ""),
                color = Muted, style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (e.videoLink.isNotBlank()) {
            IconButton(onClick = {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(e.videoLink))) }
            }) { Icon(Icons.Outlined.OndemandVideo, "Video vežbe", tint = NeonLime) }
        }
    }
}

/** Besplatan trening za korisnike bez pretplate. */
private val freeWorkout = WorkoutDay(
    dayOfWeek = DateUtils.todayDayOfWeek(),
    title = "Celo telo – bez opreme",
    muscleGroups = listOf(MuscleGroup.LEGS.name, MuscleGroup.CHEST.name, MuscleGroup.ABS.name),
    durationMin = 20,
    time = "—",
    exercises = listOf(
        Exercise("Čučanj", 3, "15", 45),
        Exercise("Sklekovi", 3, "10", 45),
        Exercise("Iskorak", 3, "12 po nozi", 45),
        Exercise("Plank", 3, "30 s", 30),
        Exercise("Jumping jacks", 3, "40 s", 30),
    ),
)
