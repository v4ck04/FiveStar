package com.fivestar.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.fivestar.app.ui.components.DemoBadge
import com.fivestar.app.ui.components.IntroSplash
import com.fivestar.app.ui.navigation.FiveStarRoot
import com.fivestar.app.ui.theme.FiveStarTheme

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_SKIP_INTRO = "skip_intro"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Mora pre super.onCreate: prikazuje sistemski splash sa logom.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Animacija se prikazuje samo pri pokretanju, ne i posle rotacije ekrana.
        val firstLaunch = savedInstanceState == null && !intent.getBooleanExtra(EXTRA_SKIP_INTRO, false)
        setContent {
            FiveStarTheme {
                var showIntro by rememberSaveable { mutableStateOf(firstLaunch) }
                Box {
                    FiveStarRoot() // učitava se ispod animacije (provera prijave teče paralelno)
                    if ((application as FiveStarApp).container.isDemo) DemoBadge()
                    if (showIntro) IntroSplash(onFinished = { showIntro = false })
                }
            }
        }
    }
}
