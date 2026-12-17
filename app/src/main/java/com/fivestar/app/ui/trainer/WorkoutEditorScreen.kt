package com.fivestar.app.ui.trainer

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fivestar.app.AppContainer
import com.fivestar.app.data.model.Exercise
import com.fivestar.app.data.model.ExerciseLibrary
import com.fivestar.app.data.model.MuscleGroup
import com.fivestar.app.data.model.PlanType
import com.fivestar.app.data.model.User
import com.fivestar.app.data.model.WorkoutDay
import com.fivestar.app.data.model.WorkoutPlan
import com.fivestar.app.ui.common.appViewModel
import com.fivestar.app.ui.common.toUserMessage
import com.fivestar.app.ui.components.FsTextField
import com.fivestar.app.ui.components.GhostButton
import com.fivestar.app.ui.components.GlassCard
import com.fivestar.app.ui.components.MuscleGroupPicker
import com.fivestar.app.ui.components.PrimaryButton
import com.fivestar.app.ui.components.SectionTitle
import com.fivestar.app.ui.components.SelectPill
import com.fivestar.app.ui.theme.Danger
import com.fivestar.app.ui.theme.DeepOlive
import com.fivestar.app.ui.theme.Lime
import com.fivestar.app.ui.theme.Muted
import com.fivestar.app.ui.theme.NeonLime
import com.fivestar.app.util.DateUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class WorkoutEditorViewModel(
    private val c: AppContainer,
    private val trainer: User,
    private val clientId: String,
    val type: PlanType,
) : ViewModel() {
    /** WEEKLY: 0 = ova, 1 = sledeća nedelja. DAILY: 0 = danas, 1 = sutra. */
    var periodOffset by mutableIntStateOf(if (type == PlanType.WEEKLY) 1 else 0); private set
    val days = mutableStateListOf<WorkoutDay>()
    var videoUrl by mutableStateOf("")
    var message by mutableStateOf("")
    var uploadProgress by mutableStateOf<Float?>(null); private set
    var saving by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null)

    val periodKey: String
        get() = if (type == PlanType.WEEKLY) DateUtils.key(DateUtils.weekStart().plusWeeks(periodOffset.toLong()))
        else DateUtils.key(DateUtils.today().plusDays(periodOffset.toLong()))

    init { load() }

    fun setPeriod(offset: Int) { periodOffset = offset; load() }

    /** Ako plan za izabrani period već postoji – učitaj ga da bi trener mogao da ga izmeni. */
    private fun load() = viewModelScope.launch {
        val existing = runCatching { c.planRepository.observeWorkoutPlans(clientId).first() }.getOrDefault(emptyList())
            .firstOrNull {
                it.type == type.name && (if (type == PlanType.WEEKLY) it.weekStart == periodKey else it.date == periodKey)
            }
        days.clear()
        if (existing != null) {
            days.addAll(existing.days.sortedBy { it.dayOfWeek })
            videoUrl = existing.videoUrl
            message = existing.message
        } else if (type == PlanType.WEEKLY) {
            // Podrazumevano: trening ponedeljak, sreda, petak
            days.addAll((1..7).map { d -> WorkoutDay(dayOfWeek = d, restDay = d !in listOf(1, 3, 5)) })
            videoUrl = ""; message = ""
        } else {
            days.add(WorkoutDay(dayOfWeek = DateUtils.parse(periodKey)!!.dayOfWeek.value))
            videoUrl = ""; message = ""
        }
    }

    fun updateDay(index: Int, transform: (WorkoutDay) -> WorkoutDay) {
        days[index] = transform(days[index])
    }

    fun uploadVideo(uri: Uri) = viewModelScope.launch {
        uploadProgress = 0f
        try {
            videoUrl = c.storageRepository.uploadVideo(clientId, uri) { uploadProgress = it }
        } catch (e: Exception) {
            error = "Otpremanje nije uspelo: ${e.toUserMessage()}"
        } finally {
            uploadProgress = null
        }
    }

    fun save(onDone: () -> Unit) {
        val workoutDays = days.filter { !it.restDay }
        when {
            workoutDays.any { it.exercises.isEmpty() } -> { error = "Svaki dan treninga mora imati bar jednu vežbu."; return }
            type == PlanType.DAILY && videoUrl.isBlank() -> { error = "Dodaj video za današnji trening."; return }
        }
        viewModelScope.launch {
            saving = true
            try {
                c.planRepository.saveWorkoutPlan(
                    WorkoutPlan(
                        clientId = clientId, trainerId = trainer.uid, trainerName = trainer.name,
                        type = type.name,
                        weekStart = if (type == PlanType.WEEKLY) periodKey else DateUtils.key(DateUtils.weekStart(DateUtils.parse(periodKey)!!)),
                        date = if (type == PlanType.DAILY) periodKey else "",
                        videoUrl = videoUrl.trim(), message = message.trim(),
                        days = days.map { if (it.title.isBlank() && !it.restDay) it.copy(title = defaultTitle(it)) else it },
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

    private fun defaultTitle(d: WorkoutDay) =
        d.muscleGroups.mapNotNull { runCatching { MuscleGroup.valueOf(it).label }.getOrNull() }.joinToString(" + ").ifBlank { "Trening" }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutEditorScreen(trainer: User, clientId: String, type: PlanType, onDone: () -> Unit) {
    val vm = appViewModel(key = "wedit_${clientId}_$type") { WorkoutEditorViewModel(it, trainer, clientId, type) }
    var selectedDay by rememberSaveable { mutableIntStateOf(0) }
    var editingExercise by remember { mutableStateOf<Pair<Int, Exercise>?>(null) }
    val pickVideo = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> uri?.let(vm::uploadVideo) }

    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp)) {
        IconButton(onDone) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Nazad") }
        Text(if (type == PlanType.WEEKLY) "Nedeljni plan treninga" else "Video trening (PREMIUM)", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val labels = if (type == PlanType.WEEKLY) listOf("Ova nedelja", "Sledeća nedelja") else listOf("Danas", "Sutra")
            labels.forEachIndexed { i, l -> SelectPill(l, vm.periodOffset == i, { vm.setPeriod(i); selectedDay = 0 }) }
        }
        Text(
            if (type == PlanType.WEEKLY) "Od ${DateUtils.pretty(vm.periodKey)}" else DateUtils.pretty(vm.periodKey),
            color = Muted, modifier = Modifier.padding(top = 6.dp),
        )

        if (type == PlanType.DAILY) {
            SectionTitle("Video", Modifier.padding(top = 12.dp))
            GlassCard(Modifier.fillMaxWidth(), highlighted = vm.videoUrl.isNotBlank()) {
                Text("Snimi video na telefonu i otpremi ga, ili nalepi link (YouTube, Instagram, Drive…).", color = Muted)
                Spacer(Modifier.height(10.dp))
                GhostButton("Izaberi video iz galerije", { pickVideo.launch("video/*") }, Modifier.fillMaxWidth(), Icons.Outlined.VideoLibrary)
                vm.uploadProgress?.let {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(progress = { it }, Modifier.fillMaxWidth(), color = NeonLime)
                    Text("Otpremanje ${(it * 100).toInt()}%", color = Muted)
                }
                Spacer(Modifier.height(10.dp))
                FsTextField(vm.videoUrl, { vm.videoUrl = it }, "Link do videa", keyboardType = KeyboardType.Uri)
                Spacer(Modifier.height(10.dp))
                FsTextField(vm.message, { vm.message = it }, "Poruka klijentu", singleLine = false, minLines = 2)
            }
        } else if (vm.days.size == 7) {
            Spacer(Modifier.height(12.dp))
            ScrollableTabRow(
                selectedTabIndex = selectedDay, containerColor = Color.Transparent, contentColor = NeonLime, edgePadding = 0.dp,
                indicator = { pos -> TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(pos[selectedDay]), color = NeonLime) },
                divider = {},
            ) {
                DateUtils.dayNames.forEachIndexed { i, n ->
                    Tab(selectedDay == i, { selectedDay = i }, text = { Text(n.take(3) + if (vm.days[i].restDay) " 💤" else "") })
                }
            }
        }

        val index = if (type == PlanType.DAILY) 0 else selectedDay
        vm.days.getOrNull(index)?.let { day ->
            Spacer(Modifier.height(12.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(DateUtils.dayNames[day.dayOfWeek - 1], style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    Text("Odmor", color = Muted)
                    Switch(day.restDay, { r -> vm.updateDay(index) { it.copy(restDay = r) } }, colors = SwitchDefaults.colors(checkedTrackColor = Lime))
                }
                if (!day.restDay) {
                    Spacer(Modifier.height(8.dp))
                    FsTextField(day.title, { t -> vm.updateDay(index) { it.copy(title = t) } }, "Naziv treninga (npr. Push dan)")
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FsTextField(day.time, { t -> vm.updateDay(index) { it.copy(time = t) } }, "Vreme", Modifier.weight(1f))
                        FsTextField(
                            day.durationMin.toString(), { t -> vm.updateDay(index) { it.copy(durationMin = t.filter(Char::isDigit).toIntOrNull() ?: 0) } },
                            "Trajanje (min)", Modifier.weight(1f), KeyboardType.Number,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    val groups = day.muscleGroups.mapNotNull { runCatching { MuscleGroup.valueOf(it) }.getOrNull() }.toSet()
                    MuscleGroupPicker(groups, { g ->
                        vm.updateDay(index) {
                            it.copy(muscleGroups = if (g.name in it.muscleGroups) it.muscleGroups - g.name else it.muscleGroups + g.name)
                        }
                    })
                    SectionTitle("Vežbe (${day.exercises.size})", Modifier.padding(top = 12.dp)) {
                        IconButton({ editingExercise = -1 to Exercise() }) { Icon(Icons.Outlined.Add, "Dodaj", tint = NeonLime) }
                    }
                    day.exercises.forEachIndexed { ei, e ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(e.name, style = MaterialTheme.typography.titleMedium)
                                Text("${e.sets} × ${e.reps} • odmor ${e.restSec}s" + if (e.videoLink.isNotBlank()) " • 🎬" else "", color = Muted)
                            }
                            IconButton({ editingExercise = ei to e }) { Icon(Icons.Outlined.Edit, "Izmeni", tint = Muted) }
                            IconButton({ vm.updateDay(index) { it.copy(exercises = it.exercises.filterIndexed { i, _ -> i != ei }) } }) {
                                Icon(Icons.Outlined.Delete, "Obriši", tint = Danger)
                            }
                        }
                    }
                    // Brzo dodavanje iz biblioteke prema izabranim mišićnim grupama
                    val suggestions = groups.flatMap { ExerciseLibrary.byGroup[it].orEmpty() }
                        .filter { s -> day.exercises.none { it.name == s } }
                    if (suggestions.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Predlozi:", color = Muted, style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            suggestions.take(8).forEach { s ->
                                TextButton({ vm.updateDay(index) { it.copy(exercises = it.exercises + Exercise(name = s)) } }) {
                                    Text("+ $s", color = NeonLime)
                                }
                            }
                        }
                    }
                }
            }
        }
        vm.error?.let { Spacer(Modifier.height(10.dp)); Text(it, color = Danger) }
        Spacer(Modifier.height(16.dp))
        PrimaryButton("Pošalji plan klijentu", { vm.save(onDone) }, Modifier.fillMaxWidth(), loading = vm.saving, enabled = vm.uploadProgress == null)
        Spacer(Modifier.height(28.dp))
    }

    editingExercise?.let { (ei, ex) ->
        ExerciseDialog(ex, onDismiss = { editingExercise = null }) { updated ->
            val index = if (type == PlanType.DAILY) 0 else selectedDay
            vm.updateDay(index) {
                it.copy(exercises = if (ei < 0) it.exercises + updated else it.exercises.mapIndexed { i, e -> if (i == ei) updated else e })
            }
            editingExercise = null
        }
    }
}

