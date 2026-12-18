package com.fivestar.app.ui.rating

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.fivestar.app.AppContainer
import com.fivestar.app.data.model.Rating
import com.fivestar.app.data.model.RatingSummary
import com.fivestar.app.data.model.User
import com.fivestar.app.ui.common.appViewModel
import com.fivestar.app.ui.common.toUserMessage
import com.fivestar.app.ui.components.FsTextField
import com.fivestar.app.ui.components.GlassCard
import com.fivestar.app.ui.components.PrimaryButton
import com.fivestar.app.ui.theme.DeepOlive
import com.fivestar.app.ui.theme.GlassBorder
import com.fivestar.app.ui.theme.Muted
import com.fivestar.app.ui.theme.NeonLime
import com.fivestar.app.util.DateUtils
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

/**
 * Ocene jednog trenera. Ako je prosleđen [client], omogućava i ocenjivanje
 * (klijent može da oceni samo SVOG trenera – proverava se i u Firestore pravilima).
 */
class RatingViewModel(private val c: AppContainer, private val trainerId: String, private val client: User?) : ViewModel() {
    var message by mutableStateOf<String?>(null)
    var saving by mutableStateOf(false); private set

    val ratings: StateFlow<List<Rating>> = c.ratingRepository.observeRatingsOf(trainerId)
        .catch { message = it.toUserMessage() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val summary: StateFlow<RatingSummary> = ratings.map(RatingSummary::from)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RatingSummary.EMPTY)

    val myRating: StateFlow<Rating?> = (client?.let { c.ratingRepository.observeMyRating(it.uid) } ?: emptyFlow())
        .catch { }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun rate(stars: Int, comment: String, onDone: () -> Unit) {
        val me = client ?: return
        viewModelScope.launch {
            saving = true
            try {
                c.ratingRepository.rate(Rating(me.uid, me.name, trainerId, stars, comment))
                message = "Hvala na oceni! ⭐"
                onDone()
            } catch (e: Exception) {
                message = e.toUserMessage()
            } finally {
                saving = false
            }
        }
    }
}

@Composable
fun ratingViewModel(trainerId: String, client: User? = null): RatingViewModel =
    appViewModel(key = "rating_${trainerId}_${client?.uid}") { RatingViewModel(it, trainerId, client) }

/** Red od 5 zvezdica; ako je [onSelect] zadat, zvezdice se mogu dodirnuti. */
@Composable
fun StarBar(value: Double, modifier: Modifier = Modifier, size: Int = 18, onSelect: ((Int) -> Unit)? = null) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(if (onSelect != null) 6.dp else 1.dp)) {
        for (i in 1..5) {
            val filled = value >= i - 0.25
            Icon(
                if (filled) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = "$i zvezdica",
                tint = if (filled) NeonLime else Muted,
                modifier = Modifier.size(size.dp)
                    .then(if (onSelect != null) Modifier.clickable { onSelect(i) } else Modifier),
            )
        }
    }
}

