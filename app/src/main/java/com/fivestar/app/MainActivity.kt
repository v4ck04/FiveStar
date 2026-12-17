package com.fivestar.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.fivestar.app.ui.navigation.FiveStarRoot
import com.fivestar.app.ui.theme.FiveStarTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FiveStarTheme {
                FiveStarRoot()
            }
        }
    }
}