@Composable
private fun ExerciseDialog(initial: Exercise, onDismiss: () -> Unit, onSave: (Exercise) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }
    var sets by remember { mutableStateOf(initial.sets.toString()) }
    var reps by remember { mutableStateOf(initial.reps) }
    var rest by remember { mutableStateOf(initial.restSec.toString()) }
    var link by remember { mutableStateOf(initial.videoLink) }
    var note by remember { mutableStateOf(initial.note) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepOlive,
        title = { Text(if (initial.name.isBlank()) "Nova vežba" else "Izmeni vežbu") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FsTextField(name, { name = it }, "Naziv vežbe")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FsTextField(sets, { sets = it.filter(Char::isDigit) }, "Serije", Modifier.weight(1f), KeyboardType.Number)
                    FsTextField(reps, { reps = it }, "Ponavljanja", Modifier.weight(1f))
                }
                FsTextField(rest, { rest = it.filter(Char::isDigit) }, "Odmor (sekunde)", keyboardType = KeyboardType.Number)
                FsTextField(link, { link = it }, "Link do video klipa vežbe", keyboardType = KeyboardType.Uri)
                FsTextField(note, { note = it }, "Napomena (tempo, težina…)")
            }
        },
        confirmButton = {
            TextButton({
                if (name.isNotBlank()) onSave(
                    Exercise(name.trim(), sets.toIntOrNull() ?: 3, reps.ifBlank { "10" }, rest.toIntOrNull() ?: 60, link.trim(), note.trim()),
                )
            }) { Text("Sačuvaj", color = NeonLime) }
        },
        dismissButton = { TextButton(onDismiss) { Text("Otkaži", color = Muted) } },
    )
}
