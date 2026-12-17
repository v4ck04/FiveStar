package com.fivestar.app.ui.trainer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fivestar.app.AppContainer
import com.fivestar.app.data.model.Meal
import com.fivestar.app.data.model.MealDay
import com.fivestar.app.data.model.MealLibrary
import com.fivestar.app.data.model.MealPlan
import com.fivestar.app.data.model.MealType
import com.fivestar.app.data.model.PlanType
import com.fivestar.app.data.model.User
import com.fivestar.app.ui.common.appViewModel
import com.fivestar.app.ui.common.toUserMessage
import com.fivestar.app.ui.components.FsTextField
import com.fivestar.app.ui.components.GhostButton
import com.fivestar.app.ui.components.GlassCard
import com.fivestar.app.ui.components.PrimaryButton
import com.fivestar.app.ui.components.SectionTitle
import com.fivestar.app.ui.components.SelectPill
import com.fivestar.app.ui.theme.Danger
import com.fivestar.app.ui.theme.DeepOlive
import com.fivestar.app.ui.theme.Lime
import com.fivestar.app.ui.theme.Muted
import com.fivestar.app.ui.theme.NeonLime
import com.fivestar.app.util.DateUtils
import com.fivestar.app.util.NutritionCalculator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MealEditorViewModel(
    private val c: AppContainer,
    private val trainer: User,
    private val clientId: String,
    val type: PlanType,
) : ViewModel() {
    var client by mutableStateOf<User?>(null); private set
    var activity by mutableStateOf(NutritionCalculator.ActivityLevel.MODERATE)
    var result by mutableStateOf<NutritionCalculator.Result?>(null); private set
    var periodOffset by mutableIntStateOf(if (type == PlanType.WEEKLY) 1 else 0); private set
    val days = mutableStateListOf<MealDay>()
    var saving by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null)

    val periodKey: String
        get() = if (type == PlanType.WEEKLY) DateUtils.key(DateUtils.weekStart().plusWeeks(periodOffset.toLong()))
        else DateUtils.key(DateUtils.today().plusDays(periodOffset.toLong()))

    init {
        viewModelScope.launch {
            client = runCatching { c.userRepository.getUser(clientId) }.getOrNull()
            recalculate()
            load()
        }
    }

    fun setActivityLevel(level: NutritionCalculator.ActivityLevel) { activity = level; recalculate() }

    private fun recalculate() {
        val u = client ?: return
        result = NutritionCalculator.calculate(u.weightKg, u.heightCm, u.age, u.genderEnum, u.goalEnum, activity)
    }

    fun setPeriod(offset: Int) { periodOffset = offset; viewModelScope.launch { load() } }

    private suspend fun load() {
        val existing = runCatching { c.planRepository.observeMealPlans(clientId).first() }.getOrDefault(emptyList())
            .firstOrNull { it.type == type.name && (if (type == PlanType.WEEKLY) it.weekStart == periodKey else it.date == periodKey) }
        days.clear()
        if (existing != null) days.addAll(existing.days.sortedBy { it.dayOfWeek })
        else if (type == PlanType.WEEKLY) days.addAll((1..7).map { MealDay(dayOfWeek = it) })
        else days.add(MealDay(dayOfWeek = DateUtils.parse(periodKey)!!.dayOfWeek.value))
    }

    /**
     * Automatski predlog: kalorije se dele na obroke (25/35/10/30%) i za svaki obrok
     * bira se šablon iz biblioteke, rotirajući ih kroz dane radi raznovrsnosti.
     */
    fun autoFill(dayIndex: Int? = null) {
        val r = result ?: return
        val indices = dayIndex?.let { listOf(it) } ?: days.indices.toList()
        indices.forEach { i ->
            val meals = MealType.entries.map { t ->
                val options = MealLibrary.byType.getValue(t)
                MealLibrary.build(t, options[(days[i].dayOfWeek + t.ordinal) % options.size], r.caloriesFor(t))
            }
            days[i] = days[i].copy(meals = meals)
        }
    }

    fun setMeals(dayIndex: Int, meals: List<Meal>) { days[dayIndex] = days[dayIndex].copy(meals = meals) }

    fun save(onDone: () -> Unit) {
        if (days.all { it.meals.isEmpty() }) { error = "Dodaj bar jedan obrok."; return }
        val r = result
        viewModelScope.launch {
            saving = true
            try {
                c.planRepository.saveMealPlan(
                    MealPlan(
                        clientId = clientId, trainerId = trainer.uid, trainerName = trainer.name, type = type.name,
                        weekStart = if (type == PlanType.WEEKLY) periodKey else DateUtils.key(DateUtils.weekStart(DateUtils.parse(periodKey)!!)),
                        date = if (type == PlanType.DAILY) periodKey else "",
                        targetCalories = r?.targetCalories ?: 0, proteinG = r?.proteinG ?: 0,
                        carbsG = r?.carbsG ?: 0, fatG = r?.fatG ?: 0,
                        days = days.toList(),
                    ),
                )
                onDone()
            } catch (e: Exception) {
                error = e.toUserMessage()
            } finally {
                saving = false
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MealEditorScreen(trainer: User, clientId: String, type: PlanType, onDone: () -> Unit) {
    val vm = appViewModel(key = "medit_${clientId}_$type") { MealEditorViewModel(it, trainer, clientId, type) }
    var selectedDay by rememberSaveable { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Pair<Int, Meal>?>(null) }
    val dayIndex = if (type == PlanType.DAILY) 0 else selectedDay

    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp)) {
        IconButton(onDone) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Nazad") }
        Text(if (type == PlanType.WEEKLY) "Nedeljni plan ishrane" else "Obroci za dan (PREMIUM)", style = MaterialTheme.typography.headlineMedium)
        vm.client?.let { Text("${it.name} • cilj: ${it.goalText}", color = Muted) }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val labels = if (type == PlanType.WEEKLY) listOf("Ova nedelja", "Sledeća nedelja") else listOf("Danas", "Sutra")
            labels.forEachIndexed { i, l -> SelectPill(l, vm.periodOffset == i, { vm.setPeriod(i); selectedDay = 0 }) }
        }

        // Kalkulator
        SectionTitle("Kalkulator kalorija", Modifier.padding(top = 12.dp))
        GlassCard(Modifier.fillMaxWidth(), highlighted = true) {
            Text("Nivo aktivnosti klijenta", color = Muted)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                NutritionCalculator.ActivityLevel.entries.forEach { l ->
                    SelectPill(l.label, vm.activity == l, { vm.setActivityLevel(l) })
                }
            }
            vm.result?.let { r ->
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("${r.targetCalories}", style = MaterialTheme.typography.displayMedium, color = NeonLime, fontWeight = FontWeight.Bold)
                    Text(" kcal / dan", color = Muted)
                }
                Text("BMR ${r.bmr} • TDEE ${r.tdee}", color = Muted)
                Text("Proteini ${r.proteinG}g • Ugljeni hidrati ${r.carbsG}g • Masti ${r.fatG}g", color = Lime)
                Spacer(Modifier.height(4.dp))
                Text(
                    MealType.entries.joinToString(" • ") { "${it.label} ${r.caloriesFor(it)}" },
                    color = Muted, style = MaterialTheme.typography.bodyMedium,
                )
            }
            Spacer(Modifier.height(12.dp))
            GhostButton(
                if (type == PlanType.WEEKLY) "Automatski popuni celu nedelju" else "Automatski predlog obroka",
                { vm.autoFill() }, Modifier.fillMaxWidth(), Icons.Outlined.AutoAwesome,
            )
        }

        if (type == PlanType.WEEKLY && vm.days.size == 7) {
            Spacer(Modifier.height(12.dp))
            ScrollableTabRow(
                selectedTabIndex = selectedDay, containerColor = Color.Transparent, contentColor = NeonLime, edgePadding = 0.dp,
                indicator = { pos -> TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(pos[selectedDay]), color = NeonLime) },
                divider = {},
            ) {
                DateUtils.dayNames.forEachIndexed { i, n -> Tab(selectedDay == i, { selectedDay = i }, text = { Text(n.take(3)) }) }
            }
        }

        vm.days.getOrNull(dayIndex)?.let { day ->
            val total = day.meals.sumOf { it.calories }
            SectionTitle("${DateUtils.dayNames[day.dayOfWeek - 1]} • $total kcal", Modifier.padding(top = 8.dp)) {
                TextButton({ editing = -1 to Meal() }) { Text("+ Obrok", color = NeonLime) }
            }
            if (day.meals.isEmpty()) Text("Nema obroka. Dodaj ručno ili koristi automatski predlog.", color = Muted)
            day.meals.sortedBy { it.time }.forEach { m ->
                val mi = day.meals.indexOf(m)
                GlassCard(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${m.typeEnum.label} • ${m.time}", color = Lime, style = MaterialTheme.typography.labelMedium)
                            Text(m.name, style = MaterialTheme.typography.titleMedium)
                            Text("${m.calories} kcal • P ${m.protein} • UH ${m.carbs} • M ${m.fat}", color = Muted, style = MaterialTheme.typography.bodyMedium)
                        }
                        IconButton({ editing = mi to m }) { Icon(Icons.Outlined.Edit, "Izmeni", tint = Muted) }
                        IconButton({ vm.setMeals(dayIndex, day.meals.filterIndexed { i, _ -> i != mi }) }) {
                            Icon(Icons.Outlined.Delete, "Obriši", tint = Danger)
                        }
                    }
                }
            }
        }
        vm.error?.let { Spacer(Modifier.height(8.dp)); Text(it, color = Danger) }
        Spacer(Modifier.height(16.dp))
        PrimaryButton("Pošalji plan ishrane", { vm.save(onDone) }, Modifier.fillMaxWidth(), loading = vm.saving)
        Spacer(Modifier.height(28.dp))
    }

    editing?.let { (mi, meal) ->
        MealDialog(meal, onDismiss = { editing = null }) { updated ->
            val day = vm.days[dayIndex]
            vm.setMeals(dayIndex, if (mi < 0) day.meals + updated else day.meals.mapIndexed { i, m -> if (i == mi) updated else m })
            editing = null
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MealDialog(initial: Meal, onDismiss: () -> Unit, onSave: (Meal) -> Unit) {
    var type by remember { mutableStateOf(initial.typeEnum) }
    var name by remember { mutableStateOf(initial.name) }
    var desc by remember { mutableStateOf(initial.description) }
    var time by remember { mutableStateOf(initial.time) }
    var kcal by remember { mutableStateOf(initial.calories.toString()) }
    var p by remember { mutableStateOf(initial.protein.toString()) }
    var c by remember { mutableStateOf(initial.carbs.toString()) }
    var f by remember { mutableStateOf(initial.fat.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepOlive,
        title = { Text(if (initial.name.isBlank()) "Novi obrok" else "Izmeni obrok") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MealType.entries.forEach { t ->
                        SelectPill(t.label, type == t, { type = t; if (initial.name.isBlank()) time = t.defaultTime })
                    }
                }
                FsTextField(name, { name = it }, "Naziv obroka")
                FsTextField(desc, { desc = it }, "Sastojci / opis", singleLine = false, minLines = 2)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FsTextField(time, { time = it }, "Vreme", Modifier.weight(1f))
                    FsTextField(kcal, { kcal = it.filter(Char::isDigit) }, "kcal", Modifier.weight(1f), KeyboardType.Number)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FsTextField(p, { p = it.filter(Char::isDigit) }, "P (g)", Modifier.weight(1f), KeyboardType.Number)
                    FsTextField(c, { c = it.filter(Char::isDigit) }, "UH (g)", Modifier.weight(1f), KeyboardType.Number)
                    FsTextField(f, { f = it.filter(Char::isDigit) }, "M (g)", Modifier.weight(1f), KeyboardType.Number)
                }
            }
        },
        confirmButton = {
            TextButton({
                if (name.isNotBlank()) onSave(
                    Meal(type.name, name.trim(), desc.trim(), time.trim(), kcal.toIntOrNull() ?: 0, p.toIntOrNull() ?: 0, c.toIntOrNull() ?: 0, f.toIntOrNull() ?: 0),
                )
            }) { Text("Sačuvaj", color = NeonLime) }
        },
        dismissButton = { TextButton(onDismiss) { Text("Otkaži", color = Muted) } },
    )
}