/** Kratak prikaz: ★★★★★ 4,8 (12) */
@Composable
fun RatingInline(summary: RatingSummary) {
    if (summary.count == 0) {
        Text("Još nema ocena", color = Muted, style = MaterialTheme.typography.bodyMedium)
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        StarBar(summary.average, size = 14)
        Spacer(Modifier.width(6.dp))
        Text("${summary.averageText} (${summary.count})", color = Muted, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Prosek + raspodela ocena po zvezdicama (kao u prodavnicama aplikacija). */
@Composable
fun RatingSummaryCard(summary: RatingSummary, modifier: Modifier = Modifier) {
    GlassCard(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (summary.count == 0) "–" else summary.averageText,
                    style = MaterialTheme.typography.displayMedium, color = NeonLime, fontWeight = FontWeight.Bold,
                )
                StarBar(summary.average, size = 16)
                Text("${summary.count} ${ocenaWord(summary.count)}", color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val max = (summary.distribution.maxOrNull() ?: 0).coerceAtLeast(1)
                for (stars in 5 downTo 1) {
                    val n = summary.distribution[stars - 1]
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$stars", color = Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(12.dp))
                        Spacer(Modifier.width(6.dp))
                        Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(50)).background(GlassBorder)) {
                            Box(
                                Modifier.fillMaxHeight().fillMaxWidth(n.toFloat() / max)
                                    .clip(RoundedCornerShape(50)).background(NeonLime),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun ocenaWord(n: Int) = when {
    n % 10 == 1 && n % 100 != 11 -> "ocena"
    n % 10 in 2..4 && n % 100 !in 12..14 -> "ocene"
    else -> "ocena"
}

@Composable
fun ReviewItem(r: Rating) {
    GlassCard(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(r.clientName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            StarBar(r.stars.toDouble(), size = 14)
        }
        if (r.comment.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(r.comment, style = MaterialTheme.typography.bodyMedium)
        }
        if (r.createdAt > 0) {
            val date = Instant.ofEpochMilli(r.createdAt).atZone(ZoneId.systemDefault()).toLocalDate()
            Text(DateUtils.pretty(DateUtils.key(date)), color = Muted, style = MaterialTheme.typography.labelSmall)
        }
    }
}

/** Dijalog za ocenjivanje trenera. */
@Composable
fun RateTrainerDialog(trainerName: String, initial: Rating?, saving: Boolean, onDismiss: () -> Unit, onSave: (Int, String) -> Unit) {
    var stars by remember { mutableIntStateOf(initial?.stars ?: 0) }
    var comment by remember { mutableStateOf(initial?.comment.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepOlive,
        title = { Text("Oceni trenera") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Koliko si zadovoljan/na radom sa trenerom $trainerName?", color = Muted)
                Spacer(Modifier.height(16.dp))
                StarBar(stars.toDouble(), size = 40, onSelect = { stars = it })
                Spacer(Modifier.height(6.dp))
                Text(
                    listOf("Dodirni zvezdicu", "Loše", "Može bolje", "Dobro", "Vrlo dobro", "Odlično!")[stars],
                    color = NeonLime,
                )
                Spacer(Modifier.height(12.dp))
                FsTextField(comment, { if (it.length <= 300) comment = it }, "Komentar (nije obavezan)", singleLine = false, minLines = 3)
                Text("${comment.length}/300", color = Muted, style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.End))
            }
        },
        confirmButton = {
            PrimaryButton("Sačuvaj", { onSave(stars, comment) }, enabled = stars in 1..5, loading = saving)
        },
        dismissButton = { TextButton(onDismiss) { Text("Otkaži", color = Muted) } },
    )
}

/** Sekcija na profilu klijenta: ocena njegovog trenera i dugme za ocenjivanje. */
@Composable
fun ClientTrainerRatingSection(user: User) {
    val trainerId = user.trainerId ?: return
    val vm = ratingViewModel(trainerId, user)
    val summary by vm.summary.collectAsStateWithLifecycle()
    val mine by vm.myRating.collectAsStateWithLifecycle()
    var open by remember { mutableStateOf(false) }

    GlassCard(Modifier.fillMaxWidth(), highlighted = mine == null) {
        Text("Tvoj trener", color = Muted, style = MaterialTheme.typography.bodyMedium)
        Text(user.trainerName.orEmpty(), style = MaterialTheme.typography.titleMedium)
        RatingInline(summary)
        Spacer(Modifier.height(10.dp))
        val my = mine
        if (my != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Tvoja ocena: ", color = Muted)
                StarBar(my.stars.toDouble(), size = 16)
                Spacer(Modifier.weight(1f))
                TextButton({ open = true }) { Text("Izmeni", color = NeonLime) }
            }
        } else {
            PrimaryButton("⭐ Oceni trenera", { open = true }, Modifier.fillMaxWidth())
        }
        vm.message?.let { Text(it, color = NeonLime, style = MaterialTheme.typography.bodyMedium) }
    }
    if (open) RateTrainerDialog(user.trainerName.orEmpty(), mine, vm.saving, onDismiss = { open = false }) { s, c ->
        vm.rate(s, c) { open = false }
    }
}

/** Sekcija na profilu trenera: prosek, raspodela i komentari klijenata. */
@Composable
fun TrainerReviewsSection(trainerId: String) {
    val vm = ratingViewModel(trainerId)
    val summary by vm.summary.collectAsStateWithLifecycle()
    val ratings by vm.ratings.collectAsStateWithLifecycle()
    RatingSummaryCard(summary)
    Spacer(Modifier.height(6.dp))
    if (ratings.isEmpty()) {
        Text("Klijenti te još nisu ocenili.", color = Muted, modifier = Modifier.padding(vertical = 8.dp))
    }
    ratings.forEach { ReviewItem(it) }
}
