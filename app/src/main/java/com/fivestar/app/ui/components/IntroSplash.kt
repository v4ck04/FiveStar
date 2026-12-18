package com.fivestar.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fivestar.app.ui.theme.Cream
import com.fivestar.app.ui.theme.DeepOlive
import com.fivestar.app.ui.theme.Muted
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Uvodna animacija (~1,8 s) posle sistemskog splash ekrana:
 * 1) teg "izleti" na sredinu, 2) zvezdice se pale jedna po jedna (★ → ★★★★★),
 * 3) pojavi se natpis FiveStar, 4) ceo ekran se pretopi u aplikaciju.
 * Dok traje, aplikacija u pozadini već proverava prijavu (Firebase Auth).
 */
@Composable
fun IntroSplash(onFinished: () -> Unit) {
    val preview = LocalInspectionMode.current
    val start = if (preview) 1f else 0f
    val dumbbell = remember { Animatable(start) }
    val stars = remember { List(5) { Animatable(start) } }
    val title = remember { Animatable(start) }
    val screen = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        if (preview) return@LaunchedEffect
        launch { dumbbell.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)) }
        delay(280)
        val starJobs = stars.mapIndexed { i, star ->
            async {
                delay(i * 120L)
                star.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium))
            }
        }
        delay(5 * 120L)
        launch { title.animateTo(1f, tween(380, easing = FastOutSlowInEasing)) }
        starJobs.awaitAll()
        delay(450)
        screen.animateTo(0f, tween(280))
        onFinished()
    }

    Column(
        Modifier.fillMaxSize().graphicsLayer { alpha = screen.value }.background(DeepOlive),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FiveStarLogo(
            Modifier.size(180.dp),
            dumbbell = dumbbell.value,
            stars = stars.map { it.value },
        )
        Spacer(Modifier.height(20.dp))
        Column(
            Modifier.graphicsLayer {
                alpha = title.value
                translationY = (1f - title.value) * 24.dp.toPx()
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = Cream)) { append("Five") }
                    withStyle(SpanStyle(color = LogoLime)) { append("Star") }
                },
                fontSize = 40.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp,
            )
            Text("Personalni trener u džepu", color = Muted, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
