package com.fivestar.app.ui.client

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.NoMeals
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fivestar.app.data.model.Meal
import com.fivestar.app.data.model.PlanType
import com.fivestar.app.data.model.SubscriptionPlan
import com.fivestar.app.data.model.User
import com.fivestar.app.ui.components.EmptyState
import com.fivestar.app.ui.components.GlassCard
import com.fivestar.app.ui.components.LockedFeatureCard
import com.fivestar.app.ui.components.SectionTitle
import com.fivestar.app.ui.theme.Lime
import com.fivestar.app.ui.theme.Muted
import com.fivestar.app.ui.theme.NeonLime
import com.fivestar.app.ui.theme.Olive
import com.fivestar.app.ui.theme.SoftLime
import com.fivestar.app.util.DateUtils

@Composable
fun NutritionScreen(user: User, vm: ClientViewModel, onUpgrade: () -> Unit) {
    val plans by vm.mealPlans.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    var week by rememberSaveable { mutableIntStateOf(0) }
    var day by rememberSaveable { mutableIntStateOf(DateUtils.todayDayOfWeek() - 1) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(12.dp))
        Text("Ishrana", style = MaterialTheme.typography.headlineLarge)
        Text("Cilj: ${user.goalText}", color = Muted)
        Spacer(Modifier.height(16.dp))

        if (!user.planEnum.includes(SubscriptionPlan.PRO)) {
            LockedFeatureCard("Nedeljni plan ishrane", SubscriptionPlan.PRO, onUpgrade)
            Spacer(Modifier.height(10.dp))
            LockedFeatureCard("Obroci izračunati za svaki dan", SubscriptionPlan.PREMIUM, onUpgrade)
            return@Column
        }

        // PREMIUM: obroci koje je trener izračunao za danas
        if (user.planEnum == SubscriptionPlan.PREMIUM) {
            val daily = plans.firstOrNull { it.type == PlanType.DAILY.name && it.date == DateUtils.todayKey() }
            SectionTitle("Danas (PREMIUM)")
            if (daily == null) {
                EmptyState(Icons.Outlined.NoMeals, "Obroci za danas još nisu stigli", "Trener računa obroke prema tvom cilju.")
            } else {
                val meals = daily.days.firstOrNull()?.meals.orEmpty().sortedBy { it.time }
                val eaten = meals.filter { it.type in today.mealsDone }
                MacroCard(
                    target = daily.targetCalories, eaten = eaten.sumOf { it.calories },
                    protein = daily.proteinG, carbs = daily.carbsG, fat = daily.fatG,
                    eatenP = eaten.sumOf { it.protein }, eatenC = eaten.sumOf { it.carbs }, eatenF = eaten.sumOf { it.fat },
                )
                Spacer(Modifier.height(10.dp))
                meals.forEach { m ->
                    val done = m.type in today.mealsDone
                    MealRow(m, done) { vm.toggleMeal(m.type, !done) }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        // PRO: nedeljni jelovnik
        SectionTitle("Nedeljni jelovnik")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Ova nedelja", "Sledeća nedelja").forEachIndexed { i, label ->
                com.fivestar.app.ui.components.SelectPill(label, week == i, { week = i })
            }
        }
        Spacer(Modifier.height(10.dp))
        val weekKey = if (week == 0) DateUtils.currentWeekKey() else DateUtils.nextWeekKey()
        val weekly = plans.firstOrNull { it.type == PlanType.WEEKLY.name && it.weekStart == weekKey }
        if (weekly == null) {
            EmptyState(Icons.Outlined.NoMeals, "Jelovnik još nije spreman", "Trener će ga poslati kroz aplikaciju.")
        } else {
            ScrollableTabRow(
                selectedTabIndex = day, containerColor = Color.Transparent, contentColor = NeonLime, edgePadding = 0.dp,
                indicator = { pos -> TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(pos[day]), color = NeonLime) },
                divider = {},
            ) {
                DateUtils.dayNames.forEachIndexed { i, name -> Tab(day == i, { day = i }, text = { Text(name.take(3)) }) }
            }
            Spacer(Modifier.height(10.dp))
            if (weekly.targetCalories > 0) {
                Text(
                    "Dnevni cilj: ${weekly.targetCalories} kcal • P ${weekly.proteinG}g • UH ${weekly.carbsG}g • M ${weekly.fatG}g",
                    color = Muted, style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(8.dp))
            }
            val meals = weekly.days.firstOrNull { it.dayOfWeek == day + 1 }?.meals.orEmpty().sortedBy { it.time }
            if (meals.isEmpty()) Text("Nema obroka za ovaj dan.", color = Muted)
            val isToday = week == 0 && day + 1 == DateUtils.todayDayOfWeek()
            meals.forEach { m ->
                val done = isToday && m.type in today.mealsDone
                MealRow(m, if (isToday) done else null) { vm.toggleMeal(m.type, !done) }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun MacroCard(target: Int, eaten: Int, protein: Int, carbs: Int, fat: Int, eatenP: Int, eatenC: Int, eatenF: Int) {
    GlassCard(Modifier.fillMaxWidth(), highlighted = true) {
        Text("Kalorijski cilj", color = Muted)
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$target", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text(" kcal", color = Muted)
            Spacer(Modifier.weight(1f))
            Text("$eaten / $target", color = NeonLime)
        }
        Spacer(Modifier.height(8.dp))
        Bar(if (target > 0) eaten.toFloat() / target else 0f, NeonLime)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Macro("Proteini", eatenP, protein, Lime, Modifier.weight(1f))
            Macro("Ugljeni h.", eatenC, carbs, SoftLime, Modifier.weight(1f))
            Macro("Masti", eatenF, fat, Olive, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Macro(label: String, value: Int, target: Int, color: Color, modifier: Modifier) {
    Column(modifier) {
        Text(label, color = Muted, style = MaterialTheme.typography.labelMedium)
        Text("${value}g / ${target}g", fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Bar(if (target > 0) value.toFloat() / target else 0f, color)
    }
}

@Composable
private fun Bar(fraction: Float, color: Color) {
    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.08f))) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().clip(RoundedCornerShape(50)).background(color))
    }
}

@Composable
fun MealRow(m: Meal, done: Boolean?, onToggle: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${m.typeEnum.label} • ${m.time}", color = Lime, style = MaterialTheme.typography.labelMedium)
                Text(m.name, style = MaterialTheme.typography.titleMedium)
                if (m.description.isNotBlank()) Text(m.description, color = Muted, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                Text("${m.calories} kcal • P ${m.protein}g • UH ${m.carbs}g • M ${m.fat}g", color = Muted, style = MaterialTheme.typography.labelMedium)
            }
            if (done != null) {
                Spacer(Modifier.width(8.dp))
                IconButton(onClick = onToggle) {
                    Icon(
                        if (done) Icons.Filled.CheckCircle else Icons.Outlined.Circle, "Pojedeno",
                        tint = if (done) NeonLime else Muted,
                    )
                }
            }
        }
    }
}
