package com.fivestar.app.ui.client

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SportsGymnastics
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fivestar.app.data.model.SubscriptionPlan
import com.fivestar.app.data.model.User
import com.fivestar.app.ui.components.GlassCard
import com.fivestar.app.ui.components.PlanBadge
import com.fivestar.app.ui.components.ProgressRing
import com.fivestar.app.ui.components.SectionTitle
import com.fivestar.app.ui.components.WaterBottle
import com.fivestar.app.ui.theme.Cream
import com.fivestar.app.ui.theme.DeepOlive
import com.fivestar.app.ui.theme.Lime
import com.fivestar.app.ui.theme.Muted
import com.fivestar.app.ui.theme.NeonLime
import com.fivestar.app.ui.theme.Olive
import com.fivestar.app.util.DateUtils
import java.time.LocalTime
import java.util.Locale

@Composable
fun HomeScreen(
    user: User,
    vm: ClientViewModel,
    onUpgrade: () -> Unit,
    onPlayVideo: (String) -> Unit,
    onOpenWorkouts: () -> Unit,
    onOpenChat: () -> Unit,
) {
    val context = LocalContext.current
    val today by vm.today.collectAsStateWithLifecycle()
    val chat by vm.chat.collectAsStateWithLifecycle()
    val unread = chat?.isUnreadFor(user.uid) == true
    val sensorSteps by vm.steps.collectAsStateWithLifecycle()
    // Pretplata na planove da bi se podsetnici osvežili kada trener pošalje plan
    vm.workoutPlans.collectAsStateWithLifecycle().value
    vm.mealPlans.collectAsStateWithLifecycle().value
    val plan = vm.todayPlan(user)
    val steps = maxOf(sensorSteps, today.steps)

    // Dozvole: koraci (Android 10+) i obaveštenja (Android 13+)
    val permissions = buildList {
        if (Build.VERSION.SDK_INT >= 29) add(Manifest.permission.ACTIVITY_RECOGNITION)
        if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (Build.VERSION.SDK_INT < 29 || res[Manifest.permission.ACTIVITY_RECOGNITION] == true) vm.startStepTracking()
    }
    LaunchedEffect(Unit) {
        val stepsGranted = Build.VERSION.SDK_INT < 29 || ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACTIVITY_RECOGNITION,
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (stepsGranted) vm.startStepTracking()
        val missing = permissions.filter {
            ContextCompat.checkSelfPermission(context, it) != android.content.pm.PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) launcher.launch(missing.toTypedArray())
    }

    // Ukupan dnevni napredak: koraci + voda + trening + obroci
    val parts = buildList {
        add((steps.toFloat() / user.stepGoal).coerceAtMost(1f))
        add((today.waterMl.toFloat() / user.waterGoalMl).coerceAtMost(1f))
        if (plan.workout != null && !plan.workout.restDay) add(if (today.workoutDone) 1f else 0f)
        if (plan.meals.isNotEmpty()) add(today.mealsDone.size.toFloat() / plan.meals.size)
    }
    val dayProgress = parts.average().toFloat()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(greeting(), color = Muted)
                Text(user.name.substringBefore(' '), style = MaterialTheme.typography.headlineLarge)
            }
            if (user.trainerId != null) {
                BadgedBox(badge = { if (unread) Badge(containerColor = NeonLime) }) {
                    IconButton(onOpenChat) { Icon(Icons.Outlined.ChatBubbleOutline, "Poruke treneru") }
                }
                Spacer(Modifier.width(4.dp))
            }
            PlanBadge(user.planEnum)
        }
        Spacer(Modifier.height(18.dp))

        // Današnji napredak
        GlassCard(Modifier.fillMaxWidth(), highlighted = true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressRing(dayProgress, size = 92.dp, stroke = 10.dp) {
                    Text("${(dayProgress * 100).toInt()}%", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.width(18.dp))
                Column {
                    Text("Današnji napredak", style = MaterialTheme.typography.titleMedium)
                    Text(DateUtils.pretty(DateUtils.todayKey()), color = Muted, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        when {
                            dayProgress >= 1f -> "Savršen dan! ★★★★★"
                            dayProgress >= 0.5f -> "Odlično ti ide, nastavi!"
                            else -> "Svaki korak se računa."
                        },
                        color = NeonLime, style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // Koraci + voda (kao widgeti sa reference)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassCard(Modifier.weight(1f).height(250.dp)) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    ProgressRing(steps.toFloat() / user.stepGoal, size = 130.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.AutoMirrored.Outlined.DirectionsWalk, null, tint = Lime)
                            Text(String.format(Locale.GERMANY, "%,d", steps), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("KORAKA", color = Muted, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Row {
                    Column(Modifier.weight(1f)) {
                        Text("CILJ", color = Muted, style = MaterialTheme.typography.labelMedium)
                        Text("${user.stepGoal}", fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("KM", color = Muted, style = MaterialTheme.typography.labelMedium)
                        Text(String.format(Locale.US, "%.1f", steps * 0.00075), fontWeight = FontWeight.Bold)
                    }
                }
                if (!vm.stepSensorAvailable) Text("Senzor koraka nije dostupan", color = Muted, style = MaterialTheme.typography.labelMedium)
            }
            GlassCard(Modifier.weight(1f).height(250.dp), onClick = { vm.addWater() }) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("${today.waterMl}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(" ML", color = Muted)
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
                    WaterBottle(today.waterMl.toFloat() / user.waterGoalMl, Modifier.width(62.dp).fillMaxSize())
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("CILJ", color = Muted, style = MaterialTheme.typography.labelMedium)
                        Text("${user.waterGoalMl}", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("+250 ml dodir", color = NeonLime, style = MaterialTheme.typography.labelMedium)
            }
        }

        // PREMIUM: video trening od trenera
        if (plan.videoUrl.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            GlassCard(Modifier.fillMaxWidth(), highlighted = true, onClick = { onPlayVideo(plan.videoUrl) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(52.dp).clip(CircleShape).background(NeonLime), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.PlayArrow, null, tint = DeepOlive)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Današnji video trening", style = MaterialTheme.typography.titleMedium)
                        Text(plan.trainerMessage.ifBlank { "Trener ti je poslao novi video" }, color = Muted, maxLines = 2)
                    }
                }
            }
        }

        // Podsetnici
        SectionTitle("Podsetnici za danas", Modifier.padding(top = 12.dp))
        if (user.planEnum == SubscriptionPlan.FREE) {
            GlassCard(Modifier.fillMaxWidth(), onClick = onUpgrade) {
                Text("Želiš personalnog trenera?", style = MaterialTheme.typography.titleMedium)
                Text("Uz PRO paket dobijaš plan treninga i ishrane za svaku nedelju.", color = Muted)
                TextButton(onUpgrade) { Text("Pogledaj pakete →", color = NeonLime) }
            }
            Spacer(Modifier.height(10.dp))
        } else if (user.trainerId == null) {
            ReminderRow(Icons.Outlined.HourglassTop, "Tražimo trenera za tebe", "Tvoji podaci su poslati trenerima", null) {}
        }

        val w = plan.workout
        when {
            w == null && user.planEnum != SubscriptionPlan.FREE && user.trainerId != null ->
                ReminderRow(Icons.Outlined.FitnessCenter, "Trening", "Trener još nije poslao plan za danas", null) {}
            w != null && w.restDay ->
                ReminderRow(Icons.Outlined.SportsGymnastics, "Dan za odmor", "Lagana šetnja i istezanje", null) {}
            w != null ->
                ReminderRow(
                    Icons.Outlined.FitnessCenter, "${w.time}  •  ${w.title.ifBlank { "Trening" }}",
                    "${w.exercises.size} vežbi • ${w.durationMin} min", today.workoutDone,
                    onOpen = onOpenWorkouts,
                ) { vm.toggleWorkout(!today.workoutDone) }
        }
        plan.meals.forEach { meal ->
            val done = meal.type in today.mealsDone
            ReminderRow(
                Icons.Outlined.Restaurant, "${meal.time}  •  ${meal.typeEnum.label}",
                "${meal.name} • ${meal.calories} kcal", done,
            ) { vm.toggleMeal(meal.type, !done) }
        }
        ReminderRow(
            Icons.Outlined.WaterDrop, "Voda", "${today.waterMl} / ${user.waterGoalMl} ml",
            today.waterMl >= user.waterGoalMl,
        ) { vm.addWater() }

        // Trener
        if (user.trainerName != null) {
            Spacer(Modifier.height(8.dp))
            GlassCard(Modifier.fillMaxWidth(), highlighted = unread, onClick = onOpenChat) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(Olive), contentAlignment = Alignment.Center) {
                        Text(user.trainerName.take(1), style = MaterialTheme.typography.titleLarge, color = Cream)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Tvoj personalni trener", color = Muted, style = MaterialTheme.typography.bodyMedium)
                        Text(user.trainerName, style = MaterialTheme.typography.titleMedium)
                        user.trainerId?.let { tid ->
                            val ratingVm = com.fivestar.app.ui.rating.ratingViewModel(tid)
                            val summary by ratingVm.summary.collectAsStateWithLifecycle()
                            com.fivestar.app.ui.rating.RatingInline(summary)
                        }
                        Text(
                            when {
                                unread -> "Nova poruka: ${chat?.lastMessage}"
                                chat?.lastMessage.isNullOrBlank() -> "Pošalji poruku treneru"
                                else -> chat!!.lastMessage
                            },
                            color = if (unread) NeonLime else Muted, style = MaterialTheme.typography.bodyMedium, maxLines = 1,
                        )
                    }
                    Icon(Icons.Outlined.ChatBubbleOutline, "Poruke", tint = NeonLime)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ReminderRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    done: Boolean?,
    onOpen: (() -> Unit)? = null,
    onToggle: () -> Unit,
) {
    GlassCard(
        Modifier.fillMaxWidth().padding(bottom = 10.dp),
        onClick = onOpen ?: onToggle,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(Olive.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = NeonLime, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, color = Muted, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            }
            if (done != null) {
                Icon(
                    if (done) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                    if (done) "Završeno" else "Označi",
                    tint = if (done) NeonLime else Muted,
                    modifier = Modifier.size(28.dp).clip(CircleShape).clickable(onClick = onToggle),
                )
            }
        }
    }
}

private fun greeting(): String = when (LocalTime.now().hour) {
    in 5..11 -> "Dobro jutro,"
    in 12..17 -> "Dobar dan,"
    else -> "Dobro veče,"
}
